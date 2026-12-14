package com.auroramusic.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.ui.graphics.vector.ImageVector
import com.auroramusic.app.R

/**
 * Rutas de AURORA MUSIC — ÚNICA fuente de verdad (FASE 3B).
 *
 * Ninguna pantalla escribe rutas "a mano": se referencian desde aquí para
 * evitar cadenas duplicadas y errores de tipografía.
 */
object AuroraDestinations {
    const val HOME = "home"

    /** Etapa B: destino principal Buscar (raíz de pestaña). */
    const val SEARCH = "search"

    const val LIBRARY = "library"

    /** Etapa B: destino principal Hotlist —selección personal— (raíz de pestaña). */
    const val HOTLIST = "hotlist"

    /** FASE 4: pantalla Reproductor (destino de pila, fuera de la barra inferior). */
    const val PLAYER = "player"

    /** FASE 4: vista de cola (destino de pila abierto desde el Reproductor). */
    const val QUEUE = "queue"

    /** FASE 6-2.1: Ajustes (destino de pila, punto central de configuración). */
    const val SETTINGS = "settings"

    /** FASE 6-2.2: Licencias y atribuciones (destino de pila, desde Ajustes). */
    const val LICENSES = "licenses"

    /** P3.7-C10: biblioteca de Spotify del usuario (destino de pila, desde Ajustes). */
    const val SPOTIFY_LIBRARY = "spotify_library"

    /** P3.7-C20: cola del contexto de Spotify en reproducción (desde el Reproductor). */
    const val SPOTIFY_QUEUE = "spotify_queue"

    /** FASE 7E (Etapa A): listado de álbumes de Biblioteca (destino de pila). */
    const val LIBRARY_ALBUMS = "library_albums"

    /** FASE 7E (Etapa A): listado de artistas de Biblioteca (destino de pila). */
    const val LIBRARY_ARTISTS = "library_artists"

    /** FASE 7E (Etapa A): detalle de álbum de Biblioteca (destino de pila). */
    const val LIBRARY_ALBUM_DETAIL = "library_album_detail"

    /** FASE 7E (Etapa A): detalle de artista de Biblioteca (destino de pila). */
    const val LIBRARY_ARTIST_DETAIL = "library_artist_detail"

    /**
     * Rutas del grupo Biblioteca: su raíz ([LIBRARY]) y sus destinos
     * secundarios de pila (Etapa A).
     *
     * Permite que la barra inferior mantenga Biblioteca seleccionada también
     * dentro de sus pantallas secundarias. Extensible: los futuros destinos
     * principales (Buscar, Hotlist) añadirán aquí sus propios grupos sin
     * cambiar el mecanismo (ver [primaryRouteFor]).
     */
    val LIBRARY_ROUTES: Set<String> = setOf(
        LIBRARY,
        LIBRARY_ALBUMS,
        LIBRARY_ARTISTS,
        LIBRARY_ALBUM_DETAIL,
        LIBRARY_ARTIST_DETAIL,
    )

    /**
     * Rutas del grupo Buscar (Etapa B): por ahora solo su raíz; sus futuras
     * pantallas secundarias se añadirán aquí sin cambiar el mecanismo.
     */
    val SEARCH_ROUTES: Set<String> = setOf(SEARCH)

    /**
     * Rutas del grupo Hotlist (Etapa B): por ahora solo su raíz; sus futuras
     * pantallas secundarias se añadirán aquí sin cambiar el mecanismo.
     */
    val HOTLIST_ROUTES: Set<String> = setOf(HOTLIST)

    /** Destinos principales (pestañas) en el orden de la barra inferior (Etapa B). */
    val MAIN_ROUTES: List<String> = listOf(HOME, SEARCH, LIBRARY, HOTLIST)

    /** `true` si [route] es exactamente un destino principal (pestaña raíz). */
    fun isMainRoute(route: String?): Boolean = route in MAIN_ROUTES

    /**
     * Destino principal (pestaña) al que pertenece [route] (Etapa A → B).
     *
     * Las rutas secundarias de un grupo devuelven la raíz de su pestaña; el
     * resto de rutas se devuelve sin cambios. Así, el indicador de la barra
     * inferior refleja el destino principal activo desde cualquier pantalla
     * secundaria del grupo.
     */
    fun primaryRouteFor(route: String?): String? = when (route) {
        in LIBRARY_ROUTES -> LIBRARY
        in SEARCH_ROUTES -> SEARCH
        in HOTLIST_ROUTES -> HOTLIST
        else -> route
    }

    /** Ruta de arranque. */
    const val START = HOME

    /**
     * P3.6-C3: contrato de apertura directa del Full Player desde widgets.
     * Acción propia (identidad de `PendingIntent` distinta de la apertura
     * normal) y extra booleano de solicitud. Sin ruta nueva: el destino es
     * el [PLAYER] existente.
     */
    const val OPEN_PLAYER_ACTION = "com.auroramusic.app.action.OPEN_PLAYER"
    const val OPEN_PLAYER_EXTRA = "com.auroramusic.app.extra.OPEN_PLAYER"
}

/**
 * Destino de la navegación inferior.
 *
 * @param route referencia a [AuroraDestinations].
 * @param labelRes recurso de texto localizado.
 * @param icon representación visual del destino en estado **activo**
 *   (relleno pleno, P3.3 — piel de referencia: estado activo con relleno).
 * @param iconInactive representación del destino en estado **inactivo**
 *   (contorno, P3.3 — piel de referencia: estado inactivo de contorno).
 *   Solo cambia la silueta visual; la lógica de navegación no se toca.
 * @param contentDescriptionRes descripción accesible del destino.
 */
data class AuroraDestination(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    val iconInactive: ImageVector,
    val contentDescriptionRes: Int,
)

/**
 * Los cuatro destinos principales de la barra inferior (FASE 3B → Etapa B).
 *
 * Orden: Inicio, Buscar, Biblioteca, Hotlist. `Home` y `Search` pertenecen
 * al conjunto core de iconos; `LibraryMusic` procede de
 * `material-icons-extended`, ya incluido en el proyecto desde FASE 3A.
 *
 * P3.3: cada destino declara su par relleno/contorno (la quinta ruta
 * `Queue` pertenece solo a gestos, no a la barra, y no se modifica).
 */
val AuroraBottomDestinations: List<AuroraDestination> = listOf(
    AuroraDestination(
        route = AuroraDestinations.HOME,
        labelRes = R.string.nav_home,
        icon = Icons.Filled.Home,
        iconInactive = Icons.Outlined.Home,
        contentDescriptionRes = R.string.nav_home_cd,
    ),
    AuroraDestination(
        route = AuroraDestinations.SEARCH,
        labelRes = R.string.nav_search,
        icon = Icons.Filled.Search,
        iconInactive = Icons.Outlined.Search,
        contentDescriptionRes = R.string.nav_search_cd,
    ),
    AuroraDestination(
        route = AuroraDestinations.LIBRARY,
        labelRes = R.string.nav_library,
        icon = Icons.Filled.LibraryMusic,
        iconInactive = Icons.Outlined.LibraryMusic,
        contentDescriptionRes = R.string.nav_library_cd,
    ),
    AuroraDestination(
        route = AuroraDestinations.HOTLIST,
        labelRes = R.string.nav_hotlist,
        icon = Icons.Filled.Favorite,
        iconInactive = Icons.Outlined.Favorite,
        contentDescriptionRes = R.string.nav_hotlist_cd,
    ),
)
