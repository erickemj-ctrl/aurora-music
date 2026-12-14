package com.auroramusic.app.ui.spotify

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.auroramusic.app.R
import com.auroramusic.app.data.spotify.SpotifyOpenedList
import com.auroramusic.app.data.spotify.SpotifyPlaylist
import com.auroramusic.app.data.spotify.SpotifyTrackItem
import com.auroramusic.app.designsystem.AuroraDimensions
import com.auroramusic.app.designsystem.AuroraShapes
import com.auroramusic.app.designsystem.AuroraSpacing
import com.auroramusic.app.designsystem.LocalAuroraExtendedColors
import com.auroramusic.app.ui.library.LibraryLoadingIndicator
import com.auroramusic.app.ui.library.LibraryStateCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Intent del login de Spotify en el navegador del sistema (PKCE). */
internal fun spotifyLoginIntent(url: String): Intent =
    Intent(Intent.ACTION_VIEW, Uri.parse(url))

/**
 * Pantalla «Tu biblioteca de Spotify» (P3.7-C10).
 *
 * - Sin sesión: tarjeta para conectar (el login ocurre en el navegador;
 *   Aurora nunca ve la contraseña).
 * - Índice: canciones guardadas + playlists del usuario (metadatos de la
 *   Web API; las portadas se cargan por HTTPS con Coil).
 * - Detalle: temas con emparejamiento local — si el archivo está en el
 *   teléfono suena **en Aurora** (motor local); si no, suena vía
 *   **App Remote** (`SpotifyRemoteController`) sin salir de Aurora.
 *   El audio de Spotify nunca se reproduce embebido en Aurora.
 *
 * @param embedded `true` al incrustarse en la Biblioteca de Aurora
 *   (P3.7-C11e): sin barra propia ni status-bars padding; la flecha solo
 *   aparece en detalle (vuelve al índice con `closeOpened`).
 */
@Composable
fun SpotifyLibraryScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    embedded: Boolean = false,
    viewModel: SpotifyViewModel = hiltViewModel(),
    spotifyHotlistViewModel: SpotifyHotlistViewModel = hiltViewModel(),
) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val opened by viewModel.opened.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val playlistAction by viewModel.playlistAction.collectAsStateWithLifecycle()
    val httpStatus by viewModel.httpStatus.collectAsStateWithLifecycle()
    val errorDetail by viewModel.errorDetail.collectAsStateWithLifecycle()
    // P3.7-C14: corazones de Hotlist de Spotify (relleno si está).
    val spotifyHotlistEntries by spotifyHotlistViewModel.entries.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(session?.displayName) {
        if (session != null && opened == null) {
            viewModel.loadPlaylists()
        }
    }
    LaunchedEffect(message) {
        if (message != null) {
            delay(4_000)
            viewModel.consumeMessage()
        }
    }

    // P3.7-C29: fondo aurora difuminado (solo si NO está embebida; cuando
    // está embebida en Biblioteca, el fondo ya lo pone la pantalla principal).
    if (!embedded) {
        Box(modifier = modifier.fillMaxSize()) {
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
        }
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (embedded) {
                    Modifier.padding(vertical = AuroraSpacing.sm)
                } else {
                    Modifier
                        .statusBarsPadding()
                        .padding(
                            horizontal = AuroraSpacing.screenHorizontal,
                            vertical = AuroraSpacing.md,
                        )
                },
            ),
    ) {
        // Encrustado en Biblioteca: la cabecera es la de Aurora; aquí solo
        // se muestra la flecha en detalle (vuelve al índice de Spotify).
        if (!embedded || opened != null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { if (embedded) viewModel.closeOpened() else onBack() },
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.player_back_cd),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = stringResource(R.string.spotify_library_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        }
        message?.let { current ->
            Text(
                // P3.7-C10b: con status HTTP, se muestra el código real.
                // P3.7-C10c: sin respuesta HTTP, se muestra el detalle del fallo.
                text = if (current == SpotifyMessage.GENERIC_ERROR && httpStatus != null) {
                    stringResource(R.string.spotify_http_error, httpStatus!!)
                } else if (current == SpotifyMessage.GENERIC_ERROR && errorDetail != null) {
                    stringResource(R.string.spotify_error_detail, errorDetail!!)
                } else {
                    stringResource(current.messageRes())
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(vertical = AuroraSpacing.sm),
            )
        }
        Spacer(Modifier.height(AuroraSpacing.sm))

        val currentSession = session
        val currentOpened = opened
        when {
            currentSession == null -> LibraryStateCard(
                icon = Icons.Filled.MusicNote,
                title = stringResource(R.string.spotify_connect_card_title),
                body = stringResource(R.string.spotify_connect_body),
                actions = {
                    val configured by viewModel.isConfigured.collectAsStateWithLifecycle()
                    if (configured) {
                        TextButton(onClick = {
                            scope.launch {
                                val url = viewModel.createLoginUrl()
                                if (url != null) {
                                    context.startActivity(spotifyLoginIntent(url))
                                }
                            }
                        }) {
                            Text(stringResource(R.string.spotify_connect))
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.spotify_not_configured),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
            currentOpened != null -> SpotifyDetailList(
                opened = currentOpened,
                onPlayLocal = viewModel::playLocal,
                onPlayRemoteTrack = viewModel::playRemoteTrack,
                onPlayRemotePlaylist = viewModel::playRemotePlaylist,
                spotifyEntries = spotifyHotlistEntries.orEmpty(),
                onToggleHotlist = spotifyHotlistViewModel::toggle,
                onQueueNext = viewModel::addNextToQueue,
                onAddToPlaylist = { viewModel.openPlaylistDialog(it) },
            )
            else -> {
                // P3.7-C13: buscador + tarjetas de categoría (Canciones /
                // Álbumes / Artistas / Playlists) sobre el índice.
                val savedTracksTitle = stringResource(R.string.spotify_saved_tracks)
                val category by viewModel.category.collectAsStateWithLifecycle()
                val albums by viewModel.albums.collectAsStateWithLifecycle()
                val artists by viewModel.artists.collectAsStateWithLifecycle()
                val artistAlbumsTitle by viewModel.artistAlbumsTitle.collectAsStateWithLifecycle()
                val artistAlbums by viewModel.artistAlbums.collectAsStateWithLifecycle()
                val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
                var query by remember { mutableStateOf("") }
                LaunchedEffect(query) {
                    delay(600)
                    viewModel.loadSearch(query)
                }
                Column(modifier = Modifier.fillMaxSize()) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.spotify_search_hint)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        trailingIcon = {
                            if (query.isNotBlank()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.spotify_search_clear_cd),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        },
                    )
                    Spacer(Modifier.height(AuroraSpacing.sm))
                    SpotifyCategoryCards(
                        category = category,
                        // P3.7-C25: carátula representativa y conteo cuando la
                        // lista ya está cargada (sin llamadas nuevas).
                        playlistsImageUrl = playlists.firstOrNull { it.imageUrl != null }?.imageUrl,
                        playlistsCount = playlists.size.takeIf { it > 0 },
                        albumsImageUrl = albums.firstOrNull { it.imageUrl != null }?.imageUrl,
                        albumsCount = albums.size.takeIf { it > 0 },
                        artistsImageUrl = artists.firstOrNull { it.imageUrl != null }?.imageUrl,
                        artistsCount = artists.size.takeIf { it > 0 },
                        onSongs = { viewModel.openSavedTracks(savedTracksTitle) },
                        onAlbums = { viewModel.selectCategory(SpotifyCategory.ALBUMS) },
                        onArtists = { viewModel.selectCategory(SpotifyCategory.ARTISTS) },
                        onPlaylists = { viewModel.selectCategory(SpotifyCategory.PLAYLISTS) },
                    )
                    Spacer(Modifier.height(AuroraSpacing.sm))
                    Box(modifier = Modifier.weight(1f)) {
                        when {
                            query.isNotBlank() -> {
                                val results = searchResults
                                if (results == null) {
                                    LibraryLoadingIndicator()
                                } else if (
                                    results.tracks.isEmpty() &&
                                    results.albums.isEmpty() &&
                                    results.artists.isEmpty()
                                ) {
                                    Text(
                                        text = stringResource(R.string.spotify_search_empty),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = AuroraSpacing.md),
                                    )
                                } else {
                                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                                        if (results.tracks.isNotEmpty()) {
                                            item {
                                                SpotifySectionTitle(R.string.spotify_cat_songs)
                                            }
                                            items(results.tracks, key = { "t-" + it.id }) { item ->
                                                SpotifyTrackRow(
                                                    item = item,
                                                    hasLocalMatch = false,
                                                    onPlayLocal = {},
                                                    onPlayRemote = { viewModel.playRemoteTrack(item) },
                                                    isInHotlist = spotifyHotlistEntries.orEmpty()
                                                        .any { it.spotifyId == item.id },
                                                    onToggleHotlist = {
                                                        spotifyHotlistViewModel.toggle(item)
                                                    },
                                                    onQueueNext = { viewModel.addNextToQueue(item) },
                                                    onAddToPlaylist = { viewModel.openPlaylistDialog(item) },
                                                )
                                            }
                                        }
                                        if (results.albums.isNotEmpty()) {
                                            item {
                                                SpotifySectionTitle(R.string.spotify_cat_albums)
                                            }
                                            items(results.albums, key = { "a-" + it.id }) { album ->
                                                SpotifyListRow(
                                                    title = album.name,
                                                    subtitle = album.artistName.ifBlank { null },
                                                    imageUrl = album.imageUrl,
                                                    fallbackIcon = Icons.Filled.Album,
                                                    onClick = {
                                                        query = ""
                                                        viewModel.openAlbum(album)
                                                    },
                                                )
                                            }
                                        }
                                        if (results.artists.isNotEmpty()) {
                                            item {
                                                SpotifySectionTitle(R.string.spotify_cat_artists)
                                            }
                                            items(results.artists, key = { "ar-" + it.id }) { artist ->
                                                SpotifyListRow(
                                                    title = artist.name,
                                                    subtitle = null,
                                                    imageUrl = artist.imageUrl,
                                                    fallbackIcon = Icons.Filled.Person,
                                                    onClick = {
                                                        query = ""
                                                        viewModel.selectCategory(SpotifyCategory.ARTISTS)
                                                        viewModel.openArtistAlbums(artist)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            category == SpotifyCategory.ALBUMS -> {
                                if (loading && albums.isEmpty()) {
                                    LibraryLoadingIndicator()
                                } else if (albums.isEmpty()) {
                                    SpotifyEmptyText(R.string.spotify_no_albums)
                                } else {
                                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                                        items(albums, key = { it.id }) { album ->
                                            SpotifyListRow(
                                                title = album.name,
                                                subtitle = listOf(
                                                    album.artistName,
                                                    pluralStringResource(
                                                        R.plurals.library_count,
                                                        album.trackCount,
                                                        album.trackCount,
                                                    ),
                                                ).filter { it.isNotBlank() }.joinToString(" · "),
                                                imageUrl = album.imageUrl,
                                                fallbackIcon = Icons.Filled.Album,
                                                onClick = { viewModel.openAlbum(album) },
                                            )
                                        }
                                    }
                                }
                            }
                            category == SpotifyCategory.ARTISTS -> {
                                val openedArtist = artistAlbumsTitle
                                if (openedArtist != null) {
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            IconButton(onClick = { viewModel.closeArtistAlbums() }) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                    contentDescription = stringResource(R.string.player_back_cd),
                                                    tint = MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                            Text(
                                                text = openedArtist,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        if (loading && artistAlbums.isEmpty()) {
                                            LibraryLoadingIndicator()
                                        } else if (artistAlbums.isEmpty()) {
                                            SpotifyEmptyText(R.string.spotify_no_artist_albums)
                                        } else {
                                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                                items(artistAlbums, key = { it.id }) { album ->
                                                    SpotifyListRow(
                                                        title = album.name,
                                                        subtitle = album.artistName.ifBlank { null },
                                                        imageUrl = album.imageUrl,
                                                        fallbackIcon = Icons.Filled.Album,
                                                        onClick = { viewModel.openAlbum(album) },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else if (loading && artists.isEmpty()) {
                                    LibraryLoadingIndicator()
                                } else if (artists.isEmpty()) {
                                    SpotifyEmptyText(R.string.spotify_no_artists)
                                } else {
                                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                                        items(artists, key = { it.id }) { artist ->
                                            SpotifyListRow(
                                                title = artist.name,
                                                subtitle = null,
                                                imageUrl = artist.imageUrl,
                                                fallbackIcon = Icons.Filled.Person,
                                                onClick = { viewModel.openArtistAlbums(artist) },
                                            )
                                        }
                                    }
                                }
                            }
                            else -> {
                                if (loading && playlists.isEmpty()) {
                                    LibraryLoadingIndicator()
                                } else {
                                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                                        item {
                                            SpotifyListRow(
                                                title = savedTracksTitle,
                                                subtitle = null,
                                                imageUrl = null,
                                                fallbackIcon = Icons.Filled.LibraryMusic,
                                                onClick = {
                                                    viewModel.openSavedTracks(savedTracksTitle)
                                                },
                                            )
                                        }
                                        if (!loading && playlists.isEmpty()) {
                                            item {
                                                SpotifyEmptyText(R.string.spotify_no_playlists)
                                            }
                                        }
                                        items(playlists, key = { it.id }) { playlist ->
                                            SpotifyListRow(
                                                title = playlist.name,
                                                subtitle = pluralStringResource(
                                                    R.plurals.library_count,
                                                    playlist.trackCount,
                                                    playlist.trackCount,
                                                ),
                                                imageUrl = playlist.imageUrl,
                                                fallbackIcon = Icons.Filled.MusicNote,
                                                onClick = { viewModel.openPlaylist(playlist) },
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
    // P3.7-C28: diálogo de playlist (crear/añadir).
    playlistAction?.let { action ->
        SpotifyPlaylistDialog(
            action = action,
            playlists = playlists,
            onAddToPlaylist = { viewModel.addToPlaylist(it, action.item) },
            onCreateAndAdd = { viewModel.createPlaylistAndAdd(it, action.item) },
            onDismiss = { viewModel.closePlaylistDialog() },
        )
    }
}

/**
 * Tarjetas de categoría del índice de Spotify (P3.7-C13 → P3.7-C25).
 *
 * P3.7-C25: rejilla 2×2 con el mismo patrón que las secciones de la
 * Biblioteca local (tarjeta Surface, bloque de artwork de 48 dp, etiqueta
 * y conteo). La carátula representativa y el conteo aparecen cuando la
 * lista ya está cargada; si no, se ve el icono sobre la tarjeta, sin
 * llamadas nuevas. «Canciones» no tiene conteo en el índice (las guardadas
 * solo se cargan al abrirlas), así que allí manda el icono.
 */
@Composable
private fun SpotifyCategoryCards(
    category: SpotifyCategory,
    playlistsImageUrl: String?,
    playlistsCount: Int?,
    albumsImageUrl: String?,
    albumsCount: Int?,
    artistsImageUrl: String?,
    artistsCount: Int?,
    onSongs: () -> Unit,
    onAlbums: () -> Unit,
    onArtists: () -> Unit,
    onPlaylists: () -> Unit,
) {
    // P3.7-C29: 4 tiles compactos en fila (icono + nombre + badge),
    // mismo estilo que la Biblioteca local.
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SpotifyCategoryTile(
            icon = Icons.Filled.LibraryMusic,
            labelRes = R.string.spotify_cat_songs,
            count = null,
            selected = false,
            modifier = Modifier.weight(1f),
            onClick = onSongs,
        )
        SpotifyCategoryTile(
            icon = Icons.Filled.Album,
            labelRes = R.string.spotify_cat_albums,
            count = albumsCount,
            selected = category == SpotifyCategory.ALBUMS,
            modifier = Modifier.weight(1f),
            onClick = onAlbums,
        )
        SpotifyCategoryTile(
            icon = Icons.Filled.Person,
            labelRes = R.string.spotify_cat_artists,
            count = artistsCount,
            selected = category == SpotifyCategory.ARTISTS,
            modifier = Modifier.weight(1f),
            onClick = onArtists,
        )
        SpotifyCategoryTile(
            icon = Icons.AutoMirrored.Filled.QueueMusic,
            labelRes = R.string.spotify_cat_playlists,
            count = playlistsCount,
            selected = category == SpotifyCategory.PLAYLISTS,
            modifier = Modifier.weight(1f),
            onClick = onPlaylists,
        )
    }
}

/**
 * Tile compacto de categoría (P3.7-C29): icono arriba, nombre abajo,
 * badge numérico en la esquina. Mismo estilo que la Biblioteca local.
 */
@Composable
private fun SpotifyCategoryTile(
    icon: ImageVector,
    labelRes: Int,
    count: Int?,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val label = stringResource(labelRes)
    Box(
        modifier = modifier.clickable(onClickLabel = label, onClick = onClick),
    ) {
        Surface(
            shape = AuroraShapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = if (selected) 2.dp else AuroraDimensions.dividerThickness,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .padding(AuroraSpacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = LocalAuroraExtendedColors.current.decorViolet,
                    modifier = Modifier.size(36.dp),
                )
                Spacer(Modifier.height(AuroraSpacing.xs))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
        // Badge numérico (solo si hay conteo).
        if (count != null && count > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(LocalAuroraExtendedColors.current.decorViolet),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun SpotifySectionTitle(titleRes: Int) {
    Text(
        text = stringResource(titleRes),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = AuroraSpacing.md, bottom = AuroraSpacing.xs),
    )
}

@Composable
private fun SpotifyEmptyText(textRes: Int) {
    Text(
        text = stringResource(textRes),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = AuroraSpacing.md),
    )
}

@Composable
private fun SpotifyListRow(
    title: String,
    subtitle: String?,
    imageUrl: String?,
    fallbackIcon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = title, onClick = onClick)
            .padding(vertical = AuroraSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SpotifyArtworkThumb(imageUrl = imageUrl, fallbackIcon = fallbackIcon)
        Spacer(Modifier.width(AuroraSpacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            imageVector = Icons.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(AuroraDimensions.iconMd),
        )
    }
}

@Composable
private fun SpotifyDetailList(
    opened: SpotifyOpenedList,
    onPlayLocal: (String) -> Unit,
    onPlayRemoteTrack: (SpotifyTrackItem) -> Unit,
    onPlayRemotePlaylist: (String) -> Unit,
    spotifyEntries: List<com.auroramusic.app.data.spotify.SpotifyHotlistEntry> = emptyList(),
    onToggleHotlist: (SpotifyTrackItem) -> Unit = {},
    onQueueNext: (SpotifyTrackItem) -> Unit = {},
    onAddToPlaylist: (SpotifyTrackItem) -> Unit = {},
) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Column(modifier = Modifier.padding(bottom = AuroraSpacing.sm)) {
                Text(
                    text = opened.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = pluralStringResource(
                        R.plurals.library_count,
                        opened.items.size,
                        opened.items.size,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (opened.contextUri != null) {
                    TextButton(onClick = { onPlayRemotePlaylist(opened.contextUri) }) {
                        Icon(
                            imageVector = Icons.Filled.Smartphone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(AuroraDimensions.iconSm),
                        )
                        Spacer(Modifier.width(AuroraSpacing.sm))
                        Text(stringResource(R.string.spotify_play_playlist_remote))
                    }
                }
            }
        }
        items(opened.items, key = { it.id }) { item ->
            SpotifyTrackRow(
                item = item,
                hasLocalMatch = item.id in opened.matchedLocalIds,
                onPlayLocal = { onPlayLocal(item.id) },
                onPlayRemote = { onPlayRemoteTrack(item) },
                isInHotlist = spotifyEntries.any { it.spotifyId == item.id },
                onToggleHotlist = { onToggleHotlist(item) },
                onQueueNext = { onQueueNext(item) },
                onAddToPlaylist = { onAddToPlaylist(item) },
            )
        }
    }
}

@Composable
private fun SpotifyTrackRow(
    item: SpotifyTrackItem,
    hasLocalMatch: Boolean,
    onPlayLocal: () -> Unit,
    onPlayRemote: () -> Unit,
    isInHotlist: Boolean = false,
    onToggleHotlist: () -> Unit = {},
    onQueueNext: () -> Unit = {},
    onAddToPlaylist: () -> Unit = {},
) {
    // P3.7-C20: menú contextual al mantener pulsada la fila.
    var menuOpen by remember { mutableStateOf(false) }
    Box {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClickLabel = item.name,
                onClick = {
                    // P3.7-C11: sin match suena vía App Remote sin salir de
                    // Aurora (nunca Intent a open.spotify.com).
                    if (hasLocalMatch) onPlayLocal() else onPlayRemote()
                },
                onLongClick = { menuOpen = true },
            )
            .padding(vertical = AuroraSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SpotifyArtworkThumb(imageUrl = item.imageUrl, fallbackIcon = Icons.Filled.MusicNote)
        Spacer(Modifier.width(AuroraSpacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = listOf(item.artistsText, item.albumName)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        // P3.7-C14: corazón de Hotlist de Spotify (alternar aparición).
        // P3.7-C19: con micro-feedback háptico al alternar.
        val rowHaptic = LocalHapticFeedback.current
        IconButton(
            onClick = {
                rowHaptic.performHapticFeedback(
                    HapticFeedbackType.Confirm,
                )
                onToggleHotlist()
            },
        ) {
            Icon(
                imageVector = if (isInHotlist) {
                    Icons.Filled.Favorite
                } else {
                    Icons.Outlined.FavoriteBorder
                },
                contentDescription = stringResource(
                    if (isInHotlist) R.string.player_favorite_remove
                    else R.string.player_favorite_add,
                ),
                tint = if (isInHotlist) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(AuroraDimensions.iconMd),
            )
        }
        if (hasLocalMatch) {
            IconButton(onClick = onPlayLocal) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.spotify_play_local_cd),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(AuroraDimensions.iconMd),
                )
            }
        } else {
            IconButton(onClick = onPlayRemote) {
                Icon(
                    imageVector = Icons.Filled.Smartphone,
                    contentDescription = stringResource(R.string.spotify_play_remote_cd),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(AuroraDimensions.iconMd),
                )
            }
        }
    }
    DropdownMenu(
        expanded = menuOpen,
        onDismissRequest = { menuOpen = false },
    ) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.spotify_menu_play)) },
            onClick = {
                menuOpen = false
                if (hasLocalMatch) onPlayLocal() else onPlayRemote()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.spotify_menu_queue_next)) },
            onClick = {
                menuOpen = false
                onQueueNext()
            },
        )
        DropdownMenuItem(
            text = {
                Text(
                    stringResource(
                        if (isInHotlist) R.string.player_favorite_remove
                        else R.string.player_favorite_add,
                    ),
                )
            },
            onClick = {
                menuOpen = false
                onToggleHotlist()
            },
        )
        // P3.7-C28: añadir a playlist de Spotify.
        DropdownMenuItem(
            text = { Text(stringResource(R.string.spotify_menu_add_to_playlist)) },
            onClick = {
                menuOpen = false
                onAddToPlaylist()
            },
        )
    }
    }
}

/** Miniatura 48 dp: imagen HTTPS si existe; si no, solo el icono (sin recuadro). */
@Composable
internal fun SpotifyArtworkThumb(
    imageUrl: String?,
    fallbackIcon: androidx.compose.ui.graphics.vector.ImageVector,
) {
    Box(
        modifier = Modifier
            .size(AuroraDimensions.albumArtSmall)
            .clip(AuroraShapes.small),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = fallbackIcon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(AuroraDimensions.iconMd),
        )
        if (imageUrl != null) {
            AsyncImage(
                model = imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

internal fun SpotifyMessage.messageRes(): Int = when (this) {
    SpotifyMessage.NOT_INSTALLED -> R.string.spotify_not_installed
    SpotifyMessage.REMOTE_NOT_CONNECTED -> R.string.spotify_remote_not_connected
    SpotifyMessage.PREMIUM_REQUIRED -> R.string.spotify_premium_required
    SpotifyMessage.GENERIC_ERROR -> R.string.spotify_generic_error
    SpotifyMessage.PLAYLIST_UNAVAILABLE -> R.string.spotify_playlist_unavailable
    SpotifyMessage.ACCOUNT_NOT_REGISTERED -> R.string.spotify_account_not_registered
    SpotifyMessage.PLAYLIST_CREATED -> R.string.spotify_playlist_created
    SpotifyMessage.PLAYLIST_ADDED -> R.string.spotify_playlist_added
    SpotifyMessage.PLAYLIST_ERROR -> R.string.spotify_playlist_error
}

// ── P3.7-C28: diálogo de playlist ────────────────────────────────────────────

/**
 * Diálogo para añadir un tema a una playlist de Spotify existente o crear
 * una nueva. Muestra la lista de playlists del usuario y un campo para
 * nombre de playlist nueva.
 */
@Composable
internal fun SpotifyPlaylistDialog(
    action: com.auroramusic.app.ui.spotify.SpotifyPlaylistAction,
    playlists: List<SpotifyPlaylist>,
    onAddToPlaylist: (String) -> Unit,
    onCreateAndAdd: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by remember { mutableStateOf("") }
    var showCreate by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.spotify_playlist_dialog_title)) },
        text = {
            Column {
                if (showCreate) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.spotify_playlist_dialog_name_hint)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(AuroraSpacing.xs),
                    ) {
                        items(playlists, key = { it.id }) { playlist ->
                            Text(
                                text = playlist.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onAddToPlaylist(playlist.id) }
                                    .padding(vertical = AuroraSpacing.sm),
                            )
                        }
                    }
                    Spacer(Modifier.height(AuroraSpacing.sm))
                    TextButton(onClick = { showCreate = true }) {
                        Text(stringResource(R.string.spotify_playlist_dialog_create))
                    }
                }
            }
        },
        confirmButton = {
            if (showCreate) {
                TextButton(
                    onClick = { onCreateAndAdd(newName.trim()) },
                    enabled = newName.isNotBlank(),
                ) {
                    Text(stringResource(R.string.spotify_playlist_dialog_confirm))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.spotify_playlist_dialog_cancel))
            }
        },
    )
}
