package com.auroramusic.app.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * P3.5-G — Lógica pura de interacción del Mini Player (sin Android):
 *
 * - [HeartTapGate] decide si el `up` sobre el corazón se consume (tap:
 *   suprime la apertura) o se deja libre (arrastre: llega al detector de
 *   Swipe Up de la tarjeta).
 * - [nowPlayingSwipeUp] es el predicado único del Swipe Up (umbral +
 *   predominio vertical), independiente del origen del gesto.
 *
 * Estos tests prueban la lógica; no prueban por sí solos el comportamiento
 * de un dedo real (pendiente de validación física autorizada).
 */
class NowPlayingBarGestureTest {

    private val touchSlop = 18f
    private val swipeThreshold = 132f // 48 dp a 2,75 px/dp

    // 1) Toque sin movimiento sobre el corazón: consume el up (no navega).
    @Test
    fun `tap on heart without movement is consumed`() {
        val gate = HeartTapGate(touchSlop)
        gate.begin(100f, 100f)
        assertTrue(gate.end(100f, 100f))
        assertFalse(nowPlayingSwipeUp(0f, 0f, swipeThreshold))
    }

    // 2) Swipe Up iniciado sobre el corazón: no consume; el gesto llega al
    //    detector y el predicado abre el Full Player.
    @Test
    fun `swipe up from heart is not consumed and opens player`() {
        val gate = HeartTapGate(touchSlop)
        gate.begin(100f, 300f)
        gate.onMove(100f, 200f)
        gate.onMove(100f, 100f)
        assertFalse(gate.end(100f, 100f))
        assertTrue(nowPlayingSwipeUp(totalDxPx = 0f, totalDyPx = -200f, thresholdPx = swipeThreshold))
    }

    // 3) Swipe Up iniciado fuera del corazón: el mismo predicado (el origen
    //    no influye; la puerta del corazón ni siquiera participa).
    @Test
    fun `swipe up outside heart keeps existing behavior`() {
        assertTrue(nowPlayingSwipeUp(totalDxPx = 10f, totalDyPx = -200f, thresholdPx = swipeThreshold))
        // Sin gesto previo en la puerta, un up ajeno nunca se consume.
        assertFalse(HeartTapGate(touchSlop).end(0f, 0f))
    }

    // 4) Arrastre horizontal sobre el corazón: no consume como tap y el
    //    predicado no abre (sin predominio vertical).
    @Test
    fun `horizontal drag on heart does not open player`() {
        val gate = HeartTapGate(touchSlop)
        gate.begin(0f, 100f)
        gate.onMove(120f, 100f)
        assertFalse(gate.end(200f, 100f))
        assertFalse(nowPlayingSwipeUp(totalDxPx = 200f, totalDyPx = 0f, thresholdPx = swipeThreshold))
        assertFalse(nowPlayingSwipeUp(totalDxPx = 200f, totalDyPx = -150f, thresholdPx = swipeThreshold))
    }

    // 5) Movimiento insuficiente: por debajo del umbral no hay Swipe Up;
    //    un micro-movimiento (<= touch slop) cuenta como tap y se consume.
    @Test
    fun `insufficient movement does not activate swipe up`() {
        assertFalse(nowPlayingSwipeUp(totalDxPx = 0f, totalDyPx = -50f, thresholdPx = swipeThreshold))
        val gate = HeartTapGate(touchSlop)
        gate.begin(100f, 100f)
        gate.onMove(102f, 96f)
        assertTrue(gate.end(102f, 96f))
    }

    // 6) Cancelación: reinicia el estado; el siguiente gesto se evalúa limpio.
    @Test
    fun `cancellation leaves no locked state`() {
        val gate = HeartTapGate(touchSlop)
        gate.begin(100f, 300f)
        gate.onMove(100f, 100f) // supera slop
        gate.cancel()
        assertFalse(gate.end(100f, 100f)) // ya no hay gesto en curso
        gate.begin(50f, 50f)
        assertTrue(gate.end(50f, 50f)) // un tap posterior funciona igual
    }

    // 7) Toque normal fuera del corazón: sin puerta de por medio el tap de
    //    la tarjeta conserva su comportamiento (nada que consumir aquí).
    @Test
    fun `normal tap elsewhere is untouched by heart gate`() {
        val gate = HeartTapGate(touchSlop)
        assertFalse(gate.end(500f, 500f))
        assertFalse(nowPlayingSwipeUp(totalDxPx = 0f, totalDyPx = 0f, thresholdPx = swipeThreshold))
    }

    // 8) Sin efectos sobre favoritos/Hotlist: la lógica es pura y repetible
    //    (mismas entradas -> mismas salidas; sin estado entre llamadas).
    @Test
    fun `gesture logic is pure and repeatable`() {
        repeat(3) {
            assertTrue(nowPlayingSwipeUp(0f, -200f, swipeThreshold))
            val gate = HeartTapGate(touchSlop)
            gate.begin(10f, 10f)
            assertEquals(true, gate.end(10f, 10f))
        }
    }
}
