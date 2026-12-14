package com.auroramusic.app.ui.library

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.auroramusic.app.R
import com.auroramusic.app.designsystem.AuroraDimensions
import com.auroramusic.app.designsystem.AuroraShapes
import com.auroramusic.app.designsystem.AuroraSpacing
import com.auroramusic.app.designsystem.AuroraTheme
import com.auroramusic.app.designsystem.AuroraThemeVariant
import com.auroramusic.app.designsystem.LocalAuroraExtendedColors
import com.auroramusic.app.domain.theme.ThemeMode
import com.auroramusic.app.domain.library.LibraryCatalog
import com.auroramusic.app.domain.library.Track
import com.auroramusic.app.ui.components.SectionHeader
import com.auroramusic.app.ui.demo.filterDemoTracks
import com.auroramusic.app.ui.hotlist.HotlistViewModel
import com.auroramusic.app.ui.hotlist.rememberHotlistViewModel
import com.auroramusic.app.ui.player.PlayerViewModel
import com.auroramusic.app.ui.spotify.SpotifyLibraryScreen
import kotlinx.coroutines.launch

/**
 * [LibraryViewModel] compartido por toda la Biblioteca (FASE 7E).
 *
 * Con scope de **actividad** (no de destino de navegación) para que la lista,
 * los álbumes y los artistas cargados se compartan entre Biblioteca, listas de
 * categorías y pantallas de detalle, evitando consultas repetidas a MediaStore
 * y una segunda fuente de verdad (§3). La fuente sigue siendo
 * [com.auroramusic.app.domain.library.LocalMusicRepository].
 */
/**
 * Origen mostrado en Biblioteca (P3.7-C11e): contenido local del teléfono
 * o biblioteca de Spotify (misma pantalla, segmento superior).
 */
internal enum class LibrarySource {
    LOCAL,
    SPOTIFY,
}

@Composable
internal fun rememberLibraryViewModel(): LibraryViewModel {
    val activity = LocalContext.current as ComponentActivity
    return hiltViewModel(viewModelStoreOwner = activity)
}

/**
 * Pantalla Biblioteca (FASE 3B → FASE 3C).
 *
 * FASE 3C: conecta [LibraryViewModel] con la biblioteca **real** del
 * dispositivo (MediaStore). Estados explícitos de permiso, carga, vacío,
 * éxito y error (ver [LibraryUiState]). La app NO solicita el permiso al
 * iniciar: solo cuando el usuario pulsa el botón correspondiente.
 *
 * La pantalla NO consulta MediaStore: solo pinta el estado que le entrega
 * el ViewModel (sin consultas en composables).
 *
 * @param onOpenAppSettings abre la pantalla Ajustes (selector de temas
 *   centralizado desde FASE 6-2.1).
 * @param viewModel ViewModel inyectado por Hilt.
 */
@Composable
fun LibraryScreen(
    onOpenAppSettings: () -> Unit = {},
    onOpenAlbums: () -> Unit = {},
    onOpenArtists: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = rememberLibraryViewModel(),
    hotlistViewModel: HotlistViewModel = rememberHotlistViewModel(),
    playerViewModel: PlayerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // P3.7-C2: solo lectura para el VU-meter de la fila en reproducción.
    val playerState by playerViewModel.uiState.collectAsStateWithLifecycle()
    // P3.7-C4: portadas/iniciales representativos de las tarjetas de Secciones
    // (álbumes/artistas sin filtrar; canción = carátula más reciente visible).
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val categoryArtwork = LibraryCategoryArtwork(
        songCoverUri = (state as? LibraryUiState.Success)?.tracks
            ?.filter { it.albumArtUri != null }
            ?.maxByOrNull { it.dateAddedSeconds }
            ?.albumArtUri,
        albumCoverUris = albums.take(4).map { it.albumArtUri },
        artistInitials = artists.take(4).mapNotNull { artist ->
            artist.name.firstOrNull()?.uppercase()
        },
    )
    val context = LocalContext.current
    val activity = context as? Activity

    // Activity Result API (contrato oficial de permisos; sin APIs obsoletas).
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        // «Denegado permanentemente»: el sistema ya no volverá a preguntar
        // («no volver a preguntar») → solo caben los ajustes de la aplicación.
        val canAskAgain = activity?.shouldShowRequestPermissionRationale(
            viewModel.readPermission,
        ) ?: true
        val permanentlyDenied = !granted && !canAskAgain
        viewModel.onPermissionResult(granted, permanentlyDenied)
    }

    // Vuelta desde Ajustes (u otro camino): se revalida el permiso.
    LifecycleResumeEffect(Unit) {
        viewModel.onScreenResumed()
        onPauseOrDispose { /* sin recursos que liberar */ }
    }

    // P3.7-C11e: Biblioteca de Aurora con dos orígenes (segmento superior):
    // lo local de siempre o la biblioteca de Spotify incrustada.
    var sourceName by rememberSaveable { mutableStateOf(LibrarySource.LOCAL.name) }
    val source = runCatching { LibrarySource.valueOf(sourceName) }
        .getOrDefault(LibrarySource.LOCAL)
    if (source == LibrarySource.SPOTIFY) {
        LibrarySpotifySource(
            onOpenAppSettings = onOpenAppSettings,
            onSourceSelected = { sourceName = it.name },
        )
        return
    }

    LibraryContent(
        state = state,
        onOpenAppSettings = onOpenAppSettings,
        onRequestPermission = {
            viewModel.onRequestPermission()
            permissionLauncher.launch(viewModel.readPermission)
        },
        onOpenSettings = {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null),
            )
            context.startActivity(intent)
        },
        onQueryChange = viewModel::onQueryChange,
        onRetry = viewModel::retry,
        onTrackSelected = viewModel::onTrackSelected,
        onAddToHotlist = hotlistViewModel::add,
        onOpenAlbums = onOpenAlbums,
        onOpenArtists = onOpenArtists,
        currentTrackId = playerState.currentTrack?.id,
        isPlayingCurrent = playerState.isPlaybackActive,
        categoryArtwork = categoryArtwork,
        source = source,
        onSourceSelected = { sourceName = it.name },
        modifier = modifier,
    )
}

/**
 * Contenido puro de la pantalla (FASE 3C): recibe el estado ya resuelto y
 * no toca datos. Separado de [LibraryScreen] para poder previsualizar cada
 * estado sin Hilt ni dispositivo.
 */
@Composable
internal fun LibraryContent(
    state: LibraryUiState,
    onOpenAppSettings: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onQueryChange: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    previewNote: String? = null,
    // FASE 4: índice de la fila pulsada dentro de la lista VISIBLE (la
    // cola es exactamente lo que se ve). Por defecto no hace nada para no
    // alterar las previsualizaciones de FASE 3C.
    onTrackSelected: (Int) -> Unit = {},
    // Etapa F: añadir a Hotlist por trackId (sin reproducir ni tocar la cola).
    onAddToHotlist: (Long) -> Unit = {},
    onOpenAlbums: () -> Unit = {},
    onOpenArtists: () -> Unit = {},
    // P3.7-C2: pista en reproducción para el VU-meter (null = ninguna).
    currentTrackId: Long? = null,
    isPlayingCurrent: Boolean = false,
    // P3.7-C4: artwork representativo de las tarjetas de Secciones.
    categoryArtwork: LibraryCategoryArtwork = LibraryCategoryArtwork(),
    // P3.7-C11e: segmento de origen (esta rama siempre es LOCAL).
    source: LibrarySource = LibrarySource.LOCAL,
    onSourceSelected: (LibrarySource) -> Unit = {},
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // P3.5 (§4): SIN capa ambiental local. La superficie AMBIENT por-pantalla
    // dibujaba una base opaca con alfa bajo (0,30) y scrim alto sobre el
    // fondo global, dejando la zona superior casi negra y creando un corte
    // visible a la altura del Mini Player (donde el fondo global, más
    // intenso, sí se aprecia). Ahora manda la única capa global de
    // AuroraThemeBackground en toda la superficie; el degradado propio de
    // esta pantalla ya es transparente en AMBIENT/FLAT y conserva su
    // identidad en los temas históricos (sin cambios de layout ni scroll).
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
        // P3.7-C29: fondo aurora difuminado de Biblioteca (imagen decorativa
        // con degradado de opacidad: visible arriba, difuminada hacia abajo).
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
        // Degradado encima de la imagen: la difumina suavemente hacia el
        // fondo oscuro (transparente arriba, opaco abajo, 3 pasos suaves).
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
        // FASE 4 · rendimiento (diagnostico medido): la lista era un
        // `Column` + `verticalScroll` que componia las ~40 filas de golpe en
        // el primer frame (Biblioteca: 746-1300 ms/frame; Inicio: 41-235 ms,
        // mismo proceso). Ahora la lista es perezosa: solo se componen las
        // filas visibles. El desplazamiento y el espaciado son identicos.
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(
                    horizontal = AuroraSpacing.screenHorizontal,
                    vertical = AuroraSpacing.md,
                ),
        ) {
            // Secciones fijas (cabecera, busqueda, notas y categorias) en un
            // unico item: conservan el `spacedBy(lg)` del diseno original.
            val success = state as? LibraryUiState.Success
            item {
                Column(
                    // `lg` extra solo cuando hay lista/pie debajo (replica el
                    // `spacedBy(lg)` entre hermanos del `Column` anterior).
                    modifier = if (success != null) {
                        Modifier.padding(bottom = AuroraSpacing.lg)
                    } else {
                        Modifier
                    },
                    verticalArrangement = Arrangement.spacedBy(AuroraSpacing.lg),
                ) {
                    LibraryHeader(onOpenAppSettings = onOpenAppSettings)

                    LibrarySourceSegment(selected = source, onSelect = onSourceSelected)

                    if (previewNote != null) {
                        Text(
                            text = previewNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = LocalAuroraExtendedColors.current.decorCyan,
                        )
                    }

                    when (state) {
                        LibraryUiState.Loading -> LibraryLoadingState()

                        LibraryUiState.PermissionRequired ->
                            LibraryPermissionRequiredState(onRequestPermission = onRequestPermission)

                        is LibraryUiState.PermissionDenied ->
                            LibraryPermissionDeniedState(
                                permanently = state.permanently,
                                onRequestPermission = onRequestPermission,
                                onOpenSettings = onOpenSettings,
                            )

                        LibraryUiState.Empty -> LibraryNoSongsState()

                        is LibraryUiState.Error -> LibraryErrorState(
                            message = state.message,
                            onRetry = onRetry,
                        )

                        // La lista de pistas se emite FUERA de este item
                        // (mas abajo) para que sea perezosa.
                        is LibraryUiState.Success -> LibrarySuccessContent(
                            state = state,
                            onQueryChange = onQueryChange,
                            onSongsClick = {
                                // Categoría «Canciones» (FASE 7E): conduce a la
                                // colección completa — limpia el filtro y lleva
                                // a la lista de canciones.
                                onQueryChange("")
                                scope.launch { listState.animateScrollToItem(1) }
                            },
                            onOpenAlbums = onOpenAlbums,
                            onOpenArtists = onOpenArtists,
                            categoryArtwork = categoryArtwork,
                        )
                    }
                }
            }

            if (success != null) {
                if (success.tracks.isEmpty()) {
                    // Busqueda sin coincidencias (distinto del vacio total).
                    item {
                        Box(modifier = Modifier.padding(bottom = AuroraSpacing.lg)) {
                            LibrarySearchEmptyState()
                        }
                    }
                } else {
                    itemsIndexed(
                        items = success.tracks,
                        key = { _, track -> track.id },
                    ) { index, track ->
                        // Etapa F: botón «Añadir a Hotlist» en el hueco final
                        // reservado (sin tocar LibraryTrackRow ni reproducir).
                        Box {
                            LibraryTrackRow(
                                title = track.title,
                                artist = track.artist,
                                duration = LibraryCatalog.formatDuration(track.durationMs),
                                artworkUri = track.albumArtUri,
                                artworkNeutral = true,
                                isCurrent = track.id == currentTrackId,
                                isPlaying = isPlayingCurrent,
                                // `sm` entre filas; `lg` antes del pie (mismo
                                // resultado visual que el `spacedBy` anterior).
                                modifier = Modifier.padding(
                                    bottom = if (index == success.tracks.lastIndex) {
                                        AuroraSpacing.lg
                                    } else {
                                        AuroraSpacing.sm
                                    },
                                    end = AuroraDimensions.touchTarget,
                                ),
                                // FASE 4: la fila visible es la cola que se envia.
                                onClick = { onTrackSelected(index) },
                            )
                            IconButton(
                                onClick = { onAddToHotlist(track.id) },
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(
                                        bottom = if (index == success.tracks.lastIndex) {
                                            AuroraSpacing.lg
                                        } else {
                                            AuroraSpacing.sm
                                        },
                                    ),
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

                item { LibraryFooter() }
            }
        }
    }
}

// ── Origen (Local / Spotify) ────────────────────────────────────────────────

/** Segmento «En este teléfono · Spotify» de la Biblioteca (P3.7-C11e → C29). */
@Composable
private fun LibrarySourceSegment(
    selected: LibrarySource,
    onSelect: (LibrarySource) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AuroraSpacing.sm),
    ) {
        LibrarySourceOption(
            label = stringResource(R.string.library_source_local),
            selected = selected == LibrarySource.LOCAL,
            modifier = Modifier.weight(1f),
        ) { onSelect(LibrarySource.LOCAL) }
        LibrarySourceOption(
            label = stringResource(R.string.library_source_spotify),
            selected = selected == LibrarySource.SPOTIFY,
            modifier = Modifier.weight(1f),
        ) { onSelect(LibrarySource.SPOTIFY) }
    }
}

@Composable
private fun LibrarySourceOption(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    // P3.7-C29: gradiente violeta premium en la píldora seleccionada
    // (antes: color plano primary). La no seleccionada conserva surfaceVariant.
    val gradientBrush = Brush.horizontalGradient(
        colors = listOf(
            Color(0xFF9147FF),
            Color(0xFFB18AFF),
        ),
    )
    Box(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(50))
            .then(
                if (selected) {
                    Modifier.background(gradientBrush)
                } else {
                    Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                },
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) {
                Color.White
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Rama Spotify de Biblioteca (P3.7-C11e): misma cabecera y fondo que la
 * rama local; el contenido es `SpotifyLibraryScreen` incrustado.
 */
@Composable
private fun LibrarySpotifySource(
    onOpenAppSettings: () -> Unit,
    onSourceSelected: (LibrarySource) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Black,
                        Color.Black,
                    ),
                ),
            ),
    ) {
        // P3.7-C29: fondo aurora difuminado (mismo patrón que la rama local).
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
                .padding(
                    horizontal = AuroraSpacing.screenHorizontal,
                    vertical = AuroraSpacing.md,
                ),
            verticalArrangement = Arrangement.spacedBy(AuroraSpacing.lg),
        ) {
            LibraryHeader(
                onOpenAppSettings = onOpenAppSettings,
                badgeRes = R.string.library_badge_spotify,
            )
            LibrarySourceSegment(
                selected = LibrarySource.SPOTIFY,
                onSelect = onSourceSelected,
            )
            SpotifyLibraryScreen(
                onBack = {},
                embedded = true,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

// ── Cabecera ────────────────────────────────────────────────────────────────

@Composable
private fun LibraryHeader(
    onOpenAppSettings: () -> Unit,
    badgeRes: Int = R.string.library_badge,
) {
    // P3.7-C29: cabecera sobre la imagen aurora de fondo (sin recuadro propio).
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AuroraSpacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = stringResource(R.string.nav_library),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(badgeRes),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 2.sp,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(AuroraSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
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
}

// ── Estado: cargando ────────────────────────────────────────────────────────
// P3.7-C: indicador común de Biblioteca/Hotlist (spinner primary, ver
// `LibraryLoadingIndicator` en LibraryStates.kt). No bloquea la barra inferior.

@Composable
private fun LibraryLoadingState() {
    LibraryLoadingIndicator()
}

// ── Estado: permiso requerido (la app NO lo pide al iniciar) ────────────────

@Composable
private fun LibraryPermissionRequiredState(onRequestPermission: () -> Unit) {
    LibraryStateCard(
        icon = Icons.Filled.LibraryMusic,
        title = stringResource(R.string.library_permission_title),
        body = stringResource(R.string.library_permission_body),
    ) {
        Button(
            onClick = onRequestPermission,
            modifier = Modifier.fillMaxWidth(),
            shape = AuroraShapes.medium,
        ) {
            Text(stringResource(R.string.library_permission_button))
        }
    }
}

// ── Estado: permiso denegado (con acceso a ajustes si es permanente) ───────

@Composable
private fun LibraryPermissionDeniedState(
    permanently: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    LibraryStateCard(
        icon = Icons.Filled.ErrorOutline,
        title = stringResource(R.string.library_denied_title),
        body = stringResource(
            if (permanently) R.string.library_denied_permanent_body
            else R.string.library_denied_body,
        ),
    ) {
        if (permanently) {
            Button(
                onClick = onOpenSettings,
                modifier = Modifier.fillMaxWidth(),
                shape = AuroraShapes.medium,
                ) {
                Text(stringResource(R.string.library_open_settings))
            }
        } else {
            Button(
                onClick = onRequestPermission,
                modifier = Modifier.fillMaxWidth(),
                shape = AuroraShapes.medium,
                ) {
                Text(stringResource(R.string.library_try_again))
            }
        }
    }
}

// ── Estado: biblioteca vacía (permiso concedido, sin archivos) ──────────────

@Composable
private fun LibraryNoSongsState() {
    LibraryStateCard(
        icon = Icons.Filled.MusicNote,
        title = stringResource(R.string.library_no_songs_title),
        body = stringResource(R.string.library_no_songs_body),
    )
}

// ── Estado: error de lectura ────────────────────────────────────────────────

@Composable
private fun LibraryErrorState(message: String, onRetry: () -> Unit) {
    LibraryStateCard(
        icon = Icons.Filled.ErrorOutline,
        title = stringResource(R.string.library_error_title),
        body = message,
    ) {
        OutlinedButton(
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth(),
            shape = AuroraShapes.medium,
        ) {
            Text(stringResource(R.string.library_retry))
        }
    }
}

// P3.7-C: la tarjeta de estados vive en `LibraryStates.kt` (`LibraryStateCard`,
// familia común Biblioteca/Hotlist); aquí solo se invoca.

// ── Estado: biblioteca con canciones reales ─────────────────────────────────

/**
 * Sección SUPERIOR de «biblioteca con canciones» (búsqueda, notas, categorías
 * y rótulo de la lista).
 *
 * FASE 4 (rendimiento): la lista de pistas y el pie se emiten ahora como
 * items perezosos del `LazyColumn` contenedor (ver [LibraryScreen]), de modo
 * que solo se componen las filas visibles.
 */
@Composable
private fun LibrarySuccessContent(
    state: LibraryUiState.Success,
    onQueryChange: (String) -> Unit,
    onSongsClick: () -> Unit = {},
    onOpenAlbums: () -> Unit = {},
    onOpenArtists: () -> Unit = {},
    categoryArtwork: LibraryCategoryArtwork = LibraryCategoryArtwork(),
) {
    LibrarySearch(
        query = state.query,
        onQueryChange = onQueryChange,
    )
    Text(
        text = stringResource(R.string.library_search_note),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.outline,
    )

    SectionHeader(
        title = stringResource(R.string.library_sections_label),
        subtitle = stringResource(R.string.library_sections_note),
    )
    LibraryCategoryGrid(
        songCount = state.totalTracks,
        albumCount = state.albumCount,
        artistCount = state.artistCount,
        onSongsClick = onSongsClick,
        onOpenAlbums = onOpenAlbums,
        onOpenArtists = onOpenArtists,
        artwork = categoryArtwork,
    )

    SectionHeader(title = stringResource(R.string.library_all_tracks))
}

// ── Búsqueda local (filtra en memoria, sin red) ─────────────────────────────

@Composable
private fun LibrarySearch(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(stringResource(R.string.library_search_hint)) },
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

// ── Cuadrícula de categorías (recuentos REALES; playlists, provisional) ────

private data class LibraryCategory(
    val labelRes: Int,
    val icon: ImageVector,
    val count: Int,
    /** `true` → sección visual pendiente (Playlists; sin destino todavía). */
    val pending: Boolean = false,
    /** Acción al pulsar; `null` = tarjeta no interactiva (pendiente). */
    val onClick: (() -> Unit)? = null,
    /** Tipo de bloque de artwork superior (P3.7-C4, opción C). */
    val artworkKind: LibraryArtworkKind = LibraryArtworkKind.PLAYLISTS,
)

/** Qué muestra el bloque superior de cada tarjeta de Secciones (P3.7-C4). */
private enum class LibraryArtworkKind { SONG, ALBUMS, ARTISTS, PLAYLISTS }

/**
 * Artwork representativo de las tarjetas de Secciones (P3.7-C4): carátula de
 * la canción más reciente, primeras portadas de álbum y primeras iniciales
 * de artista. Vacío → cada tarjeta dibuja su fallback (solo icono/inicial).
 */
internal data class LibraryCategoryArtwork(
    val songCoverUri: String? = null,
    val albumCoverUris: List<String?> = emptyList(),
    val artistInitials: List<String> = emptyList(),
)

@Composable
private fun LibraryCategoryGrid(
    songCount: Int,
    albumCount: Int,
    artistCount: Int,
    onSongsClick: () -> Unit = {},
    onOpenAlbums: () -> Unit = {},
    onOpenArtists: () -> Unit = {},
    artwork: LibraryCategoryArtwork = LibraryCategoryArtwork(),
) {
    // P3.7-C29: 4 tiles compactos en fila (icono + nombre + badge),
    // estilo referencia premium. Playlists lleva badge con conteo.
    val categories = listOf(
        LibraryCategory(R.string.library_category_songs, Icons.Filled.MusicNote, songCount, onClick = onSongsClick),
        LibraryCategory(R.string.library_category_albums, Icons.Filled.Album, albumCount, onClick = onOpenAlbums),
        LibraryCategory(R.string.library_category_artists, Icons.Filled.Person, artistCount, onClick = onOpenArtists),
        LibraryCategory(
            R.string.library_category_playlists,
            Icons.AutoMirrored.Filled.QueueMusic,
            count = 0,
            pending = true,
        ),
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        categories.forEach { category ->
            LibraryCategoryTile(
                category = category,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun LibraryCategoryTile(
    category: LibraryCategory,
    modifier: Modifier = Modifier,
) {
    // P3.7-C29: tile compacto estilo referencia — icono arriba, nombre abajo,
    // badge numérico en Playlists. Sin carátula (más limpio y uniforme).
    val label = stringResource(category.labelRes)
    Box(
        modifier = modifier.then(
            category.onClick?.let { action ->
                Modifier.clickable(onClickLabel = label, onClick = action)
            } ?: Modifier,
        ),
    ) {
        Surface(
            shape = AuroraShapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(AuroraDimensions.dividerThickness, MaterialTheme.colorScheme.outlineVariant),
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
                    imageVector = category.icon,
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
        // Badge numérico (solo Playlists con conteo > 0).
        if (category.pending && category.count > 0) {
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
                    text = category.count.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
            }
        }
    }
}

/** Mosaico 2×2 de portadas de álbum (P3.7-C4): celdas sin arte = solo la nota en mini. */
@Composable
private fun AlbumMosaicCovers(coverUris: List<String?>) {
    if (coverUris.isEmpty()) {
        Box(
            modifier = Modifier.size(AuroraDimensions.albumArtSmall),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Album,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(AuroraDimensions.iconMd),
            )
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        coverUris.take(4).chunked(2).forEach { rowUris ->
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                rowUris.forEach { uri ->
                    Box(
                        modifier = Modifier
                            .size(23.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (uri != null) {
                            AsyncImage(
                                model = uri,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize(),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }
                if (rowUris.size == 1) {
                    Spacer(modifier = Modifier.size(23.dp))
                }
            }
        }
    }
}

/** Mosaico 2×2 de iniciales de artista (P3.7-C4): sin fotos de canciones como avatar. */
@Composable
private fun ArtistInitialMosaic(initials: List<String>) {
    if (initials.isEmpty()) {
        Box(
            modifier = Modifier.size(AuroraDimensions.albumArtSmall),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(AuroraDimensions.iconMd),
            )
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        initials.take(4).chunked(2).forEach { rowInitials ->
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                rowInitials.forEach { initial ->
                    Box(
                        modifier = Modifier
                            .size(23.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (rowInitials.size == 1) {
                    Spacer(modifier = Modifier.size(23.dp))
                }
            }
        }
    }
}

// ── Estado vacío de BÚSQUEDA (biblioteca con canciones) ─────────────────────
// P3.7-C: misma tarjeta de la familia común (con borde), mismos textos.

@Composable
private fun LibrarySearchEmptyState() {
    LibraryStateCard(
        icon = Icons.Filled.Search,
        title = stringResource(R.string.library_empty_title),
        body = stringResource(R.string.library_empty_body),
    )
}

// ── Pie ─────────────────────────────────────────────────────────────────────

@Composable
private fun LibraryFooter() {
    Text(
        text = stringResource(R.string.library_footer),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = AuroraSpacing.sm),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.outline,
        textAlign = TextAlign.Center,
    )
}

// ── Previews de los tres temas (datos de DEMOSTRACIÓN, claramente separados) ─

/**
 * Estado de éxito de vista previa construido con los datos ficticios de
 * demostración (`filterDemoTracks`): los previews NO dependen de Hilt ni de
 * MediaStore y quedan separados de la implementación real mediante
 * [previewNote].
 */
private fun previewSuccessState(
    query: String = "",
    artworkUri: String? = null,
): LibraryUiState.Success {
    val demo = filterDemoTracks(query)
    val tracks = demo.mapIndexed { index, item ->
        Track(
            id = index + 1L,
            title = item.title,
            artist = item.artist,
            album = "Álbum de demostración",
            albumId = (index / 2) + 1L,
            artistId = (index % 2) + 1L,
            durationMs = item.duration.toSeconds() * 1000L,
            trackNumber = index + 1,
            dateAddedSeconds = 0L,
            contentUri = "content://media/external/audio/media/0",
            albumArtUri = artworkUri,
        )
    }
    return LibraryUiState.Success(
        tracks = tracks,
        totalTracks = tracks.size,
        albumCount = 2,
        artistCount = 2,
        query = query,
    )
}

/** Convierte «m:ss» de los datos de demostración a segundos. */
private fun String.toSeconds(): Long {
    val parts = split(":")
    return when (parts.size) {
        2 -> (parts[0].toLongOrNull() ?: 0L) * 60L + (parts[1].toLongOrNull() ?: 0L)
        else -> 0L
    }
}

@Preview(name = "Dark", showBackground = true, showSystemUi = true)
@Composable
private fun LibraryScreenDarkPreview() {
    AuroraTheme(AuroraThemeVariant.DARK) {
        LibraryContent(
            state = previewSuccessState(),
            onOpenAppSettings = {},
            onRequestPermission = {},
            onOpenSettings = {},
            onQueryChange = {},
            onRetry = {},
            previewNote = stringResource(R.string.library_preview_note),
        )
    }
}

@Preview(name = "AMOLED", showBackground = true, showSystemUi = true)
@Composable
private fun LibraryScreenAmoledPreview() {
    AuroraTheme(AuroraThemeVariant.AMOLED) {
        LibraryContent(
            state = previewSuccessState(),
            onOpenAppSettings = {},
            onRequestPermission = {},
            onOpenSettings = {},
            onQueryChange = {},
            onRetry = {},
            previewNote = stringResource(R.string.library_preview_note),
        )
    }
}

@Preview(name = "Light", showBackground = true, showSystemUi = true)
@Composable
private fun LibraryScreenLightPreview() {
    AuroraTheme(AuroraThemeVariant.LIGHT) {
        LibraryContent(
            state = previewSuccessState(),
            onOpenAppSettings = {},
            onRequestPermission = {},
            onOpenSettings = {},
            onQueryChange = {},
            onRetry = {},
            previewNote = stringResource(R.string.library_preview_note),
        )
    }
}

@Preview(name = "Permiso requerido", showBackground = true, showSystemUi = true)
@Composable
private fun LibraryPermissionRequiredPreview() {
    AuroraTheme(AuroraThemeVariant.DARK) {
        LibraryContent(
            state = LibraryUiState.PermissionRequired,
            onOpenAppSettings = {},
            onRequestPermission = {},
            onOpenSettings = {},
            onQueryChange = {},
            onRetry = {},
            previewNote = stringResource(R.string.library_preview_note),
        )
    }
}

@Preview(name = "Permiso denegado", showBackground = true, showSystemUi = true)
@Composable
private fun LibraryPermissionDeniedPreview() {
    AuroraTheme(AuroraThemeVariant.DARK) {
        LibraryContent(
            state = LibraryUiState.PermissionDenied(permanently = true),
            onOpenAppSettings = {},
            onRequestPermission = {},
            onOpenSettings = {},
            onQueryChange = {},
            onRetry = {},
            previewNote = stringResource(R.string.library_preview_note),
        )
    }
}

// ── Previews P3.7-C (matriz P-*) ─────────────────────────────────────────────
// URI de recurso para "con artwork" en el renderizador de previews; si Coil no
// la resuelve en el IDE, se ve el fallback neutro (el camino real usa
// `content://` de MediaStore en dispositivo).

private const val PREVIEW_ARTWORK_URI =
    "android.resource://com.auroramusic.app/${R.drawable.aurora_identity_dark}"

@Composable
private fun LibraryPreviewScaffold(
    state: LibraryUiState,
    themeMode: ThemeMode,
    artwork: LibraryCategoryArtwork = LibraryCategoryArtwork(),
) {
    AuroraTheme(themeMode) {
        LibraryContent(
            state = state,
            onOpenAppSettings = {},
            onRequestPermission = {},
            onOpenSettings = {},
            onQueryChange = {},
            onRetry = {},
            previewNote = stringResource(R.string.library_preview_note),
            categoryArtwork = artwork,
        )
    }
}

@Preview(name = "P-BIB-AMB · Biblioteca AMBIENT con artwork", showBackground = true, showSystemUi = true)
@Composable
private fun LibraryBibAmbPreview() {
    LibraryPreviewScaffold(previewSuccessState(artworkUri = PREVIEW_ARTWORK_URI), ThemeMode.AMBIENT)
}

@Preview(name = "P-BIB-FLAT · Biblioteca FLAT con artwork", showBackground = true, showSystemUi = true)
@Composable
private fun LibraryBibFlatPreview() {
    LibraryPreviewScaffold(previewSuccessState(artworkUri = PREVIEW_ARTWORK_URI), ThemeMode.FLAT)
}

@Preview(name = "P-BIB-SINART · FLAT sin artwork", showBackground = true, showSystemUi = true)
@Composable
private fun LibraryBibSinartFlatPreview() {
    LibraryPreviewScaffold(previewSuccessState(), ThemeMode.FLAT)
}

@Preview(name = "P-BIB-SINART · AMBIENT sin artwork", showBackground = true, showSystemUi = true)
@Composable
private fun LibraryBibSinartAmbPreview() {
    LibraryPreviewScaffold(previewSuccessState(), ThemeMode.AMBIENT)
}

@Preview(name = "P-CAT · Categorías FLAT", showBackground = true, showSystemUi = true)
@Composable
private fun LibraryCatPreview() {
    LibraryPreviewScaffold(previewSuccessState(), ThemeMode.FLAT)
}

@Preview(name = "P-CAT-ART · Secciones con artwork FLAT", showBackground = true, showSystemUi = true)
@Composable
private fun LibraryCatArtPreview() {
    // P3.7-C4 (opción C): carátula reciente, mosaico de álbumes con huecos
    // sin arte e iniciales de artista; Playlists sigue provisional.
    LibraryPreviewScaffold(
        previewSuccessState(),
        ThemeMode.FLAT,
        artwork = LibraryCategoryArtwork(
            songCoverUri = PREVIEW_ARTWORK_URI,
            albumCoverUris = listOf(PREVIEW_ARTWORK_URI, null, PREVIEW_ARTWORK_URI, null),
            artistInitials = listOf("A", "B", "C", "D"),
        ),
    )
}

@Preview(name = "P-EST-VAC · Biblioteca vacía FLAT", showBackground = true, showSystemUi = true)
@Composable
private fun LibraryEstVacPreview() {
    LibraryPreviewScaffold(LibraryUiState.Empty, ThemeMode.FLAT)
}

@Preview(name = "P-EST-CARGA · Biblioteca cargando FLAT", showBackground = true, showSystemUi = true)
@Composable
private fun LibraryEstCargaPreview() {
    LibraryPreviewScaffold(LibraryUiState.Loading, ThemeMode.FLAT)
}

@Preview(name = "P-EST-ERR · Biblioteca error FLAT", showBackground = true, showSystemUi = true)
@Composable
private fun LibraryEstErrPreview() {
    LibraryPreviewScaffold(
        LibraryUiState.Error("No se pudo leer la biblioteca local (demo)"),
        ThemeMode.FLAT,
    )
}

/** Estado con títulos/artistas largos para P-LARGO (datos de demostración). */
private fun previewLongState(): LibraryUiState.Success {
    val tracks = listOf(
        Track(
            id = 101L,
            title = "Una balada interminable para piano y cuerda sobre el mar de noche",
            artist = "Orquesta Sinfónica de Aurora con el Coro de Cámara del Norte",
            album = "Demo",
            albumId = 1L,
            artistId = 1L,
            durationMs = 245_000L,
            trackNumber = 1,
            dateAddedSeconds = 0L,
            contentUri = "content://media/external/audio/media/101",
            albumArtUri = null,
        ),
        Track(
            id = 102L,
            title = "Segunda pista con un título deliberadamente extenso para comprobar elipsis",
            artist = "Artista",
            album = "Demo",
            albumId = 1L,
            artistId = 2L,
            durationMs = 187_000L,
            trackNumber = 2,
            dateAddedSeconds = 0L,
            contentUri = "content://media/external/audio/media/102",
            albumArtUri = PREVIEW_ARTWORK_URI,
        ),
    )
    return LibraryUiState.Success(
        tracks = tracks,
        totalTracks = tracks.size,
        albumCount = 1,
        artistCount = 2,
        query = "",
    )
}

@Preview(name = "P-LARGO · Títulos largos FLAT", showBackground = true, showSystemUi = true)
@Composable
private fun LibraryLargoPreview() {
    LibraryPreviewScaffold(previewLongState(), ThemeMode.FLAT)
}

@Preview(name = "P-ESTRECHO · 320dp FLAT", showBackground = true, showSystemUi = true, widthDp = 320, heightDp = 740)
@Composable
private fun LibraryEstrechoPreview() {
    LibraryPreviewScaffold(previewSuccessState(), ThemeMode.FLAT)
}

@Preview(name = "P-HOR · Horizontal 800x360 FLAT", showBackground = true, showSystemUi = true, widthDp = 800, heightDp = 360)
@Composable
private fun LibraryHorPreview() {
    LibraryPreviewScaffold(previewSuccessState(), ThemeMode.FLAT)
}

@Preview(name = "P-FONT · fontScale 1.3 FLAT", showBackground = true, showSystemUi = true, fontScale = 1.3f)
@Composable
private fun LibraryFontPreview() {
    LibraryPreviewScaffold(previewSuccessState(), ThemeMode.FLAT)
}
