package com.auroramusic.app.designsystem.ambient

import android.content.Context
import com.auroramusic.app.data.spotify.SpotifyRemoteController
import com.auroramusic.app.data.spotify.spotifyDrivesDisplay
import com.auroramusic.app.player.PlayerManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Proveedor único del extractor ambiental (P2.4 → P3.7-C12): una sola
 * caché LRU y un solo loader single-flight para toda la app, alimentados
 * por la carátula del motor al mando publicada en el estado compartido
 * (local vía `PlayerManager`, o Spotify vía App Remote cuando es el
 * último motor en sonar). Sin tocar ningún motor.
 * Los widgets no lo usan: conservan su extractor independiente (P2.2-A §4).
 */
@Singleton
class AmbientArtworkProvider @Inject constructor(
    @ApplicationContext context: Context,
    playerManager: PlayerManager,
    spotifyRemote: SpotifyRemoteController,
) {
    val loader: AmbientPaletteLoader = createAmbientPaletteLoader(context)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** URI de portada del motor al mando (null sin reproducción/portada). */
    val currentArtworkUri: StateFlow<String?> = combine(
        playerManager.uiState,
        spotifyRemote.state,
        spotifyRemote.lastEngineSpotify,
    ) { local, spotify, lastSpotify ->
        if (
            spotifyDrivesDisplay(
                localPlaybackActive = local.isPlaybackActive,
                spotifyActive = spotify.isActive,
                lastEngineSpotify = lastSpotify,
            )
        ) {
            spotify.artworkUrl
        } else {
            local.currentTrack?.albumArtUri
        }
    }.stateIn(scope, SharingStarted.Eagerly, null)
}
