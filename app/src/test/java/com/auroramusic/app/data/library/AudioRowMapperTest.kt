package com.auroramusic.app.data.library

import com.auroramusic.app.domain.library.LibraryCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas del mapeo fila de MediaStore → modelo de dominio (FASE 3C, paso K).
 *
 * MediaStore no garantiza metadatos: estas pruebas cubren el mapeo completo,
 * el incompleto, artista/álbum desconocidos, duración y URIs.
 * No se puede probar MediaStore real en este entorno (sin dispositivo/emulador).
 */
class AudioRowMapperTest {

    private fun row(
        id: Long = 1L,
        title: String? = "Neon Horizon",
        artist: String? = "Lumen Drift",
        album: String? = "Signal Bloom",
        albumId: Long = 100L,
        artistId: Long = 200L,
        durationMs: Long = 252_000L,
        trackNumber: Int = 3,
        dateAddedSeconds: Long = 1_700_000_000L,
        mimeType: String? = "audio/mpeg",
    ) = AudioRow(
        id = id,
        title = title,
        artist = artist,
        album = album,
        albumId = albumId,
        artistId = artistId,
        durationMs = durationMs,
        trackNumber = trackNumber,
        dateAddedSeconds = dateAddedSeconds,
        mimeType = mimeType,
    )

    private val contentUri = "content://media/external/audio/media/1"
    private val artUri = "content://media/external/audio/albumart/100"

    // ── Mapeo de metadatos completos ─────────────────────────────────────────

    @Test
    fun `una fila con todos los metadatos se mapea sin perdidas`() {
        val track = AudioRowMapper.toTrack(row(), contentUri, artUri)

        assertEquals(1L, track.id)
        assertEquals("Neon Horizon", track.title)
        assertEquals("Lumen Drift", track.artist)
        assertEquals("Signal Bloom", track.album)
        assertEquals(100L, track.albumId)
        assertEquals(200L, track.artistId)
        assertEquals(252_000L, track.durationMs)
        assertEquals(3, track.trackNumber)
        assertEquals(1_700_000_000L, track.dateAddedSeconds)
        assertEquals(contentUri, track.contentUri)
        assertEquals(artUri, track.albumArtUri)
    }

    @Test
    fun `la uri de contenido es content y nunca una ruta fisica`() {
        val track = AudioRowMapper.toTrack(row(), contentUri, null)

        assertTrue(track.contentUri.startsWith("content://"))
    }

    // ── Mapeo de metadatos incompletos ───────────────────────────────────────

    @Test
    fun `los metadatos ausentes usan valores de presentacion`() {
        val track = AudioRowMapper.toTrack(
            row(title = null, artist = null, album = null),
            contentUri,
            null,
        )

        assertEquals(LibraryCatalog.FALLBACK_TITLE, track.title)
        assertEquals(LibraryCatalog.FALLBACK_ARTIST, track.artist)
        assertEquals(LibraryCatalog.FALLBACK_ALBUM, track.album)
    }

    @Test
    fun `los metadatos en blanco usan valores de presentacion`() {
        val track = AudioRowMapper.toTrack(
            row(title = "   ", artist = "", album = "  "),
            contentUri,
            null,
        )

        assertEquals(LibraryCatalog.FALLBACK_TITLE, track.title)
        assertEquals(LibraryCatalog.FALLBACK_ARTIST, track.artist)
        assertEquals(LibraryCatalog.FALLBACK_ALBUM, track.album)
    }

    // ── Artista y álbum desconocidos ─────────────────────────────────────────

    @Test
    fun `el marcador unknown de MediaStore se sustituye`() {
        val track = AudioRowMapper.toTrack(
            row(artist = "<unknown>", album = "<unknown>"),
            contentUri,
            null,
        )

        assertEquals(LibraryCatalog.FALLBACK_ARTIST, track.artist)
        assertEquals(LibraryCatalog.FALLBACK_ALBUM, track.album)
    }

    // ── IDs ausentes ─────────────────────────────────────────────────────────

    @Test
    fun `los ids ausentes se normalizan a cero`() {
        val track = AudioRowMapper.toTrack(
            row(albumId = -5L, artistId = -1L),
            contentUri,
            null,
        )

        assertEquals(0L, track.albumId)
        assertEquals(0L, track.artistId)
    }

    @Test
    fun `sin album id no hay uri de caratula`() {
        val track = AudioRowMapper.toTrack(row(albumId = 0L), contentUri, null)

        assertNull(track.albumArtUri)
    }

    // ── Duración, pista y fecha ──────────────────────────────────────────────

    @Test
    fun `una duracion negativa se normaliza a cero`() {
        val track = AudioRowMapper.toTrack(row(durationMs = -1L), contentUri, null)

        assertEquals(0L, track.durationMs)
        assertEquals("0:00", LibraryCatalog.formatDuration(track.durationMs))
    }

    @Test
    fun `un numero de pista fuera de rango se acota`() {
        val track = AudioRowMapper.toTrack(row(trackNumber = 9_999), contentUri, null)

        assertEquals(999, track.trackNumber)
    }

    @Test
    fun `una fecha de incorporacion negativa se normaliza a cero`() {
        val track = AudioRowMapper.toTrack(row(dateAddedSeconds = -10L), contentUri, null)

        assertEquals(0L, track.dateAddedSeconds)
    }

    @Test
    fun `la duracion se formatea a partir del valor real`() {
        val track = AudioRowMapper.toTrack(row(durationMs = 185_000L), contentUri, null)

        assertEquals("3:05", LibraryCatalog.formatDuration(track.durationMs))
    }

    // ── Búsqueda sobre el resultado mapeado ──────────────────────────────────

    @Test
    fun `la busqueda encuentra la fila mapeada por titulo`() {
        val tracks = listOf(
            AudioRowMapper.toTrack(row(id = 1L, title = "Neon Horizon"), "content://a/1", null),
            AudioRowMapper.toTrack(row(id = 2L, title = "Violet Skyline"), "content://a/2", null),
        )

        val result = LibraryCatalog.search(tracks, "neon")

        assertEquals(1, result.size)
        assertEquals(1L, result.first().id)
    }

    @Test
    fun `una biblioteca mapeada vacia sigue siendo vacia`() {
        assertTrue(LibraryCatalog.sortTracks(emptyList()).isEmpty())
    }
}
