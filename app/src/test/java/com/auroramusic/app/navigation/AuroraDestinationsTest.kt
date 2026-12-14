package com.auroramusic.app.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de navegación (FASE 6-2.1): Ajustes como destino de pila, sin
 * alterar la barra inferior ni las rutas existentes de FASE 3B/4.
 */
class AuroraDestinationsTest {

    @Test
    fun `settings es un destino de pila con ruta estable`() {
        assertEquals("settings", AuroraDestinations.SETTINGS)
    }

    @Test
    fun `licenses es un destino de pila con ruta estable`() {
        assertEquals("licenses", AuroraDestinations.LICENSES)
    }

    @Test
    fun `settings no pertenece a la barra inferior`() {
        val routes = AuroraBottomDestinations.map { it.route }
        assertEquals(
            listOf(
                AuroraDestinations.HOME,
                AuroraDestinations.SEARCH,
                AuroraDestinations.LIBRARY,
                AuroraDestinations.HOTLIST,
            ),
            routes,
        )
        assertTrue(AuroraDestinations.SETTINGS !in routes)
    }

    @Test
    fun `los destinos de la barra inferior conservan sus rutas`() {
        assertEquals("home", AuroraDestinations.HOME)
        assertEquals("search", AuroraDestinations.SEARCH)
        assertEquals("library", AuroraDestinations.LIBRARY)
        assertEquals("hotlist", AuroraDestinations.HOTLIST)
        assertEquals("player", AuroraDestinations.PLAYER)
        assertEquals("queue", AuroraDestinations.QUEUE)
    }

    @Test
    fun `las rutas de destinos son unicas`() {
        val all = listOf(
            AuroraDestinations.HOME,
            AuroraDestinations.SEARCH,
            AuroraDestinations.LIBRARY,
            AuroraDestinations.HOTLIST,
            AuroraDestinations.PLAYER,
            AuroraDestinations.QUEUE,
            AuroraDestinations.SETTINGS,
            AuroraDestinations.LICENSES,
            AuroraDestinations.LIBRARY_ALBUMS,
            AuroraDestinations.LIBRARY_ARTISTS,
            AuroraDestinations.LIBRARY_ALBUM_DETAIL,
            AuroraDestinations.LIBRARY_ARTIST_DETAIL,
        )
        assertEquals(all.size, all.toSet().size)
    }

    @Test
    fun `las rutas secundarias de biblioteca resuelven a biblioteca como principal`() {
        assertEquals("library", AuroraDestinations.primaryRouteFor("library"))
        assertEquals("library", AuroraDestinations.primaryRouteFor(AuroraDestinations.LIBRARY_ALBUMS))
        assertEquals("library", AuroraDestinations.primaryRouteFor(AuroraDestinations.LIBRARY_ARTISTS))
        assertEquals("library", AuroraDestinations.primaryRouteFor(AuroraDestinations.LIBRARY_ALBUM_DETAIL))
        assertEquals("library", AuroraDestinations.primaryRouteFor(AuroraDestinations.LIBRARY_ARTIST_DETAIL))
    }

    @Test
    fun `los destinos principales se resuelven a si mismos y el nulo se conserva`() {
        for (route in AuroraDestinations.MAIN_ROUTES) {
            assertEquals(route, AuroraDestinations.primaryRouteFor(route))
        }
        assertEquals(null, AuroraDestinations.primaryRouteFor(null))
        assertEquals("player", AuroraDestinations.primaryRouteFor(AuroraDestinations.PLAYER))
        assertEquals("queue", AuroraDestinations.primaryRouteFor(AuroraDestinations.QUEUE))
    }

    @Test
    fun `isMainRoute distingue las raices de pestaña de las secundarias`() {
        assertEquals(
            listOf("home", "search", "library", "hotlist"),
            AuroraDestinations.MAIN_ROUTES,
        )
        assertTrue(AuroraDestinations.isMainRoute(AuroraDestinations.SEARCH))
        assertTrue(AuroraDestinations.isMainRoute(AuroraDestinations.HOTLIST))
        assertTrue(!AuroraDestinations.isMainRoute(AuroraDestinations.LIBRARY_ALBUMS))
        assertTrue(!AuroraDestinations.isMainRoute(AuroraDestinations.PLAYER))
        assertTrue(!AuroraDestinations.isMainRoute(AuroraDestinations.QUEUE))
        assertTrue(!AuroraDestinations.isMainRoute(null))
    }

    @Test
    fun `la ruta de arranque sigue siendo home`() {
        assertEquals(AuroraDestinations.HOME, AuroraDestinations.START)
    }
}
