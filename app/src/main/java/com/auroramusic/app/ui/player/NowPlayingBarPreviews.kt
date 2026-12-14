package com.auroramusic.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.auroramusic.app.designsystem.AuroraPalette
import com.auroramusic.app.designsystem.AuroraShapes
import com.auroramusic.app.designsystem.AuroraSpacing
import com.auroramusic.app.designsystem.AuroraTheme
import com.auroramusic.app.designsystem.AuroraTypography
import com.auroramusic.app.designsystem.LocalAuroraExtendedColors
import com.auroramusic.app.designsystem.LocalAuroraThemeDescriptor
import com.auroramusic.app.designsystem.ThemeCatalog
import com.auroramusic.app.domain.library.Track
import com.auroramusic.app.domain.theme.ThemeMode
import com.auroramusic.app.navigation.AuroraBottomBar
import com.auroramusic.app.navigation.AuroraBottomDestinations
import com.auroramusic.app.navigation.AuroraDestinations
import com.auroramusic.app.player.PlaybackState
import com.auroramusic.app.player.PlaybackUiState
import com.auroramusic.app.player.QueueEntry

/**
 * P3.4 — Previews del Mini Player rediseñado (evidencia visual §9).
 *
 * Cubren: esquema AMBIENT (superficie clara de la mini sobre la base
 * ambiental), FLAT `#181C27` exacto (la mini sigue clara y la barra se
 * ve plana), texto largo con elipsis, arte ausente (sustituto) y estados
 * play/pausa — siempre con la barra de navegación debajo para verificar
 * la relación mini ↔ barra (sin fusión ni tiras ambientales).
 *
 * **Limitaciones documentadas** (mismas que P3.3): layoutlib no resuelve
 * el entry point de Hilt de las capas ambientales dinámicas (el preview
 * AMBIENT muestra el esquema publicado sobre la base opaca) ni carga
 * imágenes (AsyncImage queda vacío y se ve el sustituto con degradado).
 * Son evidencia de composición, no validación física en dispositivo.
 *
 * Estos previews son de solo lectura: los callbacks son lambda vacías y
 * no hay lógica de reproducción, cola ni favoritos en ellos.
 */

private const val FLAT_HEX = 0xFF181C27
private const val AMBIENT_BASE_HEX = 0xFF05060B

/** Estado de ejemplo para previews (puro; no toca PlayerManager). */
private fun previewState(
    playing: Boolean,
    title: String = "Unstable",
    artist: String = "Mr. Kitty",
    withArtwork: Boolean = true,
): PlaybackUiState = PlaybackUiState(
    state = if (playing) PlaybackState.PLAYING else PlaybackState.PAUSED,
    queue = listOf(
        QueueEntry(
            entryId = 1L,
            track = Track(
                id = 1L,
                title = title,
                artist = artist,
                album = "Fake Better Days",
                albumId = 1L,
                artistId = 1L,
                durationMs = 211_000L,
                trackNumber = 1,
                dateAddedSeconds = 0L,
                contentUri = "content://media/external/audio/media/1",
                albumArtUri = if (withArtwork) {
                    "content://media/external/audio/media/1/albumart"
                } else {
                    null
                },
            ),
        ),
    ),
    currentIndex = 0,
)

/** Barra de navegación de ejemplo (solo composición, sin navegación real). */
@Composable
private fun PreviewBottomBar() {
    AuroraBottomBar(
        currentRoute = AuroraDestinations.HOME,
        destinations = AuroraBottomDestinations,
        onNavigate = {},
    )
}

/**
 * AMBIENT (esquema publicado, sin capas dinámicas — limitación de
 * layoutlib): la mini es clara y diferenciada sobre la base ambiental, y
 * la barra se ve con su fondo del esquema (sin tinte de la mini).
 */
@Preview(
    name = "P3.4 Mini Player — AMBIENT (esquema) + barra",
    showBackground = true,
    backgroundColor = AMBIENT_BASE_HEX,
    widthDp = 393,
    heightDp = 170,
)
@Composable
private fun PreviewMiniAmbientConBarra() {
    val descriptor = ThemeCatalog.AMBIENT
    CompositionLocalProvider(
        LocalAuroraThemeDescriptor provides descriptor,
        LocalAuroraExtendedColors provides descriptor.extended,
    ) {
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
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(
                        AuroraSpacing.sm,
                        Alignment.Bottom,
                    ),
                ) {
                    NowPlayingBar(
                        state = previewState(playing = true),
                        onOpenPlayer = {},
                        onTogglePlayPause = {},
                        onNext = {},
                    )
                    PreviewBottomBar()
                }
            }
        }
    }
}

/**
 * FLAT `#181C27` exacto: la mini permanece clara (no se tiñe del fondo)
 * y la barra inferior conserva su aspecto plano, sin transparencias ni
 * geometría alterada.
 */
@Preview(
    name = "P3.4 Mini Player — FLAT #181C27 + barra",
    showBackground = true,
    backgroundColor = FLAT_HEX,
    widthDp = 393,
    heightDp = 170,
)
@Composable
private fun PreviewMiniFlatConBarra() {
    AuroraTheme(themeMode = ThemeMode.FLAT) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(
                    AuroraSpacing.sm,
                    Alignment.Bottom,
                ),
            ) {
                NowPlayingBar(
                    state = previewState(playing = false),
                    onOpenPlayer = {},
                    onTogglePlayPause = {},
                    onNext = {},
                )
                PreviewBottomBar()
            }
        }
    }
}

/** Texto largo: título y artista se cortan con elipsis sin romper la fila. */
@Preview(
    name = "P3.4 Mini Player — texto largo + barra (FLAT)",
    showBackground = true,
    backgroundColor = FLAT_HEX,
    widthDp = 393,
    heightDp = 170,
)
@Composable
private fun PreviewMiniTextoLargo() {
    AuroraTheme(themeMode = ThemeMode.FLAT) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(
                    AuroraSpacing.sm,
                    Alignment.Bottom,
                ),
            ) {
                NowPlayingBar(
                    state = previewState(
                        playing = false,
                        title = "Unstable (Extended Nightdrive Mix feat. Somebody Else)",
                        artist = "Mr. Kitty & The Long Orchestra Collective",
                    ),
                    onOpenPlayer = {},
                    onTogglePlayPause = {},
                    onNext = {},
                )
                PreviewBottomBar()
            }
        }
    }
}

/** Arte ausente: se ve el sustituto con degradado y nota musical. */
@Preview(
    name = "P3.4 Mini Player — sin carátula + barra (FLAT)",
    showBackground = true,
    backgroundColor = FLAT_HEX,
    widthDp = 393,
    heightDp = 170,
)
@Composable
private fun PreviewMiniSinCaratula() {
    AuroraTheme(themeMode = ThemeMode.FLAT) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(
                    AuroraSpacing.sm,
                    Alignment.Bottom,
                ),
            ) {
                NowPlayingBar(
                    state = previewState(playing = true, withArtwork = false),
                    onOpenPlayer = {},
                    onTogglePlayPause = {},
                    onNext = {},
                )
                PreviewBottomBar()
            }
        }
    }
}

/** Estados play (pausa visible) y pausa (play visible) en la misma tira. */
@Preview(
    name = "P3.4 Mini Player — estados play/pausa (FLAT)",
    showBackground = true,
    backgroundColor = FLAT_HEX,
    widthDp = 393,
    heightDp = 244,
)
@Composable
private fun PreviewMiniEstados() {
    AuroraTheme(themeMode = ThemeMode.FLAT) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(
                    AuroraSpacing.sm,
                    Alignment.Bottom,
                ),
            ) {
                NowPlayingBar(
                    state = previewState(playing = false),
                    onOpenPlayer = {},
                    onTogglePlayPause = {},
                    onNext = {},
                )
                NowPlayingBar(
                    state = previewState(playing = true),
                    onOpenPlayer = {},
                    onTogglePlayPause = {},
                    onNext = {},
                )
                PreviewBottomBar()
            }
        }
    }
}

/**
 * Contraste de la mini sobre la base plana (sin barra): la superficie
 * clara debe seguir diferenciándose con el borde y la sombra propios.
 */
@Preview(
    name = "P3.4 Mini Player — superficie clara (FLAT, detalle)",
    showBackground = true,
    backgroundColor = FLAT_HEX,
    widthDp = 393,
    heightDp = 96,
)
@Composable
private fun PreviewMiniDetalle() {
    AuroraTheme(themeMode = ThemeMode.FLAT) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center,
        ) {
            NowPlayingBar(
                state = previewState(playing = true),
                onOpenPlayer = {},
                onTogglePlayPause = {},
                onNext = {},
                modifier = Modifier.padding(vertical = AuroraSpacing.sm),
            )
        }
    }
}

/** La portada sin arte sobre superficie clara: sustituto completo. */
@Preview(
    name = "P3.4 Mini Player — superficie clara sin carátula (FLAT, detalle)",
    showBackground = true,
    backgroundColor = FLAT_HEX,
    widthDp = 393,
    heightDp = 96,
)
@Composable
private fun PreviewMiniDetalleSinCaratula() {
    AuroraTheme(themeMode = ThemeMode.FLAT) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center,
        ) {
            NowPlayingBar(
                state = previewState(playing = false, withArtwork = false),
                onOpenPlayer = {},
                onTogglePlayPause = {},
                onNext = {},
                modifier = Modifier.padding(vertical = AuroraSpacing.sm),
            )
        }
    }
}

/**
 * Muestra los tokens de color fijos de la mini (superficie, tinta, tinta
 * apagada y círculo) para verificación directa en la vista previa.
 */
@Preview(
    name = "P3.4 Mini Player — tokens (FLAT, detalle)",
    showBackground = true,
    backgroundColor = FLAT_HEX,
    widthDp = 393,
    heightDp = 96,
)
@Composable
private fun PreviewMiniTokens() {
    AuroraTheme(themeMode = ThemeMode.FLAT) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(AuroraSpacing.md),
            contentAlignment = Alignment.CenterStart,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(AuroraSpacing.xs)) {
                Box(
                    modifier = Modifier
                        .height(16.dp)
                        .background(AuroraPalette.SurfaceLight, AuroraShapes.small),
                )
                Box(
                    modifier = Modifier
                        .height(16.dp)
                        .background(AuroraPalette.NebulaBlack, AuroraShapes.small),
                )
            }
        }
    }
}
