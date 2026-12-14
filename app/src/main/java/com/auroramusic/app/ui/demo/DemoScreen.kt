package com.auroramusic.app.ui.demo

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auroramusic.app.R
import com.auroramusic.app.designsystem.AuroraDimensions
import com.auroramusic.app.designsystem.AuroraPalette
import com.auroramusic.app.designsystem.AuroraShapes
import com.auroramusic.app.designsystem.AuroraSpacing
import com.auroramusic.app.designsystem.AuroraTheme
import com.auroramusic.app.designsystem.AuroraThemeVariant
import com.auroramusic.app.designsystem.LocalAuroraExtendedColors
import com.auroramusic.app.designsystem.LocalAuroraThemeDescriptor
import com.auroramusic.app.designsystem.rememberAmbientPalette
import com.auroramusic.app.designsystem.rememberAmbientProvider
import com.auroramusic.app.domain.library.Album
import com.auroramusic.app.domain.library.Artist
import com.auroramusic.app.domain.theme.ThemeMode
import com.auroramusic.app.domain.library.Track
import coil.compose.AsyncImage
import com.auroramusic.app.ui.components.ArtworkImage
import com.auroramusic.app.ui.components.MusicCarousel
import com.auroramusic.app.ui.components.SectionHeader
import com.auroramusic.app.ui.library.LibraryUiState
import com.auroramusic.app.ui.library.LibraryViewModel
import com.auroramusic.app.ui.library.PlayingVuBars
import com.auroramusic.app.ui.library.rememberLibraryViewModel
import com.auroramusic.app.ui.player.PlayerViewModel
import com.auroramusic.app.data.spotify.SpotifyPlaylist
import com.auroramusic.app.ui.spotify.SpotifyViewModel
import kotlin.math.sin

/**
 * Pantalla Inicio de AURORA MUSIC (FASE 7D-4).
 *
 * Destino inicial de la navegación (`AuroraDestinations.HOME`). Desde esta
 * fase presenta la **identidad visual del tema activo**: la ilustración de
 * aurora registrada en `AuroraThemeDescriptor.auroraRes` (FASE 7C) como
 * elemento protagonista, con los datos reales del tema (nombre visible) y la
 * copia editorial de marca.
 *
 * FASE 7D-4: se retiraron los bloques de demostración (distintivo DEMO,
 * pistas ficticias de «Recomendados», tarjeta «Reproduciendo ahora» con
 * progreso falso y pie de aviso): no aportaban funcionalidad real y su
 * presentación podía confundirse con datos de la biblioteca. No se introduce
 * contenido nuevo: el texto mostrado es real (nombre del tema) o copia de
 * marca existente.
 *
 * @param onOpenAppSettings abre la pantalla Ajustes (selector de temas
 *   centralizado desde FASE 6-2.1).
 */
@Composable
fun DemoScreen(
    onOpenAppSettings: () -> Unit = {},
    onOpenAlbumDetail: () -> Unit = {},
    onOpenArtistDetail: () -> Unit = {},
    onOpenSpotifyLibrary: () -> Unit = {},
    onOpenSearch: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    libraryViewModel: LibraryViewModel = rememberLibraryViewModel(),
    playerViewModel: PlayerViewModel = hiltViewModel(),
    spotifyViewModel: SpotifyViewModel = hiltViewModel(),
) {
    // Etapa D: módulos con datos reales, sin fuentes nuevas. El ViewModel de
    // biblioteca es el de actividad compartido (una sola carga); el del
    // reproductor envuelve el singleton de reproducción existente.
    val albums by libraryViewModel.albums.collectAsStateWithLifecycle()
    val artists by libraryViewModel.artists.collectAsStateWithLifecycle()
    // P3.7-C12: el hero sigue al motor al mando (local o Spotify): el
    // estado mostrado unificado ya refleja la pista de Spotify en curso
    // (carátula/título/VU/play-pausa); en pausa manda la aurora (C6).
    val playbackState by playerViewModel.displayState.collectAsStateWithLifecycle()
    // P3.7-C13: Inicio más completo con datos reales ya cargados (sin
    // consultas nuevas): recientes locales + playlists de Spotify si hay
    // sesión. La sección de Spotify solo aparece con sesión conectada.
    val libraryState by libraryViewModel.uiState.collectAsStateWithLifecycle()
    val recentTracks = remember(libraryState) {
        ((libraryState as? LibraryUiState.Success)?.tracks ?: emptyList())
            .sortedByDescending { it.dateAddedSeconds }
            .take(10)
    }
    val spotifySession by spotifyViewModel.session.collectAsStateWithLifecycle()
    val spotifyPlaylists by spotifyViewModel.playlists.collectAsStateWithLifecycle()
    LaunchedEffect(spotifySession?.displayName) {
        if (spotifySession != null) spotifyViewModel.loadPlaylists()
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        // P2.6-D (integración ambiental): alfa multiplicativa —
// con tokens transparentes (AMBIENT/FLAT) el degradado no vela el fondo.
                        Color.Black,
                        Color.Black,
                    )
                )
            )
    ) {
        // P3.7-C29: fondo aurora difuminado (solo cabecera, sin competir
        // con la imagen del hero que ya tiene su propia aurora).
        Image(
            painter = painterResource(R.drawable.bg_aurora_library),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .align(Alignment.TopCenter)
                .alpha(0.40f),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.7f),
                            Color.Black,
                        ),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(
                    horizontal = AuroraSpacing.screenHorizontal,
                    vertical = AuroraSpacing.md,
                ),
            verticalArrangement = Arrangement.spacedBy(AuroraSpacing.lg),
        ) {
            DemoHeader(onOpenAppSettings = onOpenAppSettings)
            // P3.7-C5: hero dinámico (carátula actual o aurora del tema).
            HeroCard(
                trackTitle = playbackState.currentTrack?.title,
                trackArtist = playbackState.currentTrack?.artist,
                artworkUri = playbackState.currentTrack?.albumArtUri,
                isPlaybackActive = playbackState.isPlaybackActive,
                onTogglePlayPause = playerViewModel::togglePlayPause,
                positionMs = playbackState.positionMs,
                durationMs = playbackState.durationMs,
            )
            // P3.7-C13: canciones locales recientes (tap = cola local).
            if (recentTracks.isNotEmpty()) {
                HomeRecentSongsSection(
                    tracks = recentTracks,
                    onSelect = { index ->
                        playerViewModel.playTracks(recentTracks, index)
                    },
                )
            }
            // Módulos 2 y 3 (Etapa D): solo con datos reales; sin contenido se
            // omiten (sin espacios vacíos ni sustitutos ficticios).
            if (albums.isNotEmpty()) {
                HomeAlbumsSection(
                    albums = albums,
                    onSelect = { album ->
                        libraryViewModel.selectAlbum(album)
                        onOpenAlbumDetail()
                    },
                )
            }
            // P3.7-C29: géneros/estados de ánimo (tiles de colores, clicables).
            HomeGenresSection(onGenreTap = onOpenSearch)
            if (artists.isNotEmpty()) {
                HomeArtistsSection(
                    artists = artists,
                    onSelect = { artist ->
                        libraryViewModel.selectArtist(artist)
                        onOpenArtistDetail()
                    },
                )
            }
            // P3.7-C13: playlists de Spotify en Inicio (solo con sesión;
            // el toque abre la biblioteca de Spotify existente).
            if (spotifySession != null && spotifyPlaylists.isNotEmpty()) {
                HomeSpotifySection(
                    playlists = spotifyPlaylists,
                    onOpenLibrary = onOpenSpotifyLibrary,
                )
            }
            // P3.7-C5: la antigua sección «Música actual» se integra en el
            // hero dinámico (carátula, título/artista, VU-meter y play/pausa
            // ya viven ahí); no se duplica debajo.
        }
    }
}

// ── Módulos de Inicio (Etapa D) ──────────────────────────────────────────────

/** P3.7-C5: lado del tile cuadrado de Inicio (portada protagonista). */
private val HomeTileSize = 96.dp

/** P3.7-C29: tile grande del carrusel estilo iPod (portada protagonista). */
private val HomeCarouselTileSize = 160.dp

@Composable
private fun HomeAlbumsSection(albums: List<Album>, onSelect: (Album) -> Unit) {
    Column {
        SectionHeader(title = stringResource(R.string.library_category_albums))
        Spacer(Modifier.height(AuroraSpacing.sm))
        // P3.7-C29: carrusel estilo iPod — tiles grandes deslizables.
        MusicCarousel(contentPadding = PaddingValues(end = AuroraSpacing.sm)) {
            items(albums) { album ->
                HomeAlbumCarouselTile(album) { onSelect(album) }
            }
        }
    }
}

/** Tile grande de álbum estilo iPod (P3.7-C29): portada 160dp + nombre/artista. */
@Composable
private fun HomeAlbumCarouselTile(album: Album, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(HomeCarouselTileSize)
            .clickable(onClickLabel = album.name, onClick = onClick),
    ) {
        ArtworkImage(
            artworkUri = album.albumArtUri,
            size = HomeCarouselTileSize,
            modifier = Modifier.clip(RoundedCornerShape(12.dp)),
        )
        Spacer(Modifier.height(AuroraSpacing.sm))
        Text(
            text = album.name,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = album.artist,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * P3.7-C29: géneros/estados de ánimo — tiles de colores estilo Spotify.
 * Al tocar, abre la búsqueda con ese género como consulta.
 */
@Composable
private fun HomeGenresSection(onGenreTap: (String) -> Unit = {}) {
    Column {
        SectionHeader(title = stringResource(R.string.home_genres_title))
        Spacer(Modifier.height(AuroraSpacing.sm))
        MusicCarousel(contentPadding = PaddingValues(end = AuroraSpacing.sm)) {
            items(HomeGenreItems) { genre ->
                HomeGenreTile(genre, onClick = { onGenreTap(genre.name) })
            }
        }
    }
}

/** Género/estado de ánimo con su color de identidad. */
private data class HomeGenreItem(val name: String, val color1: Long, val color2: Long)

private val HomeGenreItems = listOf(
    HomeGenreItem("Energético", 0xFFE53935, 0xFFFF7043),
    HomeGenreItem("Relax", 0xFF43A047, 0xFF66BB6A),
    HomeGenreItem("Fiesta", 0xFF8E24AA, 0xFFAB47BC),
    HomeGenreItem("Romántico", 0xFFE91E63, 0xFFF06292),
    HomeGenreItem("Concentración", 0xFF1E88E5, 0xFF42A5F5),
    HomeGenreItem("Viaje", 0xFFFDD835, 0xFFFFEE58),
    HomeGenreItem("Noche", 0xFF3949AB, 0xFF5C6BC0),
    HomeGenreItem("Amanecer", 0xFFFF6F00, 0xFFFFB300),
)

@Composable
private fun HomeGenreTile(genre: HomeGenreItem, onClick: () -> Unit = {}) {
    Box(
        modifier = Modifier
            .width(140.dp)
            .height(80.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(genre.color1.toInt()),
                        Color(genre.color2.toInt()),
                    ),
                ),
            )
            .clickable(onClickLabel = genre.name, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = genre.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun HomeArtistsSection(artists: List<Artist>, onSelect: (Artist) -> Unit) {
    Column {
        SectionHeader(title = stringResource(R.string.library_category_artists))
        Spacer(Modifier.height(AuroraSpacing.sm))
        if (artists.size == 1) {
            HomeArtistTile(artists[0]) { onSelect(artists[0]) }
        } else {
            MusicCarousel(contentPadding = PaddingValues(end = AuroraSpacing.sm)) {
                items(artists) { artist ->
                    HomeArtistTile(artist) { onSelect(artist) }
                }
            }
        }
    }
}

/** Tile cuadrado de artista (P3.7-C5): fallback `Person` global de Inicio, recuentos debajo. */
@Composable
private fun HomeArtistTile(artist: Artist, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(HomeTileSize)
            .clickable(onClickLabel = artist.name, onClick = onClick),
    ) {
        ArtworkImage(
            artworkUri = null,
            size = HomeTileSize,
            fallbackIcon = Icons.Filled.Person,
        )
        Spacer(Modifier.height(AuroraSpacing.sm))
        Text(
            text = artist.name,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = pluralStringResource(
                R.plurals.library_count, artist.trackCount, artist.trackCount,
            ) + " · " + pluralStringResource(
                R.plurals.library_count, artist.albumCount, artist.albumCount,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** P3.7-C13: canciones locales recientes de Inicio (tiles como Álbumes). */
@Composable
private fun HomeRecentSongsSection(tracks: List<Track>, onSelect: (Int) -> Unit) {
    Column {
        SectionHeader(title = stringResource(R.string.home_recent_songs))
        Spacer(Modifier.height(AuroraSpacing.sm))
        if (tracks.size == 1) {
            HomeTrackTile(tracks[0]) { onSelect(0) }
        } else {
            MusicCarousel(contentPadding = PaddingValues(end = AuroraSpacing.sm)) {
                itemsIndexed(tracks) { index, track ->
                    HomeTrackTile(track) { onSelect(index) }
                }
            }
        }
    }
}

/** Tile de canción reciente: carátula, título y artista. */
@Composable
private fun HomeTrackTile(track: Track, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(HomeTileSize)
            .clickable(onClickLabel = track.title, onClick = onClick),
    ) {
        ArtworkImage(artworkUri = track.albumArtUri, size = HomeTileSize)
        Spacer(Modifier.height(AuroraSpacing.sm))
        Text(
            text = track.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = track.artist,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** P3.7-C13: playlists de Spotify en Inicio (solo con sesión conectada). */
@Composable
private fun HomeSpotifySection(
    playlists: List<SpotifyPlaylist>,
    onOpenLibrary: () -> Unit,
) {
    Column {
        SectionHeader(title = stringResource(R.string.home_spotify_title))
        Spacer(Modifier.height(AuroraSpacing.sm))
        if (playlists.size == 1) {
            HomeSpotifyTile(playlists[0], onOpenLibrary)
        } else {
            MusicCarousel(contentPadding = PaddingValues(end = AuroraSpacing.sm)) {
                items(playlists, key = { it.id }) { playlist ->
                    HomeSpotifyTile(playlist, onOpenLibrary)
                }
            }
        }
    }
}

/** Tile de playlist de Spotify: carátula HTTPS, nombre y recuento. */
@Composable
private fun HomeSpotifyTile(playlist: SpotifyPlaylist, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(HomeTileSize)
            .clickable(onClickLabel = playlist.name, onClick = onClick),
    ) {
        ArtworkImage(artworkUri = playlist.imageUrl, size = HomeTileSize)
        Spacer(Modifier.height(AuroraSpacing.sm))
        Text(
            text = playlist.name,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = pluralStringResource(
                R.plurals.library_count, playlist.trackCount, playlist.trackCount,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ── Cabecera: logotipo tipográfico + ajustes ─────────────────────────────────

@Composable
private fun DemoHeader(
    onOpenAppSettings: () -> Unit,
) {
    // P3.7-C16: el nombre participa del Ambient — en modo Ambiental,
    // «AURORA» se tiñe con el color dominante de la carátula en curso
    // (mezclado con el violeta de marca) con un halo radial suave detrás;
    // la transición es animada de ida y de vuelta (al quedarse sin
    // carátula o al pasar a Plano, regresa al violeta de marca). En
    // Plano neutro no cambia nada; «MUSIC» conserva siempre su cian.
    val descriptor = LocalAuroraThemeDescriptor.current
    val brandViolet = LocalAuroraExtendedColors.current.decorVioletSoft
    val provider = rememberAmbientProvider()
    val currentUri by provider.currentArtworkUri.collectAsStateWithLifecycle()
    val palette = rememberAmbientPalette(
        provider = provider,
        uri = if (descriptor.mode == ThemeMode.AMBIENT) currentUri else null,
    )
    val auroraTarget = palette?.dominant?.let { dominant ->
        lerp(brandViolet, dominant, 0.55f)
    } ?: brandViolet
    val auroraColor by animateColorAsState(
        targetValue = auroraTarget,
        animationSpec = tween(durationMillis = 700),
        label = "wordmarkTint",
    )
    val haloAlpha by animateFloatAsState(
        targetValue = if (palette != null) 0.14f else 0f,
        animationSpec = tween(durationMillis = 700),
        label = "wordmarkHalo",
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            if (haloAlpha > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(width = 240.dp, height = 96.dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    auroraColor.copy(alpha = haloAlpha),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                )
            }
            Column {
                Text(
                    text = "AURORA",
                    style = MaterialTheme.typography.displaySmall,
                    color = auroraColor,
                    letterSpacing = 2.sp,
                )
                Text(
                    text = "MUSIC",
                    style = MaterialTheme.typography.labelLarge,
                    color = LocalAuroraExtendedColors.current.decorCyan,
                    letterSpacing = 10.sp,
                )
            }
        }
        IconButton(onClick = onOpenAppSettings) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = stringResource(R.string.settings_cd),
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(AuroraDimensions.iconMd),
            )
        }
    }
}

// ── Zona visual destacada: aurora de identidad del tema activo ───────────────

/**
 * Hero dinámico de Inicio (FASE 7D-4 → P3.7-C5).
 *
 * Fondo con zoom lento continuo: la **carátula de la pista actual** si
 * existe; si no, la ilustración de aurora del tema activo
 * ([com.auroramusic.app.designsystem.AuroraThemeDescriptor.auroraRes]);
 * en última instancia (tema sin `auroraRes`), el respaldo degradado con
 * la onda estática. Radio `AuroraShapes.large`, `Crop` sin deformar.
 *
 * **Legibilidad**: degradado localizado en la banda inferior (del
 * transparente al token `scrim` del propio tema) y textos claros fijos
 * (legibles sobre cualquier imagen, incluidos los temas claros).
 *
 * **Modo dinámico solo mientras suena** (P3.7-C6): con reproducción
 * activa, el hero muestra el VU-meter animado, título/artista reales
 * de la pista y el botón circular de play/pausa (acción real). **Al
 * pausar vuelve a la aurora de identidad con el título «Lights of the
 * night»** (P2.5-F), igual que sin pista.
 */
@Composable
private fun HeroCard(
    trackTitle: String?,
    trackArtist: String?,
    artworkUri: String?,
    isPlaybackActive: Boolean,
    onTogglePlayPause: () -> Unit,
    positionMs: Long = 0L,
    durationMs: Long = 0L,
) {
    val descriptor = LocalAuroraThemeDescriptor.current
    val auroraRes = descriptor.auroraRes
    val extended = LocalAuroraExtendedColors.current

    // P3.7-C15 (premium acotado): Ken Burns solo en modo dinámico, más
    // lento/sutil, y desactivado si el sistema pide sin animaciones.
    val context = LocalContext.current
    // P3.7-C19: micro-feedback háptico en el botón del hero.
    val hapticFeedback = LocalHapticFeedback.current
    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getInt(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1,
            )
        }.getOrDefault(1) == 0
    }
    val kenBurnsTransition = rememberInfiniteTransition(label = "heroKenBurns")
    val kenBurnsScale by kenBurnsTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24_000),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "heroScale",
    )

    // P3.7-C6: el modo dinámico (carátula/título/VU/botón) solo vive con la
    // reproducción activa; en pausa se vuelve a la aurora de identidad.
    val dynamic = trackTitle != null && isPlaybackActive

    val zoomModifier = if (dynamic && !reduceMotion) {
        Modifier.graphicsLayer {
            scaleX = kenBurnsScale
            scaleY = kenBurnsScale
        }
    } else {
        Modifier
    }

    // Tinte del degradado inferior desde el color dominante de la carátula
    // (misma paleta que el Ambient global); en reposo, el scrim de siempre.
    val ambientProvider = rememberAmbientProvider()
    val palette = rememberAmbientPalette(
        provider = ambientProvider,
        uri = if (dynamic) artworkUri else null,
    )
    val scrimColor = palette?.dominant?.let { dominant ->
        lerp(Color.Black, dominant, 0.55f).copy(alpha = 0.92f)
    } ?: extended.scrim

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AuroraDimensions.heroHeight)
            .shadow(8.dp, AuroraShapes.large)
            .border(
                width = AuroraDimensions.dividerThickness,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                shape = AuroraShapes.large,
            )
            .clip(AuroraShapes.large),
    ) {
        // P3.7-C15: fondo con fundido cruzado (aurora ↔ carátula y entre
        // carátulas al cambiar de pista) en vez de corte seco.
        AnimatedContent(
            targetState = if (dynamic) artworkUri else null,
            transitionSpec = {
                fadeIn(animationSpec = tween(600)) togetherWith
                    fadeOut(animationSpec = tween(600))
            },
            label = "heroArtwork",
            modifier = Modifier.matchParentSize(),
        ) { targetUri ->
            when {
                targetUri != null -> AsyncImage(
                    model = targetUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(zoomModifier),
                )
                auroraRes != null -> Image(
                    painter = painterResource(auroraRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        extended.decorViolet.copy(alpha = 0.35f),
                                        extended.decorMagenta.copy(alpha = 0.20f),
                                        extended.decorCyan.copy(alpha = 0.30f),
                                    ),
                                ),
                            ),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(AuroraSpacing.lg),
                    ) {
                        StaticWaveform()
                    }
                }
            }
        }
        // Degradado inferior localizado para legibilidad, tintado con el
        // color dominante de la carátula en modo dinámico (P3.7-C15).
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.45f to Color.Transparent,
                        1f to scrimColor,
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(
                    start = AuroraSpacing.lg,
                    end = if (dynamic) 76.dp else AuroraSpacing.lg,
                    bottom = AuroraSpacing.lg,
                ),
        ) {
            if (dynamic) {
                Text(
                    text = trackTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                // P3.7-C15: VU integrado junto al artista (antes suelto
                // sobre el título, compitiendo con la carátula).
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PlayingVuBars(animating = true)
                    if (!trackArtist.isNullOrBlank()) {
                        Spacer(Modifier.width(AuroraSpacing.xs))
                        Text(
                            text = trackArtist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            } else {
                // P2.5-F: texto único de identidad aprobado por el propietario.
                Text(
                    text = "Lights of the night",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (dynamic) {
            // P3.7-C5: play/pausa real sobre el hero (círculo oscuro del Mini Player).
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(AuroraSpacing.lg)
                    .size(AuroraDimensions.touchTarget)
                    .clip(CircleShape)
                    .clickable(
                        onClick = {
                            hapticFeedback.performHapticFeedback(
                                HapticFeedbackType.TextHandleMove,
                            )
                            onTogglePlayPause()
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                // P3.7-C15: aro hairline + sombra suave para separar el
                // botón de cualquier carátula (discos del mismo lenguaje
                // que el Mini Player, con acabado premium).
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .shadow(6.dp, CircleShape)
                        .background(AuroraPalette.NebulaBlack, CircleShape)
                        .border(
                            width = AuroraDimensions.dividerThickness,
                            color = Color.White.copy(alpha = 0.35f),
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaybackActive) {
                            Icons.Filled.Pause
                        } else {
                            Icons.Filled.PlayArrow
                        },
                        contentDescription = stringResource(
                            if (isPlaybackActive) R.string.player_pause
                            else R.string.player_play,
                        ),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
        // P3.7-C15: progreso fino en el borde inferior (posición real del
        // motor al mando: local o Spotify vía ticker de displayState).
        if (dynamic && durationMs > 0L) {
            val fraction = (positionMs.toFloat() / durationMs.toFloat())
                .coerceIn(0f, 1f)
            val animatedFraction by animateFloatAsState(
                targetValue = fraction,
                animationSpec = tween(durationMillis = 300),
                label = "heroProgress",
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Color.White.copy(alpha = 0.18f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedFraction)
                        .background(Color.White.copy(alpha = 0.85f)),
                )
            }
        }
    }
}

/** Onda decorativa ESTÁTICA (respaldo del hero; no representa audio real). */
@Composable
private fun StaticWaveform() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(40) { i ->
            val height = 10f + (sin(i * 0.55) * 0.5f + 0.5f) * 34f
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(height.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        if (i % 7 == 3) LocalAuroraExtendedColors.current.decorCyan
                        else LocalAuroraExtendedColors.current.decorVioletSoft.copy(alpha = 0.75f)
                    )
            )
        }
    }
}

// ── Previews: verificación de los tres temas originales ──────────────────────

@Preview(name = "Dark", showBackground = true, showSystemUi = true)
@Composable
private fun DemoScreenDarkPreview() {
    AuroraTheme(AuroraThemeVariant.DARK) { DemoScreen() }
}

@Preview(name = "AMOLED", showBackground = true, showSystemUi = true)
@Composable
private fun DemoScreenAmoledPreview() {
    AuroraTheme(AuroraThemeVariant.AMOLED) { DemoScreen() }
}

@Preview(name = "Light", showBackground = true, showSystemUi = true)
@Composable
private fun DemoScreenLightPreview() {
    AuroraTheme(AuroraThemeVariant.LIGHT) { DemoScreen() }
}
