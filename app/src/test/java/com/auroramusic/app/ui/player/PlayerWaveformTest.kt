package com.auroramusic.app.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas JVM de la waveform decorativa determinista (P3.5 §3.3): misma
 * semilla ⇒ misma silueta; alturas en rango; semillas distintas ⇒ siluetas
 * distintas. La función bajo prueba es pura (sin Android ni Compose).
 */
class PlayerWaveformTest {

    @Test
    fun `deterministic - same seed produces same heights`() {
        val first = waveformHeights(waveformSeed(42L, "Dream Bigger"), 64)
        val second = waveformHeights(waveformSeed(42L, "Dream Bigger"), 64)
        assertEquals(first, second)
    }

    @Test
    fun `heights stay within normalized range`() {
        val heights = waveformHeights(waveformSeed(7L, "Cancion"), 64)
        assertEquals(64, heights.size)
        assertTrue(heights.all { it in 0.18f..1f })
    }

    @Test
    fun `different tracks produce different silhouettes`() {
        val a = waveformHeights(waveformSeed(1L, "Uno"), 48)
        val b = waveformHeights(waveformSeed(2L, "Dos"), 48)
        assertNotEquals(a, b)
    }

    @Test
    fun `silhouette is not flat`() {
        val heights = waveformHeights(waveformSeed(99L, "Plana?"), 64)
        val spread = heights.max() - heights.min()
        assertTrue("spread=$spread", spread > 0.25f)
    }

    @Test
    fun `non-positive bar count yields empty list`() {
        assertEquals(emptyList<Float>(), waveformHeights(123L, 0))
        assertEquals(emptyList<Float>(), waveformHeights(123L, -3))
    }
}
