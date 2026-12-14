package com.auroramusic.app.designsystem

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RadialGradientShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * P3.3 — Tokens de sombra y glow (discretos, coherentes con la referencia).
 *
 * Preparados como sistema reutilizable para P3.4 (Mini Player) y P3.5
 * (reproductor): **en esta fase no se aplican** a portadas ni botones Play
 * (§5.5: sin efectos indiscriminados y sin invadir componentes futuros).
 * La referencia usa halo radial claro en oscuro y sombra suave en claro;
 * aquí se expresan como opacidad y radio acotados.
 */
object AuroraDepth {

    /** Color del glow (halo) — blanco puro, contraste neutro. */
    val GlowColor: Color = Color.White

    /** Opacidad máxima del glow (discreta: nunca vuelve legibilidad). */
    const val GlowAlpha: Float = 0.18f

    /** Radio del halo en dp (portada / botón Play en P3.4–P3.5). */
    val GlowRadius: Dp = 28.dp

    /** Color de sombra suave — negro puro. */
    val ShadowColor: Color = Color.Black

    /** Opacidad de la sombra suave. */
    const val ShadowAlpha: Float = 0.35f

    /** Radio/elevación de la sombra suave en dp. */
    val ShadowRadius: Dp = 16.dp
}

/**
 * Glow sutil (halo radial) **detrás** del contenido del nodo, sin recortar
 * el flujo: utilidad reutilizable para el estado activo de navegación, la
 * portada y el botón Play en P3.4/P3.5.
 *
 * Discreto por defecto ([AuroraDepth.GlowRadius] / [AuroraDepth.GlowAlpha]);
 * no altera dimensiones, semántica ni interacción.
 */
fun Modifier.auroraGlow(
    radius: Dp = AuroraDepth.GlowRadius,
    alpha: Float = AuroraDepth.GlowAlpha,
): Modifier = this.then(
    Modifier.drawBehind {
        val glowRadius = radius.toPx()
        val brush = ShaderBrush(
            RadialGradientShader(
                colors = listOf(
                    AuroraDepth.GlowColor.copy(alpha = alpha),
                    AuroraDepth.GlowColor.copy(alpha = 0f),
                ),
                center = center,
                radius = glowRadius,
            ),
        )
        drawRect(
            brush = brush,
            topLeft = Offset(center.x - glowRadius, center.y - glowRadius),
            size = Size(glowRadius * 2f, glowRadius * 2f),
        )
    },
)

/**
 * Sombra suave con tinte propio (elevación de Android con color
 * ambient/spot personalizados): utilidad reutilizable para superficies
 * redondeadas de P3.4/P3.5. `clip = true` recorta el contenido a [shape]
 * (idóneo para portadas con radio).
 */
fun Modifier.auroraShadow(
    radius: Dp = AuroraDepth.ShadowRadius,
    shape: Shape = CircleShape,
): Modifier = this.shadow(
    elevation = radius,
    shape = shape,
    ambientColor = AuroraDepth.ShadowColor.copy(alpha = AuroraDepth.ShadowAlpha),
    spotColor = AuroraDepth.ShadowColor.copy(alpha = AuroraDepth.ShadowAlpha),
)
