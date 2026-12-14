package com.auroramusic.app.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.auroramusic.app.R
import com.auroramusic.app.designsystem.AuroraDepth
import com.auroramusic.app.designsystem.AuroraDimensions
import com.auroramusic.app.designsystem.AuroraPalette
import com.auroramusic.app.designsystem.AuroraShapes
import com.auroramusic.app.designsystem.AuroraSpacing
import com.auroramusic.app.designsystem.auroraShadow
import com.auroramusic.app.designsystem.LocalAuroraThemeDescriptor
import com.auroramusic.app.designsystem.rememberAmbientPalette
import com.auroramusic.app.designsystem.rememberAmbientProvider
import com.auroramusic.app.domain.theme.ThemeMode
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auroramusic.app.data.spotify.SpotifyPlaybackState
import com.auroramusic.app.player.PlaybackState
import com.auroramusic.app.player.PlaybackUiState
import com.auroramusic.app.ui.hotlist.HotlistViewModel
import com.auroramusic.app.ui.spotify.SpotifyHotlistViewModel
import com.auroramusic.app.ui.hotlist.rememberHotlistViewModel
import kotlin.math.abs
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** FASE 7D-1: margen horizontal de la tarjeta del mini reproductor (12 dp). */
private val CardHorizontalMargin = 12.dp

/**
 * P3.4: lado de la portada = altura total de la tarjeta (cuadrada y
 * protagónica, con el fondo blanco del arte fundido en la superficie
 * clara). Geometría medida sobre la referencia (proporción 1:1 con la
 * altura de la tarjeta).
 *
 * P3.7-C3: la portada va **pegada al borde izquierdo** de la tarjeta (sin
 * recuadro ni degradado tras ella): con carátula, la imagen ocupa toda la
 * esquina izquierda recortada con el radio de la tarjeta; sin carátula se
 * ve solo el icono de nota centrado en ese mismo hueco transparente.
 */
private val ArtworkSize = 64.dp

/** P3.7-C3: recorte de la portada pegada al borde izquierdo (radio de la tarjeta, `AuroraShapes.large` = 20 dp, solo esquinas izquierdas). */
private val ArtworkLeftEdgeShape = RoundedCornerShape(
    topStart = 20.dp,
    bottomStart = 20.dp,
    topEnd = 0.dp,
    bottomEnd = 0.dp,
)

/** P3.4: diámetro visible del círculo oscuro de reproducción (42 dp). */
private val PlayCircleSize = 42.dp

/** P3.4: glifo de reproducir/pausar dentro del círculo (20 dp). */
private val PlayGlyphSize = 20.dp

/** FASE 7D-2B.2.8: umbral vertical del gesto «Swipe Up» (48 dp; evita disparos accidentales). */
private val SwipeUpThreshold = 48.dp

/** FASE 7D-2B.2.8: desplazamiento máximo del guiño visual durante el gesto (20 dp; discreto). */
private val SwipeNudgeMax = 20.dp

/** FASE 7D-2B.2.8: atenuación del guiño visual (el gesto sigue el dedo con resistencia). */
private const val SwipeNudgeDamping = 0.5f

/**
 * P3.5-G: predicado puro del Swipe Up de la tarjeta (umbral vertical con
 * predominio del eje Y sobre el X), extraído del detector para poder
 * probarlo en JVM. Independiente del origen del gesto (corazón incluido):
 * la discriminación tap/drag vive en [HeartTapGate].
 */
internal fun nowPlayingSwipeUp(totalDxPx: Float, totalDyPx: Float, thresholdPx: Float): Boolean {
    val up = -totalDyPx
    return up > thresholdPx && up > abs(totalDxPx)
}

/**
 * P3.5-G: puerta tap/drag del corazón del Mini Player (lógica pura, sin
 * Android ni Compose; la consume el `pointerInput` del corazón).
 *
 * Regla por gesto:
 * - `begin` en el down; `onMove` solo registra si se superó el touch slop.
 * - `end` (up) devuelve `true` (consumir el up y suprimir el tap de la
 *   tarjeta) **solo** si nunca se superó el slop: fue un tap sobre el
 *   corazón y no debe abrir el reproductor ni hacer nada más.
 * - Si se superó el slop, `end` devuelve `false` y **nada** se consumió
 *   (ni down ni moves): el detector de Swipe Up de la tarjeta ve el gesto
 *   completo y aplica su umbral/discrminación habituales.
 * - `cancel` reinicia el estado: ningún gesto deja la puerta bloqueada.
 */
internal class HeartTapGate(private val touchSlopPx: Float) {
    private var startX = 0f
    private var startY = 0f
    private var tracking = false
    private var exceededSlop = false

    fun begin(xPx: Float, yPx: Float) {
        startX = xPx
        startY = yPx
        tracking = true
        exceededSlop = false
    }

    fun onMove(xPx: Float, yPx: Float) {
        if (!tracking) return
        val dx = xPx - startX
        val dy = yPx - startY
        if (kotlin.math.sqrt(dx * dx + dy * dy) > touchSlopPx) {
            exceededSlop = true
        }
    }

    /** `true` si el up debe consumirse (tap sobre el corazón sin arrastre). */
    fun end(xPx: Float, yPx: Float): Boolean {
        if (!tracking) return false
        val dx = xPx - startX
        val dy = yPx - startY
        val withinSlop = !exceededSlop &&
            kotlin.math.sqrt(dx * dx + dy * dy) <= touchSlopPx
        reset()
        return withinSlop
    }

    fun cancel() = reset()

    private fun reset() {
        tracking = false
        exceededSlop = false
    }
}

/**
 * Mini-barra «reproduciendo ahora» (FASE 4 → FASE 7D-1 → FASE 7D-2B.2.8
 * → **P3.4: rediseño fiel a la referencia**).
 *
 * P3.4 (§2/§4): la composición visual cambia por completo para reproducir
 * la referencia aprobada:
 *
 * - **Superficie clara y elevada diferenciada**: fondo fijo
 *   [AuroraPalette.SurfaceLight] (no depende del tema: en AMBIENT y FLAT
 *   la mini es clara), radio [AuroraShapes.large], borde de 1 dp y sombra
 *   suave del sistema [auroraShadow] (recorta la portada a la forma).
 * - **Portada cuadrada protagónica pegada al borde izquierdo** (= altura
 *   de la tarjeta; P3.7-C3), sin recuadro cuando no hay arte: solo el
 *   icono de nota centrado en el hueco izquierdo transparente.
 * - **Jerarquía título/artista** (Inter: título SemiBold 16 sp, artista
 *   12 sp apagado), **corazón de contorno** y **círculo oscuro**
 *   ([AuroraPalette.NebulaBlack]) con play/pausa real.
 * - **Sin tintes ambientales** ([AmbientSurface] se retiró): la capa
 *   ambiental sigue visible *detrás* de la mini; en FLAT la mini se
 *   mantiene clara sobre `#181C27`.
 *
 * La composición funcional no cambia: tocar la barra o «Swipe Up» abre la
 * pantalla Reproductor; play/pausa sigue siendo real. La mini **no se
 * fusiona** con la barra de navegación (la separación la aporta su
 * contenedor en `AuroraApp`) ni duplica controles.
 *
 * P3.4: el botón «Siguiente» ya no se dibuja aquí (la referencia solo
 * muestra corazón + círculo); el salto de pista sigue disponible en la
 * pantalla Reproductor y en Cola.
 *
 * @param state estado del reproductor (solo lectura).
 * @param onOpenPlayer abre la pantalla Reproductor.
 * @param onTogglePlayPause alterna reproducir/pausar.
 * @param onNext reservado: sin uso visual en P3.4 (ver nota anterior).
 */
@Composable
fun NowPlayingBar(
    state: PlaybackUiState,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    hotlistViewModel: HotlistViewModel = rememberHotlistViewModel(),
    // P3.7-C18: estado de Spotify para el corazón en modo Spotify.
    spotifyState: SpotifyPlaybackState? = null,
    spotifyHotlistViewModel: SpotifyHotlistViewModel = hiltViewModel(),
) {
    val track = state.currentTrack ?: return

    // P3.7-C17: en Ambiental, acentos de la mini tintados con la paleta del
    // motor al mando (borde, disco play/pausa y halo tras la tarjeta). La
    // superficie clara (P3.4) no cambia; en Plano tampoco. Animado 700 ms.
    val descriptor = LocalAuroraThemeDescriptor.current
    val ambientProvider = rememberAmbientProvider()
    val palette = rememberAmbientPalette(
        provider = ambientProvider,
        uri = if (descriptor.mode == ThemeMode.AMBIENT) track.albumArtUri else null,
    )
    val dominant = palette?.dominant
    val borderTint by animateColorAsState(
        targetValue = dominant?.let {
            lerp(MaterialTheme.colorScheme.outlineVariant, it, 0.45f)
        } ?: MaterialTheme.colorScheme.outlineVariant,
        animationSpec = tween(durationMillis = 700),
        label = "miniBorderTint",
    )
    val playTint by animateColorAsState(
        targetValue = dominant?.let {
            lerp(AuroraPalette.NebulaBlack, it, 0.30f)
        } ?: AuroraPalette.NebulaBlack,
        animationSpec = tween(durationMillis = 700),
        label = "miniPlayTint",
    )
    val haloAlpha by animateFloatAsState(
        targetValue = if (dominant != null) 0.22f else 0f,
        animationSpec = tween(durationMillis = 700),
        label = "miniHalo",
    )

    // P3.7-C8: corazón alternante sobre la Hotlist (añadir si no está;
    // quitar UNA aparición si ya está). Solo lectura del flujo compartido.
    val hotlistEntries by hotlistViewModel.entries.collectAsStateWithLifecycle()
    val favoriteEntryId = hotlistEntries?.firstOrNull { it.trackId == track.id }?.entryId
    val isFavorite = favoriteEntryId != null
    val currentTrackId = track.id
    val toggleFavorite by rememberUpdatedState {
        val entryId = hotlistEntries?.firstOrNull { it.trackId == currentTrackId }?.entryId
        if (entryId != null) {
            hotlistViewModel.remove(entryId)
        } else {
            hotlistViewModel.add(currentTrackId)
        }
    }

    // P3.7-C18: corazón de Spotify en la mini con la MISMA puerta tap/drag
    // (el toque alterna la Hotlist de Spotify; el arrastre sigue libre
    // para el Swipe Up). Visible solo con Spotify activo y pista real.
    val spotifyEntries by spotifyHotlistViewModel.entries.collectAsStateWithLifecycle()
    val spotifyFavId = spotifyState?.trackUri?.substringAfterLast(':')
        ?.takeIf { it.isNotBlank() }
    val isSpotifyFavorite = spotifyFavId != null &&
        spotifyEntries.orEmpty().any { it.spotifyId == spotifyFavId }
    val showHeart = track.id >= 0 ||
        (spotifyState?.isActive == true && spotifyFavId != null)
    val heartFilled = if (track.id >= 0) isFavorite else isSpotifyFavorite
    val toggleHeart by rememberUpdatedState {
        if (track.id >= 0) {
            toggleFavorite()
        } else {
            spotifyState?.let { spotifyHotlistViewModel.toggle(it) }
        }
    }

    // P3.7-C19: micro-hápticos en play/pausa y corazones (feedback físico).
    val hapticFeedback = LocalHapticFeedback.current

    // Gesto «Swipe Up» (FASE 7D-2B.2.8): deslizar hacia arriba sobre la
    // superficie abre el reproductor completo (mismo destino que el toque).
    // Discreto: guiño visual atenuado y limitado, umbral vertical razonable,
    // discriminación de eje (vertical vs horizontal), un único disparo por
    // gesto y sin interferir con Play/Pause (él consume su propio toque).
    // Funciona en todas las pantallas donde se muestra la barra.
    val currentOnOpenPlayer by rememberUpdatedState(onOpenPlayer)
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { SwipeUpThreshold.toPx() }
    val nudgeMaxPx = with(density) { SwipeNudgeMax.toPx() }
    var nudgeUp by remember { mutableStateOf(0f) }
    var dragTotalX by remember { mutableStateOf(0f) }
    var dragTotalY by remember { mutableStateOf(0f) }
    var settleJob by remember { mutableStateOf<Job?>(null) }

    // P3.7-C17: halo suave del dominante tras la tarjeta (solo Ambiental
    // con paleta); la tarjeta en sí conserva su superficie clara P3.4.
    Box(modifier = modifier) {
        if (dominant != null && haloAlpha > 0f) {
            Box(
                Modifier
                    .matchParentSize()
                    .offset(y = 10.dp)
                    .clip(AuroraShapes.large)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                dominant.copy(alpha = haloAlpha),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
        }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = CardHorizontalMargin)
            .graphicsLayer { translationY = -nudgeUp }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        settleJob?.cancel()
                        dragTotalX = 0f
                        dragTotalY = 0f
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        dragTotalX += amount.x
                        dragTotalY += amount.y
                        nudgeUp = (-dragTotalY * SwipeNudgeDamping).coerceIn(0f, nudgeMaxPx)
                    },
                    onDragEnd = {
                        // P3.5-G: predicado compartido con las pruebas JVM;
                        // el origen del gesto (corazón incluido) no influye.
                        if (nowPlayingSwipeUp(dragTotalX, dragTotalY, swipeThresholdPx)) {
                            currentOnOpenPlayer()
                            nudgeUp = 0f
                        } else {
                            settleJob = scope.launch {
                                animate(initialValue = nudgeUp, targetValue = 0f) { value, _ ->
                                    nudgeUp = value
                                }
                            }
                        }
                    },
                    onDragCancel = {
                        settleJob = scope.launch {
                            animate(initialValue = nudgeUp, targetValue = 0f) { value, _ ->
                                nudgeUp = value
                            }
                        }
                    },
                )
            },
        // P3.4: superficie CLARA fija (nunca colorScheme: en AMBIENT y
        // FLAT la mini es un claro elevado diferenciado, como la referencia).
        shape = AuroraShapes.large,
        color = AuroraPalette.SurfaceLight,
        border = BorderStroke(
            width = AuroraDimensions.dividerThickness,
            color = borderTint,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    onClickLabel = stringResource(R.string.now_playing_bar_cd),
                    onClick = onOpenPlayer,
                )
                // P3.7-C3: sin padding izquierdo (la portada toca el borde de
                // la tarjeta); el derecho se conserva. Sin relleno vertical:
                // la portada define la altura (64 dp).
                .padding(end = AuroraSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // P3.7-C3: portada cuadrada pegada al borde izquierdo, recortada
            // con el radio de la tarjeta. Sin carátula: hueco transparente
            // con solo el icono de nota centrado (sin recuadro ni degradado).
            Box(
                modifier = Modifier
                    .size(ArtworkSize)
                    .clip(ArtworkLeftEdgeShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = AuroraPalette.OnLightMuted,
                    modifier = Modifier.size(AuroraDimensions.iconLg),
                )
                track.albumArtUri?.let { artwork ->
                    AsyncImage(
                        model = artwork,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                }
            }
            // P3.4: separación foto → texto de 24 dp (geometría de la
            // referencia: el bloque de texto arranca tras la portada).
            Spacer(modifier = Modifier.width(AuroraSpacing.lg))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    // Inter SemiBold local para igualar el título de la
                    // referencia; tamaño/línea siguen siendo el token 16 sp.
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = AuroraPalette.OnLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = AuroraPalette.OnLightMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // P3.7-C8: corazón alternante de Hotlist (relleno si la pista
            // ya está; el toque añade/quita una aparición vía el flujo
            // compartido). La puerta tap/arrastre se conserva intacta
            // (P3.5/P3.5-G): solo el `up` de un tap consume y alterna; el
            // down/moves quedan libres para el Swipe Up de la tarjeta.
            val heartContentDescription = stringResource(
                if (heartFilled) R.string.player_favorite_remove
                else R.string.player_favorite_add,
            )
            // P3.7-C18: corazón también en modo Spotify (alternando su
            // Hotlist); en local, comportamiento intacto.
            if (showHeart) {
            Box(
                modifier = Modifier
                    .size(AuroraDimensions.iconMd)
                    .semantics { contentDescription = heartContentDescription }
                    .pointerInput(Unit) {
                        val gate = HeartTapGate(viewConfiguration.touchSlop)
                        awaitPointerEventScope {
                            while (true) {
                                val downEvent = awaitPointerEvent()
                                val down = downEvent.changes.firstOrNull { it.pressed }
                                if (down == null) {
                                    gate.cancel()
                                    continue
                                }
                                gate.begin(down.position.x, down.position.y)
                                var finished = false
                                while (!finished) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    when {
                                        change == null -> {
                                            gate.cancel()
                                            finished = true
                                        }
                                        !change.pressed -> {
                                            // Release real (up): consumir solo si fue tap.
                                            // Otro fin de evento (cancelación del
                                            // sistema) reinicia la puerta sin consumir.
                                            val consumeUp = event.type == PointerEventType.Release &&
                                                gate.end(change.position.x, change.position.y)
                                            if (!consumeUp) gate.cancel()
                                            if (consumeUp) {
                                                change.consume()
                                                hapticFeedback.performHapticFeedback(
                                                    HapticFeedbackType.Confirm,
                                                )
                                                toggleHeart()
                                            }
                                            finished = true
                                        }
                                        else -> gate.onMove(change.position.x, change.position.y)
                                    }
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (heartFilled) {
                        Icons.Filled.Favorite
                    } else {
                        Icons.Outlined.FavoriteBorder
                    },
                    contentDescription = null,
                    tint = if (heartFilled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        AuroraPalette.OnLight
                    },
                    modifier = Modifier.size(AuroraDimensions.iconMd),
                )
            }
            }
            Spacer(modifier = Modifier.width(AuroraSpacing.md))
            // P3.4: círculo oscuro con play/pausa REAL (target 48 dp,
            // disco de 42 dp; el toque alterna la reproducción).
            // P3.7-C18: feedback de presión (escala), crossfade del glifo
            // y spinner en buffering/loading en vez del icono de pausa.
            val playInteraction = remember { MutableInteractionSource() }
            val playPressed by playInteraction.collectIsPressedAsState()
            val playScale by animateFloatAsState(
                targetValue = if (playPressed) 0.92f else 1f,
                animationSpec = tween(durationMillis = 120),
                label = "miniPlayScale",
            )
            val isBuffering = state.state == PlaybackState.BUFFERING ||
                state.state == PlaybackState.LOADING
            Box(
                modifier = Modifier
                    .size(AuroraDimensions.touchTarget)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = playInteraction,
                        indication = null,
                        onClick = {
                            hapticFeedback.performHapticFeedback(
                                HapticFeedbackType.TextHandleMove,
                            )
                            onTogglePlayPause()
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(PlayCircleSize)
                        .graphicsLayer {
                            scaleX = playScale
                            scaleY = playScale
                        }
                        .background(playTint, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(PlayGlyphSize),
                            color = Color.White,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        AnimatedContent(
                            targetState = state.isPlaybackActive,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(180)) togetherWith
                                    fadeOut(animationSpec = tween(180))
                            },
                            label = "miniGlyph",
                        ) { active ->
                            Icon(
                                imageVector = if (active) {
                                    Icons.Filled.Pause
                                } else {
                                    Icons.Filled.PlayArrow
                                },
                                contentDescription = stringResource(
                                    if (active) R.string.player_pause
                                    else R.string.player_play,
                                ),
                                tint = Color.White,
                                modifier = Modifier.size(PlayGlyphSize),
                            )
                        }
                    }
                }
            }
        }
        // P3.7-C18: progreso fino en el borde inferior de la tarjeta
        // (posición real del motor mostrado; local o Spotify).
        if (state.durationMs > 0L) {
            val fraction = (state.positionMs.toFloat() / state.durationMs.toFloat())
                .coerceIn(0f, 1f)
            val animatedFraction by animateFloatAsState(
                targetValue = fraction,
                animationSpec = tween(durationMillis = 300),
                label = "miniProgress",
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Color.Black.copy(alpha = 0.08f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedFraction)
                        .background(playTint.copy(alpha = 0.85f)),
                )
            }
        }
    }
    }
}
