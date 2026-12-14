package com.auroramusic.app.designsystem

import androidx.compose.ui.unit.dp

/**
 * Dimensiones de componentes de AURORA MUSIC.
 * Valores de referencia para que los componentes futuros mantengan proporción.
 */
object AuroraDimensions {
    // Superficies
    val heroHeight = 196.dp
    val trackCardHeight = 76.dp
    val nowPlayingPanelMinHeight = 220.dp
    val albumArtSize = 56.dp
    val albumArtSmall = 48.dp

    // Controles
    val iconSm = 18.dp
    val iconMd = 24.dp
    val iconLg = 32.dp
    val primaryControlSize = 56.dp
    val touchTarget = 48.dp

    // Reproductor (FASE 4C — rediseño): carátula protagonista adaptable.
    // Se justifican como tokens porque derivan de la geometría de pantalla
    // (no de valores a ojo): crece por encima del heroHeight de 196.dp cuando
    // hay espacio y se reduce por debajo en pantallas pequeñas/horizontal.
    /** Lado mínimo de la carátula del Reproductor (pantallas exigentes). */
    val playerArtworkMin = 144.dp
    /** Lado máximo de la carátula del Reproductor (no debe dominar en tablets). */
    val playerArtworkMax = 360.dp

    // Detalles
    val progressBarHeight = 4.dp
    val waveformBarWidth = 4.dp
    val dividerThickness = 1.dp
}
