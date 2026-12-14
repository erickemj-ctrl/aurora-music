package com.auroramusic.app.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.auroramusic.app.domain.theme.ThemeMode
import com.auroramusic.app.navigation.AuroraBottomBar
import com.auroramusic.app.navigation.AuroraBottomDestinations
import com.auroramusic.app.navigation.AuroraDestinations

/**
 * Previews P3.3 — inspección de los fundamentos visuales sin tocar la
 * aplicación real (solo layoutlib; no se ejecutan en el dispositivo).
 *
 * Cubren: apariencia FLAT `#181C27`, esquema AMBIENT (tokens publicados),
 * jerarquía de contraste, superficie elevada y estados de la barra
 * inferior. **Limitación documentada**: las capas ambientales dinámicas
 * (bitmap+scrim) requieren el entry point de Hilt
 * (`AmbientArtworkProvider`) que layoutlib no puede resolver, por lo que
 * el preview AMBIENT muestra el esquema publicado sobre la base opaca
 * `SpaceBlack` sin el desenfoque de portada (verificación física en P3.9).
 */

private const val FLAT_HEX = 0xFF181C27
private const val AMBIENT_BASE_HEX = 0xFF05060B

/** Jerarquía de texto + superficie elevada sobre la base plana aprobada. */
@Preview(
    name = "FLAT #181C27 — jerarquía",
    showBackground = true,
    backgroundColor = FLAT_HEX,
    widthDp = 393,
    heightDp = 360,
)
@Composable
private fun PreviewFlatJerarquia() {
    AuroraTheme(themeMode = ThemeMode.FLAT) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Título principal",
                style = MaterialTheme.typography.headlineSmall,
                color = AuroraContrast.TextPrimary,
            )
            Text(
                text = "Artista secundario",
                style = MaterialTheme.typography.bodyMedium,
                color = AuroraContrast.TextSecondary,
            )
            Text(
                text = "Metadatos apagados · 3:45",
                style = MaterialTheme.typography.labelSmall,
                color = AuroraContrast.TextMuted,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(AuroraContrast.SurfaceElevated, AuroraShapes.medium),
            )
        }
    }
}

/**
 * Esquema AMBIENT publicado (sin capas dinámicas: limitación de layoutlib
 * descrita en la documentación de este archivo).
 */
@Preview(
    name = "AMBIENT (esquema) — barra + texto",
    showBackground = true,
    backgroundColor = AMBIENT_BASE_HEX,
    widthDp = 393,
    heightDp = 360,
)
@Composable
private fun PreviewAmbientEsquema() {
    val descriptor = ThemeCatalog.AMBIENT
    CompositionLocalProvider(
        LocalAuroraThemeDescriptor provides descriptor,
        LocalAuroraExtendedColors provides descriptor.extended,
    ) {
        // Réplica de la publicación de Theme.kt en AMBIENT: el fondo del
        // esquema es transparente para que la capa ambiental (no presente
        // en layoutlib) sea la superficie visible.
        MaterialTheme(
            colorScheme = descriptor.colorScheme.copy(background = Color.Transparent),
            typography = AuroraTypography,
            shapes = AuroraShapes,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(descriptor.colorScheme.background),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Título principal",
                        style = MaterialTheme.typography.headlineSmall,
                        color = AuroraContrast.TextPrimary,
                    )
                    Text(
                        text = "Artista secundario",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AuroraContrast.TextSecondary,
                    )
                    Text(
                        text = "Metadatos apagados · 3:45",
                        style = MaterialTheme.typography.labelSmall,
                        color = AuroraContrast.TextMuted,
                    )
                    AuroraBottomBar(
                        currentRoute = AuroraDestinations.HOME,
                        destinations = AuroraBottomDestinations,
                        onNavigate = {},
                    )
                }
            }
        }
    }
}

/** Barra inferior sobre FLAT: activo (relleno) e inactivo (contorno). */
@Preview(
    name = "Barra inferior — estados (FLAT)",
    showBackground = true,
    backgroundColor = FLAT_HEX,
    widthDp = 393,
    heightDp = 140,
)
@Composable
private fun PreviewBarraInferiorEstados() {
    AuroraTheme(themeMode = ThemeMode.FLAT) {
        AuroraBottomBar(
            currentRoute = AuroraDestinations.LIBRARY,
            destinations = AuroraBottomDestinations,
            onNavigate = {},
            modifier = Modifier.background(MaterialTheme.colorScheme.background),
        )
    }
}

/** Demostración de los tokens de contraste y de glow (P3.3 §5.5). */
@Preview(
    name = "Tokens contraste + glow (demo)",
    showBackground = true,
    backgroundColor = FLAT_HEX,
    widthDp = 393,
    heightDp = 260,
)
@Composable
private fun PreviewContrasteGlow() {
    AuroraTheme(themeMode = ThemeMode.FLAT) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Activo / inactivo",
                style = MaterialTheme.typography.titleMedium,
                color = AuroraContrast.ActiveForeground,
            )
            Text(
                text = "Inactivo apagado pero legible",
                style = MaterialTheme.typography.bodyMedium,
                color = AuroraContrast.InactiveForeground,
            )
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .auroraGlow()
                    .background(AuroraContrast.SurfaceElevated, AuroraShapes.medium),
            )
            Text(
                text = "Glow " + AuroraDepth.GlowAlpha + " · sombra " + AuroraDepth.ShadowAlpha,
                style = MaterialTheme.typography.labelSmall,
                color = AuroraContrast.TextMuted,
            )
        }
    }
}
