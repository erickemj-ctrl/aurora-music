package com.auroramusic.app.ui.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auroramusic.app.R
import com.auroramusic.app.ui.components.ArtistCard

/**
 * Pantalla de listado de ARTISTAS (FASE 7E).
 *
 * Artistas agrupados desde los datos reales de MediaStore (vía
 * [LibraryViewModel.artist], derivados de las canciones cargadas; la agrupación
 * existente ya evita duplicar por mayúsculas/espacios/metadatos). Sin fotos ni
 * biografías inventadas: solo icono, nombre y recuentos reales.
 *
 * @param onOpenDetail abre el detalle del artista seleccionado.
 * @param onBack vuelve a Biblioteca.
 */
@Composable
fun ArtistsScreen(
    onOpenDetail: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = rememberLibraryViewModel(),
) {
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        LibraryDetailTopBar(title = stringResource(R.string.library_category_artists), onBack = onBack)
        if (artists.isEmpty()) {
            LibraryDetailEmpty(note = stringResource(R.string.library_no_songs_title))
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                itemsIndexed(artists) { _, artist ->
                    ArtistCard(
                        name = artist.name,
                        artworkUri = null,
                        metaText = pluralStringResource(R.plurals.library_count, artist.trackCount, artist.trackCount) +
                            " · " + pluralStringResource(R.plurals.library_count, artist.albumCount, artist.albumCount),
                        onClick = {
                            viewModel.selectArtist(artist)
                            onOpenDetail()
                        },
                    )
                }
            }
        }
    }
}


