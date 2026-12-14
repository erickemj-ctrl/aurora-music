package com.auroramusic.app.ui.library

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auroramusic.app.R
import com.auroramusic.app.designsystem.AuroraDimensions
import com.auroramusic.app.designsystem.AuroraShapes
import com.auroramusic.app.designsystem.AuroraSpacing
import com.auroramusic.app.designsystem.LocalAuroraExtendedColors
import com.auroramusic.app.domain.library.LibraryCatalog
import com.auroramusic.app.ui.components.AlbumCard
import com.auroramusic.app.ui.components.ArtistCard
import com.auroramusic.app.ui.components.EmptyState
import com.auroramusic.app.ui.components.MusicCarousel
import com.auroramusic.app.ui.components.SectionHeader

/**
 * Pantalla Buscar (Etapa B): destino principal de búsqueda sobre el catálogo
 * real ya cargado.
 *
 * Reutiliza [LibraryViewModel] (scope de actividad): la consulta es **propia**
 * ([LibraryViewModel.searchQuery]) e independiente de la de Biblioteca, y se
 * conserva al cambiar de destino. Los resultados se derivan en memoria de las
 * canciones ya recuperadas ([LibraryCatalog.search] vía el ViewModel), sin
 * consultas nuevas a MediaStore ni una segunda fuente de verdad. Escribir
 * nunca inicia reproducción; tocar un resultado sí, reutilizando
 * [LibraryViewModel.playFrom].
 *
 * Estados (carga, permiso, vacío, error) siguen el patrón de Biblioteca,
 * reutilizando sus textos existentes.
 *
 * Etapa E — resultados agrupados: las canciones coinciden con la consulta y
 * los álbumes/artistas se agrupan **desde ese subconjunto filtrado** con las
 * funciones existentes de [LibraryCatalog] (misma clave id/nombre, sin
 * duplicados de entidad ni contenido ajeno a la consulta). Con la consulta
 * vacía, el subconjunto es el catálogo completo. Seleccionar un álbum o
 * artista lo selecciona en el ViewModel compartido y abre su detalle
 * existente mediante los callbacks autorizados, sin iniciar reproducción.
 *
 * @param onOpenAlbumDetail abre el detalle del álbum seleccionado.
 * @param onOpenArtistDetail abre el detalle del artista seleccionado.
 */
@Composable
fun SearchScreen(
    onOpenAlbumDetail: () -> Unit = {},
    onOpenArtistDetail: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = rememberLibraryViewModel(),
    onSearchFieldBoundsChanged: (Rect?) -> Unit = {},
) {
    // P3.7-C29: consulta pendiente desde Inicio (género/estado de ánimo).
    LaunchedEffect(Unit) {
        val pending = LibraryViewModel.pendingSearchQuery
        if (pending.isNotBlank()) {
            viewModel.onQueryChange(pending)
            LibraryViewModel.pendingSearchQuery = ""
        }
    }
    SearchScreenContent(
        onOpenAlbumDetail = onOpenAlbumDetail,
        onOpenArtistDetail = onOpenArtistDetail,
        modifier = modifier,
        viewModel = viewModel,
        onSearchFieldBoundsChanged = onSearchFieldBoundsChanged,
    )
}

@Composable
private fun SearchScreenContent(
    onOpenAlbumDetail: () -> Unit = {},
    onOpenArtistDetail: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = rememberLibraryViewModel(),
    onSearchFieldBoundsChanged: (Rect?) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val results by viewModel.searchResults.collectAsStateWithLifecycle()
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
                text = stringResource(R.string.nav_search),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(AuroraSpacing.md))
            SearchField(
                query = query,
                onQueryChange = viewModel::onSearchQueryChange,
                onSearchFieldBoundsChanged = onSearchFieldBoundsChanged,
            )
            Spacer(Modifier.height(AuroraSpacing.md))
            when (val current = state) {
                LibraryUiState.Loading -> SearchLoadingState()
                LibraryUiState.PermissionRequired ->
                    LibraryDetailEmpty(note = stringResource(R.string.library_permission_title))
                is LibraryUiState.PermissionDenied ->
                    LibraryDetailEmpty(note = stringResource(R.string.library_denied_title))
                LibraryUiState.Empty ->
                    LibraryDetailEmpty(note = stringResource(R.string.library_no_songs_title))
                is LibraryUiState.Error -> LibraryDetailEmpty(note = current.message)
                is LibraryUiState.Success -> {
                    if (query.isNotEmpty() && results.isEmpty()) {
                        EmptyState(
                            icon = Icons.Filled.Search,
                            title = stringResource(R.string.search_no_results_title),
                            description = stringResource(R.string.search_no_results_body),
                        )
                    } else {
                        // Etapa E: grupos derivados SOLO del subconjunto
                        // filtrado (sin entidad duplicada: misma clave que
                        // la agrupación general del catálogo).
                        val resultAlbums = remember(results) { LibraryCatalog.groupAlbums(results) }
                        val resultArtists = remember(results) { LibraryCatalog.groupArtists(results) }
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            if (results.isNotEmpty()) {
                                item {
                                    SectionHeader(title = stringResource(R.string.library_category_songs))
                                    Spacer(Modifier.height(AuroraSpacing.sm))
                                }
                                itemsIndexed(results, key = { _, track -> track.id }) { index, track ->
                                    LibraryTrackRow(
                                        title = track.title,
                                        artist = track.artist,
                                        duration = LibraryCatalog.formatDuration(track.durationMs),
                                        artworkUri = track.albumArtUri,
                                        onClick = { viewModel.playFrom(results, index) },
                                    )
                                }
                            }
                            if (resultAlbums.isNotEmpty()) {
                                item {
                                    Spacer(Modifier.height(AuroraSpacing.md))
                                    SectionHeader(title = stringResource(R.string.library_category_albums))
                                    Spacer(Modifier.height(AuroraSpacing.sm))
                                }
                                if (resultAlbums.size == 1) {
                                    val album = resultAlbums[0]
                                    item {
                                        AlbumCard(
                                            name = album.name,
                                            artist = album.artist,
                                            artworkUri = album.albumArtUri,
                                            metaText = pluralStringResource(
                                                R.plurals.library_count, album.trackCount, album.trackCount,
                                            ),
                                            onClick = {
                                                viewModel.selectAlbum(album)
                                                onOpenAlbumDetail()
                                            },
                                        )
                                    }
                                } else {
                                    item {
                                        MusicCarousel(
                                            contentPadding = PaddingValues(end = AuroraSpacing.sm),
                                        ) {
                                            items(resultAlbums) { album ->
                                                Box(Modifier.width(searchCarouselItemWidth)) {
                                                    AlbumCard(
                                                        name = album.name,
                                                        artist = album.artist,
                                                        artworkUri = album.albumArtUri,
                                                        metaText = pluralStringResource(
                                                            R.plurals.library_count,
                                                            album.trackCount,
                                                            album.trackCount,
                                                        ),
                                                        onClick = {
                                                            viewModel.selectAlbum(album)
                                                            onOpenAlbumDetail()
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (resultArtists.isNotEmpty()) {
                                item {
                                    Spacer(Modifier.height(AuroraSpacing.md))
                                    SectionHeader(title = stringResource(R.string.library_category_artists))
                                    Spacer(Modifier.height(AuroraSpacing.sm))
                                }
                                if (resultArtists.size == 1) {
                                    val artist = resultArtists[0]
                                    item {
                                        ArtistCard(
                                            name = artist.name,
                                            artworkUri = null,
                                            metaText = pluralStringResource(
                                                R.plurals.library_count, artist.trackCount, artist.trackCount,
                                            ) + " · " + pluralStringResource(
                                                R.plurals.library_count, artist.albumCount, artist.albumCount,
                                            ),
                                            onClick = {
                                                viewModel.selectArtist(artist)
                                                onOpenArtistDetail()
                                            },
                                        )
                                    }
                                } else {
                                    item {
                                        MusicCarousel(
                                            contentPadding = PaddingValues(end = AuroraSpacing.sm),
                                        ) {
                                            items(resultArtists) { artist ->
                                                Box(Modifier.width(searchCarouselItemWidth)) {
                                                    ArtistCard(
                                                        name = artist.name,
                                                        artworkUri = null,
                                                        metaText = pluralStringResource(
                                                            R.plurals.library_count,
                                                            artist.trackCount,
                                                            artist.trackCount,
                                                        ) + " · " + pluralStringResource(
                                                            R.plurals.library_count,
                                                            artist.albumCount,
                                                            artist.albumCount,
                                                        ),
                                                        onClick = {
                                                            viewModel.selectArtist(artist)
                                                            onOpenArtistDetail()
                                                        },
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
    }
}

/** Ancho de elemento del carrusel, derivado del token de portada grande. */
private val searchCarouselItemWidth get() = AuroraDimensions.albumArtSize * 5

/**
 * Campo de búsqueda (mismo lenguaje visual que el de Biblioteca).
 * P2.6-G (C3): reporta sus límites reales en ventana
 * ([androidx.compose.ui.layout.LayoutCoordinates.boundsInWindow]) para
 * que el detector global de gestos no intercepte arrastres iniciados
 * sobre el campo (edición/selección de texto prioritarias).
 */
@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearchFieldBoundsChanged: (Rect?) -> Unit = {},
) {
    DisposableEffect(onSearchFieldBoundsChanged) {
        onDispose { onSearchFieldBoundsChanged(null) }
    }
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coordinates ->
                // Rect en ventana desde APIs estables de LayoutCoordinates.
                onSearchFieldBoundsChanged(
                    Rect(
                        offset = coordinates.localToWindow(Offset.Zero),
                        size = Size(
                            width = coordinates.size.width.toFloat(),
                            height = coordinates.size.height.toFloat(),
                        ),
                    ),
                )
            },
        placeholder = { Text(stringResource(R.string.search_hint)) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.library_search_clear),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        singleLine = true,
        shape = AuroraShapes.large,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = LocalAuroraExtendedColors.current.decorViolet,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        ),
    )
}

@Composable
private fun SearchLoadingState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AuroraSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(AuroraDimensions.iconLg),
            color = LocalAuroraExtendedColors.current.decorViolet,
            strokeWidth = 3.dp,
        )
        Spacer(Modifier.height(AuroraSpacing.sm))
        Text(
            text = stringResource(R.string.library_loading),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

