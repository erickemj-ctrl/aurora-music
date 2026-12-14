package com.auroramusic.app.ui.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auroramusic.app.R
import com.auroramusic.app.designsystem.AuroraSpacing
import com.auroramusic.app.ui.components.AlbumCard

/**
 * Pantalla de listado de ÁLBUMES (FASE 7E).
 *
 * Muestra los álbumes agrupados a partir de los datos reales de MediaStore
 * (vía [LibraryViewModel.albums], derivados de las canciones ya cargadas, sin
 * consultas nuevas). Al pulsar un álbum se selecciona en el ViewModel
 * compartido y se abre la pantalla de detalle.
 *
 * @param onOpenDetail abre el detalle del álbum seleccionado.
 * @onBack vuelve a Biblioteca.
 */
@Composable
fun AlbumsScreen(
    onOpenDetail: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = rememberLibraryViewModel(),
) {
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        LibraryDetailTopBar(title = stringResource(R.string.library_category_albums), onBack = onBack)
        if (albums.isEmpty()) {
            LibraryDetailEmpty(note = stringResource(R.string.library_no_songs_title))
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                itemsIndexed(albums) { _, album ->
                    AlbumCard(
                        name = album.name,
                        artist = album.artist,
                        artworkUri = album.albumArtUri,
                        metaText = pluralStringResource(
                            R.plurals.library_count, album.trackCount, album.trackCount,
                        ),
                        onClick = {
                            viewModel.selectAlbum(album)
                            onOpenDetail()
                        },
                    )
                }
            }
        }
    }
}

// ── Utilidades compartidas de las pantallas de Biblioteca (FASE 7E) ──────────

/** Barra superior de las pantallas de detalle (volver + título). */
@Composable
internal fun LibraryDetailTopBar(title: String, onBack: () -> Unit) {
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
        Spacer(Modifier.width(AuroraSpacing.sm))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Estado vacío sencillo de las pantallas de detalle. */
@Composable
internal fun LibraryDetailEmpty(note: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(AuroraSpacing.xl),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = note,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
