package com.auroramusic.app.ui.player

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.DragHandle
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auroramusic.app.R
import com.auroramusic.app.designsystem.AmbientCurrentSurface
import com.auroramusic.app.designsystem.AmbientSurfaces
import com.auroramusic.app.designsystem.AuroraDimensions
import com.auroramusic.app.designsystem.AuroraSpacing
import com.auroramusic.app.domain.library.LibraryCatalog
import com.auroramusic.app.player.PlaybackUiState
import com.auroramusic.app.ui.components.QueueTrackRow

/**
 * Vista de cola de reproducción (FASE 4B).
 *
 * Se abre desde el botón de cola de la pantalla Reproductor (destino
 * `AuroraDestinations.QUEUE`, de pila: «atrás» vuelve al Reproductor sin
 * tocar la reproducción, que continúa porque el estado vive en el singleton
 * [com.auroramusic.app.player.PlayerManager]).
 *
 * Contenido: cabecera con **conteo** de pistas, y lista con carátula,
 * título, artista, álbum, duración, **indicador de pista actual** (fondo
 * destacado + «Reproduciendo ahora») y **selección para reproducir** (cada
 * fila arranca la reproducción desde ese índice).
 *
 * @param onBack vuelve al Reproductor (pila de navegación).
 * @param onOpenPlayer abre el reproductor completo (toque o «Swipe Up» del mini reproductor).
 * @param viewModel ViewModel inyectado por Hilt (misma fuente de verdad).
 */
@Composable
fun QueueScreen(
    onBack: () -> Unit,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlayerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Selección (FASE 7D-2B.3): estado LOCAL de UI, identificado por entryId,
    // independiente de la pista en reproducción (currentIndex) y del motor.
    var selectedEntryId by remember { mutableStateOf<Long?>(null) }

    // Limpieza: si la entrada seleccionada desaparece de la cola o la cola se
    // vacía, la selección se reinicia (§6.4 / §6.5). Al reordenar se conserva
    // porque se identifica por entryId, no por índice (§6.6).
    LaunchedEffect(state.queue) {
        if (selectedEntryId != null && state.queue.none { it.entryId == selectedEntryId }) {
            selectedEntryId = null
        }
    }

    AmbientCurrentSurface(modifier = modifier, params = AmbientSurfaces.QUEUE) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        QueueTopBar(onBack = onBack, count = state.queue.size)
        if (!state.hasQueue) {
            PlayerEmptyState(modifier = Modifier.weight(1f))
        } else {
            QueueList(
                state = state,
                selectedEntryId = selectedEntryId,
                onSelect = { selectedEntryId = it },
                onPlayEntry = { entryId ->
                    // Botón de reproducción (§7): resolver el índice desde el
                    // entryId en el estado MÁS reciente (nunca índices capturados
                    // durante la composición) y ejecutar la acción existente.
                    // P3.7-C8: si la entrada ya es la pista actual, el control
                    // alterna pausa/reanudar en vez de reiniciarla.
                    val latest = viewModel.uiState.value
                    val idx = latest.queue.indexOfFirst { it.entryId == entryId }
                    if (idx >= 0) {
                        if (idx == latest.currentIndex) {
                            viewModel.togglePlayPause()
                        } else {
                            viewModel.playFromIndex(idx)
                        }
                    }
                },
                onMoveEntry = viewModel::moveQueueEntry,
                modifier = Modifier.weight(1f),
            )
        }
        // Mini reproductor (FASE 7D-2B.2.8): reutiliza NowPlayingBar al pie de
        // la cola, sin duplicar estado ni lógica. QueueList conserva weight(1f),
        // de modo que la barra reserva su altura real y no solapa la última
        // canción. Consume el estado y las acciones existentes del ViewModel; el
        // gesto «Swipe Up» vive en el propio NowPlayingBar (todas las pantallas).
        NowPlayingBar(
            state = state,
            onOpenPlayer = onOpenPlayer,
            onTogglePlayPause = viewModel::togglePlayPause,
            onNext = viewModel::next,
            modifier = Modifier.padding(bottom = AuroraSpacing.sm),
        )
    }
    }
}

// ── Cabecera con conteo ─────────────────────────────────────────────────────

@Composable
private fun QueueTopBar(onBack: () -> Unit, count: Int) {
    Column(modifier = Modifier.fillMaxWidth()) {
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
            Icon(
                imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(AuroraDimensions.iconMd),
            )
            Spacer(modifier = Modifier.width(AuroraSpacing.sm))
            Text(
                text = stringResource(R.string.player_queue),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = pluralStringResource(R.plurals.queue_count, count, count),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(
                horizontal = AuroraSpacing.screenHorizontal,
                vertical = AuroraSpacing.xs,
            ),
        )
    }
}

// ── Lista de la cola ────────────────────────────────────────────────────────

@Composable
private fun QueueList(
    state: PlaybackUiState,
    selectedEntryId: Long?,
    onSelect: (Long) -> Unit,
    onPlayEntry: (Long) -> Unit,
    onMoveEntry: (Long, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Reordenamiento táctil (FASE 7D-2B.2.7): mantener pulsado y arrastrar.
    // Solo hay desplazamiento VISUAL durante el gesto; el nuevo orden se
    // muestra cuando el motor confirma la operación (sin estados ficticios).
    var draggingIndex by remember { mutableStateOf(-1) }
    var dragOffset by remember { mutableStateOf(0f) }
    var rowHeight by remember { mutableStateOf(1f) }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = AuroraSpacing.screenHorizontal,
            end = AuroraSpacing.screenHorizontal,
            top = AuroraSpacing.xs,
            bottom = AuroraSpacing.lg,
        ),
        verticalArrangement = Arrangement.spacedBy(AuroraSpacing.sm),
    ) {
        itemsIndexed(
            state.queue,
            key = { _, entry -> entry.entryId },
        ) { index, entry ->
            val dragging = index == draggingIndex
            val targetIndex = if (draggingIndex >= 0) {
                (draggingIndex + Math.round(dragOffset / rowHeight))
                    .coerceIn(0, state.queue.lastIndex)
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
                QueueTrackRow(
                    title = entry.track.title,
                    artist = entry.track.artist,
                    artworkUri = entry.track.albumArtUri,
                    isCurrent = index == state.currentIndex,
                    isSelected = entry.entryId == selectedEntryId,
                    isPlaying = state.isPlaybackActive,
                    onSelect = { onSelect(entry.entryId) },
                    onPlayClick = { onPlayEntry(entry.entryId) },
                    modifier = Modifier
                        .fillMaxWidth()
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
                                        .coerceIn(0, state.queue.lastIndex)
                                    if (draggingIndex in state.queue.indices && draggingIndex != destino) {
                                        onMoveEntry(entry.entryId, destino)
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
                            // Alternativa accesible al gesto de arrastre.
                            customActions = listOf(
                                CustomAccessibilityAction("Mover arriba") {
                                    if (index > 0) onMoveEntry(entry.entryId, index - 1)
                                    true
                                },
                                CustomAccessibilityAction("Mover abajo") {
                                    if (index < state.queue.lastIndex) onMoveEntry(entry.entryId, index + 1)
                                    true
                                },
                            )
                        },
                )
            }
        }
    }
}
