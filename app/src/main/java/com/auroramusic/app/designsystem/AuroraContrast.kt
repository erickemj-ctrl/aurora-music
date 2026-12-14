package com.auroramusic.app.designsystem

import androidx.compose.ui.graphics.Color

/**
 * P3.3 — Tokens semánticos de contraste neutro (sistema de referencia
 * Anton Lapko, Dribbble Dark/Light: jerarquía por contraste, sin depender
 * de colores cromáticos).
 *
 * Valores derivados del muestreo de píxeles de las referencias (informe
 * P3.2 §9) sobre la familia de fondo oscura `#171C26` → base aprobada
 * [AuroraPalette.FlatBase] (`#181C27`). Conviven con los roles de Material
 * (`onSurface`, `onSurfaceVariant`, `outlineVariant`…) sin reutilizar sus
 * claves: son los tokens que consumirán Mini Player, reproductor y widgets
 * en las fases P3.4–P3.6.
 *
 * Mapa de la fase (§5.1 del prompt):
 * - Fondo AMBIENT → dinámico: `background` transparente en tiempo de
 *   ejecución ([Theme.kt]) sobre la base opaca `AuroraPalette.SpaceBlack`
 *   que pintan las capas ambientales; sin token propio.
 * - Fondo FLAT → [AuroraPalette.FlatBase] (`#181C27` exacto y opaco).
 * - Sombras y glow → [AuroraDepth].
 *
 * Uso previsto por estado: **activo** = [TextPrimary] / [IconActive];
 * **inactivo** = [TextMuted] / [IconInactive].
 */
object AuroraContrast {

    // ── Texto ───────────────────────────────────────────────────────────
    /** Texto principal de alto contraste (tinta plena sobre oscuro). */
    val TextPrimary: Color = Color(0xFFFFFFFF)

    /** Texto secundario diferenciado (artista, subtítulos). */
    val TextSecondary: Color = Color(0xFF959CA9)

    /** Metadatos apagados pero legibles (duraciones, notas al pie). */
    val TextMuted: Color = Color(0xFF6C7589)

    // ── Iconos ──────────────────────────────────────────────────────────
    /** Icono en estado activo (relleno pleno, contraste total). */
    val IconActive: Color = Color(0xFFFFFFFF)

    /** Icono en estado inactivo (contorno, apagado pero legible). */
    val IconInactive: Color = Color(0xFF959CA9)

    // ── Superficies ─────────────────────────────────────────────────────
    /** Superficie elevada (tarjetas, pastillas) sobre la base `#181C27`. */
    val SurfaceElevated: Color = Color(0xFF1F2633)

    /** Contenedor sutil de estado (pastilla de pista/fila activa). */
    val SurfacePill: Color = Color(0xFF1D2330)

    // ── Bordes y separadores ────────────────────────────────────────────
    /** Borde sutil de superficie (sobre oscuro, blanco al 20 %). */
    val BorderSubtle: Color = Color(0x33FFFFFF)

    /** Separador fino entre filas (blanco al 8 %). */
    val Separator: Color = Color(0x14FFFFFF)

    // ── Estados ─────────────────────────────────────────────────────────
    /** Primer plano del estado activo (equivale a [TextPrimary]). */
    val ActiveForeground: Color get() = TextPrimary

    /** Primer plano del estado inactivo (equivale a [TextMuted]). */
    val InactiveForeground: Color get() = TextMuted
}
