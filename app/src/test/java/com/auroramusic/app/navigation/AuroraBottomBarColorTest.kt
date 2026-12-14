package com.auroramusic.app.navigation

import androidx.compose.ui.graphics.Color
import com.auroramusic.app.designsystem.AuroraPalette
import com.auroramusic.app.domain.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * P3.5-C: la superficie de la barra inferior es opaca en AMBIENT
 * (`#000000` exacto, independiente del fondo ambiental) y conserva el
 * token `background` del esquema en FLAT y temas históricos.
 */
class AuroraBottomBarColorTest {

    @Test
    fun ambientUsesOpaqueFlatBase() {
        val color = auroraBottomBarColor(ThemeMode.AMBIENT, Color.Transparent)
        assertEquals(AuroraPalette.FlatBase, color)
        assertEquals(1f, color.alpha, 0f)
        assertEquals(Color(0xFF000000), color)
    }

    @Test
    fun flatPassesSchemeBackgroundThrough() {
        val scheme = Color(0xFF000000)
        assertEquals(scheme, auroraBottomBarColor(ThemeMode.FLAT, scheme))
    }

    @Test
    fun historicalPassesSchemeBackgroundThrough() {
        val scheme = Color(0xFF05060B)
        assertEquals(scheme, auroraBottomBarColor(ThemeMode.DARK, scheme))
    }
}
