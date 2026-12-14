package com.auroramusic.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.auroramusic.app.R
import com.auroramusic.app.designsystem.AuroraDimensions
import com.auroramusic.app.designsystem.AuroraShapes
import com.auroramusic.app.designsystem.AuroraSpacing
import com.auroramusic.app.designsystem.LocalAuroraExtendedColors

/**
 * Fila de pista reutilizable (FASE 3B → FASE 3C → FASE 4).
 *
 * Extraída de la pantalla de demostración para que Inicio y Biblioteca usen el
 * MISMO componente en lugar de duplicarlo.
 *
 * FASE 4: acepta un `onClick` **opcional**. Con `null` (por defecto) la fila
 * sigue siendo solo presentativa, igual que en FASE 3C; con una acción, la
 * fila entera se vuelve pulsable y reproduce esa pista. La pantalla de
 * demostración de FASE 3A no pasa ninguna acción, de modo que su texto
 * «sin reproducción real» sigue siendo cierto.
 *
 * FASE 3C: acepta el álbum y la carátula local (`content://` de MediaStore)
 * cargada con Coil. Cuando no hay carátula —o la carga falla— se mantiene el
 * gradiente del Design System como sustituto visual (sin imágenes de red).
 *
 * FASE 4B: acepta `isCurrent` para marcar la pista que se está reproduciendo
 * en la vista de cola (fondo destacado + etiqueta «Reproduciendo ahora»).
 * Con `false` (por defecto) el componente es idéntico al de FASE 3C/4A.
 *
 * @param title título de la pista.
 * @param artist intérprete.
 * @param duration duración en texto, tal cual se muestra.
 * @param modifier modificador externo.
 * @param album álbum, o `null` para no mostrar la línea (datos de FASE 3B).
 * @param artworkUri URI `content://` de la carátula, o `null` si no existe.
 * @param onClick acción al pulsar la fila; `null` = fila no interactiva.
 * @param isCurrent `true` si esta pista es la que está sonando ahora.
 */
@Composable
fun TrackRow(
    title: String,
    artist: String,
    duration: String,
    modifier: Modifier = Modifier,
    album: String? = null,
    artworkUri: String? = null,
    onClick: (() -> Unit)? = null,
    isCurrent: Boolean = false,
) {
    val extended = LocalAuroraExtendedColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                },
            ),
        shape = AuroraShapes.medium,
        color = if (isCurrent) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = AuroraSpacing.md,
                    vertical = AuroraSpacing.sm + 2.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(AuroraDimensions.albumArtSmall)
                    .clip(AuroraShapes.small)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(extended.decorViolet, extended.decorCyan),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                // Sustituto visual por defecto (siempre debajo de la carátula):
                // si no hay URI o Coil no puede cargarla, se ve este gradiente.
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(AuroraDimensions.iconMd),
                )
                if (artworkUri != null) {
                    AsyncImage(
                        model = artworkUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .clip(AuroraShapes.small),
                    )
                }
            }
            Spacer(modifier = Modifier.width(AuroraSpacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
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
                if (album != null) {
                    Text(
                        text = album,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isCurrent) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Equalizer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(modifier = Modifier.width(AuroraSpacing.xs))
                        Text(
                            text = stringResource(R.string.queue_now_playing),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(AuroraSpacing.sm))
            Text(
                text = duration,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
