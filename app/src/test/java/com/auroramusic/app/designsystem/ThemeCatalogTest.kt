package com.auroramusic.app.designsystem

import androidx.compose.ui.graphics.Color
import com.auroramusic.app.R
import com.auroramusic.app.domain.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de la arquitectura de temas (FASE 5B-1).
 *
 * Verifican que el catálogo centralizado protege los tres temas originales
 * (mismos valores que la FASE 3A) y que la resolución está preparada para
 * incorporar futuros temas sin repartir cambios por las pantallas.
 */
class ThemeCatalogTest {

    /** Mezcla independiente (misma regla documentada) para verificar el catálogo. */
    private fun blend(base: Color, accent: Color, baseWeight: Float = 0.75f): Color {
        val a = 1f - baseWeight
        return Color(
            red = base.red * baseWeight + accent.red * a,
            green = base.green * baseWeight + accent.green * a,
            blue = base.blue * baseWeight + accent.blue * a,
            alpha = base.alpha * baseWeight + accent.alpha * a,
        )
    }

    // (1)(2) El catálogo contiene exactamente doce descriptores (3 + 5 + 4).
    @Test
    fun `el catalogo contiene exactamente doce temas`() {
        assertEquals(12, ThemeCatalog.all.size)
    }

    // (2) DARK se resuelve correctamente.
    @Test
    fun `DARK se resuelve con sus valores originales`() {
        val dark = ThemeCatalog.resolve(ThemeMode.DARK)
        assertEquals("dark", dark.id)
        assertFalse(dark.isLight)
        with(dark.colorScheme) {
            assertEquals(AuroraPalette.Violet, primary)
            assertEquals(AuroraPalette.White, onPrimary)
            assertEquals(AuroraPalette.VioletContainer, primaryContainer)
            assertEquals(AuroraPalette.VioletSoft, onPrimaryContainer)
            assertEquals(AuroraPalette.Cyan, secondary)
            assertEquals(AuroraPalette.SpaceBlack, onSecondary)
            assertEquals(AuroraPalette.CyanContainer, secondaryContainer)
            assertEquals(AuroraPalette.Cyan, onSecondaryContainer)
            assertEquals(AuroraPalette.Magenta, tertiary)
            assertEquals(AuroraPalette.White, onTertiary)
            assertEquals(AuroraPalette.SpaceBlack, background)
            assertEquals(AuroraPalette.OnDark, onBackground)
            assertEquals(AuroraPalette.NebulaBlack, surface)
            assertEquals(AuroraPalette.OnDark, onSurface)
            assertEquals(AuroraPalette.DeepBlue, surfaceVariant)
            assertEquals(AuroraPalette.OnDarkMuted, onSurfaceVariant)
            assertEquals(AuroraPalette.OutlineDark, outline)
            assertEquals(AuroraPalette.OutlineDark.copy(alpha = 0.55f), outlineVariant)
            assertEquals(AuroraPalette.OnDark, inverseSurface)
            assertEquals(AuroraPalette.SpaceBlack, inverseOnSurface)
            assertEquals(AuroraPalette.VioletSoft, inversePrimary)
            assertEquals(AuroraPalette.ErrorRed, error)
            assertEquals(AuroraPalette.White, onError)
        }
    }

    // (3) AMOLED se resuelve correctamente.
    @Test
    fun `AMOLED se resuelve con sus valores originales`() {
        val amoled = ThemeCatalog.resolve(ThemeMode.AMOLED)
        assertEquals("amoled", amoled.id)
        assertFalse(amoled.isLight)
        with(amoled.colorScheme) {
            assertEquals(AuroraPalette.PureBlack, background)
            assertEquals(AuroraPalette.PureBlack, surface)
            assertEquals(AuroraPalette.PureBlack, onSecondary)
            assertEquals(AuroraPalette.PureBlack, inverseOnSurface)
            assertEquals(AuroraPalette.OledGrey, surfaceVariant)
            assertEquals(AuroraPalette.Violet, primary)
            assertEquals(AuroraPalette.Cyan, secondary)
            assertEquals(AuroraPalette.Magenta, tertiary)
            assertEquals(AuroraPalette.OnDark, onBackground)
            assertEquals(AuroraPalette.OnDark, onSurface)
            assertEquals(AuroraPalette.OnDarkMuted, onSurfaceVariant)
            assertEquals(AuroraPalette.OutlineDark, outline)
            assertEquals(AuroraPalette.OutlineDark.copy(alpha = 0.45f), outlineVariant)
            assertEquals(AuroraPalette.OnDark, inverseSurface)
            assertEquals(AuroraPalette.VioletSoft, inversePrimary)
            assertEquals(AuroraPalette.ErrorRed, error)
            assertEquals(AuroraPalette.White, onError)
        }
    }

    // (4) LIGHT se resuelve correctamente.
    @Test
    fun `LIGHT se resuelve con sus valores originales`() {
        val light = ThemeCatalog.resolve(ThemeMode.LIGHT)
        assertEquals("light", light.id)
        assertTrue(light.isLight)
        with(light.colorScheme) {
            assertEquals(AuroraPalette.VioletDeep, primary)
            assertEquals(AuroraPalette.White, onPrimary)
            assertEquals(AuroraPalette.VioletLightContainer, primaryContainer)
            assertEquals(AuroraPalette.OnVioletLightContainer, onPrimaryContainer)
            assertEquals(AuroraPalette.CyanDeep, secondary)
            assertEquals(AuroraPalette.CyanLightContainer, secondaryContainer)
            assertEquals(AuroraPalette.OnCyanLightContainer, onSecondaryContainer)
            assertEquals(AuroraPalette.MagentaDeep, tertiary)
            assertEquals(AuroraPalette.BackgroundLight, background)
            assertEquals(AuroraPalette.OnLight, onBackground)
            assertEquals(AuroraPalette.SurfaceLight, surface)
            assertEquals(AuroraPalette.OnLight, onSurface)
            assertEquals(AuroraPalette.SurfaceLightHigh, surfaceVariant)
            assertEquals(AuroraPalette.OnLightMuted, onSurfaceVariant)
            assertEquals(AuroraPalette.OutlineLight, outline)
            assertEquals(AuroraPalette.OnLight, inverseSurface)
            assertEquals(AuroraPalette.BackgroundLight, inverseOnSurface)
            assertEquals(AuroraPalette.VioletSoft, inversePrimary)
            assertEquals(AuroraPalette.ErrorRed, error)
            assertEquals(AuroraPalette.White, onError)
        }
    }

    // (5) Los identificadores originales no cambian (y los de paquetes son los previstos).
    @Test
    fun `los identificadores estables son los previstos`() {
        assertEquals(
            listOf(
                "dark", "amoled", "light",
                "midnight_core", "black_infinity", "arctic_silver",
                "cosmic_pulse", "northern_lights",
                "aurora_luxe", "polar_pulse", "boreal_harmony", "solar_veil",
            ),
            ThemeCatalog.all.map { it.id },
        )
    }

    // (11) No existen identificadores duplicados.
    @Test
    fun `no hay identificadores duplicados`() {
        assertEquals(ThemeCatalog.all.size, ThemeCatalog.all.map { it.id }.toSet().size)
    }

    // (6)(7) DARK es el predeterminado y los valores desconocidos degradan a él.
    @Test
    fun `DARK es el tema por defecto y los desconocidos degradan a DARK`() {
        assertEquals(ThemeMode.DARK, ThemeMode.DEFAULT)
        assertEquals(ThemeCatalog.DARK, ThemeCatalog.resolve(ThemeMode.DEFAULT))
        assertEquals(ThemeCatalog.DARK, ThemeCatalog.resolve(ThemeMode.fromStorageValue(null)))
        assertEquals(ThemeCatalog.DARK, ThemeCatalog.resolve(ThemeMode.fromStorageValue("desconocido")))
    }

    // (8) Cada descriptor contiene sus datos obligatorios.
    @Test
    fun `cada descriptor contiene sus datos obligatorios`() {
        ThemeCatalog.all.forEach { descriptor ->
            assertTrue("id en blanco", descriptor.id.isNotBlank())
            assertNotEquals("labelRes sin definir", 0, descriptor.labelRes)
            assertNotNull("swatch ausente", descriptor.swatch)
            assertNotNull("colorScheme ausente", descriptor.colorScheme)
            assertNotNull("extended ausente", descriptor.extended)
            // Espacios reservados: los originales no tienen efectos ni fondos
            // propios; los temas de paquete (Beta y Premium) sí llevan sus
            // efectos y fondos reales (los Premium desde FASE 7C).
            if (descriptor.group == AuroraThemeGroup.ORIGINAL) {
                assertNull("effects debía ser null en los originales", descriptor.effects)
                assertNull("backgroundRes debía ser null en los originales", descriptor.backgroundRes)
                assertNull("playerBackgroundRes debía ser null en los originales", descriptor.playerBackgroundRes)
            } else {
                assertNotNull("effects debían existir en los paquetes", descriptor.effects)
                assertNotNull("backgroundRes debía existir en los temas de paquete", descriptor.backgroundRes)
                assertNotNull("playerBackgroundRes debía existir en los temas de paquete", descriptor.playerBackgroundRes)
            }
            // FASE 7C: los doce temas resuelven su aurora de identidad.
            assertNotNull("auroraRes ausente en ${descriptor.id}", descriptor.auroraRes)
        }
        assertEquals(AuroraThemeGroup.ORIGINAL, ThemeCatalog.DARK.group)
        assertEquals(AuroraThemeGroup.ORIGINAL, ThemeCatalog.AMOLED.group)
        assertEquals(AuroraThemeGroup.ORIGINAL, ThemeCatalog.LIGHT.group)
        assertEquals(R.string.theme_dark, ThemeCatalog.DARK.labelRes)
        assertEquals(R.string.theme_amoled, ThemeCatalog.AMOLED.labelRes)
        assertEquals(R.string.theme_light, ThemeCatalog.LIGHT.labelRes)
        assertEquals(AuroraPalette.DeepBlue, ThemeCatalog.DARK.swatch)
        assertEquals(AuroraPalette.PureBlack, ThemeCatalog.AMOLED.swatch)
        assertEquals(AuroraPalette.BackgroundLight, ThemeCatalog.LIGHT.swatch)
    }

    // (13) Agrupación del selector: 3 ORIGINAL + 5 BETA + 4 PREMIUM.
    @Test
    fun `los temas estan agrupados en ORIGINAL, BETA y PREMIUM`() {
        val originals = ThemeCatalog.all.filter { it.group == AuroraThemeGroup.ORIGINAL }
        val betas = ThemeCatalog.all.filter { it.group == AuroraThemeGroup.BETA }
        val premiums = ThemeCatalog.all.filter { it.group == AuroraThemeGroup.PREMIUM }
        assertEquals(listOf("dark", "amoled", "light"), originals.map { it.id })
        assertEquals(
            listOf(
                "midnight_core", "black_infinity", "arctic_silver",
                "cosmic_pulse", "northern_lights",
            ),
            betas.map { it.id },
        )
        assertEquals(
            listOf("aurora_luxe", "polar_pulse", "boreal_harmony", "solar_veil"),
            premiums.map { it.id },
        )
    }

    // (9) Los colores extendidos están disponibles y reproducen la apariencia actual.
    @Test
    fun `los colores extendidos estan disponibles y reproducen la apariencia actual`() {
        with(ThemeCatalog.DARK.extended) {
            assertEquals(AuroraPalette.Turquoise, success)
            assertEquals(AuroraPalette.Magenta, warning)
            assertEquals(AuroraPalette.SpaceBlack, playerBackground)
            assertEquals(AuroraPalette.OnDark, playerControls)
            assertEquals(AuroraPalette.Violet, playerProgress)
            assertEquals(AuroraPalette.VioletSoft, selectedItem)
            assertEquals(AuroraPalette.CyanContainer, selectedItemContainer)
            assertEquals(AuroraPalette.OnDarkMuted, unselectedItem)
            assertEquals(AuroraPalette.PureBlack, scrim)
        }
        with(ThemeCatalog.AMOLED.extended) {
            assertEquals(AuroraPalette.PureBlack, playerBackground)
            assertEquals(AuroraPalette.Violet, playerProgress)
            assertEquals(AuroraPalette.CyanContainer, selectedItemContainer)
        }
        with(ThemeCatalog.LIGHT.extended) {
            assertEquals(AuroraPalette.TurquoiseDeep, success)
            assertEquals(AuroraPalette.MagentaDeep, warning)
            assertEquals(AuroraPalette.BackgroundLight, playerBackground)
            assertEquals(AuroraPalette.OnLight, playerControls)
            assertEquals(AuroraPalette.VioletDeep, playerProgress)
            assertEquals(AuroraPalette.VioletSoft, selectedItem)
            assertEquals(AuroraPalette.CyanLightContainer, selectedItemContainer)
            assertEquals(AuroraPalette.OnLightMuted, unselectedItem)
        }
        // Accesibles desde Compose vía LocalAuroraExtendedColors (cuyo valor
        // por defecto es ThemeCatalog.DARK.extended por construcción, sin
        // duplicación de valores). La disponibilidad por tema queda verificada
        // con las aserciones anteriores.
        assertNotNull(LocalAuroraExtendedColors)
        assertEquals(ThemeCatalog.DARK.extended, ThemeCatalog.resolve(ThemeMode.DARK).extended)
    }

    // (10) Los esquemas conservan los valores originales por ambas vías de resolución.
    @Test
    fun `la resolucion por variante coincide con la del dominio`() {
        assertEquals(ThemeCatalog.resolve(ThemeMode.DARK), ThemeCatalog.resolve(AuroraThemeVariant.DARK))
        assertEquals(ThemeCatalog.resolve(ThemeMode.AMOLED), ThemeCatalog.resolve(AuroraThemeVariant.AMOLED))
        assertEquals(ThemeCatalog.resolve(ThemeMode.LIGHT), ThemeCatalog.resolve(AuroraThemeVariant.LIGHT))
    }

    // FASE 5B-2.1/5B-3.2: selectedItem de los ORIGINALES debe resolver
    // exactamente al color que la barra inferior pintaba antes de semantizar
    // el token (decorVioletSoft = AuroraPalette.VioletSoft). Cualquier
    // diferencia de color en cualquier tema original hace fallar la prueba.
    @Test
    fun `selectedItem original equivale al color previo del elemento seleccionado`() {
        ThemeCatalog.all.filter { it.group == AuroraThemeGroup.ORIGINAL }.forEach { descriptor ->
            assertEquals(
                "selectedItem de ${descriptor.id} debía ser AuroraPalette.VioletSoft",
                AuroraPalette.VioletSoft,
                descriptor.extended.selectedItem,
            )
            assertEquals(
                "selectedItem de ${descriptor.id} debía coincidir con decorVioletSoft",
                descriptor.extended.decorVioletSoft,
                descriptor.extended.selectedItem,
            )
        }
    }

    // (6)(7) Los temas Beta mapean sus 31 tokens reales y aplican las reglas
    // de derivación documentadas para los roles ausentes.
    @Test
    fun `los temas Beta corresponden a sus paletas reales`() {
        val expected = mapOf(
            "midnight_core" to listOf(0xFF91D8FF, 0xFF091523, 0xFF101B31, 0xFFF1F6FF, 0xFF17263D, 0xFF233653, 0xFFFFB4BE, 0xFF9BE8BF, 0xFFFFDB91),
            "black_infinity" to listOf(0xFFA9FFD9, 0xFF001B10, 0xFF000000, 0xFFFFFFFF, 0xFF0B0B0D, 0xFF1D1D24, 0xFFFFB4BE, 0xFF9BE8BF, 0xFFFFDB91),
            "arctic_silver" to listOf(0xFF174C83, 0xFFFFFFFF, 0xFFE9EFF5, 0xFF14283D, 0xFFFFFFFF, 0xFFD8E4EF, 0xFFA52B49, 0xFF17634D, 0xFF795000),
            "cosmic_pulse" to listOf(0xFFF5A7EF, 0xFF34103D, 0xFF1D102D, 0xFFFFF0FF, 0xFF2D1942, 0xFF43245F, 0xFFFFB4BE, 0xFF9BE8BF, 0xFFFFDB91),
            "northern_lights" to listOf(0xFF82F2CE, 0xFF00291E, 0xFF071F25, 0xFFE7FFF7, 0xFF102F36, 0xFF1A454B, 0xFFFFB4BE, 0xFF9BE8BF, 0xFFFFDB91),
        )
        expected.forEach { (id, values) ->
            val d = ThemeCatalog.byId(id)!!
            with(d.colorScheme) {
                assertEquals(Color(values[0]), primary)
                assertEquals(Color(values[1]), onPrimary)
                assertEquals(Color(values[2]), background)
                assertEquals(Color(values[3]), onBackground)
                assertEquals(Color(values[4]), surface)
                assertEquals(Color(values[5]), surfaceVariant)
                assertEquals(Color(values[6]), error)
            }
            assertEquals(Color(values[7]), d.extended.success)
            assertEquals(Color(values[8]), d.extended.warning)
            // 31 tokens: contenedores de superficie y decoración por rol.
            assertEquals(Color(values[2]), d.extended.decorSpaceBlack)
            assertEquals(Color(values[3]), d.extended.decorOnDark)
        }
    }

    @Test
    fun `los roles derivados de los temas Beta siguen las reglas documentadas`() {
        ThemeCatalog.all.filter { it.group == AuroraThemeGroup.BETA }.forEach { d ->
            with(d.colorScheme) {
                assertEquals("onSecondaryContainer de ${d.id}", onBackground, onSecondaryContainer)
                assertEquals("onTertiary de ${d.id}", onBackground, onTertiary)
                assertEquals("onTertiaryContainer de ${d.id}", onBackground, onTertiaryContainer)
                assertEquals("onErrorContainer de ${d.id}", onBackground, onErrorContainer)
                assertEquals("inverseSurface de ${d.id}", onBackground, inverseSurface)
                assertEquals("inverseOnSurface de ${d.id}", background, inverseOnSurface)
                assertEquals("inversePrimary de ${d.id}", primary, inversePrimary)
                // Mezclas 75 % surfaceVariant + 25 % acento (recomputadas aquí
                // de forma independiente a la implementación del catálogo).
                assertEquals("tertiaryContainer de ${d.id}", blend(surfaceVariant, tertiary), tertiaryContainer)
                assertEquals("errorContainer de ${d.id}", blend(surfaceVariant, error), errorContainer)
            }
        }
    }

    // Regla de selectedItem en Beta: primer plano del tema (OnBackground) con
    // contraste frente al contenedor; nunca el color de fondo como icono.
    @Test
    fun `selectedItem Beta es un primer plano con contraste frente al contenedor`() {
        val expectedContainer = mapOf(
            "midnight_core" to 0xFF233653,
            "black_infinity" to 0xFF1D1D24,
            "arctic_silver" to 0xFFD8E4EF,
            "cosmic_pulse" to 0xFF43245F,
            "northern_lights" to 0xFF1A454B,
        )
        expectedContainer.forEach { (id, container) ->
            val d = ThemeCatalog.byId(id)!!
            assertEquals(
                "selectedItem de $id debía ser onBackground",
                d.colorScheme.onBackground,
                d.extended.selectedItem,
            )
            assertEquals(
                "selectedItemContainer de $id debía ser el SelectedItem del paquete",
                Color(container),
                d.extended.selectedItemContainer,
            )
            assertNotEquals(
                "selectedItem no debía copiar el color de fondo del contenedor",
                d.extended.selectedItemContainer,
                d.extended.selectedItem,
            )
        }
    }

    // (8) isLight: Arctic Silver (claro) y el resto oscuros; originales intactos.
    // FASE 7B: los cuatro Premium son oscuros.
    @Test
    fun `los valores de isLight son los previstos`() {
        assertFalse(ThemeCatalog.DARK.isLight)
        assertFalse(ThemeCatalog.AMOLED.isLight)
        assertTrue(ThemeCatalog.LIGHT.isLight)
        assertFalse(ThemeCatalog.MIDNIGHT_CORE.isLight)
        assertFalse(ThemeCatalog.BLACK_INFINITY.isLight)
        assertTrue(ThemeCatalog.ARCTIC_SILVER.isLight)
        assertFalse(ThemeCatalog.COSMIC_PULSE.isLight)
        assertFalse(ThemeCatalog.NORTHERN_LIGHTS.isLight)
        assertFalse(ThemeCatalog.AURORA_LUXE.isLight)
        assertFalse(ThemeCatalog.POLAR_PULSE.isLight)
        assertFalse(ThemeCatalog.BOREAL_HARMONY.isLight)
        assertFalse(ThemeCatalog.SOLAR_VEIL.isLight)
    }

    // (9)(10) Gradientes y stops exactos del paquete; blurDp = 0.
    @Test
    fun `los efectos Beta conservan los stops exactos y sin blur`() {
        val expectedMain = mapOf(
            "midnight_core" to listOf(0xFF101B31, 0xFF17263D, 0xFF233653),
            "black_infinity" to listOf(0xFF000000, 0xFF0B0B0D, 0xFF1D1D24),
            "arctic_silver" to listOf(0xFFE9EFF5, 0xFFFFFFFF, 0xFFD8E4EF),
            "cosmic_pulse" to listOf(0xFF1D102D, 0xFF2D1942, 0xFF43245F),
            "northern_lights" to listOf(0xFF071F25, 0xFF102F36, 0xFF1A454B),
        )
        expectedMain.forEach { (id, stops) ->
            val e = ThemeCatalog.byId(id)!!.effects!!
            assertEquals("main stops de $id", stops.map { Color(it) }, e.mainGradientStops)
            assertEquals("angle de $id", 135, e.mainGradientAngleDegrees)
            // Gradiente secundario: Background → Primary reales del tema.
            val d = ThemeCatalog.byId(id)!!
            assertEquals(
                "secondary stops de $id",
                listOf(d.colorScheme.background, d.colorScheme.primary),
                e.secondaryGradientStops,
            )
            assertEquals("blurDp de $id debía ser 0", 0f, e.blurDp)
        }
    }

    // FASE 5B-3.3: los diez fondos Beta quedan asociados a sus descriptores
    // (principal y reproductor) y los originales permanecen sin fondos.
    @Test
    fun `los temas Beta resuelven sus fondos principal y de reproductor`() {
        val expected = mapOf(
            "midnight_core" to (R.drawable.bg_midnight_core_main to R.drawable.bg_midnight_core_player),
            "black_infinity" to (R.drawable.bg_black_infinity_main to R.drawable.bg_black_infinity_player),
            "arctic_silver" to (R.drawable.bg_arctic_silver_main to R.drawable.bg_arctic_silver_player),
            "cosmic_pulse" to (R.drawable.bg_cosmic_pulse_main to R.drawable.bg_cosmic_pulse_player),
            "northern_lights" to (R.drawable.bg_northern_lights_main to R.drawable.bg_northern_lights_player),
        )
        expected.forEach { (id, pair) ->
            val d = ThemeCatalog.byId(id)!!
            assertEquals("backgroundRes de $id", pair.first, d.backgroundRes)
            assertEquals("playerBackgroundRes de $id", pair.second, d.playerBackgroundRes)
        }
        // Los originales siguen sin fondos (comportamiento anterior intacto).
        listOf(ThemeCatalog.DARK, ThemeCatalog.AMOLED, ThemeCatalog.LIGHT).forEach {
            assertNull("${it.id} debía seguir sin fondos", it.backgroundRes)
            assertNull("${it.id} debía seguir sin fondo de reproductor", it.playerBackgroundRes)
        }
    }

    // (12) La arquitectura permite añadir temas sin tocar las pantallas:
    // basta una entrada en ThemeMode + una en el catálogo (esta prueba falla
    // si se añade un tema de dominio sin descriptor, señalando el único punto
    // de ampliación).
    @Test
    fun `el catalogo cubre todos los temas del dominio`() {
        val ids = ThemeCatalog.all.map { it.id }.toSet()
        // P2.4/P2.6: AMBIENT y FLAT resuelven pero no forman parte de `all`
        // (sin selector); los doce historicos siguen cubiertos para los widgets.
        ThemeMode.entries.filter { it !in ThemeMode.INTERNAL_MODES }.forEach { mode ->
            assertTrue("falta descriptor para ${mode.storageValue}", mode.storageValue in ids)
        }
        assertTrue("ambient" !in ids)
        assertTrue("flat" !in ids)
        assertEquals(ThemeMode.AMBIENT, ThemeCatalog.resolve(ThemeMode.AMBIENT).mode)
        assertEquals(ThemeMode.FLAT, ThemeCatalog.resolve(ThemeMode.FLAT).mode)
        // byId es la puerta de búsqueda por ID estable (futuras importaciones).
        ids.forEach { id -> assertNotNull("byId($id)", ThemeCatalog.byId(id)) }
        assertNull(ThemeCatalog.byId("tema_inexistente"))
    }

    // ── FASE 7B — temas Premium (Premium Visual Pack V4) ─────────────────────

    // (8) Los cuatro Premium reproducen sus paletas reales de tokens.json.
    @Test
    fun `los temas Premium corresponden a sus paletas V4`() {
        val expected = mapOf(
            "aurora_luxe" to listOf(0xFFE8A0FF, 0xFF090B24, 0xFF090B24, 0xFFFFFFFF, 0xFF221B43, 0xFF45E8FF, 0xFFA88CFF, 0xFFFFB4B4, 0xFFE8A0FF),
            "polar_pulse" to listOf(0xFF53ECFF, 0xFF041521, 0xFF041521, 0xFFFFFFFF, 0xFF12344A, 0xFFC4E9FF, 0xFFA5B5FF, 0xFFFFB4B4, 0xFF53ECFF),
            "boreal_harmony" to listOf(0xFF59F6AC, 0xFF031D1A, 0xFF031D1A, 0xFFFFFFFF, 0xFF123B34, 0xFF66DBEB, 0xFFE2A6FF, 0xFFFFB4B4, 0xFF59F6AC),
            "solar_veil" to listOf(0xFFFFD28C, 0xFF180D21, 0xFF180D21, 0xFFFFFFFF, 0xFF422139, 0xFFFF899B, 0xFFE8A4D8, 0xFFFFB4B4, 0xFFFFD28C),
        )
        expected.forEach { (id, v) ->
            val d = ThemeCatalog.byId(id)!!
            with(d.colorScheme) {
                assertEquals("primary de $id", Color(v[0]), primary)
                assertEquals("onPrimary de $id", Color(v[1]), onPrimary)
                assertEquals("background de $id", Color(v[2]), background)
                assertEquals("onBackground de $id", Color(v[3]), onBackground)
                assertEquals("surface de $id", Color(v[4]), surface)
                assertEquals("secondary de $id", Color(v[5]), secondary)
                assertEquals("tertiary de $id", Color(v[6]), tertiary)
                assertEquals("error de $id", Color(v[7]), error)
            }
            assertEquals("playerProgress de $id", Color(v[8]), d.extended.playerProgress)
            assertEquals("success de $id", Color(0xFF8EF0B1), d.extended.success)
            assertEquals("warning de $id", Color(0xFFFFD28C), d.extended.warning)
            assertEquals("scrim de $id (AARRGGBB)", Color(0xCC000000), d.extended.scrim)
            assertEquals("playerBackground de $id", Color(v[2]), d.extended.playerBackground)
            assertEquals("playerControls de $id", Color(v[3]), d.extended.playerControls)
        }
    }

    // (8) Los roles derivados de los Premium siguen el mapeo documentado.
    @Test
    fun `los roles derivados de los temas Premium siguen las reglas documentadas`() {
        ThemeCatalog.all.filter { it.group == AuroraThemeGroup.PREMIUM }.forEach { d ->
            with(d.colorScheme) {
                // Reglas heredadas de los paquetes Beta.
                assertEquals("onSecondaryContainer de ${d.id}", onBackground, onSecondaryContainer)
                assertEquals("onTertiary de ${d.id}", onBackground, onTertiary)
                assertEquals("onTertiaryContainer de ${d.id}", onBackground, onTertiaryContainer)
                assertEquals("onErrorContainer de ${d.id}", onBackground, onErrorContainer)
                assertEquals("inverseSurface de ${d.id}", onBackground, inverseSurface)
                assertEquals("inverseOnSurface de ${d.id}", background, inverseOnSurface)
                assertEquals("inversePrimary de ${d.id}", primary, inversePrimary)
                assertEquals("tertiaryContainer de ${d.id}", blend(surfaceVariant, tertiary), tertiaryContainer)
                assertEquals("errorContainer de ${d.id}", blend(surfaceVariant, error), errorContainer)
                assertEquals("primaryContainer de ${d.id}", blend(surfaceVariant, primary), primaryContainer)
                assertEquals("onPrimaryContainer de ${d.id}", onBackground, onPrimaryContainer)
                // Patrones constantes de los paquetes, trasladados a V4.
                assertEquals("onSecondary de ${d.id}", onPrimary, onSecondary)
                assertEquals("secondaryContainer de ${d.id}", surface, secondaryContainer)
                assertEquals("onSurfaceVariant de ${d.id}", d.extended.unselectedItem, onSurfaceVariant)
                assertEquals("onError de ${d.id}", background, onError)
                // Escala de superficies.
                assertEquals("surfaceContainerLowest de ${d.id}", background, surfaceContainerLowest)
                assertEquals("surfaceContainerLow de ${d.id}", blend(background, surface, 0.5f), surfaceContainerLow)
                assertEquals("surfaceContainer de ${d.id}", surface, surfaceContainer)
                assertEquals("surfaceContainerHigh de ${d.id}", surface, surfaceContainerHigh)
                assertEquals("surfaceContainerHighest de ${d.id}", surfaceVariant, surfaceContainerHighest)
                assertEquals("outlineVariant de ${d.id} (divider V4)", Color(0xFF63758A), outlineVariant)
            }
        }
    }

    // (10) Semántica de selección Premium: selectedItem = contenido,
    // selectedItemContainer = contenedor (sin confundirlos).
    @Test
    fun `los temas Premium distinguen contenido y contenedor de seleccion`() {
        val expected = mapOf(
            "aurora_luxe" to (0xFFE8A0FFL to 0xFF221B43L),
            "polar_pulse" to (0xFF53ECFFL to 0xFF12344AL),
            "boreal_harmony" to (0xFF59F6ACL to 0xFF123B34L),
            "solar_veil" to (0xFFFFD28CL to 0xFF422139L),
        )
        expected.forEach { (id, pair) ->
            val d = ThemeCatalog.byId(id)!!
            assertEquals("selectedItem de $id debía ser el token selected", Color(pair.first), d.extended.selectedItem)
            assertEquals(
                "selectedItemContainer de $id debía ser el token selectedContainer",
                Color(pair.second),
                d.extended.selectedItemContainer,
            )
            assertNotEquals(
                "selectedItem no debía confundirse con selectedItemContainer en $id",
                d.extended.selectedItemContainer,
                d.extended.selectedItem,
            )
        }
    }

    // (9)(10) Efectos Premium: gradientes V4 exactos y sin blur.
    @Test
    fun `los efectos Premium conservan los stops exactos y sin blur`() {
        ThemeCatalog.all.filter { it.group == AuroraThemeGroup.PREMIUM }.forEach { d ->
            val e = d.effects!!
            assertEquals(
                "main stops de ${d.id}",
                listOf(d.colorScheme.background, d.colorScheme.surface, d.colorScheme.primary),
                e.mainGradientStops,
            )
            assertEquals("angle de ${d.id}", 135, e.mainGradientAngleDegrees)
            assertEquals(
                "secondary stops de ${d.id}",
                listOf(d.colorScheme.background, d.colorScheme.primary),
                e.secondaryGradientStops,
            )
            assertEquals("decorativeOpacity de ${d.id}", 0.18f, e.secondaryGradientOpacity)
            assertEquals("blurDp de ${d.id} debía ser 0", 0f, e.blurDp)
        }
    }

    // (8) Geometría preparada por tema; los originales conservan la actual.
    @Test
    fun `la geometria Premium esta preparada y los originales conservan la actual`() {
        val expected = mapOf(
            "aurora_luxe" to (28 to 24),
            "polar_pulse" to (12 to 8),
            "boreal_harmony" to (36 to 32),
            "solar_veil" to (20 to 12),
        )
        expected.forEach { (id, pair) ->
            val g = ThemeCatalog.byId(id)!!.geometry
            assertEquals("radiusDp de $id", pair.first, g.radiusDp)
            assertEquals("artworkRadiusDp de $id", pair.second, g.artworkRadiusDp)
        }
        // Los ocho temas existentes declaran la geometría actual (14/14 dp).
        ThemeCatalog.all.filter { it.group != AuroraThemeGroup.PREMIUM }.forEach { d ->
            assertEquals("geometría de ${d.id}", AuroraGeometry(), d.geometry)
            assertEquals("radiusDp actual de ${d.id}", 14, d.geometry.radiusDp)
            assertEquals("artworkRadiusDp actual de ${d.id}", 14, d.geometry.artworkRadiusDp)
        }
    }

    // ── FASE 7C — recursos gráficos Premium V4 ───────────────────────────────

    // Registro storageValue → aurora de identidad: los doce temas resuelven su
    // propio recurso (correspondencia verificable recurso-tema).
    @Test
    fun `cada tema resuelve su aurora de identidad`() {
        val expected = mapOf(
            "dark" to R.drawable.aurora_identity_dark,
            "amoled" to R.drawable.aurora_identity_amoled,
            "light" to R.drawable.aurora_identity_light,
            "midnight_core" to R.drawable.aurora_identity_midnight_core,
            "black_infinity" to R.drawable.aurora_identity_black_infinity,
            "arctic_silver" to R.drawable.aurora_identity_arctic_silver,
            "cosmic_pulse" to R.drawable.aurora_identity_cosmic_pulse,
            "northern_lights" to R.drawable.aurora_identity_northern_lights,
            // FASE 7D-5: los cuatro Premium apuntan PROVISIONALMENTE a sus
            // fondos fotográficos V3 (evaluación visual); las ilustraciones de
            // aurora originales siguen importadas sin cambios.
            "aurora_luxe" to R.drawable.aurora_identity_aurora_luxe_photo,
            "polar_pulse" to R.drawable.aurora_identity_polar_pulse_photo,
            "boreal_harmony" to R.drawable.aurora_identity_boreal_harmony_photo,
            "solar_veil" to R.drawable.aurora_identity_solar_veil_photo,
        )
        expected.forEach { (id, res) ->
            assertEquals("aurora de $id", res, ThemeCatalog.byId(id)!!.auroraRes)
        }
    }

    // Fondos Premium: principal = variante vertical de pantalla completa;
    // reproductor = variante cinematográfica (mismas funciones que los bg_*).
    @Test
    fun `los temas Premium resuelven sus fondos principal y de reproductor`() {
        val expected = mapOf(
            "aurora_luxe" to (R.drawable.bg_aurora_luxe_main to R.drawable.bg_aurora_luxe_player),
            "polar_pulse" to (R.drawable.bg_polar_pulse_main to R.drawable.bg_polar_pulse_player),
            "boreal_harmony" to (R.drawable.bg_boreal_harmony_main to R.drawable.bg_boreal_harmony_player),
            "solar_veil" to (R.drawable.bg_solar_veil_main to R.drawable.bg_solar_veil_player),
        )
        expected.forEach { (id, pair) ->
            val d = ThemeCatalog.byId(id)!!
            assertEquals("backgroundRes de $id", pair.first, d.backgroundRes)
            assertEquals("playerBackgroundRes de $id", pair.second, d.playerBackgroundRes)
        }
        // Los cinco Beta conservan sus fondos originales sin cambios.
        val betas = mapOf(
            "midnight_core" to (R.drawable.bg_midnight_core_main to R.drawable.bg_midnight_core_player),
            "black_infinity" to (R.drawable.bg_black_infinity_main to R.drawable.bg_black_infinity_player),
            "arctic_silver" to (R.drawable.bg_arctic_silver_main to R.drawable.bg_arctic_silver_player),
            "cosmic_pulse" to (R.drawable.bg_cosmic_pulse_main to R.drawable.bg_cosmic_pulse_player),
            "northern_lights" to (R.drawable.bg_northern_lights_main to R.drawable.bg_northern_lights_player),
        )
        betas.forEach { (id, pair) ->
            val d = ThemeCatalog.byId(id)!!
            assertEquals("backgroundRes Beta de $id", pair.first, d.backgroundRes)
            assertEquals("playerBackgroundRes Beta de $id", pair.second, d.playerBackgroundRes)
        }
    }
}
