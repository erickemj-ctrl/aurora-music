package com.auroramusic.app.ui.player

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auroramusic.app.data.spotify.SpotifyPlaybackState
import com.auroramusic.app.data.spotify.SpotifyRemoteController
import com.auroramusic.app.player.PlaybackUiState
import com.auroramusic.app.player.PlayerManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import com.auroramusic.app.data.spotify.spotifyDrivesDisplay
import com.auroramusic.app.domain.library.Track
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * ViewModel de la pantalla Reproductor (FASE 4 → P3.7-C11).
 *
 * Cápsula delgada sobre el singleton [PlayerManager] (motor local) y, desde
 * C11, sobre [SpotifyRemoteController] (motor Spotify vía App Remote): la
 * UI lee [displayState] y envía comandos sin conocer ningún motor.
 * [uiState] sigue siendo el estado local puro (compatibilidad y cola).
 *
 * Cuando Spotify está activo, [displayState] proyecta su `PlayerState`
 * real a la misma forma [PlaybackUiState]; en caso contrario es el local.
 * Los comandos de reproducción se despachan siempre al motor activo.
 */
@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val playerManager: PlayerManager,
    private val spotifyRemote: SpotifyRemoteController,
) : ViewModel() {

    /** Estado compartido del reproductor local (cola, índice, posición, error). */
    val uiState: StateFlow<PlaybackUiState> = playerManager.uiState

    /**
     * Último motor en sonar (prioridad de pantalla): fuente única en
     * [SpotifyRemoteController.lastEngineSpotify], compartida con el
     * sistema Ambient (P3.7-C12). Spotify manda hasta que lo local
     * vuelve a sonar, y viceversa.
     */
    private val lastEngineSpotify = spotifyRemote.lastEngineSpotify

    private fun drivesSpotify(
        local: PlaybackUiState,
        spotifyActive: Boolean,
        lastSpotify: Boolean,
    ): Boolean = spotifyDrivesDisplay(
        localPlaybackActive = local.isPlaybackActive,
        spotifyActive = spotifyActive,
        lastEngineSpotify = lastSpotify,
    )

    /** Estado mostrado: el motor al mando (Spotify o local). */
    val displayState: StateFlow<PlaybackUiState> = combine(
        playerManager.uiState,
        spotifyRemote.state,
        lastEngineSpotify,
    ) { local, spotify, lastSpotify ->
        if (drivesSpotify(local, spotify.isActive, lastSpotify)) {
            spotify.toPlaybackUiState()
        } else {
            local
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, playerManager.uiState.value)

    /** Estado crudo de Spotify (corazón de Hotlist en modo Spotify). */
    val spotifyNowPlaying: StateFlow<SpotifyPlaybackState> = spotifyRemote.state

    /** `true` cuando el reproductor visible gobierna Spotify (no lo local). */
    val isSpotifyActive: StateFlow<Boolean> = combine(
        playerManager.uiState,
        spotifyRemote.state,
        lastEngineSpotify,
    ) { local, spotify, lastSpotify ->
        drivesSpotify(local, spotify.isActive, lastSpotify)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val spotifyDriving: Boolean
        get() = drivesSpotify(
            playerManager.uiState.value,
            spotifyRemote.state.value.isActive,
            lastEngineSpotify.value,
        )

    /** P3.7-C11b: Activity anfitriona para la autorización del SDK. */
    fun attachRemoteActivity(activity: Activity) = spotifyRemote.attachActivity(activity)

    fun togglePlayPause() {
        if (spotifyDriving) spotifyRemote.togglePlayPause() else playerManager.togglePlayPause()
    }

    fun next() {
        if (spotifyDriving) spotifyRemote.next() else playerManager.next()
    }

    fun previous() {
        if (spotifyDriving) spotifyRemote.previous() else playerManager.previous()
    }

    fun seekTo(positionMs: Long) {
        if (spotifyDriving) spotifyRemote.seekTo(positionMs) else playerManager.seekTo(positionMs)
    }

    fun toggleShuffle() {
        if (spotifyDriving) spotifyRemote.toggleShuffle() else playerManager.toggleShuffle()
    }

    fun cycleRepeatMode() {
        if (spotifyDriving) spotifyRemote.cycleRepeatMode() else playerManager.cycleRepeatMode()
    }

    fun playFromIndex(index: Int) = playerManager.playFromIndex(index)

    /** P3.7-C13: reproduce una lista dada (p. ej. recientes de Inicio) en local. */
    fun playTracks(tracks: List<Track>, startIndex: Int) {
        if (tracks.isEmpty()) return
        playerManager.playQueue(tracks, startIndex.coerceIn(tracks.indices))
    }

    /**
     * Reordenamiento manual de la cola (FASE 7D-2B.2.7): mueve la aparición
     * identificada por `entryId` a la posición `destinationIndex` del orden.
     * La confirmación y la publicación del nuevo orden las gestiona
     * [PlayerManager] (sin estados ficticios).
     */
    fun moveQueueEntry(entryId: Long, destinationIndex: Int) =
        playerManager.moveQueueEntry(entryId, destinationIndex)
}
