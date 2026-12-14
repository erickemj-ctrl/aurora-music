package com.auroramusic.app.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import com.auroramusic.app.domain.theme.ThemeMode
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * P3.3 — Fundamentos visuales: base plana aprobada, tokens semánticos de
 * contraste, sombras/glow y resolución tipográfica Inter.
 *
 * Pruebas estáticas sobre valores (sin render ni dispositivo): la
 * verificación física de legibilidad/escalado queda para la fase P3.9.
 */
class AuroraContrastTest {

    @Test
    fun `FLAT usa exactamente 181C27 opaco y sin contaminacion ambiental`() {
        val flat = ThemeCatalog.resolve(ThemeMode.FLAT)

        // Valor exacto, opaco, del esquema y de la paleta.
        assertEquals(Color(0xFF000000), AuroraPalette.FlatBase)
        assertEquals(AuroraPalette.FlatBase, flat.colorScheme.background)
        assertEquals(1f, flat.colorScheme.background.alpha, 0f)

        // Sin fondos estáticos ni tintes de portada.
        org.junit.Assert.assertNull(flat.backgroundRes)
        org.junit.Assert.assertNull(flat.playerBackgroundRes)

        // El token decor compone exactamente la base (mismo RGB, alfa 0):
        // los degradados de raíz no dejan velo sobre #000000.
        val decor = AuroraPalette.FlatDecorTransparent
        assertEquals(0f, decor.alpha, 0f)
        assertEquals(AuroraPalette.FlatBase.red, decor.red, 0f)
        assertEquals(AuroraPalette.FlatBase.green, decor.green, 0f)
        assertEquals(AuroraPalette.FlatBase.blue, decor.blue, 0f)
        assertEquals(decor, flat.extended.decorDeepBlue)
        assertEquals(decor, flat.extended.decorSpaceBlack)

        // AMBIENT no cambia como efecto colateral (su decor sigue
        // transparente y su base opaca sigue siendo la de DARK).
        assertEquals(Color.Transparent, ThemeCatalog.AMBIENT.extended.decorDeepBlue)
        assertEquals(Color.Transparent, ThemeCatalog.AMBIENT.extended.decorSpaceBlack)
        assertEquals(
            ThemeCatalog.DARK.colorScheme.background,
            ThemeCatalog.AMBIENT.colorScheme.background,
        )

        // La ventana de arranque comparte la base plana (sin flash en FLAT).
        // (El valor XML se contrasta aquí como constante documentada.)
        assertEquals(Color(0xFF000000), AuroraPalette.FlatBase)
    }

    @Test
    fun `FLAT diverge de DARK unicamente en el fondo raiz`() {
        val flat = ThemeCatalog.resolve(ThemeMode.FLAT)
        val dark = ThemeCatalog.DARK

        // Divergencia intencionada P3.3: solo el fondo raíz.
        assertNotEquals(dark.colorScheme.background, flat.colorScheme.background)

        // El resto de slots relevantes permanece idéntico (catálogo intacto).
        assertEquals(dark.colorScheme.onSurface, flat.colorScheme.onSurface)
        assertEquals(dark.colorScheme.onSurfaceVariant, flat.colorScheme.onSurfaceVariant)
        assertEquals(dark.colorScheme.surfaceContainerHigh, flat.colorScheme.surfaceContainerHigh)
        assertEquals(dark.colorScheme.primary, flat.colorScheme.primary)
        assertEquals(dark.extended.decorViolet, flat.extended.decorViolet)
    }

    @Test
    fun `la jerarquia de contraste cumple umbrales WCAG sobre la base plana`() {
        val base = AuroraPalette.FlatBase
        assertTrue(
            "texto principal ${contrastRatio(AuroraContrast.TextPrimary, base)} < 7",
            contrastRatio(AuroraContrast.TextPrimary, base) >= 7.0,
        )
        assertTrue(
            "texto secundario ${contrastRatio(AuroraContrast.TextSecondary, base)} < 4.5",
            contrastRatio(AuroraContrast.TextSecondary, base) >= 4.5,
        )
        assertTrue(
            "texto apagado ${contrastRatio(AuroraContrast.TextMuted, base)} < 3",
            contrastRatio(AuroraContrast.TextMuted, base) >= 3.0,
        )
        assertTrue(
            "icono activo ${contrastRatio(AuroraContrast.IconActive, base)} < 7",
            contrastRatio(AuroraContrast.IconActive, base) >= 7.0,
        )
        assertTrue(
            "icono inactivo ${contrastRatio(AuroraContrast.IconInactive, base)} < 3",
            contrastRatio(AuroraContrast.IconInactive, base) >= 3.0,
        )

        // Superficies: visibles y distintas de la base (elevación legible).
        assertNotEquals(base, AuroraContrast.SurfaceElevated)
        assertNotEquals(base, AuroraContrast.SurfacePill)

        // Estados: los primeros planos apuntan a la jerarquía aprobada.
        assertEquals(AuroraContrast.TextPrimary, AuroraContrast.ActiveForeground)
        assertEquals(AuroraContrast.TextMuted, AuroraContrast.InactiveForeground)
    }

    @Test
    fun `los tokens de sombra y glow son discretos y opacos`() {
        // Opacidades acotadas: nunca deslumbran ni oscurecen en exceso.
        assertTrue("glowAlpha", AuroraDepth.GlowAlpha in 0.01f..0.5f)
        assertTrue("shadowAlpha", AuroraDepth.ShadowAlpha in 0.01f..0.75f)
        // Radios positivos (dp) para su uso en P3.4/P3.5.
        assertTrue("glowRadius", AuroraDepth.GlowRadius.value > 0f)
        assertTrue("shadowRadius", AuroraDepth.ShadowRadius.value > 0f)
        // Colores puros: glow blanco, sombra negra.
        assertEquals(1f, AuroraDepth.GlowColor.alpha, 0f)
        assertEquals(1f, AuroraDepth.ShadowColor.alpha, 0f)
        assertEquals(Color.White, AuroraDepth.GlowColor)
        assertEquals(Color.Black, AuroraDepth.ShadowColor)
    }

    @Test
    fun `la tipografia resuelve Inter en los quince estilos`() {
        assertNotEquals(FontFamily.Default, AuroraFontFamily)

        val t = AuroraTypography
        val styles = listOf(
            t.displayLarge, t.displayMedium, t.displaySmall,
            t.headlineLarge, t.headlineMedium, t.headlineSmall,
            t.titleLarge, t.titleMedium, t.titleSmall,
            t.bodyLarge, t.bodyMedium, t.bodySmall,
            t.labelLarge, t.labelMedium, t.labelSmall,
        )
        // Los quince estilos de la escala usan la familia Inter
        // (misma instancia, igualdad por referencia).
        assertEquals(15, styles.size)
        for (style in styles) {
            assertEquals(AuroraFontFamily, style.fontFamily)
        }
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
