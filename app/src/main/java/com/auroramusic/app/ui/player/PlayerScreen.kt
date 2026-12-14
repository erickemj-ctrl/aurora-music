package com.auroramusic.app.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.auroramusic.app.R
import com.auroramusic.app.designsystem.AuroraDimensions
import com.auroramusic.app.designsystem.AuroraShapes
import com.auroramusic.app.designsystem.AuroraSpacing
import com.auroramusic.app.designsystem.AuroraTheme
import com.auroramusic.app.designsystem.AuroraThemeVariant
import com.auroramusic.app.designsystem.AmbientSurface
import com.auroramusic.app.designsystem.AmbientSurfaces
import com.auroramusic.app.designsystem.LocalAuroraExtendedColors
import com.auroramusic.app.designsystem.auroraShadow
import com.auroramusic.app.data.lyrics.LyricsQuery
import com.auroramusic.app.domain.library.LibraryCatalog
import com.auroramusic.app.domain.library.Track
import com.auroramusic.app.domain.theme.ThemeMode
import com.auroramusic.app.player.PlaybackState
import com.auroramusic.app.player.QueueEntry
import com.auroramusic.app.player.PlaybackUiState
import com.auroramusic.app.player.RepeatMode
import com.auroramusic.app.ui.hotlist.HotlistViewModel
import com.auroramusic.app.ui.hotlist.rememberHotlistViewModel
import kotlin.math.roundToInt

/**
 * Pantalla Reproductor (FASE 4 → FASE 4B → FASE 4C rediseño): controles
 * completos + botón de cola.
 *
 * Diseñada SOLO con el Design System existente y sin controles falsos: cada
 * botón ejecuta una acción real sobre [PlayerViewModel]. La UI no conoce
 * ExoPlayer.
 *
 * FASE 4C — distribución vertical en cinco zonas, **derivada de las
 * dimensiones reales** de la pantalla:
 * 1. Encabezado: volver, título y acceso a la cola.
 * 2. Carátula protagonista, cuadrada y **adaptable** (crece con el espacio
 *    disponible y se reduce en pantallas exigentes).
 * 3. Información: título, artista y álbum solo cuando aporta información
 *    distinta (sin campos vacíos ni redundantes).
 * 4. Progreso: barra continua con el token `progressBarHeight`, colores del
 *    tema, scrubbing y tiempos (sin la línea redundante «Posición X de Y»).
 * 5. Controles: shuffle, anterior, play/pausa, siguiente y repeat con sus
 *    callbacks inalterados y targets táctiles ≥ 48 dp.
 *
 * El sobrante de altura se reparte con pesos proporcionales; si el contenido
 * fijo no cabe (pantalla pequeña, horizontal o fuentes ampliadas), el
 * desplazamiento vertical actúa como red de seguridad y **ningún control
 * queda inaccesible**.
 *
 * @param onBack vuelve a la pantalla anterior (pila de navegación).
 * @param onOpenQueue abre la vista de cola (destino `AuroraDestinations.QUEUE`).
 * @param viewModel ViewModel inyectado por Hilt.
 */
@Composable
fun PlayerScreen(
    onBack: () -> Unit,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlayerViewModel = hiltViewModel(),
    hotlistViewModel: HotlistViewModel = rememberHotlistViewModel(),
    spotifyHotlistViewModel: com.auroramusic.app.ui.spotify.SpotifyHotlistViewModel = hiltViewModel(),
) {
    // P3.7-C11: estado mostrado unificado (Spotify vía App Remote cuando
    // está activo; el local en caso contrario). Mismos controles, motor
    // activo según el estado real.
    val state by viewModel.displayState.collectAsStateWithLifecycle()
    val spotifyActive by viewModel.isSpotifyActive.collectAsStateWithLifecycle()

    // P3.7-C8: corazón alternante sobre la Hotlist (añadir si no está;
    // quitar una aparición si ya está). Flujo compartido de actividad.
    val hotlistEntries by hotlistViewModel.entries.collectAsStateWithLifecycle()
    val favoriteEntryId = hotlistEntries?.firstOrNull {
        it.trackId == state.currentTrack?.id
    }?.entryId
    // P3.7-C14: en modo Spotify el corazón alterna la Hotlist de Spotify.
    val spotifyNow by viewModel.spotifyNowPlaying.collectAsStateWithLifecycle()
    val spotifyHotlistEntries by spotifyHotlistViewModel.entries.collectAsStateWithLifecycle()
    val spotifyFavId = spotifyNow.trackUri?.substringAfterLast(':')?.takeIf { it.isNotBlank() }
    val isSpotifyFavorite = spotifyActive && spotifyFavId != null &&
        spotifyHotlistEntries.orEmpty().any { it.spotifyId == spotifyFavId }

    // P3.7-C22: letra opcional por demanda (botón «Letra»); sin red ni
    // búsquedas automáticas. La consulta sale del estado unificado, así
    // sirve para la pista local y para la sintética de Spotify.
    var showLyrics by remember { mutableStateOf(false) }
    val lyricsQuery = state.currentTrack?.let { track ->
        LyricsQuery(
            title = track.title,
            artist = track.artist,
            album = track.album,
            durationMs = if (state.durationMs > 0L) state.durationMs else track.durationMs,
            localTrackId = track.id,
            contentUri = track.contentUri,
        )
    }

    // P2.4/P2.5: fondo ambiental del reproductor desde la portada actual
    // (intensidad alta de su superficie); no altera estructura ni controles.
    AmbientSurface(
        modifier = modifier,
        artworkUri = state.currentTrack?.albumArtUri,
        params = AmbientSurfaces.PLAYER,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            PlayerTopBar(
                onBack = onBack,
                onOpenQueue = onOpenQueue,
                // P3.7-C20: la cola se muestra siempre; en Spotify abre su cola.
                showQueue = true,
            )
            if (!state.hasQueue) {
                PlayerEmptyState(modifier = Modifier.weight(1f))
            } else {
                // P3.5: callbacks directos (sin ViewModel) para poder
                // previsualizar el contenido; el origen sigue siendo el
                // mismo PlayerManager compartido.
                PlayerContent(
                    state = state,
                    onSeek = viewModel::seekTo,
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onPrevious = viewModel::previous,
                    onNext = viewModel::next,
                    onToggleShuffle = viewModel::toggleShuffle,
                    onCycleRepeat = viewModel::cycleRepeatMode,
                    isFavorite = if (spotifyActive) isSpotifyFavorite else favoriteEntryId != null,
                    // P3.7-C14: en modo Spotify el corazón alterna la
                    // Hotlist de Spotify; en local, la suya (sin cambios).
                    showFavorite = true,
                    // P3.7-C22b: el icono de letra va junto al corazón.
                    onOpenLyrics = { showLyrics = true },
                    showLyrics = lyricsQuery != null && state.hasQueue,
                    onToggleFavorite = {
                        if (spotifyActive) {
                            spotifyHotlistViewModel.toggle(spotifyNow)
                        } else {
                            val entryId = favoriteEntryId
                            val trackId = state.currentTrack?.id
                            if (entryId != null) {
                                hotlistViewModel.remove(entryId)
                            } else if (trackId != null && trackId >= 0) {
                                hotlistViewModel.add(trackId)
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        // P3.7-C22: capa de letra encima del reproductor (opcional).
        if (showLyrics && lyricsQuery != null) {
            LyricsOverlay(
                query = lyricsQuery,
                positionMs = state.positionMs,
                onClose = { showLyrics = false },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

// ── Cabecera ────────────────────────────────────────────────────────────────

@Composable
private fun PlayerTopBar(
    onBack: () -> Unit,
    onOpenQueue: () -> Unit,
    // P3.7-C11: la cola mostrada es la local; en modo Spotify se oculta.
    showQueue: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AuroraSpacing.sm, vertical = AuroraSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.player_back_cd),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            text = stringResource(R.string.player_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        // Botón de cola visible desde el Reproductor (FASE 4B); oculto en
        // modo Spotify (P3.7-C11), donde no hay cola local que mostrar.
        if (showQueue) {
            IconButton(onClick = onOpenQueue) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                    contentDescription = stringResource(R.string.player_queue_cd),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(AuroraDimensions.iconMd),
                )
            }
        }
    }
}

/** Estado vacío compartido por Reproductor y vista de cola (FASE 4B). */
@Composable
internal fun PlayerEmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(AuroraSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.MusicNote,
            contentDescription = null,
            tint = LocalAuroraExtendedColors.current.decorVioletSoft,
            modifier = Modifier.size(AuroraDimensions.iconLg),
        )
        Spacer(modifier = Modifier.height(AuroraSpacing.sm))
        Text(
            text = stringResource(R.string.player_no_queue),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(AuroraSpacing.xs))
        Text(
            text = stringResource(R.string.player_no_queue_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

// ── Contenido con cola cargada ──────────────────────────────────────────────

/**
 * Contenido del Reproductor (FASE 4C).
 *
 * Distribución vertical derivada de las dimensiones reales
 * ([BoxWithConstraints]) que elimina el espacio vacío estructural:
 * - Rama «ajusta»: el sobrante de altura se reparte con **pesos
 *   proporcionales** entre las zonas (respiro, carátula, información,
 *   progreso, controles, respiro).
 * - Rama «seguridad»: si el contenido fijo (escalado por la escala de fuente
 *   del sistema) no cabe, la carátula se reduce hasta su mínimo y el
 *   desplazamiento vertical garantiza que todo sigue siendo accesible.
 */
@Composable
private fun PlayerContent(
    state: PlaybackUiState,
    onSeek: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    // P3.7-C11: sin corazón en modo Spotify (sin pista local).
    showFavorite: Boolean = true,
    // P3.7-C22b: icono de letra junto al corazón (ver PlayerTrackInfo).
    onOpenLyrics: () -> Unit = {},
    showLyrics: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val track = state.currentTrack

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val availableHeight = maxHeight
        val availableWidth = maxWidth - AuroraSpacing.screenHorizontal * 2

        // Altura estimada del bloque fijo (información + estado + progreso +
        // controles), escalada por la escala de fuente del sistema.
        val fontScale = LocalDensity.current.fontScale
        val fixedContentHeight =
            ((30f + 20f + 18f + 18f + 15f) * fontScale).dp +
                AuroraDimensions.touchTarget +
                AuroraDimensions.primaryControlSize
        val minimumGaps = AuroraSpacing.sm * 4

        val fits = availableHeight >=
            fixedContentHeight + AuroraDimensions.playerArtworkMin + minimumGaps

        // P3.5: carátula dominante según la referencia aprobada — 88 % del
        // ancho útil / 46 % de la altura, con mínimo y máximo de tokens.
        val artworkSide = if (fits) {
            minOf(availableWidth * 0.88f, availableHeight * 0.46f)
                .coerceIn(AuroraDimensions.playerArtworkMin, AuroraDimensions.playerArtworkMax)
        } else {
            minOf(
                availableWidth * 0.70f,
                (availableHeight - fixedContentHeight).coerceAtLeast(96.dp),
            ).coerceAtMost(AuroraDimensions.playerArtworkMin)
        }

        if (fits) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = AuroraSpacing.screenHorizontal),
            ) {
                Spacer(modifier = Modifier.weight(1.2f))
                PlayerArtwork(
                    artworkUri = track?.albumArtUri,
                    side = artworkSide,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                Spacer(modifier = Modifier.weight(1f))
                PlayerTrackInfo(
                    state = state,
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite,
                    showFavorite = showFavorite,
                    onOpenLyrics = onOpenLyrics,
                    showLyrics = showLyrics,
                )
                Spacer(modifier = Modifier.weight(1.2f))
                PlayerSeekBar(state = state, onSeek = onSeek)
                Spacer(modifier = Modifier.weight(1f))
                PlayerControls(
                    state = state,
                    onTogglePlayPause = onTogglePlayPause,
                    onPrevious = onPrevious,
                    onNext = onNext,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeat = onCycleRepeat,
                )
                Spacer(modifier = Modifier.weight(1.4f))
            }
        } else {
            // Red de seguridad: todo accesible mediante scroll.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AuroraSpacing.screenHorizontal),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(AuroraSpacing.sm))
                PlayerArtwork(artworkUri = track?.albumArtUri, side = artworkSide)
                Spacer(modifier = Modifier.height(AuroraSpacing.md))
                PlayerTrackInfo(
                    state = state,
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite,
                    showFavorite = showFavorite,
                    onOpenLyrics = onOpenLyrics,
                    showLyrics = showLyrics,
                )
                Spacer(modifier = Modifier.height(AuroraSpacing.md))
                PlayerSeekBar(state = state, onSeek = onSeek)
                Spacer(modifier = Modifier.height(AuroraSpacing.sm))
                PlayerControls(
                    state = state,
                    onTogglePlayPause = onTogglePlayPause,
                    onPrevious = onPrevious,
                    onNext = onNext,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeat = onCycleRepeat,
                )
                Spacer(modifier = Modifier.height(AuroraSpacing.lg))
            }
        }
    }
}

// ── ZONA 3 — información musical ────────────────────────────────────────────

/**
 * Título, artista, álbum (solo si aporta información distinta) y estado.
 * No se muestra ningún campo vacío y el álbum se omite cuando repite al
 * artista o al título (información redundante).
 */
@Composable
private fun PlayerTrackInfo(
    state: PlaybackUiState,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    showFavorite: Boolean = true,
    // P3.7-C22b: icono de letra a la izquierda del corazón.
    onOpenLyrics: () -> Unit = {},
    showLyrics: Boolean = false,
) {
    val track = state.currentTrack
    // P3.7-C19: micro-feedback háptico en el corazón.
    val hapticFeedback = LocalHapticFeedback.current
    val title = track?.title?.takeIf { it.isNotBlank() }
    val artist = track?.artist?.takeIf { it.isNotBlank() }
    val album = track?.album?.takeIf { it.isNotBlank() }
    val showAlbum = album != null &&
        !album.equals(artist.orEmpty(), ignoreCase = true) &&
        !album.equals(title.orEmpty(), ignoreCase = true)

    // P3.5 (§3.2.4): título/artista a la izquierda con corazón de favorito
    // y «opciones adicionales» a la derecha, como en la referencia.
    // P3.7-C8: el corazón ya es **funcional** (alterna la pista en la
    // Hotlist vía [HotlistViewModel] compartido); el icono ⋮ sigue siendo
    // solo visual (sin menú en esta fase).
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Column(modifier = Modifier.weight(1f)) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (artist != null) {
                Text(
                    text = artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (showAlbum) {
                Text(
                    text = album,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.outline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(modifier = Modifier.height(AuroraSpacing.xs))
            PlayerStatusLine(state = state)
        }
        Spacer(modifier = Modifier.width(AuroraSpacing.sm))
        // P3.7-C22b: letra como icono solo, junto al corazón (antes en la
        // cabecera). Solo abre la capa; la red la pide después el usuario.
        if (showLyrics) {
            IconButton(onClick = onOpenLyrics) {
                Icon(
                    imageVector = Icons.Filled.Lyrics,
                    contentDescription = stringResource(R.string.lyrics_open_cd),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(AuroraDimensions.iconMd),
                )
            }
        }
        if (showFavorite) {
            IconButton(
                onClick = {
                    hapticFeedback.performHapticFeedback(
                        HapticFeedbackType.Confirm,
                    )
                    onToggleFavorite()
                },
            ) {
                Icon(
                    imageVector = if (isFavorite) {
                        Icons.Filled.Favorite
                    } else {
                        Icons.Outlined.FavoriteBorder
                    },
                    contentDescription = stringResource(
                        if (isFavorite) R.string.player_favorite_remove
                        else R.string.player_favorite_add,
                    ),
                    tint = if (isFavorite) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(AuroraDimensions.iconMd),
                )
            }
        }
        Spacer(modifier = Modifier.width(AuroraSpacing.xs))
        Icon(
            imageVector = Icons.Filled.MoreVert,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(AuroraDimensions.iconMd),
        )
    }
}

// ── ZONA 2 — carátula ───────────────────────────────────────────────────────

/**
 * Carátula protagonista, cuadrada, de lado derivado ([side]) de la altura
 * disponible. Conserva el gradiente de sustituto (mismo criterio que
 * `TrackRow`) y `AsyncImage` con recorte `Crop`.
 */
@Composable
private fun PlayerArtwork(artworkUri: String?, side: Dp, modifier: Modifier = Modifier) {
    val extended = LocalAuroraExtendedColors.current
    // P3.5: portada dominante con glow/sombra sutil del sistema de
    // profundidad (misma utilidad que el Mini Player) y radio `large`.
    Box(
        modifier = modifier
            .size(side)
            .auroraShadow(shape = AuroraShapes.large)
            .clip(AuroraShapes.large)
            .background(
                Brush.linearGradient(
                    colors = listOf(extended.decorViolet, extended.decorCyan),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.MusicNote,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(AuroraDimensions.iconLg),
        )
        if (artworkUri != null) {
            AsyncImage(
                model = artworkUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .clip(AuroraShapes.large),
            )
        }
    }
}

@Composable
private fun PlayerStatusLine(state: PlaybackUiState) {
    if (state.state == PlaybackState.ERROR) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(AuroraDimensions.iconSm),
            )
            Spacer(modifier = Modifier.width(AuroraSpacing.xs))
            Text(
                text = state.errorMessage ?: stringResource(R.string.player_state_error),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
        return
    }

    val labelRes = when (state.state) {
        PlaybackState.IDLE -> R.string.player_state_idle
        PlaybackState.LOADING -> R.string.player_state_loading
        PlaybackState.READY -> R.string.player_state_ready
        PlaybackState.PLAYING -> R.string.player_state_playing
        PlaybackState.PAUSED -> R.string.player_state_paused
        PlaybackState.BUFFERING -> R.string.player_state_buffering
        PlaybackState.ENDED -> R.string.player_state_ended
        PlaybackState.ERROR -> R.string.player_state_error
    }
    val labelColor = if (state.state == PlaybackState.PLAYING) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    // Tratamiento visual de Loading/Buffering: indicador junto al texto.
    val showProgress = state.state == PlaybackState.LOADING ||
        state.state == PlaybackState.BUFFERING

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showProgress) {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(AuroraSpacing.xs))
        }
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelMedium,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

// ── ZONA 4 — barra de progreso ──────────────────────────────────────────────

/** P3.5: nº de barras de la waveform decorativa (densidad de la referencia). */
private const val WAVEFORM_BAR_COUNT = 64

/**
 * Barra de progreso continua (FASE 4C → P3.5 waveform).
 *
 * - P3.5: la pista fina se sustituye por la waveform decorativa
 *   determinista (64 barras, [waveformHeights]): las anteriores a la
 *   fracción real se pintan con degradado violeta→cian y el resto
 *   atenuadas. Sin pulgar: el avance lo marca el borde de color.
 * - Área táctil de [AuroraDimensions.touchTarget] (48 dp) con toque y
 *   arrastre para elegir posición (scrubbing): durante el gesto se muestra la
 *   posición elegida y al soltar se envía un único `onSeek`, conservando la
 *   lógica de scrubbing previa.
 * - Mantiene el tiempo transcurrido y la duración; sin la línea redundante
 *   «Posición X de Y».
 * - Duración desconocida (`durationMs <= 0`): waveform atenuada e inerte y
 *   `--:--`, igual que antes.
 */
@Composable
private fun PlayerSeekBar(state: PlaybackUiState, onSeek: (Long) -> Unit) {
    val duration = state.durationMs
    val hasDuration = duration > 0L

    // Durante el arrastre se muestra la posición elegida; al soltar se
    // envía el seek y vuelve el valor real que llegue del motor.
    var scrubbingPosition by remember { mutableStateOf<Long?>(null) }
    val displayedPosition = scrubbingPosition ?: state.positionMs
    val fraction = if (hasDuration) {
        (displayedPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val seekLabel = stringResource(R.string.player_seek)

    var trackWidthPx by remember { mutableStateOf(0f) }

    // P3.5 (§3.3): silueta determinista por canción y colores capturados
    // fuera del Canvas (el dibujo no es ámbito componible).
    val currentTrack = state.currentTrack
    val bars = remember(currentTrack?.id, currentTrack?.title) {
        waveformHeights(
            waveformSeed(currentTrack?.id ?: 0L, currentTrack?.title.orEmpty()),
            WAVEFORM_BAR_COUNT,
        )
    }
    val extendedColors = LocalAuroraExtendedColors.current
    val playedBrush = Brush.horizontalGradient(
        colors = listOf(extendedColors.decorViolet, extendedColors.decorCyan),
    )
    val unplayedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)

    Column(modifier = Modifier.fillMaxWidth()) {
        // Área táctil completa (48 dp) con la pista centrada verticalmente.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(AuroraDimensions.touchTarget)
                .onSizeChanged { trackWidthPx = it.width.toFloat() }
                .pointerInput(hasDuration, duration) {
                    if (!hasDuration) return@pointerInput
                    awaitEachGesture {
                        fun updateFrom(x: Float) {
                            if (trackWidthPx <= 0f) return
                            val position = ((x / trackWidthPx).coerceIn(0f, 1f) * duration)
                                .toLong()
                                .coerceIn(0L, duration)
                            scrubbingPosition = position
                        }
                        val down = awaitFirstDown(requireUnconsumed = false)
                        updateFrom(down.position.x)
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            updateFrom(change.position.x)
                            change.consume()
                        } while (event.changes.any { it.pressed })
                        scrubbingPosition?.let(onSeek)
                        scrubbingPosition = null
                    }
                }
                .semantics {
                    contentDescription = seekLabel
                    progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            // P3.5: waveform decorativa determinista sobre la MISMA área
            // táctil de scrub: las barras anteriores a la fracción real se
            // pintan con el degradado violeta→cian de la referencia y el
            // resto atenuadas. Sin duración conocida quedan todas atenuadas.
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
            ) {
                val count = bars.size
                if (count > 0) {
                    val slot = size.width / count
                    val barWidth = slot * 0.55f
                    val played = (fraction * count).roundToInt().coerceIn(0, count)
                    bars.forEachIndexed { index, heightFraction ->
                        val barHeight = (size.height * heightFraction).coerceAtLeast(barWidth)
                        val x = index * slot + (slot - barWidth) / 2f
                        val y = (size.height - barHeight) / 2f
                        drawRoundRect(
                            brush = if (index < played) playedBrush else Brush.linearGradient(
                                colors = listOf(unplayedColor, unplayedColor),
                            ),
                            topLeft = Offset(x, y),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = LibraryCatalog.formatDuration(displayedPosition),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = if (hasDuration) LibraryCatalog.formatDuration(duration) else "--:--",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ── Controles de transporte ─────────────────────────────────────────────────

@Composable
private fun PlayerControls(
    state: PlaybackUiState,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
) {
    val playbackActive = state.isPlaybackActive
    // P3.7-C19: micro-feedback háptico en play/pausa.
    val hapticFeedback = LocalHapticFeedback.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onToggleShuffle) {
            Icon(
                imageVector = Icons.Filled.Shuffle,
                contentDescription = stringResource(
                    if (state.shuffleEnabled) R.string.player_shuffle_active
                    else R.string.player_shuffle,
                ),
                tint = if (state.shuffleEnabled) MaterialTheme.colorScheme.secondary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(AuroraDimensions.iconMd),
            )
        }
        IconButton(onClick = onPrevious) {
            Icon(
                imageVector = Icons.Filled.SkipPrevious,
                contentDescription = stringResource(R.string.player_previous),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(AuroraDimensions.iconLg),
            )
        }
        // P3.5: botón circular prominente de la referencia (72 dp; el
        // token de 56 dp queda para otros usos). Mismo callback real.
        FilledIconButton(
            onClick = {
                hapticFeedback.performHapticFeedback(
                    HapticFeedbackType.TextHandleMove,
                )
                onTogglePlayPause()
            },
            modifier = Modifier.size(72.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
            ),
        ) {
            Icon(
                imageVector = if (playbackActive) Icons.Filled.Pause
                else Icons.Filled.PlayArrow,
                contentDescription = stringResource(
                    if (playbackActive) R.string.player_pause else R.string.player_play,
                ),
                modifier = Modifier.size(AuroraDimensions.iconLg),
            )
        }
        IconButton(onClick = onNext) {
            Icon(
                imageVector = Icons.Filled.SkipNext,
                contentDescription = stringResource(R.string.player_next),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(AuroraDimensions.iconLg),
            )
        }
        IconButton(onClick = onCycleRepeat) {
            val (icon, descriptionRes, active) = when (state.repeatMode) {
                RepeatMode.OFF -> Triple(
                    Icons.Filled.Repeat,
                    R.string.player_repeat_off,
                    false,
                )
                RepeatMode.ONE -> Triple(
                    Icons.Filled.RepeatOne,
                    R.string.player_repeat_one,
                    true,
                )
                RepeatMode.ALL -> Triple(
                    Icons.Filled.Repeat,
                    R.string.player_repeat_all,
                    true,
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = stringResource(descriptionRes),
                tint = if (active) MaterialTheme.colorScheme.secondary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(AuroraDimensions.iconMd),
            )
        }
    }
}

// ── Previews (P3.5 §10) ─────────────────────────────────────────────────────

/**
 * Estado de ejemplo para las previews del Reproductor: datos ficticios,
 * sin Hilt ni MediaStore. La waveform se genera de la misma identidad
 * (id + título) que en tiempo de ejecución.
 */
private fun previewPlayerState() = PlaybackUiState(
    state = PlaybackState.PLAYING,
    queue = listOf(
        QueueEntry(
            entryId = 1L,
            track = Track(
                id = 42L,
                title = "Dream Bigger",
                artist = "The Horizon",
                album = "Horizonte",
                albumId = 7L,
                artistId = 3L,
                durationMs = 213_000L,
                trackNumber = 1,
                dateAddedSeconds = 0L,
                contentUri = "content://media/external/audio/media/42",
                albumArtUri = null,
            ),
        ),
    ),
    currentIndex = 0,
    positionMs = 65_000L,
    durationMs = 213_000L,
    shuffleEnabled = false,
    repeatMode = RepeatMode.OFF,
)

@Composable
private fun PlayerPreviewContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        PlayerTopBar(onBack = {}, onOpenQueue = {})
        PlayerContent(
            state = previewPlayerState(),
            onSeek = {},
            onTogglePlayPause = {},
            onPrevious = {},
            onNext = {},
            onToggleShuffle = {},
            onCycleRepeat = {},
            modifier = Modifier.weight(1f),
        )
    }
}

@Preview(name = "Reproductor DARK", showBackground = true, widthDp = 392, heightDp = 760)
@Composable
private fun PlayerDarkPreview() {
    AuroraTheme(AuroraThemeVariant.DARK) {
        PlayerPreviewContent()
    }
}

@Preview(name = "Reproductor FLAT", showBackground = true, widthDp = 392, heightDp = 760)
@Composable
private fun PlayerFlatPreview() {
    AuroraTheme(ThemeMode.FLAT) {
        PlayerPreviewContent()
    }
}
