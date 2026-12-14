package com.auroramusic.app.ui.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Distribución por tamaño real del widget (W2 rediseño visual): los tiers
 * dependen del espacio disponible (`LocalSize`), nunca del nominal de
 * celdas del launcher.
 */
class WidgetLayoutTierTest {

    @Test
    fun `tiers en los limites de tamano real`() {
        // Ampliado: ancho y alto suficientes (colocado 4x2 real).
        assertEquals(
            WidgetLayoutTier.EXPANDED,
            widgetLayoutTier(width = 283.dp, height = 205.dp),
        )
        assertEquals(
            WidgetLayoutTier.EXPANDED,
            widgetLayoutTier(width = 260.dp, height = 185.dp),
        )
        // Justo por debajo de cualquiera de los dos ejes: medio.
        assertEquals(
            WidgetLayoutTier.MEDIUM,
            widgetLayoutTier(width = 259.dp, height = 185.dp),
        )
        assertEquals(
            WidgetLayoutTier.MEDIUM,
            widgetLayoutTier(width = 260.dp, height = 184.dp),
        )
        assertEquals(
            WidgetLayoutTier.MEDIUM,
            widgetLayoutTier(width = 240.dp, height = 150.dp),
        )
        // Compacto apilado: estrecho pero con alto para anclar controles.
        assertEquals(
            WidgetLayoutTier.COMPACT_STACKED,
            widgetLayoutTier(width = 209.dp, height = 205.dp),
        )
        assertEquals(
            WidgetLayoutTier.COMPACT_STACKED,
            widgetLayoutTier(width = 239.dp, height = 140.dp),
        )
        // Fila única: alturas reducidas o anchos por debajo de medio sin alto.
        assertEquals(
            WidgetLayoutTier.COMPACT_ROW,
            widgetLayoutTier(width = 283.dp, height = 102.dp),
        )
        assertEquals(
            WidgetLayoutTier.COMPACT_ROW,
            widgetLayoutTier(width = 209.dp, height = 102.dp),
        )
        assertEquals(
            WidgetLayoutTier.COMPACT_ROW,
            widgetLayoutTier(width = 180.dp, height = 80.dp),
        )
        assertEquals(
            WidgetLayoutTier.COMPACT_ROW,
            widgetLayoutTier(width = 250.dp, height = 120.dp),
        )
    }

    @Test
    fun `la portada ampliada se acota sin dominar el ancho`() {
        // Alto colocado habitual (2 filas): tope de 112 dp.
        assertEquals(112.dp, expandedArtworkSize(height = 205.dp))
        // P3.6-C3: reserva para controles (alto−88): 185->97 (holgura 8).
        assertEquals(97.dp, expandedArtworkSize(height = 185.dp))
        // Suelo nuevo de 64 dp por debajo del presupuesto.
        assertEquals(64.dp, expandedArtworkSize(height = 144.dp))
        assertEquals(64.dp, expandedArtworkSize(height = 143.dp))
        assertEquals(64.dp, expandedArtworkSize(height = 120.dp))
        assertEquals(64.dp, expandedArtworkSize(height = 100.dp))
    }

    @Test
    fun `el tamano real sale de las opciones del host cuando LocalSize es el minimo`() {
        // MIUI: min=max=tamaño colocado; LocalSize puede ser el mínimo 180x80.
        assertEquals(
            DpSize(width = 208.dp, height = 205.dp),
            widgetActualSize(
                minWidthDp = 208,
                maxWidthDp = 208,
                minHeightDp = 205,
                maxHeightDp = 205,
                localSize = DpSize(width = 180.dp, height = 80.dp),
            ),
        )
        // Sin opciones del host: manda LocalSize.
        assertEquals(
            DpSize(width = 300.dp, height = 200.dp),
            widgetActualSize(
                minWidthDp = 0,
                maxWidthDp = 0,
                minHeightDp = 0,
                maxHeightDp = 0,
                localSize = DpSize(width = 300.dp, height = 200.dp),
            ),
        )
    }
}
