package com.auroramusic.app.ui.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.auroramusic.app.R
import com.auroramusic.app.designsystem.AuroraDimensions
import com.auroramusic.app.designsystem.AuroraShapes
import com.auroramusic.app.designsystem.AuroraSpacing
import com.auroramusic.app.designsystem.AuroraTheme
import com.auroramusic.app.domain.theme.ThemeMode

/**
 * Artwork local de Biblioteca/Hotlist (P3.7-C/C2): misma geometría que
 * [com.auroramusic.app.ui.components.ArtworkImage] (caja cuadrada de [size],
 * imagen Coil a `Crop` encima solo si hay URI), pero sin recuadro de fondo:
 * cuando no hay imagen se ve **solo el icono** centrado (`onSurfaceVariant`)
 * sobre el fondo de la pantalla, sin degradado, en AMBIENT y en FLAT.
 *
 * Es una variante local (decisión D1 de P3.7): el fallback global de
 * `ArtworkImage` —consumido por Inicio, Buscar, Mini/Full Player y Cola—
 * queda intacto. La altura de la caja es exactamente [size], igual que la del
 * componente global, para no alterar la medición que Hotlist usa al arrastrar.
 */
@Composable
internal fun LibraryNeutralArtwork(
    artworkUri: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    shape: Shape = AuroraShapes.small,
    fallbackIcon: ImageVector = Icons.Filled.MusicNote,
    iconSize: Dp = AuroraDimensions.iconMd,
) {
    // P3.7-C2: sin fondo en la caja — si no hay artwork queda solo el icono
    // sobre el fondo de la pantalla. La caja conserva su tamaño exacto para
    // no alterar alturas de fila (el arrastre de Hotlist mide la fila).
    Box(
        modifier = modifier
            .size(size)
            .clip(shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = fallbackIcon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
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

/**
 * Estado de carga común de Biblioteca y Hotlist (P3.7-C): columna centrada,
 * spinner `primary` de 32 dp y mensaje secundario, sin saltos de cabecera.
 */
@Composable
internal fun LibraryLoadingIndicator(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = AuroraSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(AuroraSpacing.sm),
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(AuroraDimensions.iconLg),
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 3.dp,
        )
        Text(
            text = stringResource(R.string.library_loading),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Tarjeta común de estados informativos de Biblioteca y Hotlist (P3.7-C):
 * permiso, vacío, búsqueda sin resultados y error. Superficie plana
 * `surface` con borde `outlineVariant`, sin elevación ni degradados.
 * La acción solo se muestra cuando el llamante aporta una operación real.
 */
@Composable
internal fun LibraryStateCard(
    icon: ImageVector,
    title: String,
    body: String?,
    modifier: Modifier = Modifier,
    actions: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AuroraShapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(AuroraDimensions.dividerThickness, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AuroraSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(AuroraSpacing.sm),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(AuroraDimensions.iconLg),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            if (body != null) {
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            if (actions != null) {
                Spacer(modifier = Modifier.height(AuroraSpacing.xs))
                actions()
            }
        }
    }
}

/**
 * Estado vacío de los detalles de álbum/artista (P3.7-C): la tarjeta común
 * adaptada al espacio de detalle (márgenes de pantalla), sin acción.
 * Sustituye al texto plano solo dentro de los detalles; las listas de
 * Álbumes/Artistas conservan `LibraryDetailEmpty` (también usado por Buscar).
 */
@Composable
internal fun LibraryDetailEmptyCard(note: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AuroraSpacing.md, vertical = AuroraSpacing.sm),
    ) {
        LibraryStateCard(
            icon = Icons.Filled.MusicNote,
            title = note,
            body = null,
        )
    }
}

// ── Previews del fallback neutro (P-ART-FB) ──────────────────────────────────

@Preview(name = "P-C2 · VU-meter FLAT (sonando / pausa)", showBackground = true, widthDp = 360, heightDp = 240)
@Composable
private fun PlayingVuPreview() {
    AuroraTheme(ThemeMode.FLAT) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(AuroraSpacing.md),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(AuroraSpacing.sm),
        ) {
            LibraryTrackRow(
                title = "Pista en reproducción",
                artist = "Artista de demostración",
                duration = "3:59",
                artworkUri = null,
                artworkNeutral = true,
                isCurrent = true,
                isPlaying = true,
                onClick = {},
            )
            LibraryTrackRow(
                title = "Pista en pausa",
                artist = "Artista de demostración",
                duration = "3:48",
                artworkUri = null,
                artworkNeutral = true,
                isCurrent = true,
                isPlaying = false,
                onClick = {},
            )
            LibraryTrackRow(
                title = "Pista normal sin marca",
                artist = "Artista de demostración",
                duration = "3:21",
                artworkUri = null,
                artworkNeutral = true,
                onClick = {},
            )
        }
    }
}

@Preview(name = "P-ART-FB FLAT · fallback neutro", showBackground = true, widthDp = 360, heightDp = 240)
@Composable
private fun LibraryNeutralArtworkPreview() {
    AuroraTheme(ThemeMode.FLAT) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(AuroraSpacing.md),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(AuroraSpacing.md),
        ) {
            LibraryNeutralArtwork(
                artworkUri = null,
                size = AuroraDimensions.albumArtSize,
                shape = AuroraShapes.medium,
                iconSize = AuroraDimensions.iconLg,
            )
            LibraryNeutralArtwork(
                artworkUri = null,
                size = AuroraDimensions.albumArtSize,
                shape = AuroraShapes.medium,
                fallbackIcon = Icons.Filled.Person,
                iconSize = AuroraDimensions.iconLg,
            )
            LibraryNeutralArtwork(
                artworkUri = null,
                size = AuroraDimensions.albumArtSmall,
            )
        }
    }
}
