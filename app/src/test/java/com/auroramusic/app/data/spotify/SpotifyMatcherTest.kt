package com.auroramusic.app.data.spotify

import com.auroramusic.app.domain.library.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Emparejamiento Spotify↔local (lógica pura): título+artista normalizados
 * con tolerancia de duración; cada pista local se asigna una sola vez.
 */
class SpotifyMatcherTest {

    private fun local(
        id: Long,
        title: String,
        artist: String,
        durationMs: Long,
    ) = Track(
        id = id,
        title = title,
        artist = artist,
        album = "Album",
        albumId = 1L,
        artistId = 1L,
        durationMs = durationMs,
        trackNumber = 1,
        dateAddedSeconds = 0L,
        contentUri = "content://media/external/audio/media/$id",
        albumArtUri = null,
    )

    private fun spotify(
        id: String,
        name: String,
        artists: String,
        durationMs: Long,
    ) = SpotifyTrackItem(
        id = id,
        uri = "spotify:track:$id",
        name = name,
        artistsText = artists,
        albumName = "Album",
        durationMs = durationMs,
        imageUrl = null,
        isrc = null,
    )

    @Test
    fun `coincidencia exacta de titulo artista y duracion`() {
        val local = listOf(local(7L, "Ezio's Family", "Jesper Kyd", 239_000L))
        val spotify = listOf(spotify("abc", "Ezio's Family", "Jesper Kyd", 239_000L))

        val matched = SpotifyMatcher.match(spotify, local)

        assertEquals(7L, matched["abc"]?.id)
    }

    @Test
    fun `normaliza mayusculas y espacios`() {
        val local = listOf(local(3L, "  Ezio's Family ", "JESPER KYD", 239_000L))
        val spotify = listOf(spotify("abc", "ezio's family", "Jesper Kyd", 239_000L))

        val matched = SpotifyMatcher.match(spotify, local)

        assertEquals(3L, matched["abc"]?.id)
    }

    @Test
    fun `tolera hasta dos segundos de diferencia de duracion`() {
        val local = listOf(local(5L, "Tema", "Artista", 180_000L))
        val dentro = listOf(spotify("ok", "Tema", "Artista", 181_500L))
        val fuera = listOf(spotify("ko", "Tema", "Artista", 183_500L))

        assertEquals(5L, SpotifyMatcher.match(dentro, local)["ok"]?.id)
        assertTrue(SpotifyMatcher.match(fuera, local).isEmpty())
    }

    @Test
    fun `sin coincidencia si cambia el titulo`() {
        val local = listOf(local(9L, "Uno", "Artista", 100_000L))
        val spotify = listOf(spotify("xyz", "Otro", "Artista", 100_000L))

        assertTrue(SpotifyMatcher.match(spotify, local).isEmpty())
    }

    @Test
    fun `cada pista local se asigna una sola vez`() {
        val local = listOf(local(11L, "Tema", "Artista", 100_000L))
        val spotify = listOf(
            spotify("a", "Tema", "Artista", 100_000L),
            spotify("b", "Tema", "Artista", 100_000L),
        )

        val matched = SpotifyMatcher.match(spotify, local)

        assertEquals(1, matched.size)
        assertEquals(11L, matched["a"]?.id)
    }
}

/** PKCE (RFC 7636): vector oficial y formato de verifier/state. */
class SpotifyPkceTest {

    @Test
    fun `challenge S256 coincide con el vector del RFC 7636`() {
        val verifier = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"
        assertEquals(
            "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM",
            SpotifyPkce.challengeFor(verifier),
        )
    }

    @Test
    fun `verifier valido y distinto en cada generacion`() {
        val first = SpotifyPkce.newVerifier()
        val second = SpotifyPkce.newVerifier()

        assertTrue(first.length in 43..128)
        assertTrue(first.matches(Regex("[A-Za-z0-9_-]+")))
        assertTrue(first != second)
        assertTrue(SpotifyPkce.newState().isNotBlank())
        assertTrue(SpotifyPkce.newState() != SpotifyPkce.newState())
    }
}
