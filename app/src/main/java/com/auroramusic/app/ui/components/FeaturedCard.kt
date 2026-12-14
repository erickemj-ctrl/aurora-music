package com.auroramusic.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.auroramusic.app.designsystem.AuroraDimensions
import com.auroramusic.app.designsystem.AuroraShapes
import com.auroramusic.app.designsystem.AuroraSpacing
import com.auroramusic.app.designsystem.LocalAuroraExtendedColors

/**
 * Tarjeta destacada con imagen de fondo y textos (Etapa C): estructura
 * consolidada del antiguo `HeroCard` de Inicio, sin cambiar su contenido.
 *
 * - Con imagen (`imageRes`): ilustración a pantalla completa de la tarjeta
 *   (`Crop`, sin deformar) y degradado localizado inferior hacia el token
 *   `scrim` del tema para legibilidad, sin velar la imagen completa.
 * - Sin imagen: el llamante aporta su propio respaldo mediante [fallback]
 *   (p. ej. el gradiente/onda del tema), sin sustituir la identidad de otro tema.
 *
 * Los textos usan el primer plano claro fijo de la estructura original
 * (legible sobre cualquier imagen de fondo, incluidos temas claros). Este
 * componente no añade datos: todo el contenido lo aporta el llamante.
 *
 * @param title texto principal.
 * @param modifier modificador externo.
 * @param eyebrow texto superior pequeño opcional (sobre el título).
 * @param subtitle texto secundario opcional bajo el título.
 * @param imageRes recurso de imagen de fondo, o `null` para usar [fallback].
 * @param fallback contenido de respaldo cuando no hay imagen.
 */
@Composable
fun FeaturedCard(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    subtitle: String? = null,
    imageRes: Int? = null,
    fallback: @Composable BoxScope.() -> Unit = {},
) {
    val extended = LocalAuroraExtendedColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AuroraShapes.large,
        color = extended.decorDeepBlue,
    ) {
        Box(
            modifier = Modifier.heightIn(min = AuroraDimensions.heroHeight),
        ) {
            if (imageRes != null) {
                Image(
                    painter = painterResource(imageRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                0.55f to Color.Transparent,
                                1f to extended.scrim,
                            ),
                        ),
                )
            } else {
                fallback()
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(AuroraSpacing.lg),
            ) {
                if (eyebrow != null) {
                    Text(
                        text = eyebrow,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        letterSpacing = 1.5.sp,
                    )
                    Spacer(Modifier.height(AuroraSpacing.xs))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Spacer(Modifier.height(AuroraSpacing.xs))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
