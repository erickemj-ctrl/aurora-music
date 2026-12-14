package com.auroramusic.app.designsystem

import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auroramusic.app.designsystem.ambient.AMBIENT_SIZE_PX
import com.auroramusic.app.designsystem.ambient.AmbientArtworkProvider
import com.auroramusic.app.designsystem.ambient.AmbientPalette
import com.auroramusic.app.domain.theme.ThemeMode
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/**
 * Descriptor del tema vigente, accesible desde los componentes (FASE 5B-3.3).
 * Lo publica [AuroraTheme]; por defecto resuelve al tema DARK (mismo criterio
 * que [LocalAuroraExtendedColors]).
 */
val LocalAuroraThemeDescriptor = compositionLocalOf { ThemeCatalog.DARK }

/**
 * Punto de acceso Hilt del fondo ambiental (P2.4/P2.5): el sistema ambiental
 * lee el `artworkUri` ya publicado por el estado de reproducción existente
 * a través del proveedor único [AmbientArtworkProvider], sin tocar el motor
 * (mismo patrón de entry point que los widgets).
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface AmbientEntryPoint {
    fun ambientProvider(): AmbientArtworkProvider
}

/**
 * Capa decorativa de fondo por tema.
 *
 * - Con el descriptor ambiental ([ThemeMode.AMBIENT], P2.4/P2.5): fondo
 *   **dinámico** derivado de la portada actual (extractor P2.3), con
 *   transición cruzada al cambiar de pista y fallback al color base sin
 *   portada. Las pantallas con superficie propia usan [AmbientSurface].
 * - Con cualquier descriptor histórico: comportamiento intacto (imagen
 *   `backgroundRes`/`playerBackgroundRes` estática con `Crop`, o capa
 *   transparente si el tema no declara fondos). Las previews y los temas
 *   originales no cambian.
 *
 * Elemento puramente decorativo: se dibuja **detrás** del contenido, sin
 * alterar dimensiones, comportamiento ni las carátulas reales. Sin blur
 * en tiempo de ejecución (el bitmap ya viene desenfocado del extractor).
 */
@Composable
fun AuroraThemeBackground(
    player: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val descriptor = LocalAuroraThemeDescriptor.current
    // P2.6-D (F1): raíz ESTABLE — un único Box y una única posición de
    // `content()` para todos los modos. Antes AMBIENT delegaba a otra
    // rama que invocaba `content()` desde otra posición del árbol, y al
    // cambiar de modo el NavHost (rememberNavController) se recreaba y
    // la navegación volvía a Inicio. Las capas cambian; el contenido no.
    Box(modifier = modifier.fillMaxSize()) {
        if (descriptor.mode == ThemeMode.AMBIENT) {
            AmbientDynamicLayers(modifier = Modifier.matchParentSize())
        } else {
            val backgroundRes = if (player) {
                descriptor.playerBackgroundRes
            } else {
                descriptor.backgroundRes
            }
            if (backgroundRes != null) {
                Image(
                    painter = painterResource(backgroundRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
        content()
    }
}

/** Parámetros visuales de una superficie ambiental (P2.5): opacidad del
 *  bitmap ambiental y velo de legibilidad, independientes entre sí. */
data class AmbientSurfaceParams(
    val ambientAlpha: Float,
    val scrimAlpha: Float,
)

/** Intensidades iniciales por superficie aprobadas para evaluar (P2.5 §5). */
internal object AmbientSurfaces {
    val ALBUM = AmbientSurfaceParams(ambientAlpha = 0.60f, scrimAlpha = 0.35f)
    val ARTIST = AmbientSurfaceParams(ambientAlpha = 0.60f, scrimAlpha = 0.35f)
    val PLAYER = AmbientSurfaceParams(ambientAlpha = 0.70f, scrimAlpha = 0.30f)
    val LIBRARY = AmbientSurfaceParams(ambientAlpha = 0.30f, scrimAlpha = 0.45f)
    val SEARCH = AmbientSurfaceParams(ambientAlpha = 0.20f, scrimAlpha = 0.55f)
    val HOTLIST = AmbientSurfaceParams(ambientAlpha = 0.35f, scrimAlpha = 0.45f)
    val QUEUE = AmbientSurfaceParams(ambientAlpha = 0.25f, scrimAlpha = 0.55f)
    val MINI = AmbientSurfaceParams(ambientAlpha = 0.15f, scrimAlpha = 0.40f)

    /** Fondo global sin superficie propia: comportamiento P2.4 intacto. */
    val GLOBAL = AmbientSurfaceParams(ambientAlpha = 1.00f, scrimAlpha = 0.35f)
}

/**
 * Primera portada representativa de un artista (P2.5 §4): la primera URI
 * no vacía de sus pistas; null si ninguna pista tiene portada.
 */
internal fun resolveArtistRepresentativeUri(trackArtworkUris: List<String?>): String? =
    trackArtworkUris.firstOrNull { !it.isNullOrBlank() }

/** Opacidad base del tinte de color dominante (sin paleta o neutra). */
private const val AMBIENT_TINT_ALPHA = 0.18f

/**
 * P3.7-C17: alfa del tinte adaptativa a la carátula — más presencia si el
 * dominante es saturado, menos si la portada es clara (donde manda el
 * bitmap oscurecido). Pura y acotada [0,10–0,26]; sin paleta, la base.
 */
internal fun adaptiveTintAlpha(palette: AmbientPalette?): Float {
    val dominant = palette?.dominant ?: return AMBIENT_TINT_ALPHA
    val max = maxOf(dominant.red, dominant.green, dominant.blue)
    val min = minOf(dominant.red, dominant.green, dominant.blue)
    val saturation = if (max <= 0f) 0f else (max - min) / max
    val luminance = palette.sourceLuminance
    val brightPenalty = maxOf(0f, luminance - 0.35f) * 0.12f
    return (0.12f + saturation * 0.16f - brightPenalty).coerceIn(0.10f, 0.26f)
}

/**
 * P3.7-C17: velo de legibilidad adaptativo — portadas claras piden algo
 * más de velo; las muy oscuras, menos (el bitmap ya viene oscurecido).
 * Pura y acotada [0,15–0,65]; sin paleta, la base de la superficie.
 */
internal fun adaptiveScrimAlpha(base: Float, palette: AmbientPalette?): Float {
    if (palette == null) return base
    val adjustment = when {
        palette.sourceLuminance > 0.45f -> 0.08f
        palette.sourceLuminance > 0.35f -> 0.04f
        palette.sourceLuminance < 0.12f -> -0.05f
        else -> 0f
    }
    return (base + adjustment).coerceIn(0.15f, 0.65f)
}

/** Duración del fundido entre ambientes al cambiar de portada. */
private const val AMBIENT_CROSSFADE_MS = 700

@Composable
internal fun rememberAmbientProvider(): AmbientArtworkProvider {
    val context = LocalContext.current
    return remember {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            AmbientEntryPoint::class.java,
        ).ambientProvider()
    }
}

/**
 * Paleta para [uri] con extracto deduplicado y protección anti-stale:
 * la extracción se cancela al cambiar la URI (`LaunchedEffect`) y el
 * resultado solo se publica si sigue siendo la URI vigente; un fallo
 * conserva la paleta anterior (sin flash a vacío salvo URI→null).
 */
@Composable
internal fun rememberAmbientPalette(
    provider: AmbientArtworkProvider,
    uri: String?,
): AmbientPalette? {
    var palette by remember { mutableStateOf<AmbientPalette?>(null) }
    val currentUri by rememberUpdatedState(uri)
    LaunchedEffect(uri) {
        if (uri.isNullOrBlank()) {
            palette = null
        } else {
            val loaded = provider.loader.get(uri)
            if (loaded != null && currentUri == uri) {
                palette = loaded
            }
        }
    }
    return palette
}

/**
 * Capas ambientales (bitmap crossfade + tinte + scrim) sin contenido:
 * quien llama las coloca dentro de su raíz estable (P2.6-D/F1), así el
 * contenido conserva siempre la misma posición en el árbol.
 */
@Composable
private fun AmbientLayers(
    palette: AmbientPalette?,
    params: AmbientSurfaceParams,
    modifier: Modifier = Modifier,
) {
    val descriptor = LocalAuroraThemeDescriptor.current
    val bitmap = remember(palette) {
        palette?.let {
            Bitmap.createBitmap(
                it.pixels,
                AMBIENT_SIZE_PX,
                AMBIENT_SIZE_PX,
                Bitmap.Config.ARGB_8888,
            ).asImageBitmap()
        }
    }
    val tint by animateColorAsState(
        targetValue = palette?.dominant ?: Color.Transparent,
        animationSpec = tween(AMBIENT_CROSSFADE_MS),
        label = "ambientTint",
    )
    // P3.7-C17: alfas adaptativos animados con la misma duración.
    val tintAlpha by animateFloatAsState(
        targetValue = adaptiveTintAlpha(palette),
        animationSpec = tween(AMBIENT_CROSSFADE_MS),
        label = "ambientTintAlpha",
    )
    val scrimAlpha by animateFloatAsState(
        targetValue = adaptiveScrimAlpha(params.scrimAlpha, palette),
        animationSpec = tween(AMBIENT_CROSSFADE_MS),
        label = "ambientScrimAlpha",
    )
    // Sin fillMaxSize propio: las capas usan matchParentSize para no
    // expandir contenedores de ajuste (p. ej. el mini reproductor); quien
    // llama aporta el tamaño (pantalla completa o el de la barra).
    Box(
        modifier = modifier.background(descriptor.colorScheme.background),
    ) {
        Crossfade(
            targetState = bitmap,
            animationSpec = tween(AMBIENT_CROSSFADE_MS),
            label = "ambientBitmap",
            modifier = Modifier.matchParentSize(),
        ) { imageBitmap ->
            if (imageBitmap != null) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = params.ambientAlpha,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        if (palette != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(tint.copy(alpha = tintAlpha)),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = scrimAlpha)),
            )
        }
    }
}

/**
 * Capas del fondo ambiental dinámico global (P2.4): consume la portada ya
 * publicada por el estado de reproducción a través del proveedor único
 * (P2.5). Sin superficie propia: parámetros GLOBALES de P2.4 intactos.
 * Solo capas (sin contenido): las coloca la raíz estable de
 * [AuroraThemeBackground] (P2.6-D/F1).
 */
@Composable
private fun AmbientDynamicLayers(
    modifier: Modifier = Modifier,
) {
    val provider = rememberAmbientProvider()
    val currentUri by provider.currentArtworkUri.collectAsStateWithLifecycle()
    val palette = rememberAmbientPalette(provider, currentUri)
    AmbientLayers(palette = palette, params = AmbientSurfaces.GLOBAL, modifier = modifier)
}

/**
 * Superficie ambiental con procedencia e intensidad propias (P2.5).
 *
 * Raíz estable (P2.6-D/F1): un único `Box` siempre, con las capas solo en
 * AMBIENT y [content] en la misma posición en todos los modos — cambiar
 * de modo no recrea el contenido (scrolls, focos, estado interno).
 *
 * - Con descriptor no ambiental: sin capa (solo la raíz).
 * - Con AMBIENT: capas detrás del contenido — base opaca + bitmap de
 *   [artworkUri] a `params.ambientAlpha` + tinte + scrim
 *   `params.scrimAlpha`. La base opaca sustituye a la capa global bajo
 *   esta superficie (sin composición doble de intensidades).
 * - `artworkUri == null`: fondo neutro (solo base) salvo
 *   [fallbackToCurrentTrack], que usa la portada actual si existe.
 */
@Composable
fun AmbientSurface(
    modifier: Modifier = Modifier,
    artworkUri: String?,
    params: AmbientSurfaceParams,
    fallbackToCurrentTrack: Boolean = false,
    content: @Composable () -> Unit,
) {
    val descriptor = LocalAuroraThemeDescriptor.current
    Box(modifier = modifier) {
        if (descriptor.mode == ThemeMode.AMBIENT) {
            val provider = rememberAmbientProvider()
            val currentUri by provider.currentArtworkUri.collectAsStateWithLifecycle()
            val effectiveUri = artworkUri ?: if (fallbackToCurrentTrack) currentUri else null
            val palette = rememberAmbientPalette(provider, effectiveUri)
            AmbientLayers(
                palette = palette,
                params = params,
                modifier = Modifier.matchParentSize(),
            )
        }
        content()
    }
}

/** Superficie ambiental alimentada por la portada en reproducción actual. */
@Composable
fun AmbientCurrentSurface(
    modifier: Modifier = Modifier,
    params: AmbientSurfaceParams,
    content: @Composable () -> Unit,
) {
    AmbientSurface(
        modifier = modifier,
        artworkUri = null,
        params = params,
        fallbackToCurrentTrack = true,
        content = content,
    )
}
