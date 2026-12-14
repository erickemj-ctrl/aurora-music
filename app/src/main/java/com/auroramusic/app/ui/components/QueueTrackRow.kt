package com.auroramusic.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.auroramusic.app.R
import com.auroramusic.app.designsystem.AuroraDimensions
import com.auroramusic.app.designsystem.AuroraShapes
import com.auroramusic.app.designsystem.AuroraSpacing

/**
 * Fila de cola con presentación limpia inspirada en Spotify (FASE 7D-2B.3 → 7D-2B.3.1).
 *
 * Diferente de [TrackRow] (compartido por Inicio/Biblioteca): esta fila es
 * **exclusiva de la vista de cola** y muestra una lista limpia — portada
 * cuadrada, título, artista y control de dos líneas a la derecha — **sin**
 * álbum, duración ni caja/tarjeta de fondo (FASE 7D-2B.3.1).
 *
 * Tres conceptos visuales independientes:
 *  - **Fila normal**: portada + título + artista + asa de dos líneas, sin
 *    caja de fondo ni botón Play.
 *  - **Fila seleccionada** ([isSelected]): el control derecho anima las dos
 *    líneas hacia un icono **Play** (al pulsarlo se reproduce); el título toma
 *    el acento del tema. La selección **no** reproduce por sí sola.
 *  - **Fila actualmente en reproducción** ([isCurrent]): insignia Equalizer
 *    «Reproduciendo ahora» (indicador independiente de la selección).
 *
 * [isSelected] y [isCurrent] coexisten de forma independiente.
 *
 * Solo tokens semánticos del tema (sin colores codificados). La portada sin
 * imagen muestra **solo la nota** sobre el fondo (P3.7-C9, igual que en
 * Biblioteca), sin recuadro ni degradado.
 *
 * El **arrastre de reordenamiento no vive aquí**: se aplica por fuera (en
 * `QueueScreen`) sobre el `modifier`, de modo que el gesto de pulsación
 * prolongada sigue funcionando en toda la fila (también con el control
 * derecho en estado Play) y se preservan las acciones accesibles.
 *
 * @param title título de la pista.
 * @param artist intérprete.
 * @param artworkUri URI `content://` de la carátula, o `null` si no existe.
 * @param isCurrent `true` si es la pista que suena ahora.
 * @param isPlaying `true` si además está sonando: el control muestra
 *   **Pause** en lugar de Play (P3.7-C8); el llamante decide el toggle.
 * @param isSelected `true` si es la fila seleccionada por el usuario.
 * @param onSelect acción al tocar la fila (selecciona; NO reproduce).
 * @param onPlayClick acción del control Play/Pause (reproduce esa pista,
 *   o alterna pausa si ya es la pista actual sonando).
 * @param modifier modificador externo (arrastre + accesibilidad de la cola).
 */
@Composable
fun QueueTrackRow(
    title: String,
    artist: String,
    artworkUri: String?,
    isCurrent: Boolean,
    isSelected: Boolean,
    isPlaying: Boolean = false,
    onSelect: () -> Unit,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectable(selected = isSelected, onClick = onSelect)
            .padding(
                horizontal = AuroraSpacing.md,
                vertical = AuroraSpacing.sm,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // P3.7-C9: igual que en Biblioteca — sin recuadro tras la nota: el
        // hueco de 48 dp es transparente y sin carátula se ve solo el icono.
        // La caja conserva su tamaño exacto: la altura de fila (que mide el
        // arrastre de la cola) no cambia.
        Box(
            modifier = Modifier
                .size(AuroraDimensions.albumArtSmall)
                .clip(AuroraShapes.small),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(AuroraDimensions.iconMd),
            )
            if (artworkUri != null) {
                AsyncImage(
                    model = artworkUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(AuroraDimensions.albumArtSmall)
                        .clip(AuroraShapes.small),
                )
            }
        }
        Spacer(modifier = Modifier.width(AuroraSpacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isSelected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface,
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
        // Control derecho (FASE 7D-2B.3.1): asa de dos líneas que se transforma
        // animadamente en un icono Play al seleccionar. Área táctil de 48 dp.
        // Solo en estado seleccionado es un botón (onPlayClick); en estado normal
        // es un indicador visual (el arrastre se gestiona sobre la fila entera).
        Box(
            modifier = Modifier
                .size(AuroraDimensions.touchTarget)
                .then(
                    if (isSelected) {
                        Modifier.clickable(onClick = onPlayClick)
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            // 0 = asa (dos líneas) · 1 = Play. Transición discreta y de tamaño
            // estable (ambos iconos en el mismo contenedor fijo).
            val progress by animateFloatAsState(
                targetValue = if (isSelected) 1f else 0f,
                label = "handleToPlay",
            )
            Icon(
                imageVector = Icons.Filled.DragHandle,
                contentDescription = if (isSelected) null else "Reordenar",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer {
                        alpha = 1f - progress
                        rotationZ = progress * 90f
                    },
            )
            Icon(
                // P3.7-C8: en la pista actual sonando el control es Pause;
                // en cualquier otro caso (incl. actual en pausa) es Play.
                imageVector = if (isCurrent && isPlaying) {
                    Icons.Filled.Pause
                } else {
                    Icons.Filled.PlayArrow
                },
                contentDescription = if (isSelected) {
                    stringResource(
                        if (isCurrent && isPlaying) R.string.player_pause
                        else R.string.player_play,
                    ) + " " + title
                } else {
                    null
                },
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        alpha = progress
                        rotationZ = (1f - progress) * -90f
                        scaleX = 0.6f + 0.4f * progress
                        scaleY = 0.6f + 0.4f * progress
                    },
            )
        }
    }
}
