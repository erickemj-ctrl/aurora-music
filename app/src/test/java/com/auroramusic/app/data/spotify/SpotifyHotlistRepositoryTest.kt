package com.auroramusic.app.data.spotify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** P3.7-C14: codificación de la Hotlist de Spotify (puro, sin Android). */
class SpotifyHotlistRepositoryTest {

    private fun entry(id: String) = SpotifyHotlistEntry(
        entryId = "e-$id",
        spotifyId = id,
        uri = "spotify:track:$id",
        name = "Name $id",
        artistsText = "Artist",
        albumName = "Album",
        imageUrl = "https://i.scdn.co/image/x",
        durationMs = 1234L,
    )

    @Test
    fun `ida y vuelta conserva orden duplicados y metadatos`() {
        val entries = listOf(entry("a"), entry("b"), entry("a"))
        val decoded = SpotifyHotlistRepository.decode(
            SpotifyHotlistRepository.encode(entries),
        )
        assertEquals(entries, decoded)
    }

    @Test
    fun `decode tolerante a vacio y corrupto`() {
        assertTrue(SpotifyHotlistRepository.decode(null).isEmpty())
        assertTrue(SpotifyHotlistRepository.decode("").isEmpty())
        assertTrue(SpotifyHotlistRepository.decode("no-json").isEmpty())
        assertTrue(SpotifyHotlistRepository.decode("[{}]").isEmpty())
    }

    @Test
    fun `encode vacia es lista vacia`() {
        assertEquals("[]", SpotifyHotlistRepository.encode(emptyList()))
    }
}
