package com.auroramusic.app.ui.widget

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.auroramusic.app.designsystem.AuroraPalette
import com.auroramusic.app.designsystem.ThemeCatalog
import com.auroramusic.app.domain.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * P3.6-C3 — Contratos puros de widgets verificables en JVM:
 * contraste por slot en FLAT (Alternativa B), presupuestos W1/W2/W3 y
 * heredados corregidos en C2-R2. Sin Android ni Compose runtime.
 */
class WidgetContractsC3Test {

    // ── C2.1/C2.2: resolución FLAT por slot ────────────────────────────────

    @Test
    fun `FLAT mantiene slots historicos cuando superan el contraste`() {
        for (mode in ThemeMode.WIDGET_THEME_MODES) {
            val descriptor = ThemeCatalog.resolve(mode)
            val colors = resolveWidgetColors(descriptor, flat = true, accent = descriptor.colorScheme.primary)
            assertEquals("$mode fondo", AuroraPalette.FlatBase, colors.background)
            if (widgetContrastRatio(descriptor.colorScheme.onSurface, AuroraPalette.FlatBase) >= 4.5) {
                assertEquals("$mode onSurface intacto", descriptor.colorScheme.onSurface, colors.title)
            }
            if (widgetContrastRatio(descriptor.colorScheme.onSurfaceVariant, AuroraPalette.FlatBase) >= 4.5) {
                assertEquals("$mode onVariant intacto", descriptor.colorScheme.onSurfaceVariant, colors.subtitle)
            }
            if (widgetContrastRatio(descriptor.colorScheme.primary, AuroraPalette.FlatBase) >= 3.0) {
                assertEquals("$mode primary intacto", descriptor.colorScheme.primary, colors.control)
            }
        }
    }

    @Test
    fun `LIGHT y ARCTIC_SILVER caen al slot DARK solo donde fallan`() {
        val dark = ThemeCatalog.DARK
        // LIGHT: con FlatBase #000000, su primario VioletDeep tiene contraste
        // suficiente y NO cae a DARK.
        val lightDescriptor = ThemeCatalog.resolve(ThemeMode.LIGHT)
        val lightColors = resolveWidgetColors(lightDescriptor, flat = true, accent = lightDescriptor.colorScheme.primary)
        assertEquals("LIGHT titulo a DARK", dark.colorScheme.onSurface, lightColors.title)
        assertEquals("LIGHT subtitulo a DARK", dark.colorScheme.onSurfaceVariant, lightColors.subtitle)
        assertEquals("LIGHT control conserva primario", lightDescriptor.colorScheme.primary, lightColors.control)
        assertTrue(widgetContrastRatio(lightColors.title, lightColors.background) >= 4.5)
        assertTrue(widgetContrastRatio(lightColors.subtitle, lightColors.background) >= 4.5)
        assertTrue(widgetContrastRatio(lightColors.control, lightColors.background) >= 3.0)
        // ARCTIC_SILVER: su primario azul SÍ cae a DARK (contraste insuficiente).
        val arcticDescriptor = ThemeCatalog.resolve(ThemeMode.ARCTIC_SILVER)
        val arcticColors = resolveWidgetColors(arcticDescriptor, flat = true, accent = arcticDescriptor.colorScheme.primary)
        assertEquals("ARCTIC titulo a DARK", dark.colorScheme.onSurface, arcticColors.title)
        assertEquals("ARCTIC subtitulo a DARK", dark.colorScheme.onSurfaceVariant, arcticColors.subtitle)
        assertEquals("ARCTIC control a DARK", dark.colorScheme.primary, arcticColors.control)
        assertTrue(widgetContrastRatio(arcticColors.title, arcticColors.background) >= 4.5)
        assertTrue(widgetContrastRatio(arcticColors.subtitle, arcticColors.background) >= 4.5)
        assertTrue(widgetContrastRatio(arcticColors.control, arcticColors.background) >= 3.0)
        // decorViolet de LIGHT se conserva como fallback (contraste OK con #000000).
        val light = resolveWidgetColors(
            ThemeCatalog.resolve(ThemeMode.LIGHT), flat = true, accent = Color.Red,
        )
        assertEquals(ThemeCatalog.resolve(ThemeMode.LIGHT).extended.decorViolet, light.fallback)
    }

    @Test
    fun `AMBIENT conserva la resolucion historica completa`() {
        for (mode in ThemeMode.WIDGET_THEME_MODES) {
            val descriptor = ThemeCatalog.resolve(mode)
            val accent = Color(0xFF123456)
            val colors = resolveWidgetColors(descriptor, flat = false, accent = accent)
            assertEquals(descriptor.colorScheme.surfaceContainerHigh, colors.background)
            assertEquals(descriptor.colorScheme.onSurface, colors.title)
            assertEquals(descriptor.colorScheme.onSurfaceVariant, colors.subtitle)
            assertEquals(descriptor.colorScheme.primary, colors.control)
            assertEquals(descriptor.extended.decorViolet, colors.fallback)
            assertEquals(accent, colors.accent)
        }
    }

    // ── R2.2: W1 fila ────────────────────────────────────────────────────────

    @Test
    fun `W1 fila solo muestra controles desde 252 dp`() {
        assertFalse(compactRowShowsControls(180.dp))
        assertFalse(compactRowShowsControls(251.dp))
        assertTrue(compactRowShowsControls(252.dp))
        assertTrue(compactRowShowsControls(360.dp))
    }

    // ── Complemento D: W2 reserva 85 ────────────────────────────────────────

    @Test
    fun `W2 portada con reserva de 85 dp`() {
        // Objetivo 283x205: util 173 -> alto manda con -85 = 88 (antes 96).
        assertEquals(88.dp, mediumArtworkSize(DpSize(width = 283.dp, height = 205.dp)))
        // Sin tiempos (util 118) la fórmula sigue acotando por el suelo.
        assertEquals(56.dp, mediumArtworkSize(DpSize(width = 200.dp, height = 150.dp)))
    }

    // ── Complemento B: W3 dinámica y umbrales ───────────────────────────────

    @Test
    fun `W3 portada dinamica con suelo 56 solo con controles candidatos`() {
        // utilAlto 120 (actual 356x152): candidato -> 59 (antes suelo 92: desborde 20).
        assertEquals(59.dp, largeArtworkSize(DpSize(width = 356.dp, height = 152.dp)))
        // utilAlto 173 (objetivo): sin cambio, 112.
        assertEquals(112.dp, largeArtworkSize(DpSize(width = 356.dp, height = 205.dp)))
        // Sin controles (ancho util 188): suelo historico 92 intacto.
        assertEquals(92.dp, largeArtworkSize(DpSize(width = 220.dp, height = 205.dp)))
        // Tiempos solo desde util 168: a 160 ya no; eyebrow desde 158.
        assertFalse(largeShowsTimes(DpSize(width = 356.dp, height = 192.dp))) // util 160
        assertTrue(largeShowsTimes(DpSize(width = 356.dp, height = 200.dp))) // util 168
        assertFalse(largeShowsEyebrow(DpSize(width = 356.dp, height = 189.dp))) // util 157
        assertTrue(largeShowsEyebrow(DpSize(width = 356.dp, height = 190.dp))) // util 158
    }

    // ── Complemento C: heredados ────────────────────────────────────────────

    @Test
    fun `EXPANDED heredado reserva controles con holgura positiva`() {
        assertEquals(97.dp, expandedArtworkSize(height = 185.dp))
        assertEquals(104.dp, expandedArtworkSize(height = 192.dp))
        assertEquals(112.dp, expandedArtworkSize(height = 200.dp))
        // Presupuesto: padding 32 + portada + controles 48 <= alto - 8.
        for (h in listOf(185.dp, 192.dp, 200.dp, 205.dp)) {
            val art = expandedArtworkSize(h)
            assertTrue("alto $h", 32.dp + art + 48.dp <= h - 8.dp)
        }
    }

    @Test
    fun `MEDIUM heredado dinamico no desborda en el borde del tier`() {
        assertEquals(62.dp, legacyMediumArtworkSize(height = 150.dp))
        assertEquals(80.dp, legacyMediumArtworkSize(height = 205.dp))
        val h = 150.dp
        assertTrue(32.dp + legacyMediumArtworkSize(h) + 48.dp <= h - 8.dp)
    }
}
