package com.auroramusic.app.domain.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas del modelo de dominio [ThemeMode] (FASE 3B, paso I).
 *
 * Cubren: valor por defecto, conversión desde el valor persistido,
 * ida y vuelta y degradación segura ante valores desconocidos.
 */
class ThemeModeTest {

    @Test
    fun `el tema por defecto es DARK`() {
        assertEquals(ThemeMode.DARK, ThemeMode.DEFAULT)
    }

    @Test
    fun `lee correctamente cada valor persistido`() {
        assertEquals(ThemeMode.DARK, ThemeMode.fromStorageValue("dark"))
        assertEquals(ThemeMode.AMOLED, ThemeMode.fromStorageValue("amoled"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStorageValue("light"))
        assertEquals(ThemeMode.MIDNIGHT_CORE, ThemeMode.fromStorageValue("midnight_core"))
        assertEquals(ThemeMode.BLACK_INFINITY, ThemeMode.fromStorageValue("black_infinity"))
        assertEquals(ThemeMode.ARCTIC_SILVER, ThemeMode.fromStorageValue("arctic_silver"))
        assertEquals(ThemeMode.COSMIC_PULSE, ThemeMode.fromStorageValue("cosmic_pulse"))
        assertEquals(ThemeMode.NORTHERN_LIGHTS, ThemeMode.fromStorageValue("northern_lights"))
        // FASE 7B: identificadores Premium (Premium Visual Pack V4).
        assertEquals(ThemeMode.AURORA_LUXE, ThemeMode.fromStorageValue("aurora_luxe"))
        assertEquals(ThemeMode.POLAR_PULSE, ThemeMode.fromStorageValue("polar_pulse"))
        assertEquals(ThemeMode.BOREAL_HARMONY, ThemeMode.fromStorageValue("boreal_harmony"))
        assertEquals(ThemeMode.SOLAR_VEIL, ThemeMode.fromStorageValue("solar_veil"))
    }

    @Test
    fun `los valores persistidos son estables y unicos`() {
        val values = ThemeMode.entries.map { it.storageValue }
        assertEquals(ThemeMode.entries.size, values.size)
        assertEquals(
            listOf(
                "dark", "amoled", "light",
                "midnight_core", "black_infinity", "arctic_silver",
                "cosmic_pulse", "northern_lights",
                "aurora_luxe", "polar_pulse", "boreal_harmony", "solar_veil",
                // P2.4: identidad ambiental de la app (nunca persistido por
                // la migración M-A; los históricos quedan intactos).
                "ambient",
                // P2.6: modo plano interno de la app (nunca persistible).
                "flat",
            ),
            values,
        )
    }

    @Test
    fun `ida y vuelta persistido-tema no pierde informacion`() {
        ThemeMode.entries.forEach { mode ->
            assertEquals(mode, ThemeMode.fromStorageValue(mode.storageValue))
        }
    }

    @Test
    fun `un valor desconocido degrada a DARK`() {
        assertEquals(ThemeMode.DARK, ThemeMode.fromStorageValue("blue"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromStorageValue("DARK"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromStorageValue(""))
    }

    @Test
    fun `un valor ausente degrada a DARK`() {
        assertEquals(ThemeMode.DARK, ThemeMode.fromStorageValue(null))
    }

    @Test
    fun `P2_6 la particion widget-interno es exhaustiva y exacta`() {
        // Doce históricos persistibles + dos internos de app = enum completo.
        assertEquals(12, ThemeMode.WIDGET_THEME_MODES.size)
        assertEquals(setOf(ThemeMode.AMBIENT, ThemeMode.FLAT), ThemeMode.INTERNAL_MODES)
        assertEquals(
            ThemeMode.entries.toSet(),
            ThemeMode.WIDGET_THEME_MODES + ThemeMode.INTERNAL_MODES,
        )
        // Sin solapes: ningún interno es persistible como tema de widget.
        assertEquals(
            emptySet<ThemeMode>(),
            ThemeMode.WIDGET_THEME_MODES.intersect(ThemeMode.INTERNAL_MODES),
        )
    }

    @Test
    fun `P3_7-C23 el selector ofrece exactamente cinco curados`() {
        assertEquals(
            setOf(
                ThemeMode.DARK,
                ThemeMode.AMOLED,
                ThemeMode.LIGHT,
                ThemeMode.NORTHERN_LIGHTS,
                ThemeMode.AURORA_LUXE,
            ),
            ThemeMode.WIDGET_SELECTOR_MODES,
        )
        // Curados ⊆ persistibles históricos; sin internos.
        assertTrue(
            ThemeMode.WIDGET_THEME_MODES.containsAll(ThemeMode.WIDGET_SELECTOR_MODES),
        )
        assertEquals(
            emptySet<ThemeMode>(),
            ThemeMode.WIDGET_SELECTOR_MODES.intersect(ThemeMode.INTERNAL_MODES),
        )
    }

    @Test
    fun `P3_7-C23 los curados se resuelven a si mismos`() {
        ThemeMode.WIDGET_SELECTOR_MODES.forEach { mode ->
            assertEquals(mode, ThemeMode.curatedWidgetMode(mode))
        }
    }

    @Test
    fun `P3_7-C23 los archivados migran a su curated mas cercano`() {
        assertEquals(ThemeMode.DARK, ThemeMode.curatedWidgetMode(ThemeMode.MIDNIGHT_CORE))
        assertEquals(ThemeMode.AMOLED, ThemeMode.curatedWidgetMode(ThemeMode.BLACK_INFINITY))
        assertEquals(ThemeMode.LIGHT, ThemeMode.curatedWidgetMode(ThemeMode.ARCTIC_SILVER))
        assertEquals(ThemeMode.LIGHT, ThemeMode.curatedWidgetMode(ThemeMode.POLAR_PULSE))
        assertEquals(ThemeMode.AURORA_LUXE, ThemeMode.curatedWidgetMode(ThemeMode.COSMIC_PULSE))
        assertEquals(ThemeMode.AURORA_LUXE, ThemeMode.curatedWidgetMode(ThemeMode.SOLAR_VEIL))
        assertEquals(
            ThemeMode.NORTHERN_LIGHTS,
            ThemeMode.curatedWidgetMode(ThemeMode.BOREAL_HARMONY),
        )
    }

    @Test
    fun `P3_7-C23 cualquier modo resuelve a un curated y los internos degradan a DARK`() {
        ThemeMode.entries.forEach { mode ->
            assertTrue(
                ThemeMode.WIDGET_SELECTOR_MODES.contains(ThemeMode.curatedWidgetMode(mode)),
            )
        }
        assertEquals(ThemeMode.DARK, ThemeMode.curatedWidgetMode(ThemeMode.AMBIENT))
        assertEquals(ThemeMode.DARK, ThemeMode.curatedWidgetMode(ThemeMode.FLAT))
    }
}
