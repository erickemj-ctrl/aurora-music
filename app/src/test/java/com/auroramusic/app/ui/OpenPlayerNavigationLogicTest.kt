package com.auroramusic.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * P3.6-C3-G: lógica pura de decisión de consumo de solicitudes OPEN_PLAYER
 * (la misma que usa `AuroraApp`). Cubre los casos de navegación exigidos:
 * PLAYER→QUEUE→OPEN_PLAYER, PLAYER profundo, PLAYER actual/ausente, sin
 * cola, NavHost no listo y duplicados por ruta (no por entry id).
 */
class OpenPlayerNavigationLogicTest {

    private val PLAYER = "player"
    private val QUEUE = "queue"

    private fun resolve(top: String?, queue: Boolean, stack: List<String>) =
        resolveOpenPlayerAction(top, queue, stack, PLAYER)

    @Test
    fun `PLAYER sobre QUEUE regresa al PLAYER existente`() {
        assertEquals(
            OpenPlayerAction.POP_TO_PLAYER,
            resolve(QUEUE, true, listOf("home", PLAYER, QUEUE)),
        )
    }

    @Test
    fun `PLAYER mas profundo con intermedios tambien regresa a el`() {
        assertEquals(
            OpenPlayerAction.POP_TO_PLAYER,
            resolve("library_album_detail", true, listOf("library", PLAYER, "library_album_detail")),
        )
        assertEquals(
            OpenPlayerAction.POP_TO_PLAYER,
            resolve(QUEUE, true, listOf(PLAYER, QUEUE)),
        )
    }

    @Test
    fun `PLAYER ya actual se satisface sin navegar`() {
        assertEquals(OpenPlayerAction.SATISFIED, resolve(PLAYER, true, listOf("home", PLAYER)))
    }

    @Test
    fun `PLAYER ausente con cola navega`() {
        assertEquals(
            OpenPlayerAction.NAVIGATE_TO_PLAYER,
            resolve("home", true, listOf("home")),
        )
        assertEquals(
            OpenPlayerAction.NAVIGATE_TO_PLAYER,
            resolve("search", true, listOf("home", "search")),
        )
    }

    @Test
    fun `sin cola se descarta aunque PLAYER exista`() {
        assertEquals(
            OpenPlayerAction.DISMISS_NO_QUEUE,
            resolve("home", false, listOf("home")),
        )
        assertEquals(
            OpenPlayerAction.DISMISS_NO_QUEUE,
            resolve(PLAYER, false, listOf(PLAYER)),
        )
    }

    @Test
    fun `sin ruta superior se espera sin consumir`() {
        // NavHost restaurándose / aún no listo: WAIT no depende de la cola.
        assertEquals(OpenPlayerAction.WAIT, resolve(null, true, emptyList()))
        assertEquals(OpenPlayerAction.WAIT, resolve(null, false, emptyList()))
    }

    @Test
    fun `doble entrada PLAYER en pila sigue resolviendose a pop`() {
        assertEquals(
            OpenPlayerAction.POP_TO_PLAYER,
            resolve(QUEUE, true, listOf(PLAYER, "home", PLAYER, QUEUE)),
        )
    }
}
