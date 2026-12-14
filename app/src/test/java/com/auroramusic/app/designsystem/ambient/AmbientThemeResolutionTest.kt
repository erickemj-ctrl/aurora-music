package com.auroramusic.app.designsystem.ambient

import androidx.compose.ui.graphics.Color
import com.auroramusic.app.R
import com.auroramusic.app.designsystem.AuroraPalette
import com.auroramusic.app.designsystem.ThemeCatalog
import com.auroramusic.app.domain.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * P2.4 (migración M-A): la app resuelve siempre el descriptor AMBIENT sin
 * reescribir `theme_mode`; los widgets conservan los descriptores
 * históricos intactos. Estos tests fijan ese contrato.
 */
class AmbientThemeResolutionTest {

    @Test
    fun `descriptor AMBIENT is the dark base with the approved hero and no static backgrounds`() {
        val ambient = ThemeCatalog.resolve(ThemeMode.AMBIENT)
        assertEquals(ThemeMode.AMBIENT, ambient.mode)
        assertEquals("ambient", ambient.id)
        assertFalse(ambient.isLight)
        // Sin fondos estaticos: el fondo lo aporta la capa ambiental dinamica.
        assertNull(ambient.backgroundRes)
        assertNull(ambient.playerBackgroundRes)
        // Identidad de Inicio aprobada (P2.2 §1.5).
        assertEquals(R.drawable.aurora_identity_boreal_harmony_photo, ambient.auroraRes)
        // Slots que consumen los widgets == base DARK (aislamiento R-02).
        val dark = ThemeCatalog.DARK
        assertEquals(dark.colorScheme.background, ambient.colorScheme.background)
        assertEquals(dark.colorScheme.surfaceContainerHigh, ambient.colorScheme.surfaceContainerHigh)
        assertEquals(dark.colorScheme.onSurface, ambient.colorScheme.onSurface)
        assertEquals(dark.colorScheme.onSurfaceVariant, ambient.colorScheme.onSurfaceVariant)
        assertEquals(dark.colorScheme.primary, ambient.colorScheme.primary)
        assertEquals(dark.extended.decorViolet, ambient.extended.decorViolet)
    }

    @Test
    fun `historical modes still resolve to their frozen descriptors for widgets`() {
        val historical = listOf(
            ThemeMode.DARK, ThemeMode.AMOLED, ThemeMode.LIGHT,
            ThemeMode.MIDNIGHT_CORE, ThemeMode.BLACK_INFINITY, ThemeMode.ARCTIC_SILVER,
            ThemeMode.COSMIC_PULSE, ThemeMode.NORTHERN_LIGHTS, ThemeMode.AURORA_LUXE,
            ThemeMode.POLAR_PULSE, ThemeMode.BOREAL_HARMONY, ThemeMode.SOLAR_VEIL,
        )
        assertEquals(12, historical.size)
        for (mode in historical) {
            assertEquals(mode, ThemeCatalog.resolve(mode).mode)
            assertEquals(mode.storageValue, ThemeCatalog.resolve(mode).id)
        }
        // El catalogo historico no crece: AMBIENT no aparece en el selector.
        assertEquals(12, ThemeCatalog.all.size)
        assertTrue(ThemeCatalog.all.none { it.mode == ThemeMode.AMBIENT })
    }

    @Test
    fun `descriptor FLAT es el fondo plano uniforme con el hero aprobado`() {
        val flat = ThemeCatalog.resolve(ThemeMode.FLAT)
        assertEquals(ThemeMode.FLAT, flat.mode)
        assertEquals("flat", flat.id)
        assertFalse(flat.isLight)
        assertNull(flat.backgroundRes)
        assertNull(flat.playerBackgroundRes)
        assertEquals(R.drawable.aurora_identity_boreal_harmony_photo, flat.auroraRes)
        // P3.3: base plana APROBADA `#000000` exacta y opaca (mismo valor
        // que la ventana de arranque). FLAT diverge de DARK únicamente en
        // el fondo raíz; el resto de slots permanece idéntico.
        assertEquals(AuroraPalette.FlatBase, flat.colorScheme.background)
        assertEquals(Color(0xFF000000), flat.colorScheme.background)
        assertEquals(1f, flat.colorScheme.background.alpha, 0f)
        assertNotEquals(ThemeCatalog.DARK.colorScheme.background, flat.colorScheme.background)
        // Fuera del catalogo de widgets, igual que AMBIENT.
        assertTrue(ThemeCatalog.all.none { it.mode == ThemeMode.FLAT })
    }

    @Test
    fun `token plano tiene el RGB de la base con alfa cero y solo lo usa FLAT`() {
        val token = AuroraPalette.FlatDecorTransparent
        assertEquals(0f, token.alpha, 0f)
        // Mismo RGB que FlatBase (#000000, P3.3): copy(alpha) sobre este
        // token compone el color base sobre la base plana (sin velo).
        assertEquals(AuroraPalette.FlatBase.red, token.red, 0f)
        assertEquals(AuroraPalette.FlatBase.green, token.green, 0f)
        assertEquals(AuroraPalette.FlatBase.blue, token.blue, 0f)
        assertEquals(Color(0x00000000), token)

        val flat = ThemeCatalog.FLAT
        assertEquals(token, flat.extended.decorDeepBlue)
        assertEquals(token, flat.extended.decorSpaceBlack)

        // AMBIENT no cambia como efecto colateral: sigue con Transparent puro.
        assertEquals(Color.Transparent, ThemeCatalog.AMBIENT.extended.decorDeepBlue)
        assertEquals(Color.Transparent, ThemeCatalog.AMBIENT.extended.decorSpaceBlack)
    }

    @Test
    fun `storage values roundtrip and unknown values degrade to DARK`() {
        assertEquals(ThemeMode.AMBIENT, ThemeMode.fromStorageValue("ambient"))
        for (mode in ThemeMode.entries) {
            assertEquals(mode, ThemeMode.fromStorageValue(mode.storageValue))
        }
        // Compatibilidad en downgrade: builds viejas ven "ambient" como
        // desconocido y degradan a DARK (nunca crash ni estado invalido).
        assertEquals(ThemeMode.DARK, ThemeMode.fromStorageValue("valor-inexistente"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromStorageValue(null))
        assertEquals(ThemeMode.DARK, ThemeMode.DEFAULT)
    }
}
