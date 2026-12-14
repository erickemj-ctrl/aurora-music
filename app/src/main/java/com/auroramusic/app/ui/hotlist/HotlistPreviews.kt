package com.auroramusic.app.ui.hotlist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.auroramusic.app.R
import com.auroramusic.app.designsystem.AuroraDimensions
import com.auroramusic.app.designsystem.AuroraSpacing
import com.auroramusic.app.designsystem.AuroraTheme
import com.auroramusic.app.designsystem.LocalAuroraExtendedColors
import com.auroramusic.app.domain.theme.ThemeMode
import com.auroramusic.app.ui.library.LibraryLoadingIndicator
import com.auroramusic.app.ui.library.LibraryStateCard
import com.auroramusic.app.ui.library.LibraryTrackRow

/**
 * Previews de Hotlist (P3.7-C, matriz P-HOT-*). Composiciones de demostración
 * que espejan el layout real de [HotlistScreen] (mismo fondo, cabecera,
 * separación de 24 dp, fila neutra con reserva de acción y botón eliminar)
 * porque la pantalla real depende de su ViewModel con Hilt. Datos ficticios;
 * la URI de recurso simula artwork real en el renderizador de previews.
 */
private const val HOTLIST_PREVIEW_ARTWORK_URI =
    "android.resource://com.auroramusic.app/${R.drawable.aurora_identity_dark}"

@Composable
private fun HotlistPreviewScaffold(
    themeMode: ThemeMode,
    paintSchemeBackground: Boolean,
    content: @Composable () -> Unit,
) {
    AuroraTheme(themeMode) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (paintSchemeBackground) {
                        Modifier.background(MaterialTheme.colorScheme.background)
                    } else {
                        Modifier
                    },
                )
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            LocalAuroraExtendedColors.current.decorDeepBlue.copy(
                                alpha = LocalAuroraExtendedColors.current.decorDeepBlue.alpha * 0.45f,
                            ),
                            LocalAuroraExtendedColors.current.decorSpaceBlack,
                        ),
                    ),
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = AuroraSpacing.screenHorizontal, vertical = AuroraSpacing.md),
            ) {
                Text(
                    text = stringResource(R.string.nav_hotlist),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(AuroraSpacing.lg))
                content()
            }
        }
    }
}

@Composable
private fun HotlistPreviewRow(
    title: String,
    artist: String,
    duration: String,
    artworkUri: String?,
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        LibraryTrackRow(
            title = title,
            artist = artist,
            duration = duration,
            artworkUri = artworkUri,
            artworkNeutral = true,
            onClick = {},
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = AuroraDimensions.touchTarget),
        )
        IconButton(
            onClick = {},
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = "Eliminar de Hotlist",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HotlistPreviewList(withArtwork: Boolean) {
    val art = if (withArtwork) HOTLIST_PREVIEW_ARTWORK_URI else null
    Column(verticalArrangement = Arrangement.spacedBy(AuroraSpacing.sm)) {
        HotlistPreviewRow("Ezio's Family", "Jesper Kyd", "3:48", art)
        HotlistPreviewRow("Fields of Athenry", "Paddy Reilly", "4:12", null)
        // Duplicado deliberado: segunda aparición de la primera canción.
        HotlistPreviewRow("Ezio's Family", "Jesper Kyd", "3:48", art)
    }
}

@Preview(name = "P-HOT-AMB · Hotlist AMBIENT con contenido", showBackground = true, showSystemUi = true)
@Composable
private fun HotlistAmbPreview() {
    HotlistPreviewScaffold(ThemeMode.AMBIENT, paintSchemeBackground = false) {
        HotlistPreviewList(withArtwork = true)
    }
}

@Preview(name = "P-HOT-FLAT · Hotlist FLAT con duplicado", showBackground = true, showSystemUi = true)
@Composable
private fun HotlistFlatPreview() {
    HotlistPreviewScaffold(ThemeMode.FLAT, paintSchemeBackground = true) {
        HotlistPreviewList(withArtwork = true)
    }
}

@Preview(name = "P-EST-VAC · Hotlist vacía FLAT", showBackground = true, showSystemUi = true)
@Composable
private fun HotlistVacPreview() {
    HotlistPreviewScaffold(ThemeMode.FLAT, paintSchemeBackground = true) {
        LibraryStateCard(
            icon = Icons.Filled.Favorite,
            title = stringResource(R.string.hotlist_empty_title),
            body = stringResource(R.string.hotlist_empty_body),
        )
    }
}

@Preview(name = "P-EST-CARGA · Hotlist cargando FLAT", showBackground = true, showSystemUi = true)
@Composable
private fun HotlistCargaPreview() {
    HotlistPreviewScaffold(ThemeMode.FLAT, paintSchemeBackground = true) {
        LibraryLoadingIndicator()
    }
}

@Preview(name = "P-LARGO · Hotlist títulos largos FLAT", showBackground = true, showSystemUi = true)
@Composable
private fun HotlistLargoPreview() {
    HotlistPreviewScaffold(ThemeMode.FLAT, paintSchemeBackground = true) {
        Column(verticalArrangement = Arrangement.spacedBy(AuroraSpacing.sm)) {
            HotlistPreviewRow(
                "Una balada interminable para piano y cuerda sobre el mar de noche",
                "Orquesta Sinfónica de Aurora con el Coro de Cámara del Norte",
                "4:05",
                null,
            )
        }
    }
}

@Preview(name = "P-ESTRECHO · Hotlist 320dp FLAT", showBackground = true, showSystemUi = true, widthDp = 320, heightDp = 740)
@Composable
private fun HotlistEstrechoPreview() {
    HotlistPreviewScaffold(ThemeMode.FLAT, paintSchemeBackground = true) {
        HotlistPreviewList(withArtwork = false)
    }
}

@Preview(name = "P-HOR · Hotlist 800x360 FLAT", showBackground = true, showSystemUi = true, widthDp = 800, heightDp = 360)
@Composable
private fun HotlistHorPreview() {
    HotlistPreviewScaffold(ThemeMode.FLAT, paintSchemeBackground = true) {
        HotlistPreviewList(withArtwork = false)
    }
}

@Preview(name = "P-FONT · Hotlist fontScale 1.3 FLAT", showBackground = true, showSystemUi = true, fontScale = 1.3f)
@Composable
private fun HotlistFontPreview() {
    HotlistPreviewScaffold(ThemeMode.FLAT, paintSchemeBackground = true) {
        HotlistPreviewList(withArtwork = false)
    }
}
