package com.auroramusic.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import com.auroramusic.app.designsystem.AuroraDimensions
import com.auroramusic.app.designsystem.AuroraSpacing

/**
 * Elemento visual de artista (Etapa C): la fila limpia que ya usaba el
 * listado de Artistas, extraída como componente compartido.
 *
 * Imagen o fallback: la carátula solo se muestra si el llamante aporta una
 * URI real; si no, el icono de reserva. **Nunca** se inventan fotografías de
 * artistas. Nombre y metadato secundario **solo cuando existen** (p. ej.
 * recuentos ya formateados). Sin caja/tarjeta de fondo.
 *
 * Componente visual puro: parámetros de presentación + callback de apertura.
 *
 * @param name nombre del artista.
 * @param artworkUri imagen real si existe, o `null` para el icono de reserva.
 * @param metaText metadato secundario opcional (ya formateado), o `null`.
 * @param onClick acción de apertura.
 * @param fallbackIcon icono cuando no hay imagen.
 */
@Composable
fun ArtistCard(
    name: String,
    artworkUri: String?,
    metaText: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fallbackIcon: ImageVector = Icons.Filled.Person,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = AuroraSpacing.md, vertical = AuroraSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArtworkImage(
            artworkUri = artworkUri,
            size = AuroraDimensions.albumArtSmall,
            fallbackIcon = fallbackIcon,
        )
        Spacer(Modifier.width(AuroraSpacing.md))
        Column(Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (metaText != null) {
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
