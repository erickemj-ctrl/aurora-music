package com.auroramusic.app.data.spotify

import com.auroramusic.app.player.PlaybackState
import com.auroramusic.app.player.RepeatMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** P3.7-C11: mapeos puros del controlador App Remote (sin SDK en JVM). */
class SpotifyRemoteMappingTest {

    // Nombres de clase equivalentes a los del SDK (el mapeo va por simpleName).
    private class CouldNotFindSpotifyApp : Exception("x")
    private class UserNotAuthorizedException : Exception("x")
    private class SpotifyDisconnectedException : Exception("x")

    @Test
    fun `artwork url desde raw y vacios a null`() {
        assertEquals(
            "https://i.scdn.co/image/abc123",
            spotifyArtworkUrl("abc123"),
        )
        assertEquals(
            "https://i.scdn.co/image/abc123",
            spotifyArtworkUrl("spotify:image:abc123"),
        )
        assertNull(spotifyArtworkUrl(null))
        assertNull(spotifyArtworkUrl(""))
        assertNull(spotifyArtworkUrl("  "))
    }

    @Test
    fun `repeat ida y vuelta 0 off 1 track 2 context`() {
        assertEquals(RepeatMode.OFF, spotifyRepeatToAurora(0))
        assertEquals(RepeatMode.ONE, spotifyRepeatToAurora(1))
        assertEquals(RepeatMode.ALL, spotifyRepeatToAurora(2))
        assertEquals(RepeatMode.OFF, spotifyRepeatToAurora(99))
        assertEquals(0, auroraToSpotifyRepeat(RepeatMode.OFF))
        assertEquals(1, auroraToSpotifyRepeat(RepeatMode.ONE))
        assertEquals(2, auroraToSpotifyRepeat(RepeatMode.ALL))
    }

    @Test
    fun `errores del SDK clasificados`() {
        assertEquals(
            SpotifyRemoteError.NOT_INSTALLED,
            mapSpotifyRemoteError(CouldNotFindSpotifyApp()),
        )
        assertEquals(
            SpotifyRemoteError.NOT_AUTHORIZED,
            mapSpotifyRemoteError(UserNotAuthorizedException()),
        )
        assertEquals(
            SpotifyRemoteError.NOT_CONNECTED,
            mapSpotifyRemoteError(SpotifyDisconnectedException()),
        )
        assertEquals(
            SpotifyRemoteError.PREMIUM_REQUIRED,
            mapSpotifyRemoteError(IllegalStateException("Premium required")),
        )
        assertEquals(
            SpotifyRemoteError.GENERIC,
            mapSpotifyRemoteError(IllegalStateException("boom")),
        )
    }

    @Test
    fun `proyeccion a PlaybackUiState con id sintetico`() {
        val ui = SpotifyPlaybackState(
            isActive = true,
            title = "Song",
            artist = "Artist",
            album = "Album",
            artworkUrl = "https://i.scdn.co/image/x",
            trackUri = "spotify:track:1",
            durationMs = 200_000L,
            positionMs = 5_000L,
            isPaused = false,
            shuffleEnabled = true,
            repeatMode = RepeatMode.ALL,
        ).toPlaybackUiState()
        assertEquals(PlaybackState.PLAYING, ui.state)
        assertTrue(ui.hasQueue)
        assertEquals(SPOTIFY_SYNTHETIC_TRACK_ID, ui.currentTrack?.id)
        assertEquals("Song", ui.currentTrack?.title)
        assertEquals("https://i.scdn.co/image/x", ui.currentTrack?.albumArtUri)
        assertEquals(5_000L, ui.positionMs)
        assertEquals(200_000L, ui.durationMs)
        assertTrue(ui.shuffleEnabled)
        assertEquals(RepeatMode.ALL, ui.repeatMode)
    }

    @Test
    fun `prioridad de pantalla por ultimo motor en sonar`() {
        // Spotify activo y último en sonar: manda aunque lo local exista.
        assertTrue(spotifyDrivesDisplay(localPlaybackActive = true, spotifyActive = true, lastEngineSpotify = true))
        // Spotify activo pausado por exclusividad: lo local recién sonado manda.
        assertTrue(!spotifyDrivesDisplay(localPlaybackActive = true, spotifyActive = true, lastEngineSpotify = false))
        // Lo local fue el último en sonar y está pausado por el usuario:
        // la mini se queda en lo local (Spotify no roba la pantalla).
        assertTrue(!spotifyDrivesDisplay(localPlaybackActive = false, spotifyActive = true, lastEngineSpotify = false))
        // Sin Spotify activo: nunca manda.
        assertTrue(!spotifyDrivesDisplay(localPlaybackActive = false, spotifyActive = false, lastEngineSpotify = true))
    }

    @Test
    fun `sin actividad la proyeccion es el estado vacio`() {
        val ui = SpotifyPlaybackState().toPlaybackUiState()
        assertEquals(PlaybackState.IDLE, ui.state)
        assertTrue(!ui.hasQueue)
    }
}
