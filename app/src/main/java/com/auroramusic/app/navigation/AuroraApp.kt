package com.auroramusic.app.navigation

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.auroramusic.app.designsystem.AuroraSpacing
import com.auroramusic.app.domain.theme.ThemeMode
import com.auroramusic.app.ui.demo.DemoScreen
import com.auroramusic.app.ui.hotlist.HotlistScreen
import com.auroramusic.app.ui.library.AlbumDetailScreen
import com.auroramusic.app.ui.library.AlbumsScreen
import com.auroramusic.app.ui.library.ArtistDetailScreen
import com.auroramusic.app.ui.library.ArtistsScreen
import com.auroramusic.app.ui.library.LibraryScreen
import com.auroramusic.app.ui.library.SearchScreen
import com.auroramusic.app.ui.player.NowPlayingBar
import com.auroramusic.app.ui.player.PlayerScreen
import com.auroramusic.app.ui.library.LibraryViewModel
import com.auroramusic.app.ui.player.PlayerViewModel
import com.auroramusic.app.ui.player.QueueScreen
import com.auroramusic.app.ui.OpenPlayerAction
import com.auroramusic.app.ui.OpenPlayerRequest
import com.auroramusic.app.ui.OpenPlayerRequestStatus
import com.auroramusic.app.ui.resolveOpenPlayerAction
import com.auroramusic.app.ui.settings.LicensesScreen
import com.auroramusic.app.ui.settings.SettingsScreen

/**
 * Contenedor de navegación de AURORA MUSIC (FASE 3B → FASE 4 → FASE 4B).
 *
 * - [NavHost] con cuatro destinos: Inicio (`DemoScreen`, la pantalla
 *   de demostración de FASE 3A conservada), Biblioteca, Reproductor
 *   (FASE 4, destino de pila: se abre desde la mini-barra y NO añade
 *   un tercer ítem a la barra inferior) y **Cola** (FASE 4B, destino de
 *   pila abierto SOLO desde el botón de cola del Reproductor; «atrás»
 *   vuelve al Reproductor).
 * - Barra inferior con indicador del destino activo (dos destinos, sin
 *   cambios respecto de FASE 3B).
 * - FASE 4: mini-barra «reproduciendo ahora» encima de la barra
 *   inferior mientras haya cola cargada (se oculta dentro de las
 *   pantallas Reproductor y Cola, donde ya están los controles/la cola).
 * - `contentWindowInsets = 0`: cada pantalla controla su propio `statusBarsPadding`
 *   y el padding inferior lo aporta la barra de navegación (evita doble inset).
 * - "Atrás": lo gestiona por defecto el `NavHost` (de Biblioteca vuelve a
 *   Inicio; desde Inicio sale de la aplicación).
 *
 * La reproducción NO se reinicia al navegar: el estado vive en el singleton
 * [com.auroramusic.app.player.PlayerManager] compartido por todas las
 * pantallas (mini-barra, Reproductor y Cola usan el mismo [PlayerViewModel]).
 *
 * El tema se aplica FUERA de este contenedor (en [com.auroramusic.app.MainActivity]),
 * de modo que un cambio afecta de forma inmediata a todos los destinos.
 */
@Composable
fun AuroraApp(
    storedThemeMode: ThemeMode,
    ambientEnabled: Boolean,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAmbientEnabledChange: (Boolean) -> Unit,
    // P3.6-C3: solicitud de apertura desde widget (null = ninguna).
    openPlayerRequest: OpenPlayerRequest? = null,
    onOpenPlayerRequestHandled: (String, OpenPlayerRequestStatus) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    // Etapa A: destino principal activo para el indicador de la barra
    // inferior. Las pantallas secundarias de un grupo (p. ej. las de
    // Biblioteca) resuelven a su raíz, de modo que su pestaña permanece
    // seleccionada. La visibilidad del mini reproductor sigue usando la ruta
    // real (`currentRoute`), sin cambios.
    val selectedTabRoute = AuroraDestinations.primaryRouteFor(currentRoute)

    // Navegación entre pestañas (Etapa B): pila real de visitas. Cada cambio
    // de pestaña APILA la nueva raíz (launchSingleTop evita duplicar la misma
    // pestaña consecutivamente) sin popUpTo a Inicio, de modo que el Back del
    // sistema deshace la secuencia de destinos principales visitados
    // (HOTLIST → LIBRARY → SEARCH → HOME) y, al agotarse en Inicio, sale de
    // la aplicación. Las pantallas secundarias (PLAYER, QUEUE, detalles de
    // Biblioteca…) son pushes encima de la pestaña actual: su Back deshace
    // primero la pila secundaria y nunca altera el orden de visitas.
    // `restoreState` se conserva para reutilizar el estado guardado de un
    // destino cuando Navigation lo restaura.
    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            launchSingleTop = true
            restoreState = true
        }
    }

    // P2.6-G (C3): límites reales del campo de búsqueda en coordenadas de
    // ventana, reportados por SearchScreen vía onGloballyPositioned (se
    // actualizan en cada cambio de layout; null fuera de Buscar).
    var searchFieldBoundsInWindow by remember { mutableStateOf<Rect?>(null) }
    var navHostCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    // P2.6-D Objetivo C + corrección P2.6-F: navegación horizontal por
    // gestos entre los cinco destinos principales.
    //
    // Estrategia (P2.6-F): `detectHorizontalDragGestures` de Foundation en
    // el contenedor del NavHost. El detector delega en el arbitraje de
    // slop/orientación de Compose: los hijos (listas verticales, carruseles
    // LazyRow, arrastre de Queue, slider, selección de texto) reciben los
    // eventos primero y, si reclaman el gesto, este detector se cancela;
    // si el movimiento es horizontal y nadie lo reclama, se decide al
    // superar el umbral con predominio |dx| > 2·|dy| sobre el desplazamiento
    // total desde el `down`. El detector manual anterior (observación en
    // Main + aborto al primer consumo) moría sobre cualquier contenido
    // scrollable: el hijo consumía tras el touch-slop (~18dp), mucho antes
    // del umbral de 72dp, así que solo funcionaba en cabeceras/zonas vacías.
    val gestureModifier = Modifier.pointerInput(currentRoute) {
        if (currentRoute !in PRIMARY_GESTURE_ROUTES) return@pointerInput
        val thresholdPx = 72.dp.toPx()
        var startPosition = Offset.Zero
        var triggered = false
        var downInWindow: Offset? = null
        var suppressedForField = false
        detectHorizontalDragGestures(
            onDragStart = { offset ->
                startPosition = offset
                triggered = false
                // C3: origen del gesto en coordenadas de ventana (misma
                // referencia que los límites del campo). Si nació sobre
                // el campo de texto, este gesto nunca navega.
                val downWindow = navHostCoordinates?.localToWindow(offset)
                downInWindow = downWindow
                suppressedForField = currentRoute == AuroraDestinations.SEARCH &&
                    downWindow != null &&
                    isWithinRect(downWindow, searchFieldBoundsInWindow)
            },
            onHorizontalDrag = { change, _ ->
                if (!triggered) {
                    if (!suppressedForField) {
                    val direction = horizontalSwipeDirection(
                        totalDx = change.position.x - startPosition.x,
                        totalDy = change.position.y - startPosition.y,
                        thresholdPx = thresholdPx,
                    )
                    if (direction != 0) {
                        primaryGestureTarget(currentRoute, direction)?.let { target ->
                            navigateToTab(target)
                        }
                        change.consume()
                        triggered = true
                    }
                    }
                }
            },
            onDragEnd = { triggered = false },
            onDragCancel = { triggered = false },
        )
    }

    // Estado del reproductor compartido (singleton) para la mini-barra.
    // P3.7-C11: displayState unifica local y Spotify (App Remote); la mini
    // aparece y manda sobre el motor activo sin cambiar de interfaz.
    val playerViewModel: PlayerViewModel = hiltViewModel()
    val playbackState by playerViewModel.displayState.collectAsStateWithLifecycle()
    // P3.7-C18: estado de Spotify para el corazón de la mini en ese modo.
    val spotifyNow by playerViewModel.spotifyNowPlaying.collectAsStateWithLifecycle()

    // P3.7-C11b: la autorización de App Remote se lanza desde la Activity
    // principal; se registra una vez para todo el árbol.
    val hostActivity = LocalContext.current as? Activity
    LaunchedEffect(hostActivity) {
        hostActivity?.let(playerViewModel::attachRemoteActivity)
    }

    // P3.6-C3: consumo idempotente de la solicitud de apertura del Full
    // Player originada en un widget. Solo actúa con una solicitud PENDING,
    // NavHost ya compuesto (ruta conocida) y se cierra DESPUÉS de navegar:
    // una re-entrega tras muerte de proceso cae en SATISFIED (no-op).
    // Revisión global: si PLAYER existe en cualquier posición válida del
    // back stack se regresa a esa entrada (conservando el origen debajo);
    // si no existe, se navega de forma normal; sin cola, no se navega.
    LaunchedEffect(openPlayerRequest?.id, currentRoute, playbackState.hasQueue) {
        val request = openPlayerRequest ?: return@LaunchedEffect
        if (request.status != OpenPlayerRequestStatus.PENDING) return@LaunchedEffect
        // P3.6-C3-G: la ruta superior autoritativa es la del back stack real
        // (el estado de Compose puede ir una transición por detrás). Sin
        // entradas todavía, la decisión es WAIT (no se consume).
        val backStack = navController.currentBackStack.value
        val topRoute = backStack.lastOrNull()?.destination?.route ?: currentRoute
        val action = resolveOpenPlayerAction(
            topRoute = topRoute,
            hasQueue = playbackState.hasQueue,
            backStackRoutes = backStack.mapNotNull { it.destination.route },
            playerRoute = AuroraDestinations.PLAYER,
        )
        when (action) {
            OpenPlayerAction.WAIT -> return@LaunchedEffect
            OpenPlayerAction.DISMISS_NO_QUEUE ->
                onOpenPlayerRequestHandled(request.id, OpenPlayerRequestStatus.DISMISSED_NO_QUEUE)
            OpenPlayerAction.SATISFIED ->
                onOpenPlayerRequestHandled(request.id, OpenPlayerRequestStatus.SATISFIED_ALREADY_OPEN)
            OpenPlayerAction.POP_TO_PLAYER -> {
                // Por RUTA (no por entry.id: el Int de popBackStack(Int,…) es
                // un destinationId; pasar el id de entrada no encontraba nada
                // y el pop fallaba en silencio dejando QUEUE visible).
                val popped = navController.popBackStack(
                    AuroraDestinations.PLAYER,
                    inclusive = false,
                )
                if (!popped) {
                    navController.navigate(AuroraDestinations.PLAYER) { launchSingleTop = true }
                }
                onOpenPlayerRequestHandled(request.id, OpenPlayerRequestStatus.CONSUMED)
            }
            OpenPlayerAction.NAVIGATE_TO_PLAYER -> {
                navController.navigate(AuroraDestinations.PLAYER) { launchSingleTop = true }
                onOpenPlayerRequestHandled(request.id, OpenPlayerRequestStatus.CONSUMED)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            // FASE 7D-1: separación vertical (8 dp) entre el mini reproductor
            // y la navegación inferior: la tarjeta no queda pegada al divisor
            // de navegación. Los insets siguen resolviéndose en un único
            // nivel (navigationBarsPadding de AuroraBottomBar).
            Column(verticalArrangement = Arrangement.spacedBy(AuroraSpacing.sm)) {
                if (playbackState.hasQueue &&
                    currentRoute != AuroraDestinations.PLAYER &&
                    currentRoute != AuroraDestinations.QUEUE
                ) {
                    NowPlayingBar(
                        state = playbackState,
                        onOpenPlayer = {
                            navController.navigate(AuroraDestinations.PLAYER) {
                                launchSingleTop = true
                            }
                        },
                        onTogglePlayPause = playerViewModel::togglePlayPause,
                        onNext = playerViewModel::next,
                        spotifyState = spotifyNow,
                    )
                }
                AuroraBottomBar(
                    currentRoute = selectedTabRoute,
                    destinations = AuroraBottomDestinations,
                    onNavigate = { destination -> navigateToTab(destination.route) },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AuroraDestinations.START,
            modifier = Modifier
                .padding(innerPadding)
                .onGloballyPositioned { navHostCoordinates = it }
                .then(gestureModifier),
        ) {
            composable(AuroraDestinations.HOME) {
                DemoScreen(
                    onOpenAppSettings = {
                        navController.navigate(AuroraDestinations.SETTINGS) {
                            launchSingleTop = true
                        }
                    },
                    // Etapa D (autorizado): Inicio abre los detalles existentes
                    // de Biblioteca (la selección viaja en el LibraryViewModel
                    // compartido; el detalle se apila sobre Inicio y Back
                    // regresa a Inicio sin alterar el historial de pestañas).
                    onOpenAlbumDetail = {
                        navController.navigate(AuroraDestinations.LIBRARY_ALBUM_DETAIL) {
                            launchSingleTop = true
                        }
                    },
                    onOpenArtistDetail = {
                        navController.navigate(AuroraDestinations.LIBRARY_ARTIST_DETAIL) {
                            launchSingleTop = true
                        }
                    },
                    // P3.7-C13: desde Inicio se abre la biblioteca de Spotify.
                    onOpenSpotifyLibrary = {
                        navController.navigate(AuroraDestinations.SPOTIFY_LIBRARY) {
                            launchSingleTop = true
                        }
                    },
                    // P3.7-C29: género → búsqueda con la consulta prellenada.
                    onOpenSearch = { query ->
                        LibraryViewModel.pendingSearchQuery = query
                        navController.navigate(AuroraDestinations.SEARCH) {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(AuroraDestinations.LIBRARY) {
                LibraryScreen(
                    onOpenAppSettings = {
                        navController.navigate(AuroraDestinations.SETTINGS) {
                            launchSingleTop = true
                        }
                    },
                    onOpenAlbums = {
                        navController.navigate(AuroraDestinations.LIBRARY_ALBUMS) {
                            launchSingleTop = true
                        }
                    },
                    onOpenArtists = {
                        navController.navigate(AuroraDestinations.LIBRARY_ARTISTS) {
                            launchSingleTop = true
                        }
                    },
                )
            }
            // FASE 7E: categorías de Biblioteca (destinos de pila; «atrás»
            // vuelve a Biblioteca). El álbum/artista seleccionado viaja en el
            // LibraryViewModel compartido (scope de actividad), sin argumentos
            // codificados en la ruta.
            composable(AuroraDestinations.LIBRARY_ALBUMS) {
                AlbumsScreen(
                    onOpenDetail = {
                        navController.navigate(AuroraDestinations.LIBRARY_ALBUM_DETAIL) {
                            launchSingleTop = true
                        }
                    },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(AuroraDestinations.LIBRARY_ARTISTS) {
                ArtistsScreen(
                    onOpenDetail = {
                        navController.navigate(AuroraDestinations.LIBRARY_ARTIST_DETAIL) {
                            launchSingleTop = true
                        }
                    },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(AuroraDestinations.LIBRARY_ALBUM_DETAIL) {
                AlbumDetailScreen(onBack = { navController.popBackStack() })
            }
            composable(AuroraDestinations.LIBRARY_ARTIST_DETAIL) {
                ArtistDetailScreen(onBack = { navController.popBackStack() })
            }
            // Etapa B: destinos principales Buscar y Hotlist (raíces de pestaña;
            // su historial de visitas lo gestiona tabHistory + BackHandler).
            composable(AuroraDestinations.SEARCH) {
                // Etapa E: desde Buscar se abren los detalles existentes de
                // Biblioteca (selección en el VM compartido; Back regresa a
                // Buscar conservando su consulta).
                SearchScreen(
                    onOpenAlbumDetail = {
                        navController.navigate(AuroraDestinations.LIBRARY_ALBUM_DETAIL) {
                            launchSingleTop = true
                        }
                    },
                    onOpenArtistDetail = {
                        navController.navigate(AuroraDestinations.LIBRARY_ARTIST_DETAIL) {
                            launchSingleTop = true
                        }
                    },
                    onSearchFieldBoundsChanged = { bounds ->
                        searchFieldBoundsInWindow = bounds
                    },
                )
            }
            composable(AuroraDestinations.HOTLIST) {
                HotlistScreen()
            }
            composable(AuroraDestinations.PLAYER) {
                PlayerScreen(
                    onBack = { navController.popBackStack() },
                    onOpenQueue = {
                        // P3.7-C20: cola según el motor al mando.
                        val route = if (playerViewModel.isSpotifyActive.value) {
                            AuroraDestinations.SPOTIFY_QUEUE
                        } else {
                            AuroraDestinations.QUEUE
                        }
                        navController.navigate(route) {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(AuroraDestinations.SPOTIFY_QUEUE) {
                com.auroramusic.app.ui.spotify.SpotifyQueueScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(AuroraDestinations.QUEUE) {
                QueueScreen(
                    onBack = { navController.popBackStack() },
                    onOpenPlayer = {
                        navController.navigate(AuroraDestinations.PLAYER) {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(AuroraDestinations.SETTINGS) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    storedThemeMode = storedThemeMode,
                    ambientEnabled = ambientEnabled,
                    onThemeModeChange = onThemeModeChange,
                    onAmbientEnabledChange = onAmbientEnabledChange,
                    onOpenLicenses = {
                        navController.navigate(AuroraDestinations.LICENSES) {
                            launchSingleTop = true
                        }
                    },
                    onOpenSpotifyLibrary = {
                        navController.navigate(AuroraDestinations.SPOTIFY_LIBRARY) {
                            launchSingleTop = true
                        }
                    },
                )
            }
            // P3.7-C10: biblioteca de Spotify (catálogo + emparejamiento local
            // + control remoto); destino de pila desde Ajustes.
            composable(AuroraDestinations.SPOTIFY_LIBRARY) {
                com.auroramusic.app.ui.spotify.SpotifyLibraryScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(AuroraDestinations.LICENSES) {
                LicensesScreen(onBack = { navController.popBackStack() })
            }
        }
    }

}

/**
 * P2.6-D Objetivo C: destinos que admiten navegación horizontal por
 * gestos — los cuatro principales de la barra inferior más Queue, en el
 * orden de la lista aprobada: Inicio → Buscar → Biblioteca → Hotlist →
 * Queue. El resto (detalles, reproductor, ajustes, licencias) queda fuera.
 */
internal val PRIMARY_GESTURE_ROUTES: List<String> = listOf(
    AuroraDestinations.HOME,
    AuroraDestinations.SEARCH,
    AuroraDestinations.LIBRARY,
    AuroraDestinations.HOTLIST,
    AuroraDestinations.QUEUE,
)

/**
 * Clasifica un desplazamiento acumulado: devuelve `-1` si es un swipe a la
 * izquierda (avanzar), `+1` a la derecha (retroceder) o `0` si no debe
 * navegar (bajo umbral, vertical o diagonal sin predominio horizontal
 * claro: se exige `|dx| > 2·|dy|`).
 */
internal fun horizontalSwipeDirection(
    totalDx: Float,
    totalDy: Float,
    thresholdPx: Float,
): Int {
    val adx = abs(totalDx)
    return if (adx >= thresholdPx && adx > 2f * abs(totalDy)) {
        if (totalDx < 0f) -1 else 1
    } else {
        0
    }
}

/**
 * Destino principal tras un gesto: `-1` (izquierda) avanza al siguiente,
 * `+1` (derecha) retrocede al anterior, en [PRIMARY_GESTURE_ROUTES].
 * Sin saltos circulares: en los extremos o fuera de la lista devuelve `null`.
 */
/**
 * P2.6-G (C3): `true` si [point] cae dentro de [rect] (bordes inclusivos
 * según `Rect.contains`); `null` (sin límites conocidos) → `false`
 * (nunca se suprime la navegación por falta de información).
 */
internal fun isWithinRect(point: Offset, rect: Rect?): Boolean =
    rect?.contains(point) ?: false

internal fun primaryGestureTarget(currentRoute: String?, direction: Int): String? {
    if (direction == 0) return null
    val index = PRIMARY_GESTURE_ROUTES.indexOf(currentRoute)
    if (index < 0) return null
    val targetIndex = index + if (direction < 0) 1 else -1
    return PRIMARY_GESTURE_ROUTES.getOrNull(targetIndex)
}
