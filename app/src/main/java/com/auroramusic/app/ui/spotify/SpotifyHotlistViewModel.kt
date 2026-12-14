package com.auroramusic.app.ui.spotify

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auroramusic.app.data.spotify.SpotifyHotlistEntry
import com.auroramusic.app.data.spotify.SpotifyHotlistRepository
import com.auroramusic.app.data.spotify.SpotifyPlaybackState
import com.auroramusic.app.data.spotify.SpotifyRemoteController
import com.auroramusic.app.data.spotify.SpotifyTrackItem
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Hotlist de Spotify (P3.7-C14): alternar (corazón), quitar una aparición
 * y reproducir vía App Remote. Independiente de la Hotlist local.
 */
@HiltViewModel
class SpotifyHotlistViewModel @Inject constructor(
    private val repository: SpotifyHotlistRepository,
    private val remoteController: SpotifyRemoteController,
) : ViewModel() {

    /** Entradas persistidas en orden (`null` = aún cargando). */
    val entries: StateFlow<List<SpotifyHotlistEntry>?> = repository.entries

    /** Estado actual de Spotify (para resaltar la fila en reproducción). */
    val nowPlaying: StateFlow<SpotifyPlaybackState> = remoteController.state

    /** Alterna un tema de una lista/búsqueda: quita la primera aparición o lo añade. */
    fun toggle(item: SpotifyTrackItem) {
        viewModelScope.launch {
            val current = repository.entries.value.orEmpty()
            if (current.any { it.spotifyId == item.id }) {
                repository.removeFirstBySpotifyId(item.id)
            } else {
                repository.add(item.toHotlistEntry())
            }
        }
    }

    /** Alterna el tema que está sonando en Spotify (corazones de mini/full). */
    fun toggle(state: SpotifyPlaybackState) {
        val uri = state.trackUri?.takeIf { it.isNotBlank() } ?: return
        val spotifyId = uri.substringAfterLast(':')
        if (spotifyId.isBlank()) return
        viewModelScope.launch {
            val current = repository.entries.value.orEmpty()
            if (current.any { it.spotifyId == spotifyId }) {
                repository.removeFirstBySpotifyId(spotifyId)
            } else {
                repository.add(
                    SpotifyHotlistEntry(
                        entryId = "",
                        spotifyId = spotifyId,
                        uri = uri,
                        name = state.title,
                        artistsText = state.artist,
                        albumName = state.album,
                        imageUrl = state.artworkUrl,
                        durationMs = state.durationMs,
                    ),
                )
            }
        }
    }

    /** Elimina solo la aparición indicada. */
    fun remove(entryId: String) {
        viewModelScope.launch { repository.remove(entryId) }
    }

    /** Reproduce la aparición en Spotify (App Remote, sin salir de Aurora). */
    fun play(entry: SpotifyHotlistEntry) {
        remoteController.play(entry.uri)
    }
}

private fun SpotifyTrackItem.toHotlistEntry(): SpotifyHotlistEntry = SpotifyHotlistEntry(
    entryId = "",
    spotifyId = id,
    uri = uri,
    name = name,
    artistsText = artistsText,
    albumName = albumName,
    imageUrl = imageUrl,
    durationMs = durationMs,
)
