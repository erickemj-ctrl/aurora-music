package com.auroramusic.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import coil.compose.AsyncImage
import com.auroramusic.app.designsystem.AuroraDimensions
import com.auroramusic.app.designsystem.AuroraShapes
import com.auroramusic.app.designsystem.LocalAuroraExtendedColors

/**
 * Portada cuadrada compartida con fallback del Design System (Etapa C).
 *
 * Base visual común para filas y tarjetas de música: degradado
 * `decorViolet → decorCyan` con icono de reserva cuando no hay imagen o su
 * carga falla, y la carátula real (Coil, `content://` local) encima cuando
 * existe. Solo tokens semánticos del tema; sin consultas propias.
 *
 * Es la base compartida de las filas de canciones sin sustituir a los
 * componentes especializados existentes (`LibraryTrackRow`, `QueueTrackRow`
 * conservan sus contratos intactos).
 *
 * @param artworkUri URI `content://` de la carátula, o `null`.
 * @param size lado de la portada (token `AuroraDimensions` habitual).
 * @param shape forma de recorte.
 * @param fallbackIcon icono del tratamiento sin portada.
 * @param iconSize tamaño del icono de reserva.
 */
@Composable
fun ArtworkImage(
    artworkUri: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    shape: Shape = AuroraShapes.small,
    fallbackIcon: ImageVector = Icons.Filled.MusicNote,
    iconSize: Dp = AuroraDimensions.iconMd,
) {
    val extended = LocalAuroraExtendedColors.current
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(extended.decorViolet, extended.decorCyan),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = fallbackIcon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(iconSize),
        )
        if (artworkUri != null) {
            AsyncImage(
                model = artworkUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(shape),
            )
        }
    }
}
