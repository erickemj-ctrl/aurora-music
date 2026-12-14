package com.auroramusic.app.ui.widget

import androidx.compose.ui.graphics.Color
import com.auroramusic.app.designsystem.ThemeCatalog
import com.auroramusic.app.domain.theme.ThemeMode
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Resolución de colores del widget (W2) sobre el catálogo de temas.
 *
 * El widget pinta con cinco slots del descriptor: fondo
 * (`surfaceContainerHigh`), texto principal (`onSurface`), secundario
 * (`onSurfaceVariant`), controles (`primary`) y fallback de portada
 * (`extended.decorViolet`). Se verifica que los doce temas los resuelven
 * y que el contraste texto/fondo y controles/fondo es legible.
 */
class WidgetThemeResolutionTest {

    @Test
    fun `los doce temas resuelven los cinco colores del widget`() {
        // P2.4/P2.6: 12 historicos (widgets) + AMBIENT/FLAT (solo app, jamas persistidos).
        assertEquals(14, ThemeMode.entries.size)
        for (mode in ThemeMode.entries) {
            val descriptor = ThemeCatalog.resolve(mode)
            val background = descriptor.colorScheme.surfaceContainerHigh
            val title = descriptor.colorScheme.onSurface
            val subtitle = descriptor.colorScheme.onSurfaceVariant
            val control = descriptor.colorScheme.primary
            val fallback = descriptor.extended.decorViolet
            assertTrue("$mode: fondo sin definir", background != Color.Unspecified)
            assertTrue("$mode: titulo sin definir", title != Color.Unspecified)
            assertTrue("$mode: subtitulo sin definir", subtitle != Color.Unspecified)
            assertTrue("$mode: controles sin definir", control != Color.Unspecified)
            assertTrue("$mode: fallback sin definir", fallback != Color.Unspecified)
            assertNotEquals("$mode: titulo igual al fondo", background, title)
            assertNotEquals("$mode: subtitulo igual al fondo", background, subtitle)
        }
    }

    @Test
    fun `contraste del texto del widget sobre su fondo`() {
        for (mode in ThemeMode.entries) {
            val scheme = ThemeCatalog.resolve(mode).colorScheme
            val background = scheme.surfaceContainerHigh
            val titleRatio = contrastRatio(scheme.onSurface, background)
            val subtitleRatio = contrastRatio(scheme.onSurfaceVariant, background)
            assertTrue(
                "$mode: contraste titulo/fondo $titleRatio < 4.5",
                titleRatio >= 4.5,
            )
            assertTrue(
                "$mode: contraste subtitulo/fondo $subtitleRatio < 4.5",
                subtitleRatio >= 4.5,
            )
        }
    }

    @Test
    fun `contraste de los controles del widget sobre su fondo`() {
        for (mode in ThemeMode.entries) {
            val scheme = ThemeCatalog.resolve(mode).colorScheme
            val ratio = contrastRatio(scheme.primary, scheme.surfaceContainerHigh)
            assertTrue("$mode: contraste controles/fondo $ratio < 3.0", ratio >= 3.0)
        }
    }

    @Test
    fun `formato de tiempos del widget`() {
        assertEquals("0:00", formatWidgetTime(0L))
        assertEquals("0:00", formatWidgetTime(999L))
        assertEquals("0:01", formatWidgetTime(1_000L))
        assertEquals("1:01", formatWidgetTime(61_000L))
        assertEquals("59:59", formatWidgetTime(3_599_000L))
        assertEquals("60:00", formatWidgetTime(3_600_000L))
        assertEquals("0:00", formatWidgetTime(-5L))
    }

    @Test
    fun `la igualdad de la porcion ignora la posicion dentro del mismo cubo de 5s`() {
        fun slice(positionMs: Long) = WidgetPlaybackSlice(
            title = "Canción",
            artist = "Artista",
            artworkUri = "content://media/1",
            isActive = true,
            positionMs = positionMs,
            durationMs = 180_000L,
        )
        // Mismo cubo: iguales aunque la posición exacta difiera.
        assertEquals(slice(1_000L), slice(4_999L))
        // Cubo siguiente: distintos (refresco fotográfico a los 5 s).
        assertTrue(slice(1_000L) != slice(5_000L))
        // La posición exacta del último emitido se conserva para pintar.
        assertEquals(4_999L, slice(4_999L).positionMs)
    }

    /** Luminancia relativa WCAG (componentes sRGB de Compose). */
    private fun relativeLuminance(color: Color): Double {
        fun linear(channel: Float): Double {
            val s = channel.toDouble()
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linear(color.red) +
            0.7152 * linear(color.green) +
            0.0722 * linear(color.blue)
    }

    private fun contrastRatio(first: Color, second: Color): Double {
        val l1 = relativeLuminance(first)
        val l2 = relativeLuminance(second)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }
}
