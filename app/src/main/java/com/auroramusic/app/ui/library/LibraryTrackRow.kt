package com.auroramusic.app.ui.library

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.auroramusic.app.designsystem.AuroraDimensions
import com.auroramusic.app.designsystem.AuroraSpacing
import com.auroramusic.app.ui.components.ArtworkImage

/**
 * Fila de canción de Biblioteca con lista limpia (FASE 7E).
 *
 * Mismo criterio visual aprobado que [com.auroramusic.app.ui.components.QueueTrackRow]:
 * **sin contenedor `Surface`** (caja/tarjeta) detrás de la fila. Presenta
 * portada cuadrada, título, artista y duración sobre el fondo de pantalla.
 *
 * No modifica [com.auroramusic.app.ui.components.TrackRow] (compartido): este
 * componente es específico de Biblioteca y sus pantallas de detalle.
 *
 * Solo tokens semánticos del tema (sin colores codificados). Portada con
 * fallback (gradiente + nota) cuando no hay imagen. Título y artista con
 * `maxLines = 1` + elipsis para textos largos. Área táctil completa (la fila
 * entera es pulsable) y semántica accesible por el `clickable`.
 *
 * @param title título de la pista.
 * @param artist intérprete.
 * @param duration duración en texto (`m:ss`), tal cual se muestra.
 * @param artworkUri URI `content://` de la carátula, o `null` si no existe.
 * @param onClick acción al pulsar la fila (reproduce esa pista).
 * @param artworkNeutral `true` → fallback neutro local (P3.7-C) en lugar del
 *   degradado global de [ArtworkImage]; mismo tamaño/ratio (misma altura).
 *   Por defecto `false`: consumidores existentes (p. ej. Buscar) sin cambios.
 * @param isCurrent `true` si esta pista es la que suena ahora: se muestra el
 *   VU-meter junto a la duración (P3.7-C2). Por defecto `false`.
 * @param isPlaying `true` si además está sonando (anima el VU-meter); en
 *   pausa el VU-meter se dibuja estático.
 * @param modifier modificador externo.
 */
@Composable
fun LibraryTrackRow(
    title: String,
    artist: String,
    duration: String,
    artworkUri: String?,
    onClick: () -> Unit,
    artworkNeutral: Boolean = false,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(
                horizontal = AuroraSpacing.md,
                vertical = AuroraSpacing.sm,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Portada cuadrada: global (Etapa C) o variante neutra local (P3.7-C).
        // Ambas miden exactamente `albumArtSmall`: la altura de fila —de la que
        // depende el arrastre de Hotlist— no cambia.
        if (artworkNeutral) {
            LibraryNeutralArtwork(artworkUri = artworkUri, size = AuroraDimensions.albumArtSmall)
        } else {
            ArtworkImage(artworkUri = artworkUri, size = AuroraDimensions.albumArtSmall)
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
        }
        Spacer(modifier = Modifier.width(AuroraSpacing.sm))
        // P3.7-C2: mini VU-meter animado junto a la duración solo en la pista
        // en reproducción (consumidores existentes sin cambios: por defecto
        // `isCurrent=false` y la fila es idéntica a la anterior).
        if (isCurrent) {
            PlayingVuBars(animating = isPlaying)
            Spacer(modifier = Modifier.width(AuroraSpacing.sm))
        }
        Text(
            text = duration,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Mini VU-meter de la fila en reproducción (P3.7-C2): tres barras verticales
 * en `primary` que oscilan con ritmos distintos. Sin animar cuando la pista
 * está en pausa (alturas fijas). Decorativo (sin semántica propia: la fila ya
 * anuncia título/artista/duración).
 */
@Composable
internal fun PlayingVuBars(animating: Boolean) {
    val transition = rememberInfiniteTransition(label = "playingVu")
    val fractions = listOf(520, 740, 640).mapIndexed { index, durationMs ->
        if (animating) {
            transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = durationMs, delayMillis = index * 110),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "vuBar$index",
            ).value
        } else {
            listOf(0.55f, 0.85f, 0.4f)[index]
        }
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(14.dp),
    ) {
        fractions.forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((4f + 10f * fraction).dp)
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}
