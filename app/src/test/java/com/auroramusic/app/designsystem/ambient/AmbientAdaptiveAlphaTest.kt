package com.auroramusic.app.designsystem.ambient

import androidx.compose.ui.graphics.Color
import com.auroramusic.app.designsystem.adaptiveScrimAlpha
import com.auroramusic.app.designsystem.adaptiveTintAlpha
import org.junit.Assert.assertEquals
import org.junit.Test

/** P3.7-C17: alfas adaptativos del fondo ambiental (puros). */
class AmbientAdaptiveAlphaTest {

    private fun palette(dominant: Color, luminance: Float) = AmbientPalette(
        sourceUri = "x",
        pixels = IntArray(16),
        dominant = dominant,
        average = null,
        sourceLuminance = luminance,
        darkenFactor = 0.5f,
    )

    @Test
    fun `sin paleta se usan los valores base`() {
        assertEquals(0.18f, adaptiveTintAlpha(null), 0.001f)
        assertEquals(0.35f, adaptiveScrimAlpha(0.35f, null), 0.001f)
    }

    @Test
    fun `tinte sube con saturacion y baja con portada clara`() {
        // Saturado (S=0.9), luminancia media: 0.12 + 0.9*0.16 = 0.264 -> clamp 0.26.
        val vivid = palette(Color(red = 1f, green = 0.2f, blue = 0.1f), luminance = 0.2f)
        assertEquals(0.26f, adaptiveTintAlpha(vivid), 0.001f)
        // Gris (S=0): 0.12.
        val grey = palette(Color(red = 0.5f, green = 0.5f, blue = 0.5f), luminance = 0.2f)
        assertEquals(0.12f, adaptiveTintAlpha(grey), 0.001f)
        // S=0.5 y luminancia 0.6: 0.12 + 0.08 - 0.25*0.12 = 0.17.
        val bright = palette(Color(red = 1f, green = 0.5f, blue = 0.5f), luminance = 0.6f)
        assertEquals(0.17f, adaptiveTintAlpha(bright), 0.001f)
    }

    @Test
    fun `scrim compensa por luminancia con clamp`() {
        val bright = palette(Color.Red, luminance = 0.6f)
        assertEquals(0.43f, adaptiveScrimAlpha(0.35f, bright), 0.001f)
        val dark = palette(Color.Red, luminance = 0.10f)
        assertEquals(0.30f, adaptiveScrimAlpha(0.35f, dark), 0.001f)
        val mid = palette(Color.Red, luminance = 0.25f)
        assertEquals(0.35f, adaptiveScrimAlpha(0.35f, mid), 0.001f)
        // Clamps de seguridad.
        assertEquals(0.65f, adaptiveScrimAlpha(0.65f, bright), 0.001f)
        assertEquals(0.15f, adaptiveScrimAlpha(0.15f, dark), 0.001f)
    }
}
