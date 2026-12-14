package com.auroramusic.app.ui.hotlist

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auroramusic.app.R
import com.auroramusic.app.designsystem.AuroraDimensions
import com.auroramusic.app.designsystem.AuroraSpacing
import com.auroramusic.app.designsystem.LocalAuroraExtendedColors
import com.auroramusic.app.domain.library.LibraryCatalog
import com.auroramusic.app.ui.library.LibraryLoadingIndicator
import com.auroramusic.app.ui.library.LibraryStateCard
import com.auroramusic.app.ui.library.LibraryTrackRow
import com.auroramusic.app.ui.player.PlayerViewModel
import com.auroramusic.app.ui.spotify.SpotifyHotlistViewModel

/**
 * Pantalla Hotlist —selección personal— (Etapa F).
 *
 * Presenta las entradas en su orden manual, con duplicados como apariciones
 * independientes: cada fila se identifica por `entryId` de Hotlist (nunca
 * solo por la canción). Permite:
 * - reproducir tocando una entrada (flujo existente, sin convertir Hotlist en la cola),
 * - reordenar arrastrando (pulsación prolongada) —con desplazamiento solo
 *   visual durante el gesto— o con las acciones accesibles «Mover arriba/abajo»,
 * - eliminar solo esa aparición (botón visible en su fila).
 *
 * Abrir la pantalla nunca inicia reproducción. Los metadatos se resuelven
 * contra el catálogo actual vía [HotlistViewModel]; las entradas de canciones
 * desaparecidas ya fueron reconciliadas por el repositorio.
 */
@Composable
fun HotlistScreen(
    modifier: Modifier = Modifier,
    viewModel: HotlistViewModel = rememberHotlistViewModel(),
) {
    // P3.5 (§4): SIN capa ambiental local (antes HOTLIST alfa 0,35 + scrim
    // 0,45 sobre base opaca: ambiente imperceptible en la zona superior y
    // corte a la altura del Mini Player). Manda la capa global única de
    // AuroraThemeBackground en toda la superficie. Orden, UUIDs y gestos
    // de la lista no cambian.
    HotlistScreenContent(modifier = modifier, viewModel = viewModel)
}

@Composable
private fun HotlistScreenContent(
    modifier: Modifier = Modifier,
    viewModel: HotlistViewModel = rememberHotlistViewModel(),
    playerViewModel: PlayerViewModel = hiltViewModel(),
    spotifyViewModel: SpotifyHotlistViewModel = hiltViewModel(),
) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val catalogLoaded by viewModel.catalogLoaded.collectAsStateWithLifecycle()
    val resolved by viewModel.resolvedEntries.collectAsStateWithLifecycle()
    // P3.7-C14: sección Spotify de la Hotlist (independiente de la local).
    val spotifyEntries by spotifyViewModel.entries.collectAsStateWithLifecycle()
    val spotifyNow by spotifyViewModel.nowPlaying.collectAsStateWithLifecycle()
    // P3.7-C2: solo lectura para el VU-meter de la entrada en reproducción.
    val playerState by playerViewModel.uiState.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        // P2.6-D: alfa multiplicativa (sin velo sobre el ambiente).
                        Color.Black,
                        Color.Black,
                    ),
                ),
            ),
    ) {
        // P3.7-C29: fondo aurora difuminado (mismo patrón que Biblioteca).
        Image(
            painter = painterResource(R.drawable.bg_aurora_library),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp)
                .align(Alignment.TopCenter)
                .alpha(0.55f),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Transparent,
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.6f),
                            Color.Black,
                        ),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = AuroraSpacing.screenHorizontal, vertical = AuroraSpacing.md),
        ) {
            Text(
                text = stringResource(R.string.nav_hotlist),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            // P3.7-C: separación cabecera→contenido de 24 dp, igual que Biblioteca.
            Spacer(Modifier.height(AuroraSpacing.lg))
            when {
                entries == null || (!catalogLoaded && resolved.isEmpty() && !entries.isNullOrEmpty()) -> {
                    // P3.7-C: carga común Biblioteca/Hotlist (spinner primary).
                    LibraryLoadingIndicator()
                }
                entries.isNullOrEmpty() && spotifyEntries.isNullOrEmpty() -> {
                    // P3.7-C: vacío en la familia común (tarjeta local; el
                    // `EmptyState` global compartido con Buscar queda intacto).
                    LibraryStateCard(
                        icon = Icons.Filled.Favorite,
                        title = stringResource(R.string.hotlist_empty_title),
                        body = stringResource(R.string.hotlist_empty_body),
                    )
                }
                else -> {
                    // P3.7-C14: local arriba; Spotify debajo (cada lista con
                    // su peso si hay ambas; si solo hay Spotify, ocupa todo).
                    Column(modifier = Modifier.weight(1f)) {
                        if (!entries.isNullOrEmpty()) {
                            HotlistList(
                                resolved = resolved,
                                onPlay = { index -> viewModel.playFrom(index) },
                                onRemove = { entryId -> viewModel.remove(entryId) },
                                onMove = { entryId, destination -> viewModel.move(entryId, destination) },
                                currentTrackId = playerState.currentTrack?.id,
                                isPlayingCurrent = playerState.isPlaybackActive,
                                modifier = if (spotifyEntries.isNullOrEmpty()) {
                                    Modifier.fillMaxSize()
                                } else {
                                    Modifier.weight(1f)
                                },
                            )
                        }
                        if (!spotifyEntries.isNullOrEmpty()) {
                            Spacer(Modifier.height(AuroraSpacing.lg))
                            Text(
                                text = stringResource(R.string.hotlist_spotify_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(AuroraSpacing.sm))
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(AuroraSpacing.sm),
                            ) {
                                itemsIndexed(
                                    spotifyEntries.orEmpty(),
                                    key = { _, entry -> entry.entryId },
                                ) { _, entry ->
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        LibraryTrackRow(
                                            title = entry.name,
                                            artist = listOf(entry.artistsText, entry.albumName)
                                                .filter { it.isNotBlank() }
                                                .joinToString(" · "),
                                            duration = LibraryCatalog.formatDuration(entry.durationMs),
                                            artworkUri = entry.imageUrl,
                                            artworkNeutral = true,
                                            isCurrent = spotifyNow.trackUri == entry.uri,
                                            isPlaying = spotifyNow.isActive && !spotifyNow.isPaused,
                                            onClick = { spotifyViewModel.play(entry) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(end = AuroraDimensions.touchTarget),
                                        )
                                        IconButton(
                                            onClick = { spotifyViewModel.remove(entry.entryId) },
                                            modifier = Modifier.align(Alignment.CenterEnd),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = stringResource(R.string.hotlist_spotify_remove_cd),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Lista manual de Hotlist: arrastre por identidad de entrada (patrón de la cola, modelo propio). */
@Composable
private fun HotlistList(
    resolved: List<ResolvedHotlistEntry>,
    onPlay: (Int) -> Unit,
    onRemove: (String) -> Unit,
    onMove: (String, Int) -> Unit,
    currentTrackId: Long? = null,
    isPlayingCurrent: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var draggingIndex by remember { mutableStateOf(-1) }
    var dragOffset by remember { mutableStateOf(0f) }
    var rowHeight by remember { mutableStateOf(1f) }

    // Si la lista cambia (p. ej. reconciliación) durante un gesto, se cancela.
    LaunchedEffect(resolved) {
        if (draggingIndex >= resolved.size) {
            draggingIndex = -1
            dragOffset = 0f
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(AuroraSpacing.sm),
    ) {
        itemsIndexed(resolved, key = { _, entry -> entry.entryId }) { index, entry ->
            val dragging = index == draggingIndex
            val targetIndex = if (draggingIndex >= 0) {
                (draggingIndex + Math.round(dragOffset / rowHeight))
                    .coerceIn(0, resolved.lastIndex)
            } else {
                -1
            }
            val visualOffset = when {
                dragging -> dragOffset
                draggingIndex < targetIndex && index in (draggingIndex + 1)..targetIndex -> -rowHeight
                draggingIndex > targetIndex && index in targetIndex until draggingIndex -> rowHeight
                else -> 0f
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(if (dragging) 1f else 0f)
                    .graphicsLayer {
                        translationY = visualOffset
                        if (dragging) {
                            alpha = 0.95f
                            shadowElevation = 12f
                        }
                    },
            ) {
                // El reserve de extremo derecho aloja el botón eliminar sin
                // tapar la duración; el arrastre es de la fila (pulsación larga).
                LibraryTrackRow(
                    title = entry.track.title,
                    artist = entry.track.artist,
                    duration = LibraryCatalog.formatDuration(entry.track.durationMs),
                    artworkUri = entry.track.albumArtUri,
                    artworkNeutral = true,
                    isCurrent = entry.track.id == currentTrackId,
                    isPlaying = isPlayingCurrent,
                    onClick = { onPlay(index) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = AuroraDimensions.touchTarget)
                        .onGloballyPositioned { coordinates ->
                            if (coordinates.size.height > 0) rowHeight = coordinates.size.height.toFloat()
                        }
                        .pointerInput(entry.entryId) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    draggingIndex = index
                                    dragOffset = 0f
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    dragOffset += amount.y
                                },
                                onDragEnd = {
                                    val destino = (draggingIndex + Math.round(dragOffset / rowHeight))
                                        .coerceIn(0, resolved.lastIndex)
                                    if (draggingIndex in resolved.indices && draggingIndex != destino) {
                                        onMove(entry.entryId, destino)
                                    }
                                    draggingIndex = -1
                                    dragOffset = 0f
                                },
                                onDragCancel = {
                                    draggingIndex = -1
                                    dragOffset = 0f
                                },
                            )
                        }
                        .semantics {
                            customActions = listOf(
                                CustomAccessibilityAction("Mover arriba") {
                                    if (index > 0) onMove(entry.entryId, index - 1)
                                    true
                                },
                                CustomAccessibilityAction("Mover abajo") {
                                    if (index < resolved.lastIndex) onMove(entry.entryId, index + 1)
                                    true
                                },
                            )
                        },
                )
                IconButton(
                    onClick = { onRemove(entry.entryId) },
                    modifier = Modifier.align(Alignment.CenterEnd),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Eliminar de Hotlist",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
