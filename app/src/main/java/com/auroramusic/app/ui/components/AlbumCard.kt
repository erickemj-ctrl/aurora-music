package com.auroramusic.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.auroramusic.app.designsystem.AuroraDimensions
import com.auroramusic.app.designsystem.AuroraSpacing

/**
 * Elemento visual de álbum (Etapa C): la fila limpia que ya usaba el listado
 * de Álbumes, extraída como componente compartido.
 *
 * Sin caja/tarjeta de fondo (principio visual de filas limpias): portada
 * (con fallback si no hay imagen), nombre, artista y metadato final opcional
 * (p. ej. recuento de canciones, ya formateado por el llamante). Textos con
 * una línea y elipsis ante nombres largos; tokens semánticos del tema.
 *
 * Componente visual puro: recibe parámetros de presentación y el callback de
 * apertura; no conoce modelos de dominio ni navegación.
 *
 * @param name nombre del álbum.
 * @param artist artista del álbum.
 * @param artworkUri URI de la portada, o `null` para el fallback.
 * @param metaText metadato final opcional (recuento ya formateado), o `null`.
 * @param onClick acción de apertura.
 */
@Composable
fun AlbumCard(
    name: String,
    artist: String,
    artworkUri: String?,
    metaText: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = AuroraSpacing.md, vertical = AuroraSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArtworkImage(artworkUri = artworkUri, size = AuroraDimensions.albumArtSmall)
        Spacer(Modifier.width(AuroraSpacing.md))
        Column(Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = artist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (metaText != null) {
            Spacer(Modifier.width(AuroraSpacing.sm))
            Text(
                text = metaText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
