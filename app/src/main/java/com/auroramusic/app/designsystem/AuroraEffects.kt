package com.auroramusic.app.designsystem

import androidx.compose.ui.graphics.Color

/**
 * Efectos visuales por tema (FASE 5B-1) — **SOLO modelo de datos**.
 *
 * Este bloque existe únicamente para reservar la arquitectura futura de
 * efectos: sus campos corresponden 1:1 a las claves de
 * `gradients/effects.json` de los paquetes de temas, de modo que una futura
 * importación sea directa.
 *
 * Límites explícitos de esta subfase:
 * - **No renderiza nada**: sin animaciones, sin desenfoques, sin dependencias.
 * - [blurDp] debe permanecer a `0f`: el desenfoque en tiempo real queda
 *   descartado (guía `COMPOSE_COMPATIBILITY` de los paquetes).
 * - Los tres temas originales declaran `effects = null` en su descriptor:
 *   su apariencia actual no cambia.
 */
data class AuroraEffects(
    /** Colores del degradado principal (en orden). */
    val mainGradientStops: List<Color>,
    /** Ángulo del degradado principal, en grados. */
    val mainGradientAngleDegrees: Int = 135,
    /** Colores del degradado secundario (en orden). */
    val secondaryGradientStops: List<Color> = emptyList(),
    /** Opacidad del degradado secundario (0..1). */
    val secondaryGradientOpacity: Float = 0.18f,
    /** Opacidad del resplandor (0..1). */
    val glowOpacity: Float = 0f,
    /** Opacidad de la sombra (0..1). */
    val shadowOpacity: Float = 0f,
    /** Opacidad de la veladura (0..1). */
    val scrimOpacity: Float = 0.48f,
    /** Grosor de borde, en dp. */
    val borderDp: Float = 1f,
    /** Grosor del foco, en dp. */
    val focusDp: Float = 2f,
    /** Debe permanecer a 0: sin blur en tiempo de ejecución. */
    val blurDp: Float = 0f,
)
