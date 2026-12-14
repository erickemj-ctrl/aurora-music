package com.auroramusic.app.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.auroramusic.app.R
import com.auroramusic.app.designsystem.AuroraDimensions
import com.auroramusic.app.designsystem.AuroraShapes
import com.auroramusic.app.designsystem.AuroraSpacing
import com.auroramusic.app.designsystem.AmbientSurface
import com.auroramusic.app.designsystem.AmbientSurfaces
import com.auroramusic.app.designsystem.LocalAuroraExtendedColors
import com.auroramusic.app.domain.library.LibraryCatalog
import com.auroramusic.app.ui.hotlist.HotlistViewModel
import com.auroramusic.app.ui.hotlist.rememberHotlistViewModel
import com.auroramusic.app.ui.player.PlayerViewModel

/**
 * Detalle de un ÁLBUM con sus canciones (FASE 7E).
 *
 * Muestra la carátula, nombre y artista del álbum seleccionado (resuelto desde
 * el [LibraryViewModel] compartido) y sus canciones reales, filtradas por la
 * misma clave de agrupación que [LibraryCatalog.groupAlbums]. Las canciones se
 * reproducen con el flujo existente ([LibraryViewModel.playFrom]); **abrir el
 * detalle NO reproduce** (§7).
 */
@Composable
fun AlbumDetailScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = rememberLibraryViewModel(),
    hotlistViewModel: HotlistViewModel = rememberHotlistViewModel(),
    playerViewModel: PlayerViewModel = hiltViewModel(),
) {
    val album by viewModel.selectedAlbum.collectAsStateWithLifecycle()
    // P3.7-C2: solo lectura para el VU-meter de la fila en reproducción.
    val playerState by playerViewModel.uiState.collectAsStateWithLifecycle()
    val tracks = album?.let { viewModel.tracksForAlbum(it) }.orEmpty()
    // P2.5: ambiente desde la portada del álbum consultado (no la actual).
    AmbientSurface(
        modifier = modifier,
        artworkUri = album?.albumArtUri,
        params = AmbientSurfaces.ALBUM,
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        LibraryDetailTopBar(
            title = album?.name ?: stringResource(R.string.library_category_albums),
            onBack = onBack,
        )
        if (tracks.isEmpty()) {
            // P3.7-C: vacío del detalle en la tarjeta común de estados.
            LibraryDetailEmptyCard(note = stringResource(R.string.library_no_songs_title))
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                item { AlbumDetailHeader(name = album?.name.orEmpty(), artist = album?.artist.orEmpty(), artUri = album?.albumArtUri, trackCount = tracks.size) }
                itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
                    Box {
                        LibraryTrackRow(
                            title = track.title,
                            artist = track.artist,
                            duration = LibraryCatalog.formatDuration(track.durationMs),
                            artworkUri = track.albumArtUri,
                            artworkNeutral = true,
                            isCurrent = track.id == playerState.currentTrack?.id,
                            isPlaying = playerState.isPlaybackActive,
                            modifier = Modifier.padding(end = AuroraDimensions.touchTarget),
                            onClick = { viewModel.playFrom(tracks, index) },
                        )
                        IconButton(
                            onClick = { hotlistViewModel.add(track.id) },
                            modifier = Modifier.align(Alignment.CenterEnd),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlaylistAdd,
                                contentDescription = "Añadir a Hotlist",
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

/** Cabecera del álbum: carátula + nombre + artista + recuento. */
@Composable
private fun AlbumDetailHeader(name: String, artist: String, artUri: String?, trackCount: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AuroraSpacing.md, vertical = AuroraSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // P3.7-C: artwork neutro local (56 dp, radio medium), sin degradado.
        LibraryNeutralArtwork(
            artworkUri = artUri,
            size = AuroraDimensions.albumArtSize,
            shape = AuroraShapes.medium,
            fallbackIcon = Icons.Filled.MusicNote,
            iconSize = AuroraDimensions.iconLg,
        )
        Spacer(Modifier.width(AuroraSpacing.md))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = pluralStringResource(R.plurals.library_count, trackCount, trackCount),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
