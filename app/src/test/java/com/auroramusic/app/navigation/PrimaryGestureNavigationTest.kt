package com.auroramusic.app.navigation

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * P2.6-D Objetivo C: lógica real de detección y destino de la navegación
 * horizontal por gestos (`horizontalSwipeDirection` +
 * `primaryGestureTarget`, las mismas funciones que usa el detector por
 * puntero en `AuroraApp`). La activación táctil física (que el gesto
 * llegue y lo consuma el componente correcto) requiere sesión en
 * dispositivo y queda fuera de estas pruebas JVM.
 */
class PrimaryGestureNavigationTest {

    private val threshold = 200f

    @Test
    fun `deslizamiento a la izquierda supera el umbral y avanza`() {
        assertEquals(-1, horizontalSwipeDirection(totalDx = -250f, totalDy = 0f, thresholdPx = threshold))
        assertEquals(-1, horizontalSwipeDirection(totalDx = -200f, totalDy = 40f, thresholdPx = threshold))
    }

    @Test
    fun `deslizamiento a la derecha supera el umbral y retrocede`() {
        assertEquals(1, horizontalSwipeDirection(totalDx = 250f, totalDy = -30f, thresholdPx = threshold))
    }

    @Test
    fun `por debajo del umbral no navega`() {
        assertEquals(0, horizontalSwipeDirection(totalDx = -199f, totalDy = 0f, thresholdPx = threshold))
        assertEquals(0, horizontalSwipeDirection(totalDx = 0f, totalDy = 0f, thresholdPx = threshold))
    }

    @Test
    fun `vertical y diagonal sin predominio no navegan`() {
        // Vertical puro (listas): dx cero aunque dy sea enorme.
        assertEquals(0, horizontalSwipeDirection(totalDx = 0f, totalDy = -400f, thresholdPx = threshold))
        // Diagonal 45°: dx == dy no supera el factor 2 de predominio.
        assertEquals(0, horizontalSwipeDirection(totalDx = -300f, totalDy = -300f, thresholdPx = threshold))
        // Casi diagonal: dx=250, dy=150 → 250 < 2*150.
        assertEquals(0, horizontalSwipeDirection(totalDx = -250f, totalDy = 150f, thresholdPx = threshold))
        // Justo por encima del factor 2 sí decide.
        assertEquals(-1, horizontalSwipeDirection(totalDx = -250f, totalDy = 124f, thresholdPx = threshold))
    }

    @Test
    fun `destinos en orden Inicio Buscar Biblioteca Hotlist Queue`() {
        assertEquals(
            listOf(
                AuroraDestinations.HOME,
                AuroraDestinations.SEARCH,
                AuroraDestinations.LIBRARY,
                AuroraDestinations.HOTLIST,
                AuroraDestinations.QUEUE,
            ),
            PRIMARY_GESTURE_ROUTES,
        )
    }

    @Test
    fun `izquierda avanza y derecha retrocede entre principales`() {
        // direction -1 = swipe izquierda (avanzar); +1 = derecha (retroceder).
        assertEquals(AuroraDestinations.SEARCH, primaryGestureTarget(AuroraDestinations.HOME, -1))
        assertEquals(AuroraDestinations.LIBRARY, primaryGestureTarget(AuroraDestinations.SEARCH, -1))
        assertEquals(AuroraDestinations.HOTLIST, primaryGestureTarget(AuroraDestinations.LIBRARY, -1))
        assertEquals(AuroraDestinations.QUEUE, primaryGestureTarget(AuroraDestinations.HOTLIST, -1))
        assertEquals(AuroraDestinations.HOTLIST, primaryGestureTarget(AuroraDestinations.QUEUE, 1))
        assertEquals(AuroraDestinations.LIBRARY, primaryGestureTarget(AuroraDestinations.HOTLIST, 1))
        assertEquals(AuroraDestinations.SEARCH, primaryGestureTarget(AuroraDestinations.LIBRARY, 1))
        assertEquals(AuroraDestinations.HOME, primaryGestureTarget(AuroraDestinations.SEARCH, 1))
    }

    @Test
    fun `sin saltos circulares en los extremos`() {
        assertNull(primaryGestureTarget(AuroraDestinations.HOME, 1))
        assertNull(primaryGestureTarget(AuroraDestinations.QUEUE, -1))
    }

    @Test
    fun `C3 punto dentro del campo de busqueda suprime la navegacion`() {
        val field = Rect(left = 55f, top = 373f, right = 1025f, bottom = 527f)
        // Centro del campo y zonas de texto habituales.
        assertTrue(isWithinRect(Offset(540f, 450f), field))
        assertTrue(isWithinRect(Offset(300f, 450f), field))
        assertTrue(isWithinRect(Offset(700f, 450f), field))
        // Esquinas interiores.
        assertTrue(isWithinRect(Offset(56f, 374f), field))
        assertTrue(isWithinRect(Offset(1024f, 526f), field))
    }

    @Test
    fun `C3 punto fuera del campo o sin limites no suprime la navegacion`() {
        val field = Rect(left = 55f, top = 373f, right = 1025f, bottom = 527f)
        // Resultados, cabecera y zonas bajo el campo: navegación libre.
        assertFalse(isWithinRect(Offset(540f, 900f), field))
        assertFalse(isWithinRect(Offset(540f, 200f), field))
        assertFalse(isWithinRect(Offset(40f, 450f), field))
        // Sin límites conocidos (null): nunca se descarta la navegación.
        assertFalse(isWithinRect(Offset(540f, 450f), null))
    }

    @Test
    fun `rutas secundarias y nulas no navegan por gesto`() {
        assertNull(primaryGestureTarget(AuroraDestinations.PLAYER, -1))
        assertNull(primaryGestureTarget(AuroraDestinations.PLAYER, 1))
        assertNull(primaryGestureTarget(AuroraDestinations.SETTINGS, -1))
        assertNull(primaryGestureTarget(AuroraDestinations.LICENSES, 1))
        assertNull(primaryGestureTarget(AuroraDestinations.LIBRARY_ALBUM_DETAIL, -1))
        assertNull(primaryGestureTarget(AuroraDestinations.LIBRARY_ARTIST_DETAIL, 1))
        assertNull(primaryGestureTarget(AuroraDestinations.LIBRARY_ALBUMS, -1))
        assertNull(primaryGestureTarget(null, -1))
        assertNull(primaryGestureTarget(AuroraDestinations.HOME, 0))
    }
}
