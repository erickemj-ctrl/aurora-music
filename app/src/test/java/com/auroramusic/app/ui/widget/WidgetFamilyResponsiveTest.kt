package com.auroramusic.app.ui.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Comportamiento responsive de la familia W2.2: predicados por ancho **y**
 * alto reales (no por celdas nominales), mínimos de portada y estados de
 * desaparición progresiva (solo carátula → +título → +artista → +progreso/
 * tiempos → +controles).
 */
class WidgetFamilyResponsiveTest {

    // ── Pequeño ───────────────────────────────────────────────────────────────

    @Test
    fun `pequeno muestra textos solo con alto y ancho suficientes`() {
        // Real Xiaomi 2x2 estimado: útil 107x173.
        assertTrue(smallShowsTexts(DpSize(width = 139.dp, height = 205.dp)))
        // Nominal 180x180: útil 148x148.
        assertTrue(smallShowsTexts(DpSize(width = 180.dp, height = 180.dp)))
        // Mínimo 96x96: útil 64x64 -> solo carátula.
        assertFalse(smallShowsTexts(DpSize(width = 96.dp, height = 96.dp)))
        // Ancho justo en el umbral (útil 90): sí; por debajo: no.
        assertTrue(smallShowsTexts(DpSize(width = 122.dp, height = 205.dp)))
        assertFalse(smallShowsTexts(DpSize(width = 121.dp, height = 205.dp)))
        // Alto justo en el umbral (útil 128): sí; por debajo: no.
        assertTrue(smallShowsTexts(DpSize(width = 180.dp, height = 160.dp)))
        assertFalse(smallShowsTexts(DpSize(width = 180.dp, height = 159.dp)))
    }

    @Test
    fun `pequeno acota la portada entre 64 y 104 dp segun el espacio`() {
        // W2.6-M3 (spec §7.3): 139x205 -> 90 (manda el alto: 173*0,52).
        assertEquals(90.dp, smallArtworkSize(DpSize(width = 139.dp, height = 205.dp)))
        // Nominal 180x180: 77 (148*0,52). Ancho real minimo 135x205: 90.
        assertEquals(77.dp, smallArtworkSize(DpSize(width = 180.dp, height = 180.dp)))
        assertEquals(90.dp, smallArtworkSize(DpSize(width = 135.dp, height = 205.dp)))
        assertEquals(90.dp, smallArtworkSize(DpSize(width = 216.dp, height = 205.dp)))
        // Mínimo absoluto: nunca por debajo de 64dp ni negativo.
        assertEquals(64.dp, smallArtworkSize(DpSize(width = 96.dp, height = 96.dp)))
        assertEquals(64.dp, smallArtworkSize(DpSize(width = 10.dp, height = 10.dp)))
    }

    // ── Mediano ───────────────────────────────────────────────────────────────

    @Test
    fun `mediano muestra capas segun alto y ancho reales`() {
        val xiaomiReal = DpSize(width = 283.dp, height = 205.dp) // útil 251x173
        assertTrue(mediumShowsTitle(xiaomiReal))
        assertTrue(mediumShowsArtist(xiaomiReal))
        assertTrue(mediumShowsProgress(xiaomiReal))
        assertTrue(mediumShowsTimes(xiaomiReal))
        assertTrue(mediumShowsControls(xiaomiReal))
        assertFalse(mediumUsesSmallLayout(xiaomiReal))

        val nominal = DpSize(width = 320.dp, height = 160.dp) // útil 288x128
        assertTrue(mediumShowsTitle(nominal))
        assertTrue(mediumShowsArtist(nominal))
        assertFalse(mediumShowsProgress(nominal)) // alto útil 128 < 140
        assertFalse(mediumShowsTimes(nominal))
        assertTrue(mediumShowsControls(nominal))

        val bajo = DpSize(width = 283.dp, height = 140.dp) // útil 251x108
        assertTrue(mediumShowsTitle(bajo))
        assertFalse(mediumShowsArtist(bajo))
        assertFalse(mediumShowsProgress(bajo))
        // Sin sitio para los 3 controles: adopta la distribución Pequeña (W2.5-C).
        assertFalse(mediumShowsControls(bajo))
        assertTrue(mediumUsesSmallLayout(bajo))

        val minimo = DpSize(width = 200.dp, height = 110.dp) // útil 168x78
        assertFalse(mediumShowsTitle(minimo)) // -> solo carátula (defensivo)
        assertFalse(mediumShowsControls(minimo))
        assertFalse(mediumUsesSmallLayout(minimo))
    }

    @Test
    fun `mediano acota la portada por presupuesto entre 56 y 128 dp`() {
        // W2.6-M1 (spec §5.4), reserva corregida en P3.6-C3: 283x205 -> 88
        // (manda el presupuesto de alto: util 173-85). 320x160 -> 56.
        assertEquals(88.dp, mediumArtworkSize(DpSize(width = 283.dp, height = 205.dp)))
        assertEquals(56.dp, mediumArtworkSize(DpSize(width = 320.dp, height = 160.dp)))
        assertEquals(56.dp, mediumArtworkSize(DpSize(width = 200.dp, height = 110.dp)))
        assertEquals(56.dp, mediumArtworkSize(DpSize(width = 10.dp, height = 10.dp)))
        // 208x205: manda el ancho (util 176-126=50 -> suelo 56; texto 104dp).
        assertEquals(56.dp, mediumArtworkSize(DpSize(width = 208.dp, height = 205.dp)))
        // Altos: 283x318 manda el ancho (251-126=125); 356x318 manda el tope 128.
        assertEquals(125.dp, mediumArtworkSize(DpSize(width = 283.dp, height = 318.dp)))
        assertEquals(128.dp, mediumArtworkSize(DpSize(width = 356.dp, height = 318.dp)))
    }

    // ── Grande ────────────────────────────────────────────────────────────────

    @Test
    fun `grande muestra capas segun alto y columna resultantes`() {
        val xiaomiReal = DpSize(width = 353.dp, height = 205.dp) // útil 321x173
        assertEquals(112.dp, largeArtworkSize(xiaomiReal))
        assertEquals(193.dp, largeColumnWidth(xiaomiReal))
        assertTrue(largeShowsEyebrow(xiaomiReal))
        assertTrue(largeShowsTitle(xiaomiReal))
        assertTrue(largeShowsArtist(xiaomiReal))
        assertTrue(largeShowsProgress(xiaomiReal))
        assertTrue(largeShowsTimes(xiaomiReal))
        assertTrue(largeShowsControls(xiaomiReal))

        val nominal = DpSize(width = 360.dp, height = 180.dp) // útil 328x148
        // P3.6-C3: con controles candidatos el suelo baja a 56 (148-61=87).
        assertEquals(87.dp, largeArtworkSize(nominal))
        assertFalse(largeShowsEyebrow(nominal))
        assertTrue(largeShowsTitle(nominal))
        assertTrue(largeShowsArtist(nominal))
        assertTrue(largeShowsProgress(nominal))
        assertFalse(largeShowsTimes(nominal))

        val minimo = DpSize(width = 220.dp, height = 140.dp) // útil 188x108
        assertFalse(largeShowsTitle(minimo)) // -> solo carátula
        assertEquals(92.dp, largeArtworkSize(minimo)) // mínimo de portada
    }

    @Test
    fun `ningun tamano produce portadas negativas ni controles imposibles`() {
        for (size in listOf(
            DpSize(width = 0.dp, height = 0.dp),
            DpSize(width = 10.dp, height = 10.dp),
            DpSize(width = 96.dp, height = 96.dp),
        )) {
            assertTrue(smallArtworkSize(size) >= 64.dp)
            assertTrue(mediumArtworkSize(size) >= 56.dp)
            assertTrue(largeArtworkSize(size) >= 92.dp)
            assertTrue(artworkOnlySize(size) >= 56.dp)
        }
        assertEquals(64.dp, artworkOnlySize(DpSize(width = 96.dp, height = 96.dp)))
        assertEquals(96.dp, artworkOnlySize(DpSize(width = 400.dp, height = 400.dp)))
    }

    @Test
    fun `el grande adopta distribucion mediana cuando su columna no cabe`() {
        // Real Xiaomi 353x205: columna 193dp -> se mantiene Grande.
        assertFalse(grandeUsesMediumLayout(DpSize(width = 353.dp, height = 205.dp)))
        // Estrechado a 283dp: columna 123dp < 160 -> distribución Mediana.
        assertTrue(grandeUsesMediumLayout(DpSize(width = 283.dp, height = 205.dp)))
        // Mínimo 220x140: sin título -> no aplica (rama solo carátula).
        assertFalse(grandeUsesMediumLayout(DpSize(width = 220.dp, height = 140.dp)))
        // Alto insuficiente también deriva a solo carátula, no a mediana.
        assertFalse(grandeUsesMediumLayout(DpSize(width = 283.dp, height = 120.dp)))
        // W2.6-M2: umbral por ancho real; alto grande con ancho pleno -> Grande.
        assertFalse(grandeUsesMediumLayout(DpSize(width = 356.dp, height = 318.dp)))
        assertFalse(grandeUsesMediumLayout(DpSize(width = 320.dp, height = 205.dp)))
        assertTrue(grandeUsesMediumLayout(DpSize(width = 319.dp, height = 205.dp)))
    }

    @Test
    fun `grande crece la caratula con el alto hasta 160dp por presupuesto`() {
        // W2.6-M2: a 205dp de alto manda el presupuesto clasico (112dp);
        // a 318dp manda el ancho (columna minima 160dp) -> 148dp.
        assertEquals(112.dp, largeArtworkSize(DpSize(width = 353.dp, height = 205.dp)))
        assertEquals(148.dp, largeArtworkSize(DpSize(width = 356.dp, height = 318.dp)))
        // Sin cambio en el minimo historico.
        assertEquals(92.dp, largeArtworkSize(DpSize(width = 220.dp, height = 140.dp)))
    }

    @Test
    fun `el mediano adopta distribucion pequena cuando no caben los controles`() {
        // Real Xiaomi 283x205: se mantiene Mediano.
        assertFalse(mediumUsesSmallLayout(DpSize(width = 283.dp, height = 205.dp)))
        // Bajito 283x140: título sí (útil 108), controles no -> Pequeña.
        assertTrue(mediumUsesSmallLayout(DpSize(width = 283.dp, height = 140.dp)))
        // Mínimo 200x110: sin título -> solo carátula (no aplica la pequeña).
        assertFalse(mediumUsesSmallLayout(DpSize(width = 200.dp, height = 110.dp)))
        // W2.5-C por ancho (ventana alcanzable 170–199dp de ancho real):
        // 220dp: útil 188 >= 168 -> controles sí -> se mantiene Mediano.
        assertFalse(mediumUsesSmallLayout(DpSize(width = 220.dp, height = 205.dp)))
        // 180dp: título sí (útil 148 >= 120), controles no (148 < 168) -> Pequeña.
        assertTrue(mediumUsesSmallLayout(DpSize(width = 180.dp, height = 205.dp)))
        // 170dp (mínimo declarado): título sí (útil 138), controles no -> Pequeña.
        assertTrue(mediumUsesSmallLayout(DpSize(width = 170.dp, height = 205.dp)))
        // 170x110 (sin título por alto): no aplica la pequeña.
        assertFalse(mediumUsesSmallLayout(DpSize(width = 170.dp, height = 110.dp)))
    }

    @Test
    fun `el tamano real prefiere LocalSize vigente y usa las opciones si quedo en el minimo`() {
        // Sesión recién creada con LocalSize atascado en el mínimo del
        // provider: mandan las opciones del host (tamaño colocado en MIUI).
        assertEquals(
            DpSize(width = 283.dp, height = 205.dp),
            widgetActualSize(
                minWidthDp = 200, maxWidthDp = 283, minHeightDp = 110, maxHeightDp = 205,
                localSize = DpSize(width = 200.dp, height = 110.dp),
            ),
        )
        // Tras redimensionar, LocalSize vigente (> mínimo) manda sobre unas
        // opciones aún viejas: la composición puede adaptarse en vivo.
        assertEquals(
            DpSize(width = 220.dp, height = 205.dp),
            widgetActualSize(
                minWidthDp = 200, maxWidthDp = 283, minHeightDp = 110, maxHeightDp = 205,
                localSize = DpSize(width = 220.dp, height = 205.dp),
            ),
        )
        // Colocado justo en el mínimo: LocalSize == mínimo -> opciones (= mínimo).
        assertEquals(
            DpSize(width = 200.dp, height = 110.dp),
            widgetActualSize(
                minWidthDp = 200, maxWidthDp = 200, minHeightDp = 110, maxHeightDp = 110,
                localSize = DpSize(width = 200.dp, height = 110.dp),
            ),
        )
    }

    @Test
    fun `la vineta oscurece el perimetro y respeta el centro`() {
        val width = 5
        val height = 5
        val base = (0xFF shl 24) or (200 shl 16) or (100 shl 8) or 50
        val pixels = IntArray(width * height) { base }
        val vignette = applyEdgeVignette(pixels, width, height, strength = 0.35f)
        val corner = (vignette[0] shr 16) and 0xFF
        val center = (vignette[2 * width + 2] shr 16) and 0xFF
        // Esquina: ×(1−0,35) ≈ 130; centro: sin cambio (200).
        assertEquals(130, corner)
        assertEquals(200, center)
        // Fuerza 0: sin cambios.
        val untouched = applyEdgeVignette(pixels, width, height, strength = 0f)
        assertTrue(untouched.all { it == base })
    }

    @Test
    fun `la clave de frescura ignora la posicion y detecta cambios de pista`() {
        val a = WidgetPlaybackSlice("T", "A", "uri://1", true, 1_000L, 100_000L)
        val b = WidgetPlaybackSlice("T", "A", "uri://1", true, 61_000L, 100_000L)
        // Misma pista en otro cubo de posición: misma clave (sin polling).
        assertEquals(a.snapshotKey(), b.snapshotKey())
        // Cambia la pista, la portada, el estado o la duración: clave distinta.
        assertFalse(a.snapshotKey() == WidgetPlaybackSlice("T2", "A", "uri://1", true, 1_000L, 100_000L).snapshotKey())
        assertFalse(a.snapshotKey() == WidgetPlaybackSlice("T", "A", "uri://2", true, 1_000L, 100_000L).snapshotKey())
        assertFalse(a.snapshotKey() == WidgetPlaybackSlice("T", "A", "uri://1", false, 1_000L, 100_000L).snapshotKey())
        assertFalse(a.snapshotKey() == WidgetPlaybackSlice("T", "A", "uri://1", true, 1_000L, 200_000L).snapshotKey())
    }

    @Test
    fun `el blur suaviza y oscurece sin deformar un color plano`() {
        val width = 4
        val height = 4
        val pixels = IntArray(width * height) { (0xFF shl 24) or (200 shl 16) or (100 shl 8) or 50 }
        val blurred = darkenAndBlurPixels(pixels, width, height, radius = 2, darkenFactor = 0.5f)
        // Color plano: el blur no cambia el tono; solo oscurece a la mitad.
        val expected = (0xFF shl 24) or (100 shl 16) or (50 shl 8) or 25
        assertTrue(blurred.all { it == expected })
        // Radio 0: solo oscurece.
        val darkened = darkenAndBlurPixels(pixels, width, height, radius = 0, darkenFactor = 0.5f)
        assertTrue(darkened.all { it == expected })
    }

    @Test
    fun `el blur mezcla vecinos en un degradado`() {
        // 3x1: negro | blanco | negro -> el centro se suaviza hacia gris.
        val black = (0xFF shl 24)
        val white = (0xFF shl 24) or (255 shl 16) or (255 shl 8) or 255
        val pixels = intArrayOf(black, white, black)
        val blurred = darkenAndBlurPixels(pixels, 3, 1, radius = 1, darkenFactor = 1f)
        val center = blurred[1]
        val centerChannel = (center shr 16) and 0xFF
        assertTrue(centerChannel in 80..170)
    }

    @Test
    fun `el acento dominante acota saturacion y brillo`() {
        // Rojo puro y brillante -> saturación y valor acotados.
        val (r, g, b) = clampAccentChannels(1f, 0f, 0f)
        assertEquals(0.65f, r, 0.001f)
        assertEquals(0.2275f, g, 0.001f)
        assertEquals(0.2275f, b, 0.001f)
        // Gris oscuro -> solo se eleva el brillo al suelo 0.35 (sigue gris).
        val (gr, gg, gb) = clampAccentChannels(0.1f, 0.1f, 0.1f)
        assertEquals(0.35f, gr, 0.001f)
        assertEquals(gr, gg, 0.001f)
        assertEquals(gg, gb, 0.001f)
    }

    @Test
    fun `la fraccion de progreso esta acotada entre 0 y 1`() {
        assertEquals(0f, progressFraction(positionMs = 0L, durationMs = 0L), 0.001f)
        assertEquals(0f, progressFraction(positionMs = 5_000L, durationMs = 0L), 0.001f)
        assertEquals(0.5f, progressFraction(positionMs = 50_000L, durationMs = 100_000L), 0.001f)
        assertEquals(1f, progressFraction(positionMs = 150_000L, durationMs = 100_000L), 0.001f)
        assertEquals(0f, progressFraction(positionMs = -1_000L, durationMs = 100_000L), 0.001f)
    }
}
