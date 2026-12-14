package com.auroramusic.app.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Bundle
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LocalAppWidgetOptions
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.auroramusic.app.R
import com.auroramusic.app.designsystem.AuroraDimensions
import com.auroramusic.app.designsystem.AuroraPalette
import com.auroramusic.app.designsystem.AuroraThemeDescriptor
import com.auroramusic.app.designsystem.AuroraSpacing
import com.auroramusic.app.designsystem.ThemeCatalog
import com.auroramusic.app.domain.theme.ThemeMode
import com.auroramusic.app.data.spotify.SpotifyRemoteController
import com.auroramusic.app.data.spotify.spotifyDrivesDisplay
import com.auroramusic.app.player.PlaybackUiState
import com.auroramusic.app.player.PlayerManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import androidx.glance.appwidget.GlanceAppWidgetManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Widget de pantalla de inicio (W1 compacto + W2 ampliado y rediseño
 * visual, Jetpack Glance).
 *
 * Cliente externo de la aplicación: lee el estado real del singleton
 * `PlayerManager` (vía entry point de Hilt) y ejecuta sus acciones
 * existentes; no crea reproductor, sesión ni fuente de verdad nuevas.
 *
 * La composición observa el `StateFlow` del reproductor con
 * `collectAsState` (reducido a una porción con `distinctUntilChanged`):
 * mientras la sesión Glance vive, el widget refleja los cambios al
 * momento —también los iniciados desde la app—. Con el proceso muerto,
 * una sesión nueva lee la cola vacía (D-06) y muestra el vacío honesto;
 * la sincronización continua tras reinicios es W3 (sin polling).
 *
 * Distribución por tamaño real (`LocalSize`, nunca el nominal):
 * - [WidgetLayoutTier.EXPANDED]: dos áreas (portada acotada a la
 *   izquierda; columna de título/artista/tiempos a la derecha) y los
 *   tres controles distribuidos a todo el ancho en la base.
 * - [WidgetLayoutTier.MEDIUM]: portada media, textos y tiempos, con
 *   Play/Pause + Next en la base (composición alternativa sin perder
 *   los controles esenciales del compacto).
 * - [WidgetLayoutTier.COMPACT_STACKED]: fila superior y controles
 *   anclados abajo a la derecha (sin hueco inferior vacío).
 * - [WidgetLayoutTier.COMPACT_ROW]: una sola fila (portada, textos,
 *   controles a la derecha) para alturas reducidas.
 * La posición/duración es una fotografía al recomponer (cubo de 5 s en
 * la igualdad de la porción), sin temporizador ni animación continua.
 */
class AuroraWidget : GlanceAppWidget() {

    // SizeMode.Single (defecto): LocalSize refleja el tamaño REAL colocado
    // (con Responsive entregaría el cubo del conjunto, no el espacio real,
    // y los tiers por ancho/alto no serían alcanzables). Al redimensionar,
    // la sesión se recrea con las nuevas opciones y la composición elige
    // tier con el tamaño vigente (verificado en W1/W2 en este launcher).
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = widgetEntryPoint(context)
        val playerManager = entryPoint.playerManager()
        val themePreferences = entryPoint.themePreferences()
        val initialThemeMode = withTimeoutOrNull(THEME_TIMEOUT_MS) {
            themePreferences.themeMode.first()
        } ?: ThemeMode.DEFAULT
        val initialPlayback = widgetDisplayFlow(playerManager, entryPoint.spotifyRemote()).first()
        val initialArtwork = loadWidgetArtwork(context, initialPlayback.currentTrack?.albumArtUri)

        provideContent {
            // Porción relevante del estado, leída dentro de la composición:
            // cada cambio (también desde la app) recompone con datos vigentes.
            val slice by remember(playerManager) {
                widgetDisplayFlow(playerManager, entryPoint.spotifyRemote())
                    .map { state -> state.toWidgetSlice() }
                    .distinctUntilChanged()
            }.collectAsState(initial = initialPlayback.toWidgetSlice())
            // Tema vivo: se resuelve en cada recomposición desde el
            // repositorio persistido (precarga como valor inicial).
            val themeMode by themePreferences.themeMode.collectAsState(
                initial = initialThemeMode,
            )
            // P3.6-C3 (Alternativa B): AMBIENT/FLAT de la app por
            // `ambient_enabled` (null/pre-arranque ⇒ AMBIENT, como la clave
            // ausente en el repositorio).
            val ambientEnabled by themePreferences.ambientEnabled.collectAsState(initial = null)
            val isFlat = ambientEnabled == false
            val descriptor = ThemeCatalog.resolve(themeMode)
            // Tamaño real para elegir tier: las opciones del host traen el
            // tamaño colocado (min=max en MIUI); LocalSize puede quedarse en
            // el mínimo del provider según la ruta que cree la sesión.
            val widgetOptions = LocalAppWidgetOptions.current
            val currentSize = widgetActualSize(
                minWidthDp = widgetOptions.getInt(
                    AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0,
                ),
                maxWidthDp = widgetOptions.getInt(
                    AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0,
                ),
                minHeightDp = widgetOptions.getInt(
                    AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0,
                ),
                maxHeightDp = widgetOptions.getInt(
                    AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0,
                ),
                localSize = LocalSize.current,
                overrideSize = WidgetSizeOverrides.get(id),
            )
            val tier = widgetLayoutTier(width = currentSize.width, height = currentSize.height)
            val artworkMaxPx = when (tier) {
                WidgetLayoutTier.EXPANDED -> EXPANDED_ARTWORK_MAX_PX
                WidgetLayoutTier.MEDIUM -> MEDIUM_ARTWORK_MAX_PX
                else -> COMPACT_ARTWORK_MAX_PX
            }
            // Portada por URI y tamaño (reduce en IO; nunca a disco).
            val artwork by produceState(
                initialValue = initialArtwork,
                key1 = slice.artworkUri,
                key2 = artworkMaxPx,
            ) {
                value = loadWidgetArtwork(context, slice.artworkUri, artworkMaxPx)
            }

            val colors = resolveWidgetColors(
                descriptor = descriptor,
                flat = isFlat,
                accent = descriptor.colorScheme.primary,
            )
            when (tier) {
                WidgetLayoutTier.EXPANDED -> ExpandedWidgetContent(
                    title = slice.title ?: context.getString(R.string.widget_name),
                    artist = slice.artist ?: context.getString(R.string.widget_no_playback),
                    hasTrack = slice.title != null,
                    isActive = slice.isActive,
                    positionMs = slice.positionMs,
                    durationMs = slice.durationMs,
                    artwork = artwork,
                    artworkSize = expandedArtworkSize(currentSize.height),
                    colors = colors,
                )
                WidgetLayoutTier.MEDIUM -> MediumWidgetContent(
                    title = slice.title ?: context.getString(R.string.widget_name),
                    artist = slice.artist ?: context.getString(R.string.widget_no_playback),
                    hasTrack = slice.title != null,
                    isActive = slice.isActive,
                    positionMs = slice.positionMs,
                    durationMs = slice.durationMs,
                    artwork = artwork,
                    artworkSize = legacyMediumArtworkSize(currentSize.height),
                    colors = colors,
                )
                WidgetLayoutTier.COMPACT_STACKED -> CompactStackedContent(
                    title = slice.title ?: context.getString(R.string.widget_name),
                    artist = slice.artist ?: context.getString(R.string.widget_no_playback),
                    isActive = slice.isActive,
                    artwork = artwork,
                    colors = colors,
                )
                WidgetLayoutTier.COMPACT_ROW -> CompactRowContent(
                    title = slice.title ?: context.getString(R.string.widget_name),
                    artist = slice.artist ?: context.getString(R.string.widget_no_playback),
                    isActive = slice.isActive,
                    artwork = artwork,
                    showControls = compactRowShowsControls(currentSize.width),
                    colors = colors,
                )
            }
        }
    }
}

/**
 * Al redimensionar, el host notifica nuevas opciones y Glance reajusta su
 * sesión, pero las opciones leídas por la composición pueden quedar
 * obsoletas (W2.4-C3: el tier no cambiaba en vivo hasta tocar un control).
 * Se fuerza una sesión fresca con `update()` para que el tier se adapte al
 * tamaño vigente sin interacción. No se llama al `resize` interno de
 * Glance: recompone con las opciones viejas de la sesión y pisaría esta
 * actualización fresca (verificado en físico en Xiaomi).
 */
/**
 * Último tamaño notificado por el host al redimensionar (W2.5-C), por
 * instancia. Ni `LocalSize` (atascado en el mínimo del provider en MIUI) ni
 * las opciones cacheadas por Glance reflejan al instante el nuevo tamaño
 * tras soltar el tirador; el bundle de `onAppWidgetOptionsChanged` sí lo
 * trae. La sesión fresca forzada lo lee de aquí vía [widgetActualSize].
 */
internal object WidgetSizeOverrides {
    private val byGlanceId = java.util.concurrent.ConcurrentHashMap<String, DpSize>()

    fun put(glanceId: GlanceId, options: Bundle) {
        val width = maxOf(
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0),
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0),
        )
        val height = maxOf(
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0),
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0),
        )
        if (width > 0 && height > 0) {
            byGlanceId[glanceId.toString()] = DpSize(width = width.dp, height = height.dp)
        }
    }

    fun get(glanceId: GlanceId): DpSize? = byGlanceId[glanceId.toString()]
}

internal fun onAuroraWidgetOptionsChanged(
    receiver: GlanceAppWidgetReceiver,
    context: Context,
    appWidgetId: Int,
    newOptions: Bundle,
) {
    val pendingResult = receiver.goAsync()
    CoroutineScope(Dispatchers.IO).launch {
        try {
            val glanceId = GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId)
            WidgetSizeOverrides.put(glanceId, newOptions)
            // Espera breve: deja que el resize interno de Glance termine de
            // recomponer (con opciones viejas) antes de empujar la sesión
            // fresca ya con el tamaño nuevo registrado en el override.
            kotlinx.coroutines.delay(800L)
            receiver.glanceAppWidget.update(context, glanceId)
        } catch (error: Exception) {
            // Sin sesión que recrear: queda el resize interno de Glance.
        } finally {
            // goAsync() devuelve null si Glance ya tomó el broadcast (su
            // super también llama goAsync): nunca asumir no-nulo (W2.5).
            pendingResult?.finish()
        }
    }
}

/** Receiver del widget (lo registra el sistema/launcher). */
class AuroraWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AuroraWidget()

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        onAuroraWidgetOptionsChanged(this, context, appWidgetId, newOptions)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Familia W2.2: tres providers independientes sobre el núcleo compartido
// (misma porción de estado, tema, acciones y portada que el heredado).
// Cada clase fija su composición; la adaptación X/Y se resuelve dentro de
// cada familia con predicados sobre el tamaño real (opciones del host).
// El provider heredado [AuroraWidget] se conserva intacto para las
// instancias ya colocadas.
// ─────────────────────────────────────────────────────────────────────────────

/** Familia de widgets: pequeño (2×2), mediano (4×2) y grande panorámico (5×2). */
internal enum class WidgetFamilyKind { SMALL, MEDIUM, LARGE }

/** Widget pequeño 2×2: portada protagonista, sin controles de transporte. */
class AuroraSmallWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideFamilyGlance(context, id, WidgetFamilyKind.SMALL)
    }
}

/** Widget mediano 4×2 (composición M1): portada, textos, progreso y controles. */
class AuroraMediumWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideFamilyGlance(context, id, WidgetFamilyKind.MEDIUM)
    }
}

/** Widget grande panorámico 5×2: portada destacada y reproductor completo. */
class AuroraLargeWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideFamilyGlance(context, id, WidgetFamilyKind.LARGE)
    }
}

/** Receivers de la familia (uno por provider; sin lógica propia). */
class AuroraSmallWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AuroraSmallWidget()

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        onAuroraWidgetOptionsChanged(this, context, appWidgetId, newOptions)
    }
}

class AuroraMediumWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AuroraMediumWidget()

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        onAuroraWidgetOptionsChanged(this, context, appWidgetId, newOptions)
    }
}

class AuroraLargeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AuroraLargeWidget()

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        onAuroraWidgetOptionsChanged(this, context, appWidgetId, newOptions)
    }
}

/** Lado máximo del bitmap de portada por familia (Binder-safe). */
private fun familyArtworkMaxPx(kind: WidgetFamilyKind): Int = when (kind) {
    WidgetFamilyKind.SMALL -> 256
    WidgetFamilyKind.MEDIUM -> 256
    WidgetFamilyKind.LARGE -> 384
}

/**
 * Núcleo compartido de la familia: misma lectura de estado/tema/portada
 * que el widget heredado; solo cambia la composición según la familia y
 * el tamaño real disponible (ancho **y** alto, vía opciones del host).
 */
private suspend fun GlanceAppWidget.provideFamilyGlance(
    context: Context,
    id: GlanceId,
    kind: WidgetFamilyKind,
) {
    val entryPoint = widgetEntryPoint(context)
    val playerManager = entryPoint.playerManager()
    val themePreferences = entryPoint.themePreferences()
    val initialThemeMode = withTimeoutOrNull(THEME_TIMEOUT_MS) {
        themePreferences.themeMode.first()
    } ?: ThemeMode.DEFAULT
    val initialPlayback = widgetDisplayFlow(playerManager, entryPoint.spotifyRemote()).first()
    val initialArtwork = loadWidgetArtwork(context, initialPlayback.currentTrack?.albumArtUri)

    provideContent {
        val slice by remember(playerManager) {
            widgetDisplayFlow(playerManager, entryPoint.spotifyRemote())
                .map { state -> state.toWidgetSlice() }
                .distinctUntilChanged()
        }.collectAsState(initial = initialPlayback.toWidgetSlice())
        val themeMode by themePreferences.themeMode.collectAsState(
            initial = initialThemeMode,
        )
        // P3.6-C3 (Alternativa B): mismo criterio que el heredado.
        val ambientEnabled by themePreferences.ambientEnabled.collectAsState(initial = null)
        val isFlat = ambientEnabled == false
        val descriptor = ThemeCatalog.resolve(themeMode)
        val widgetOptions = LocalAppWidgetOptions.current
        val actualSize = widgetActualSize(
            minWidthDp = widgetOptions.getInt(
                AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0,
            ),
            maxWidthDp = widgetOptions.getInt(
                AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0,
            ),
            minHeightDp = widgetOptions.getInt(
                AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0,
            ),
            maxHeightDp = widgetOptions.getInt(
                AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0,
            ),
            localSize = LocalSize.current,
            overrideSize = WidgetSizeOverrides.get(id),
        )
        val artworkMaxPx = familyArtworkMaxPx(kind)
        val artwork by produceState(
            initialValue = initialArtwork,
            key1 = slice.artworkUri,
            key2 = artworkMaxPx,
        ) {
            value = loadWidgetArtwork(context, slice.artworkUri, artworkMaxPx)
        }
        // Ambiente W2.4-B: fondo difuminado cacheado por URI (IO) + dominante.
        // P3.6-C3: en FLAT no se carga (fondo exacto #181C27, coste cero).
        val ambient by produceState<Bitmap?>(
            initialValue = null,
            key1 = slice.artworkUri,
            key2 = isFlat,
        ) {
            value = if (isFlat) null else loadWidgetAmbientArtwork(context, slice.artworkUri)
        }
        val accentColor = remember(ambient) {
            ambient?.let { dominantAccentColor(it) }
                ?.takeIf { it != Color.Unspecified }
                ?: descriptor.colorScheme.primary
        }
        val colors = resolveWidgetColors(
            descriptor = descriptor,
            flat = isFlat,
            accent = accentColor,
        )
        when (kind) {
            WidgetFamilyKind.SMALL -> SmallFamilyContent(
                slice = slice,
                artwork = artwork,
                ambient = ambient,
                actualSize = actualSize,
                colors = colors,
            )
            WidgetFamilyKind.MEDIUM -> {
                if (mediumUsesSmallLayout(actualSize)) {
                    SmallFamilyContent(
                        slice = slice,
                        artwork = artwork,
                        ambient = ambient,
                        actualSize = actualSize,
                        colors = colors,
                    )
                } else {
                    MediumFamilyContent(
                        slice = slice,
                        artwork = artwork,
                        ambient = ambient,
                        actualSize = actualSize,
                        colors = colors,
                    )
                }
            }
            WidgetFamilyKind.LARGE -> {
                if (grandeUsesMediumLayout(actualSize)) {
                    MediumFamilyContent(
                        slice = slice,
                        artwork = artwork,
                        ambient = ambient,
                        actualSize = actualSize,
                        colors = colors,
                    )
                } else {
                    LargeFamilyContent(
                        slice = slice,
                        artwork = artwork,
                        ambient = ambient,
                        actualSize = actualSize,
                        colors = colors,
                    )
                }
            }
        }
    }
}

// ── Predicados responsive por familia (puros, testeables) ────────────────────

/** Tamaño de portada cuando solo se muestra la carátula (centrada). */
internal fun artworkOnlySize(actual: DpSize): Dp {
    val useful = minOf(actual.width, actual.height) - 32.dp
    return useful.coerceIn(56.dp, 96.dp)
}

/** Pequeño: la pila portada+textos cabe con aire (ver suma en el informe). */
internal fun smallShowsTexts(actual: DpSize): Boolean {
    val usefulWidth = actual.width - 32.dp
    val usefulHeight = actual.height - 32.dp
    return usefulHeight >= 128.dp && usefulWidth >= 90.dp
}

/**
 * Pequeño (W2.6-M3): carátula proporcional al lado menor útil con tope
 * 104dp. La pila con textos (carátula + 12 + título + 4 + artista ≈
 * carátula+63) cabe en el alto útil de 2 filas sin recortes; el sobrante
 * queda debajo de la pila (anclada arriba), no repartido en vacíos.
 * Casos: 135×205→90dp, 180×180→77dp, 216×205→90dp.
 */
internal fun smallArtworkSize(actual: DpSize): Dp {
    val usefulWidth = actual.width - 32.dp
    val usefulHeight = actual.height - 32.dp
    val byHeight = (usefulHeight.value * 0.52f).let { kotlin.math.round(it).dp }.coerceIn(64.dp, 104.dp)
    val byWidth = (usefulWidth - 8.dp).coerceIn(64.dp, 104.dp)
    return minOf(byHeight, byWidth)
}

/**
 * Mediano (W2.6-M1; reserva corregida en C2-R2 Complemento D):
 * `min(alto útil×0,62, alto útil−85, ancho útil−126)` acotada a [56,128]:
 * el término de alto reserva el coste fijo del resto (spacer 8 + barra 4 +
 * separación 2 + tiempos ~15 + controles 48 = 77dp) **más 8 dp de holgura**
 * para que la suma no dependa de métricas exactas de fuente (a escala 1,3
 * los tiempos crecen ~4 dp); el de ancho protege la columna de texto.
 * Casos: 283×205→88dp (texto ~139dp), 208×205→56dp, 283×318→125dp,
 * 356×318→128dp.
 */
internal fun mediumArtworkSize(actual: DpSize): Dp {
    val usefulWidth = actual.width - 32.dp
    val usefulHeight = actual.height - 32.dp
    return minOf(
        usefulHeight * 0.62f,
        usefulHeight - 85.dp,
        usefulWidth - 126.dp,
    ).coerceIn(56.dp, 128.dp)
}

internal fun mediumShowsTitle(actual: DpSize): Boolean {
    val usefulWidth = actual.width - 32.dp
    val usefulHeight = actual.height - 32.dp
    return usefulHeight >= 96.dp && usefulWidth >= 120.dp
}

internal fun mediumShowsArtist(actual: DpSize): Boolean =
    mediumShowsTitle(actual) && (actual.height - 32.dp) >= 120.dp

internal fun mediumShowsProgress(actual: DpSize): Boolean {
    val usefulWidth = actual.width - 32.dp
    val usefulHeight = actual.height - 32.dp
    return usefulHeight >= 140.dp && usefulWidth >= 150.dp
}

internal fun mediumShowsTimes(actual: DpSize): Boolean =
    (actual.height - 32.dp) >= 160.dp

internal fun mediumShowsControls(actual: DpSize): Boolean {
    val usefulWidth = actual.width - 32.dp
    val usefulHeight = actual.height - 32.dp
    return usefulHeight >= 118.dp && usefulWidth >= 168.dp
}

/**
 * Sin hueco para la franja de 3 controles (targets nunca &lt;48dp): el
 * Mediano adopta la distribución Pequeña centrada ([mediumUsesSmallLayout]).
 * La rama «solo Play» de W2.4 queda absorbida por esa degradación: con
 * título pero sin controles ya no existe ventana alcanzable para ella en
 * los hosts (cuantización a filas verificada en W2.4-C3).
 */

/**
 * Grande: portada según alto útil dejando sitio a la franja inferior de
 * controles y huecos. P3.6-C3 (Alternativa II aprobada): cuando los
 * controles son candidatos, el suelo baja a 56 dp para que
 * portada+controles(48) quepan siempre (holgura constante de 13 dp frente
 * al término `útilAlto−61`); sin controles se conserva el suelo histórico
 * de 92 dp. La candidatura se decide **sin** la portada resultante (ancho
 * útil contra el suelo histórico) para evitar circularidad con
 * [largeShowsControls].
 */
internal fun largeArtworkSize(actual: DpSize): Dp {
    val usefulWidth = actual.width - 32.dp
    val usefulHeight = actual.height - 32.dp
    // W2.6-M2: alto manda hasta 160dp; el término de ancho protege la
    // columna mínima de 160dp (útil − 176 = carátula máx.).
    val controlsCandidate = usefulHeight >= 120.dp &&
        (usefulWidth - 92.dp - 16.dp) >= 160.dp
    val floor = if (controlsCandidate) 56.dp else 92.dp
    return minOf(
        usefulHeight - 61.dp,
        usefulWidth - 176.dp,
        160.dp,
    ).coerceIn(floor, 160.dp)
}

/** Ancho de la columna derecha del grande (útil − portada − separación 16dp). */
internal fun largeColumnWidth(actual: DpSize): Dp =
    (actual.width - 32.dp) - largeArtworkSize(actual) - 16.dp

internal fun largeShowsTitle(actual: DpSize): Boolean =
    (actual.height - 32.dp) >= 110.dp

internal fun largeShowsArtist(actual: DpSize): Boolean =
    largeShowsTitle(actual) && (actual.height - 32.dp) >= 130.dp

internal fun largeShowsEyebrow(actual: DpSize): Boolean =
    // C2-R2: 150→158 dp (con título a 2 líneas la columna dejaba holgura 4).
    (actual.height - 32.dp) >= 158.dp

internal fun largeShowsProgress(actual: DpSize): Boolean =
    (actual.height - 32.dp) >= 135.dp

internal fun largeShowsTimes(actual: DpSize): Boolean =
    // C2-R2: 160→168 dp (con título a 2 líneas + tiempos la columna sumaba
    // 115 dp y fila+controles desbordaba 3 dp a útil 160).
    (actual.height - 32.dp) >= 168.dp

internal fun largeShowsControls(actual: DpSize): Boolean =
    (actual.height - 32.dp) >= 120.dp && largeColumnWidth(actual) >= 160.dp

/*
 * La rama «solo Play» del Grande (W2.4) se retiró en W2.5-C: sin controles
 * por columna estrecha manda la distribución Mediana ([grandeUsesMediumLayout])
 * y sin controles por alto bajo es inalcanzable en los hosts (mínimo efectivo
 * de 2 filas verificado en W2.4-C3).
 */

/**
 * Transformación W2.4-C: el Grande estrecho adopta la distribución Mediana
 * dentro del mismo provider. W2.6-M2: el umbral pasa a ancho real <320dp
 * (equivalente a columna<160dp con la carátula de 112dp histórica) para
 * desacoplar la transición del nuevo tamaño dinámico de carátula.
 */
internal fun grandeUsesMediumLayout(actual: DpSize): Boolean =
    largeShowsTitle(actual) && actual.width < 320.dp

/**
 * Transformación del Mediano (W2.5-C): con título pero sin hueco para la
 * franja de 3 controles adopta la distribución Pequeña centrada. La
 * ventana por **ancho** (útil &lt;168dp ⇒ real &lt;200dp, alcanzable al
 * estrechar hasta el mínimo declarado de 170dp) sustituye a la de W2.4 por
 * alto (útil 96–119dp), inalcanzable porque los hosts cuantizan a filas de
 * ~100dp y rechazan 1 fila (mínimos efectivos de 2 filas, W2.4-C3); la
 * condición por ancho la incluye si alguna vez un host la permite.
 */
internal fun mediumUsesSmallLayout(actual: DpSize): Boolean =
    mediumShowsTitle(actual) && !mediumShowsControls(actual)

/** Distribución según el tamaño real disponible (ver KDoc de [AuroraWidget]). */
internal enum class WidgetLayoutTier {
    COMPACT_STACKED,
    COMPACT_ROW,
    MEDIUM,
    EXPANDED,
}

/**
 * Tier por tamaño real: ampliado solo con ancho y alto suficientes;
 * medio con ancho amplio y alto moderado; compacto apilado si cabe en
 * vertical sin hueco; fila única en alturas reducidas (sin recortes).
 */
internal fun widgetLayoutTier(width: Dp, height: Dp): WidgetLayoutTier = when {
    width >= 260.dp && height >= 185.dp -> WidgetLayoutTier.EXPANDED
    width >= 240.dp && height >= 150.dp -> WidgetLayoutTier.MEDIUM
    width < 240.dp && height >= 140.dp -> WidgetLayoutTier.COMPACT_STACKED
    else -> WidgetLayoutTier.COMPACT_ROW
}

/**
 * Portada del ampliado heredado. P3.6-C3: reserva geométrica para la fila
 * de controles (alto − 88: padding 32 + controles 48 + holgura 8), así el
 * tier EXPANDED nunca desborda (antes: −7 dp a 185 dp de alto). En el
 * objetivo habitual (205 dp) el resultado sigue siendo el tope de 112 dp.
 */
internal fun expandedArtworkSize(height: Dp): Dp =
    (height - 88.dp).coerceIn(64.dp, 112.dp)

/**
 * Portada del MEDIUM heredado (antes fija en 80 dp: desbordaba 10 dp en el
 * borde inferior del tier). Misma reserva: alto − 88 con suelo 48 dp; en el
 * objetivo habitual se mantiene en el tope histórico de 80 dp.
 */
internal fun legacyMediumArtworkSize(height: Dp): Dp =
    (height - 88.dp).coerceIn(48.dp, 80.dp)

/**
 * P3.6-C3: la fila compacta (W1 4×1) solo muestra transporte si el ancho
 * real deja ≥56 dp de texto tras padding(32) + portada(48) + gap(16) +
 * controles(100): presupuesto completo en el informe C2-R2 §3.
 */
internal fun compactRowShowsControls(width: Dp): Boolean =
    width >= 252.dp

/**
 * Tamaño real colocado para elegir tier (W2.5-C): si la sesión recibió un
 * [LocalSize] mayor que el mínimo del provider, ese es el tamaño colocado
 * vigente (Glance lo actualiza al redimensionar sin recrear la sesión, así
 * la composición puede adaptarse en vivo). Si [LocalSize] quedó en el
 * mínimo (ruta de creación histórica en MIUI), manda el máximo de las
 * opciones del host, que en ese launcher iguala el tamaño colocado.
 */
internal fun widgetActualSize(
    minWidthDp: Int,
    maxWidthDp: Int,
    minHeightDp: Int,
    maxHeightDp: Int,
    localSize: DpSize,
    overrideSize: DpSize? = null,
): DpSize {
    // W2.5-C: tamaño recién notificado por el host al redimensionar (ver
    // WidgetSizeOverrides): manda sobre opciones cacheadas y LocalSize.
    if (overrideSize != null) {
        return overrideSize
    }
    val localWidth = localSize.width.value.toInt()
    val localHeight = localSize.height.value.toInt()
    val widthDp = if (localWidth > minWidthDp) localWidth else maxOf(minWidthDp, maxWidthDp)
    val heightDp = if (localHeight > minHeightDp) localHeight else maxOf(minHeightDp, maxHeightDp)
    return DpSize(width = widthDp.dp, height = heightDp.dp)
}

/** Luminancia relativa WCAG de un color (para el contraste por slot). */
internal fun widgetRelativeLuminance(color: Color): Double {
    fun linear(channel: Float): Double {
        val c = channel.toDouble()
        return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
    }
    return 0.2126 * linear(color.red) + 0.7152 * linear(color.green) + 0.0722 * linear(color.blue)
}

/** Contraste WCAG entre dos colores (mismo criterio que `WidgetThemeResolutionTest`). */
internal fun widgetContrastRatio(first: Color, second: Color): Double {
    val l1 = widgetRelativeLuminance(first)
    val l2 = widgetRelativeLuminance(second)
    val hi = maxOf(l1, l2)
    val lo = minOf(l1, l2)
    return (hi + 0.05) / (lo + 0.05)
}

/**
 * P3.6-C3 (Alternativa B aprobada): en FLAT se conserva el slot histórico
 * si supera el umbral de contraste sobre `#181C27`; si no, se sustituye por
 * el slot homólogo del descriptor DARK (probado: 14,69 / 7,55 / 3,91).
 * En AMBIENT no hay sustitución: mandan los tokens del descriptor.
 */
internal fun flatSlotColor(historical: Color, darkSlot: Color, threshold: Double): Color =
    if (widgetContrastRatio(historical, AuroraPalette.FlatBase) >= threshold) {
        historical
    } else {
        darkSlot
    }

/** Resolución única de colores del widget para ambos providers (heredado y familia). */
internal fun resolveWidgetColors(
    descriptor: AuroraThemeDescriptor,
    flat: Boolean,
    accent: Color,
): WidgetColors {
    if (!flat) {
        return WidgetColors(
            background = descriptor.colorScheme.surfaceContainerHigh,
            title = descriptor.colorScheme.onSurface,
            subtitle = descriptor.colorScheme.onSurfaceVariant,
            control = descriptor.colorScheme.primary,
            fallback = descriptor.extended.decorViolet,
            accent = accent,
        )
    }
    val dark = ThemeCatalog.DARK
    return WidgetColors(
        background = AuroraPalette.FlatBase,
        title = flatSlotColor(descriptor.colorScheme.onSurface, dark.colorScheme.onSurface, 4.5),
        subtitle = flatSlotColor(
            descriptor.colorScheme.onSurfaceVariant,
            dark.colorScheme.onSurfaceVariant,
            4.5,
        ),
        control = flatSlotColor(descriptor.colorScheme.primary, dark.colorScheme.primary, 3.0),
        fallback = flatSlotColor(
            descriptor.extended.decorViolet,
            dark.extended.decorViolet,
            3.0,
        ),
        accent = flatSlotColor(accent, dark.colorScheme.primary, 3.0),
    )
}

/** Colores resueltos del descriptor del tema para cualquier tier. */
internal data class WidgetColors(
    val background: Color,
    val title: Color,
    val subtitle: Color,
    val control: Color,
    val fallback: Color,
    /** Acento discreto (progreso): dominante acotado o el primario del tema. */
    val accent: Color = control,
)

/**
 * Datos que el widget muestra. La igualdad ignora la posición exacta
 * dentro del mismo cubo de 5 s: así la posición/duración es una
 * fotografía que se refresca al cambiar de cubo (o de pista/estado),
 * sin temporizador propio ni repintado continuo.
 */
internal class WidgetPlaybackSlice(
    val title: String?,
    val artist: String?,
    val artworkUri: String?,
    val isActive: Boolean,
    val positionMs: Long,
    val durationMs: Long,
) {
    private val positionBucket: Long =
        if (positionMs < 0L) -1L else positionMs / POSITION_BUCKET_MS

    override fun equals(other: Any?): Boolean =
        other is WidgetPlaybackSlice &&
            title == other.title &&
            artist == other.artist &&
            artworkUri == other.artworkUri &&
            isActive == other.isActive &&
            durationMs == other.durationMs &&
            positionBucket == other.positionBucket

    override fun hashCode(): Int =
        listOf(title, artist, artworkUri, isActive, durationMs, positionBucket).hashCode()
}

/**
 * P3.7-C19: estado mostrado del widget = motor al mando (local o Spotify
 * vía App Remote), con la misma prioridad por último motor en sonar que
 * la mini y el Ambient. Una sola fuente para los cuatro providers.
 */
internal fun widgetDisplayFlow(
    playerManager: PlayerManager,
    spotifyRemote: SpotifyRemoteController,
): Flow<PlaybackUiState> = combine(
    playerManager.uiState,
    spotifyRemote.state,
    spotifyRemote.lastEngineSpotify,
) { local, spotify, lastSpotify ->
    if (
        spotifyDrivesDisplay(
            localPlaybackActive = local.isPlaybackActive,
            spotifyActive = spotify.isActive,
            lastEngineSpotify = lastSpotify,
        )
    ) {
        spotify.toPlaybackUiState()
    } else {
        local
    }
}

/** `true` si el widget debe mandar a Spotify (acciones play/next/prev). */
internal fun widgetDrivesSpotify(
    playerManager: PlayerManager,
    spotifyRemote: SpotifyRemoteController,
): Boolean = spotifyDrivesDisplay(
    localPlaybackActive = playerManager.uiState.value.isPlaybackActive,
    spotifyActive = spotifyRemote.state.value.isActive,
    lastEngineSpotify = spotifyRemote.lastEngineSpotify.value,
)

internal fun PlaybackUiState.toWidgetSlice(): WidgetPlaybackSlice = WidgetPlaybackSlice(
    title = currentTrack?.title,
    artist = currentTrack?.artist,
    artworkUri = currentTrack?.albumArtUri,
    isActive = isPlaybackActive,
    positionMs = positionMs,
    durationMs = durationMs,
)

/** `m:ss` para el widget (minutos totales; negativos o desconocidos a `0:00`). */
internal fun formatWidgetTime(ms: Long): String {
    val safeMs = if (ms < 0L) 0L else ms
    val totalSeconds = safeMs / 1_000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return minutes.toString() + ":" + seconds.toString().padStart(2, '0')
}

/** Texto `posición / duración` (duración desconocida honesta `--:--`). */
private fun playbackTimeText(positionMs: Long, durationMs: Long): String {
    val durationText = if (durationMs > 0L) formatWidgetTime(durationMs) else UNKNOWN_DURATION_TEXT
    return formatWidgetTime(positionMs) + " / " + durationText
}

/**
 * P3.6-C3: el área principal abre directamente el Full Player mediante el
 * contrato de navegación (extra + acción propia + flags de reutilización).
 * Los controles conservan sus propios targets (sin doble dispatch: en
 * Grande la raíz sigue sin clicable, como ya estaba).
 */
@Composable
private fun openPlayerAction(): Action {
    val context = LocalContext.current
    return actionStartActivity(openPlayerIntent(context))
}

/** Ampliado: portada a la izquierda; textos/tiempos a la derecha; controles distribuidos. */
@Composable
private fun ExpandedWidgetContent(
    title: String,
    artist: String,
    hasTrack: Boolean,
    isActive: Boolean,
    positionMs: Long,
    durationMs: Long,
    artwork: Bitmap?,
    artworkSize: Dp,
    colors: WidgetColors,
) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(colors.background)
            .semantics { contentDescription = "Abrir reproductor" }.clickable(openPlayerAction())
            .padding(AuroraSpacing.md),
        contentAlignment = Alignment.CenterStart,
    ) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                WidgetArtworkContent(
                    artwork = artwork,
                    fallbackColor = colors.fallback,
                    artworkSize = artworkSize,
                    noteIconSize = EXPANDED_NOTE_ICON_SIZE,
                )
                Spacer(GlanceModifier.width(AuroraSpacing.md))
                Column(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .height(artworkSize),
                ) {
                    Text(
                        text = title,
                        maxLines = 2,
                        style = TextStyle(
                            color = ColorProvider(colors.title),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                    Text(
                        text = artist,
                        maxLines = 1,
                        style = TextStyle(
                            color = ColorProvider(colors.subtitle),
                            fontSize = 14.sp,
                        ),
                    )
                    if (hasTrack) {
                        Spacer(GlanceModifier.height(AuroraSpacing.sm))
                        Text(
                            text = playbackTimeText(positionMs, durationMs),
                            maxLines = 1,
                            style = TextStyle(
                                color = ColorProvider(colors.subtitle),
                                fontSize = 13.sp,
                            ),
                        )
                    }
                }
            }
            Spacer(GlanceModifier.defaultWeight())
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(GlanceModifier.defaultWeight())
                WidgetControl(
                    iconRes = R.drawable.ic_widget_previous,
                    contentDescriptionRes = R.string.widget_previous,
                    tint = colors.control,
                    action = actionRunCallback<PreviousAction>(),
                )
                Spacer(GlanceModifier.defaultWeight())
                WidgetControl(
                    iconRes = if (isActive) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
                    contentDescriptionRes = if (isActive) R.string.widget_pause else R.string.widget_play,
                    tint = colors.control,
                    action = actionRunCallback<TogglePlayPauseAction>(),
                )
                Spacer(GlanceModifier.defaultWeight())
                WidgetControl(
                    iconRes = R.drawable.ic_widget_next,
                    contentDescriptionRes = R.string.widget_next,
                    tint = colors.control,
                    action = actionRunCallback<NextAction>(),
                )
                Spacer(GlanceModifier.defaultWeight())
            }
        }
    }
}

/** Medio: portada media, textos y tiempos arriba; Play/Pause + Next en la base. */
@Composable
private fun MediumWidgetContent(
    title: String,
    artist: String,
    hasTrack: Boolean,
    isActive: Boolean,
    positionMs: Long,
    durationMs: Long,
    artwork: Bitmap?,
    artworkSize: Dp,
    colors: WidgetColors,
) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(colors.background)
            .semantics { contentDescription = "Abrir reproductor" }.clickable(openPlayerAction())
            .padding(AuroraSpacing.md),
        contentAlignment = Alignment.CenterStart,
    ) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WidgetArtworkContent(
                    artwork = artwork,
                    fallbackColor = colors.fallback,
                    artworkSize = artworkSize,
                )
                Spacer(GlanceModifier.width(AuroraSpacing.md))
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = title,
                        maxLines = 2,
                        style = TextStyle(
                            color = ColorProvider(colors.title),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                    Text(
                        text = artist,
                        maxLines = 1,
                        style = TextStyle(
                            color = ColorProvider(colors.subtitle),
                            fontSize = 13.sp,
                        ),
                    )
                }
            }
            Spacer(GlanceModifier.defaultWeight())
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (hasTrack) {
                    Text(
                        text = playbackTimeText(positionMs, durationMs),
                        maxLines = 1,
                        style = TextStyle(
                            color = ColorProvider(colors.subtitle),
                            fontSize = 13.sp,
                        ),
                    )
                }
                Spacer(GlanceModifier.defaultWeight())
                WidgetControl(
                    iconRes = if (isActive) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
                    contentDescriptionRes = if (isActive) R.string.widget_pause else R.string.widget_play,
                    tint = colors.control,
                    action = actionRunCallback<TogglePlayPauseAction>(),
                )
                Spacer(GlanceModifier.width(AuroraSpacing.sm))
                WidgetControl(
                    iconRes = R.drawable.ic_widget_next,
                    contentDescriptionRes = R.string.widget_next,
                    tint = colors.control,
                    action = actionRunCallback<NextAction>(),
                )
            }
        }
    }
}

/** Compacto apilado: textos arriba; controles anclados abajo a la derecha. */
@Composable
private fun CompactStackedContent(
    title: String,
    artist: String,
    isActive: Boolean,
    artwork: Bitmap?,
    colors: WidgetColors,
) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(colors.background)
            .semantics { contentDescription = "Abrir reproductor" }.clickable(openPlayerAction())
            .padding(AuroraSpacing.md),
        contentAlignment = Alignment.CenterStart,
    ) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WidgetArtworkContent(artwork = artwork, fallbackColor = colors.fallback)
                Spacer(GlanceModifier.width(AuroraSpacing.md))
                WidgetTexts(
                    title = title,
                    artist = artist,
                    titleColor = colors.title,
                    subtitleColor = colors.subtitle,
                    modifier = GlanceModifier.defaultWeight(),
                )
            }
            Spacer(GlanceModifier.defaultWeight())
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(GlanceModifier.defaultWeight())
                WidgetControl(
                    iconRes = if (isActive) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
                    contentDescriptionRes = if (isActive) R.string.widget_pause else R.string.widget_play,
                    tint = colors.control,
                    action = actionRunCallback<TogglePlayPauseAction>(),
                )
                Spacer(GlanceModifier.width(AuroraSpacing.sm))
                WidgetControl(
                    iconRes = R.drawable.ic_widget_next,
                    contentDescriptionRes = R.string.widget_next,
                    tint = colors.control,
                    action = actionRunCallback<NextAction>(),
                )
            }
        }
    }
}

/** Compacto en fila (alturas reducidas): portada, textos y controles a la derecha. */
@Composable
private fun CompactRowContent(
    title: String,
    artist: String,
    isActive: Boolean,
    artwork: Bitmap?,
    // P3.6-C3: sin espacio para targets de 48 dp + texto, la fila degrada
    // a portada+textos (la apertura sigue siendo el contrato principal).
    showControls: Boolean,
    colors: WidgetColors,
) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(colors.background)
            .semantics { contentDescription = "Abrir reproductor" }.clickable(openPlayerAction())
            .padding(AuroraSpacing.md),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WidgetArtworkContent(artwork = artwork, fallbackColor = colors.fallback)
            Spacer(GlanceModifier.width(AuroraSpacing.md))
            WidgetTexts(
                title = title,
                artist = artist,
                titleColor = colors.title,
                subtitleColor = colors.subtitle,
                modifier = GlanceModifier.defaultWeight(),
            )
            if (showControls) {
                WidgetControl(
                    iconRes = if (isActive) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
                    contentDescriptionRes = if (isActive) R.string.widget_pause else R.string.widget_play,
                    tint = colors.control,
                    action = actionRunCallback<TogglePlayPauseAction>(),
                )
                Spacer(GlanceModifier.width(AuroraSpacing.xs))
                WidgetControl(
                    iconRes = R.drawable.ic_widget_next,
                    contentDescriptionRes = R.string.widget_next,
                    tint = colors.control,
                    action = actionRunCallback<NextAction>(),
                )
            }
        }
    }
}

@Composable
private fun WidgetTexts(
    title: String,
    artist: String,
    titleColor: Color,
    subtitleColor: Color,
    modifier: GlanceModifier = GlanceModifier,
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            maxLines = 1,
            style = TextStyle(
                color = ColorProvider(titleColor),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
            ),
        )
        Text(
            text = artist,
            maxLines = 1,
            style = TextStyle(color = ColorProvider(subtitleColor), fontSize = 13.sp),
        )
    }
}

@Composable
private fun WidgetArtworkContent(
    artwork: Bitmap?,
    fallbackColor: Color,
    artworkSize: Dp = AuroraDimensions.albumArtSmall,
    noteIconSize: Dp = AuroraDimensions.iconMd,
) {
    Box(
        modifier = GlanceModifier
            .size(artworkSize)
            .background(fallbackColor),
        contentAlignment = Alignment.Center,
    ) {
        if (artwork != null) {
            Image(
                provider = androidx.glance.ImageProvider(artwork),
                contentDescription = null,
                modifier = GlanceModifier.size(artworkSize),
            )
        } else {
            Image(
                provider = androidx.glance.ImageProvider(R.drawable.ic_widget_note),
                contentDescription = null,
                modifier = GlanceModifier.size(noteIconSize),
            )
        }
    }
}

@Composable
private fun WidgetControl(
    iconRes: Int,
    contentDescriptionRes: Int,
    tint: Color,
    action: Action,
) {
    val context = LocalContext.current
    Box(
        modifier = GlanceModifier
            .size(AuroraDimensions.touchTarget)
            .clickable(action),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = androidx.glance.ImageProvider(iconRes),
            contentDescription = context.getString(contentDescriptionRes),
            modifier = GlanceModifier.size(AuroraDimensions.iconMd),
            colorFilter = ColorFilter.tint(ColorProvider(tint)),
        )
    }
}

/** Espera máxima a la primera emisión del tema persistido al pintar el widget. */
private const val THEME_TIMEOUT_MS = 3_000L

private val EXPANDED_NOTE_ICON_SIZE = 32.dp

/** Lado máximo del bitmap por tier (Binder-safe): 48 dp / 80 dp / 112 dp. */
private const val COMPACT_ARTWORK_MAX_PX = 192
private const val MEDIUM_ARTWORK_MAX_PX = 256
private const val EXPANDED_ARTWORK_MAX_PX = 320

/** Cubo de igualdad de la posición (fotografía cada 5 s, sin temporizador). */
private const val POSITION_BUCKET_MS = 5_000L

/** Duración desconocida (`durationMs == 0`): honesto, sin inventar un total. */
private const val UNKNOWN_DURATION_TEXT = "--:--"

// ── Composiciones de la familia W2.2 (sobre el núcleo compartido) ────────────

/** Pequeño 2×2: portada centrada con título/artista si cabe; sin controles. */
@Composable
private fun SmallFamilyContent(
    slice: WidgetPlaybackSlice,
    artwork: Bitmap?,
    ambient: Bitmap?,
    actualSize: DpSize,
    colors: WidgetColors,
) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(colors.background)
            .semantics { contentDescription = "Abrir reproductor" }.clickable(openPlayerAction()),
        contentAlignment = Alignment.Center,
    ) {
        AmbientLayer(ambient = ambient, colors = colors)
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(AuroraSpacing.md),
            contentAlignment = Alignment.Center,
        ) {
        if (!smallShowsTexts(actualSize)) {
            WidgetArtworkContent(
                artwork = artwork,
                fallbackColor = colors.fallback,
                artworkSize = artworkOnlySize(actualSize),
                noteIconSize = EXPANDED_NOTE_ICON_SIZE,
            )
        } else {
            val context = LocalContext.current
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // W2.6-M3: pila anclada arriba (sin spacer superior); el
                // sobrante ambiental queda debajo de los textos.
                WidgetArtworkContent(
                    artwork = artwork,
                    fallbackColor = colors.fallback,
                    artworkSize = smallArtworkSize(actualSize),
                    noteIconSize = EXPANDED_NOTE_ICON_SIZE,
                )
                Spacer(GlanceModifier.height(12.dp))
                Text(
                    text = slice.title ?: context.getString(R.string.widget_name),
                    maxLines = 2,
                    style = TextStyle(
                        color = ColorProvider(colors.title),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                    ),
                )
                Spacer(GlanceModifier.height(AuroraSpacing.xs))
                Text(
                    text = slice.artist ?: context.getString(R.string.widget_no_playback),
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(colors.subtitle),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                    ),
                )
                Spacer(GlanceModifier.defaultWeight())
            }
        }
        }
    }
}

/** Mediano 4×2 (M1): portada + textos arriba; progreso y controles abajo. */
@Composable
private fun MediumFamilyContent(
    slice: WidgetPlaybackSlice,
    artwork: Bitmap?,
    ambient: Bitmap?,
    actualSize: DpSize,
    colors: WidgetColors,
) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(colors.background)
            .semantics { contentDescription = "Abrir reproductor" }.clickable(openPlayerAction()),
        contentAlignment = Alignment.Center,
    ) {
        AmbientLayer(ambient = ambient, colors = colors)
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(AuroraSpacing.md),
            contentAlignment = Alignment.Center,
        ) {
        if (!mediumShowsTitle(actualSize)) {
            WidgetArtworkContent(
                artwork = artwork,
                fallbackColor = colors.fallback,
                artworkSize = artworkOnlySize(actualSize),
                noteIconSize = EXPANDED_NOTE_ICON_SIZE,
            )
        } else {
            val context = LocalContext.current
            Column(modifier = GlanceModifier.fillMaxSize()) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WidgetArtworkContent(
                        artwork = artwork,
                        fallbackColor = colors.fallback,
                        artworkSize = mediumArtworkSize(actualSize),
                    )
                    Spacer(GlanceModifier.width(AuroraSpacing.md))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = slice.title ?: context.getString(R.string.widget_name),
                            maxLines = 2,
                            style = TextStyle(
                                color = ColorProvider(colors.title),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                        if (mediumShowsArtist(actualSize)) {
                            Text(
                                text = slice.artist
                                    ?: context.getString(R.string.widget_no_playback),
                                maxLines = 1,
                                style = TextStyle(
                                    color = ColorProvider(colors.subtitle),
                                    fontSize = 13.sp,
                                ),
                            )
                        }
                    }
                }
                if (mediumShowsProgress(actualSize) && slice.title != null) {
                    Spacer(GlanceModifier.height(AuroraSpacing.sm))
                    WidgetProgressBar(
                        fraction = progressFraction(slice.positionMs, slice.durationMs),
                        trackWidth = actualSize.width - 32.dp,
                        fillColor = colors.accent,
                        trackColor = colors.subtitle.copy(alpha = 0.35f),
                    )
                    if (mediumShowsTimes(actualSize)) {
                        Spacer(GlanceModifier.height(2.dp))
                        Row(modifier = GlanceModifier.fillMaxWidth()) {
                            Text(
                                text = formatWidgetTime(slice.positionMs),
                                maxLines = 1,
                                style = TextStyle(
                                    color = ColorProvider(colors.subtitle),
                                    fontSize = 12.sp,
                                ),
                            )
                            Spacer(GlanceModifier.defaultWeight())
                            Text(
                                text = if (slice.durationMs > 0L) {
                                    formatWidgetTime(slice.durationMs)
                                } else {
                                    UNKNOWN_DURATION_TEXT
                                },
                                maxLines = 1,
                                style = TextStyle(
                                    color = ColorProvider(colors.subtitle),
                                    fontSize = 12.sp,
                                ),
                            )
                        }
                    }
                }
                Spacer(GlanceModifier.defaultWeight())
                if (mediumShowsControls(actualSize)) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Spacer(GlanceModifier.defaultWeight())
                        WidgetControl(
                            iconRes = R.drawable.ic_widget_previous,
                            contentDescriptionRes = R.string.widget_previous,
                            tint = colors.control,
                            action = actionRunCallback<PreviousAction>(),
                        )
                        Spacer(GlanceModifier.defaultWeight())
                        WidgetControl(
                            iconRes = if (slice.isActive) {
                                R.drawable.ic_widget_pause
                            } else {
                                R.drawable.ic_widget_play
                            },
                            contentDescriptionRes = if (slice.isActive) {
                                R.string.widget_pause
                            } else {
                                R.string.widget_play
                            },
                            tint = colors.control,
                            action = actionRunCallback<TogglePlayPauseAction>(),
                        )
                        Spacer(GlanceModifier.defaultWeight())
                        WidgetControl(
                            iconRes = R.drawable.ic_widget_next,
                            contentDescriptionRes = R.string.widget_next,
                            tint = colors.control,
                            action = actionRunCallback<NextAction>(),
                        )
                        Spacer(GlanceModifier.defaultWeight())
                    }
                }
            }
        }
        }
    }
}

/**
 * Grande 5×2: portada destacada a la izquierda; columna de información a la derecha.
 *
 * La raíz NO lleva el clicable de superficie: en este launcher disparaba
 * también la apertura de la app al tocar los controles (doble dispatch
 * medido en físico). Abren la app la portada y la columna de textos; los
 * controles conservan sus propios targets sin padre clicable.
 */
@Composable
private fun LargeFamilyContent(
    slice: WidgetPlaybackSlice,
    artwork: Bitmap?,
    ambient: Bitmap?,
    actualSize: DpSize,
    colors: WidgetColors,
) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.Center,
    ) {
        AmbientLayer(ambient = ambient, colors = colors)
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(AuroraSpacing.md),
            contentAlignment = Alignment.Center,
        ) {
        if (!largeShowsTitle(actualSize)) {
            Box(modifier = GlanceModifier.semantics { contentDescription = "Abrir reproductor" }.clickable(openPlayerAction())) {
                WidgetArtworkContent(
                    artwork = artwork,
                    fallbackColor = colors.fallback,
                    artworkSize = artworkOnlySize(actualSize),
                    noteIconSize = EXPANDED_NOTE_ICON_SIZE,
                )
            }
        } else {
            val context = LocalContext.current
            val artworkSize = largeArtworkSize(actualSize)
            Column(modifier = GlanceModifier.fillMaxSize()) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = GlanceModifier.semantics { contentDescription = "Abrir reproductor" }.clickable(openPlayerAction())) {
                        WidgetArtworkContent(
                            artwork = artwork,
                            fallbackColor = colors.fallback,
                            artworkSize = artworkSize,
                            noteIconSize = EXPANDED_NOTE_ICON_SIZE,
                        )
                    }
                    Spacer(GlanceModifier.width(AuroraSpacing.md))
                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .semantics { contentDescription = "Abrir reproductor" }.clickable(openPlayerAction()),
                    ) {
                    if (largeShowsEyebrow(actualSize) && slice.title != null) {
                        Text(
                            text = context.getString(
                                if (slice.isActive) {
                                    R.string.widget_state_playing
                                } else {
                                    R.string.widget_state_paused
                                },
                            ),
                            maxLines = 1,
                            style = TextStyle(
                                color = ColorProvider(colors.control),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                        Spacer(GlanceModifier.height(AuroraSpacing.xs))
                    }
                    Text(
                        text = slice.title ?: context.getString(R.string.widget_name),
                        maxLines = 2,
                        style = TextStyle(
                            color = ColorProvider(colors.title),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                    if (largeShowsArtist(actualSize)) {
                        Text(
                            text = slice.artist
                                ?: context.getString(R.string.widget_no_playback),
                            maxLines = 1,
                            style = TextStyle(
                                color = ColorProvider(colors.subtitle),
                                fontSize = 14.sp,
                            ),
                        )
                    }
                    if (largeShowsProgress(actualSize) && slice.title != null) {
                        Spacer(GlanceModifier.height(AuroraSpacing.sm))
                        WidgetProgressBar(
                            fraction = progressFraction(slice.positionMs, slice.durationMs),
                            trackWidth = largeColumnWidth(actualSize),
                            fillColor = colors.accent,
                            trackColor = colors.subtitle.copy(alpha = 0.35f),
                        )
                        if (largeShowsTimes(actualSize)) {
                            Spacer(GlanceModifier.height(2.dp))
                            Row(modifier = GlanceModifier.fillMaxWidth()) {
                                Text(
                                    text = formatWidgetTime(slice.positionMs),
                                    maxLines = 1,
                                    style = TextStyle(
                                        color = ColorProvider(colors.subtitle),
                                        fontSize = 12.sp,
                                    ),
                                )
                                Spacer(GlanceModifier.defaultWeight())
                                Text(
                                    text = if (slice.durationMs > 0L) {
                                        formatWidgetTime(slice.durationMs)
                                    } else {
                                        UNKNOWN_DURATION_TEXT
                                    },
                                    maxLines = 1,
                                    style = TextStyle(
                                        color = ColorProvider(colors.subtitle),
                                        fontSize = 12.sp,
                                    ),
                                )
                            }
                        }
                        Spacer(GlanceModifier.height(AuroraSpacing.sm))
                    }
                    }
                }
                Spacer(GlanceModifier.defaultWeight())
                if (largeShowsControls(actualSize)) {
                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Spacer(GlanceModifier.defaultWeight())
                            WidgetControl(
                                iconRes = R.drawable.ic_widget_previous,
                                contentDescriptionRes = R.string.widget_previous,
                                tint = colors.control,
                                action = actionRunCallback<PreviousAction>(),
                            )
                            Spacer(GlanceModifier.defaultWeight())
                            WidgetControl(
                                iconRes = if (slice.isActive) {
                                    R.drawable.ic_widget_pause
                                } else {
                                    R.drawable.ic_widget_play
                                },
                                contentDescriptionRes = if (slice.isActive) {
                                    R.string.widget_pause
                                } else {
                                    R.string.widget_play
                                },
                                tint = colors.control,
                                action = actionRunCallback<TogglePlayPauseAction>(),
                            )
                            Spacer(GlanceModifier.defaultWeight())
                            WidgetControl(
                                iconRes = R.drawable.ic_widget_next,
                                contentDescriptionRes = R.string.widget_next,
                                tint = colors.control,
                                action = actionRunCallback<NextAction>(),
                            )
                            Spacer(GlanceModifier.defaultWeight())
                        }
                    }
            }
        }
        }
    }
}

/**
 * Capa ambiental de fondo a toda la tarjeta (W2.5-A): bitmap difuminado de
 * la portada actual bajo un velo semitransparente de la superficie del tema.
 *
 * Causa raíz W2.4: el `Image` sin `contentScale` usaba Fit y el bitmap
 * cuadrado quedaba inscrito centrado (rectángulo interior visible). Ahora
 * un contenedor a tamaño completo aloja la imagen con FillBounds (estira el
 * desenfoque a toda la superficie; el host recorta las esquinas) y el velo
 * con el mismo tamaño, sin márgenes ni aristas interiores. Se coloca como
 * primer hijo del contenedor raíz (sin cambiar la profundidad de clic de
 * los controles). Sin bitmap, no pinta nada y manda la superficie plana.
 */
@Composable
private fun AmbientLayer(ambient: Bitmap?, colors: WidgetColors) {
    if (ambient != null) {
        Box(modifier = GlanceModifier.fillMaxSize()) {
            Image(
                provider = androidx.glance.ImageProvider(ambient),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = GlanceModifier.fillMaxSize(),
            )
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(colors.background.copy(alpha = 0.55f)),
            ) {}
        }
    }
}

/** Fracción de progreso acotada (0 si la duración es desconocida). */
internal fun progressFraction(positionMs: Long, durationMs: Long): Float {
    if (durationMs <= 0L) return 0f
    return (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
}

/**
 * Barra de progreso fotográfica (sin temporizador): tramo relleno y tramo
 * restante con anchos dp calculados sobre el ancho útil real (Glance 1.2
 * no expone peso fraccional en `defaultWeight`); alto del token (4dp).
 */
@Composable
private fun WidgetProgressBar(
    fraction: Float,
    trackWidth: Dp,
    fillColor: Color,
    trackColor: Color,
) {
    val clamped = fraction.coerceIn(0f, 1f)
    val fillWidth = trackWidth * clamped
    Row(modifier = GlanceModifier.fillMaxWidth()) {
        if (clamped > 0f) {
            Box(
                modifier = GlanceModifier
                    .width(fillWidth)
                    .height(AuroraDimensions.progressBarHeight)
                    .background(fillColor),
            ) {}
        }
        if (clamped < 1f) {
            Box(
                modifier = GlanceModifier
                    .width(trackWidth - fillWidth)
                    .height(AuroraDimensions.progressBarHeight)
                    .background(trackColor),
            ) {}
        }
    }
}

