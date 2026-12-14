package com.auroramusic.app.domain.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de la lógica pura de la biblioteca (FASE 3C, paso K):
 * normalización de metadatos, agrupaciones, búsqueda, ordenación y duración.
 *
 * Son pruebas de dominio: no tocan MediaStore ni Android.
 */
class LibraryCatalogTest {

    private fun track(
        id: Long,
        title: String,
        artist: String,
        album: String = "Álbum",
        albumId: Long = 10L,
        artistId: Long = 20L,
        durationMs: Long = 180_000L,
        trackNumber: Int = 1,
        dateAddedSeconds: Long = 0L,
        albumArtUri: String? = null,
    ) = Track(
        id = id,
        title = title,
        artist = artist,
        album = album,
        albumId = albumId,
        artistId = artistId,
        durationMs = durationMs,
        trackNumber = trackNumber,
        dateAddedSeconds = dateAddedSeconds,
        contentUri = "content://media/external/audio/media/$id",
        albumArtUri = albumArtUri,
    )

    // ── Normalización de metadatos ───────────────────────────────────────────

    @Test
    fun `metadatos completos se conservan tal cual`() {
        assertEquals("Neon Horizon", LibraryCatalog.normalize("Neon Horizon", LibraryCatalog.FALLBACK_TITLE))
        assertEquals("Lumen Drift", LibraryCatalog.normalize("Lumen Drift", LibraryCatalog.FALLBACK_ARTIST))
        assertEquals("Signal Bloom", LibraryCatalog.normalize("Signal Bloom", LibraryCatalog.FALLBACK_ALBUM))
    }

    @Test
    fun `metadatos ausentes o en blanco usan el valor de presentacion`() {
        assertEquals(LibraryCatalog.FALLBACK_TITLE, LibraryCatalog.normalize(null, LibraryCatalog.FALLBACK_TITLE))
        assertEquals(LibraryCatalog.FALLBACK_ARTIST, LibraryCatalog.normalize("", LibraryCatalog.FALLBACK_ARTIST))
        assertEquals(LibraryCatalog.FALLBACK_ALBUM, LibraryCatalog.normalize("   ", LibraryCatalog.FALLBACK_ALBUM))
    }

    @Test
    fun `marcadores desconocidos de MediaStore usan el valor de presentacion`() {
        assertEquals(LibraryCatalog.FALLBACK_ARTIST, LibraryCatalog.normalize("<unknown>", LibraryCatalog.FALLBACK_ARTIST))
        assertEquals(LibraryCatalog.FALLBACK_ALBUM, LibraryCatalog.normalize("UNKNOWN", LibraryCatalog.FALLBACK_ALBUM))
        assertEquals(LibraryCatalog.FALLBACK_TITLE, LibraryCatalog.normalize("null", LibraryCatalog.FALLBACK_TITLE))
    }

    @Test
    fun `valores con espacios se recortan sin alterar el contenido`() {
        assertEquals("Cera Nox", LibraryCatalog.normalize("  Cera Nox  ", LibraryCatalog.FALLBACK_ARTIST))
    }

    // ── Agrupación de álbumes ────────────────────────────────────────────────

    @Test
    fun `los albumes se agrupan por albumId y cuentan sus canciones`() {
        val tracks = listOf(
            track(id = 1, title = "A", artist = "X", album = "Alpha", albumId = 100L),
            track(id = 2, title = "B", artist = "X", album = "Alpha", albumId = 100L),
            track(id = 3, title = "C", artist = "Y", album = "Beta", albumId = 200L),
        )
        val albums = LibraryCatalog.groupAlbums(tracks)

        assertEquals(2, albums.size)
        val alpha = albums.first { it.name == "Alpha" }
        assertEquals(2, alpha.trackCount)
        assertEquals(100L, alpha.id)
    }

    @Test
    fun `los albumes sin id se agrupan por nombre para no fragmentarlos`() {
        val tracks = listOf(
            track(id = 1, title = "A", artist = "X", album = "Sin álbum", albumId = 0L),
            track(id = 2, title = "B", artist = "X", album = "Sin álbum", albumId = 0L),
        )
        val albums = LibraryCatalog.groupAlbums(tracks)

        assertEquals(1, albums.size)
        assertEquals(2, albums.first().trackCount)
    }

    @Test
    fun `los albumes se ordenan por nombre insensible a mayusculas`() {
        val tracks = listOf(
            track(id = 1, title = "A", artist = "X", album = "zed", albumId = 1L),
            track(id = 2, title = "B", artist = "X", album = "Alpha", albumId = 2L),
            track(id = 3, title = "C", artist = "X", album = "Beta", albumId = 3L),
        )
        val names = LibraryCatalog.groupAlbums(tracks).map { it.name }

        assertEquals(listOf("Alpha", "Beta", "zed"), names)
    }

    @Test
    fun `cada cancion pertenece exactamente a un album (sin duplicados artificiales)`() {
        val tracks = listOf(
            track(id = 1, title = "A", artist = "X", album = "Alpha", albumId = 100L),
            track(id = 2, title = "B", artist = "X", album = "Alpha", albumId = 100L),
            track(id = 3, title = "C", artist = "Y", album = "Alpha", albumId = 100L),
        )
        val total = LibraryCatalog.groupAlbums(tracks).sumOf { it.trackCount }

        assertEquals(tracks.size, total)
    }

    @Test
    fun `la caratula del album es la primera disponible del grupo`() {
        val tracks = listOf(
            track(id = 1, title = "A", artist = "X", album = "Alpha", albumId = 100L, albumArtUri = null),
            track(id = 2, title = "B", artist = "X", album = "Alpha", albumId = 100L, albumArtUri = "content://art/1"),
        )
        val albums = LibraryCatalog.groupAlbums(tracks)

        assertEquals("content://art/1", albums.first().albumArtUri)
    }

    // ── Agrupación de artistas ───────────────────────────────────────────────

    @Test
    fun `los artistas se agrupan y cuentan canciones y albumes distintos`() {
        val tracks = listOf(
            track(id = 1, title = "A", artist = "Lumen", artistId = 10L, album = "Alpha", albumId = 100L),
            track(id = 2, title = "B", artist = "Lumen", artistId = 10L, album = "Alpha", albumId = 100L),
            track(id = 3, title = "C", artist = "Lumen", artistId = 10L, album = "Beta", albumId = 200L),
            track(id = 4, title = "D", artist = "Cera", artistId = 20L, album = "Gamma", albumId = 300L),
        )
        val artists = LibraryCatalog.groupArtists(tracks)

        assertEquals(2, artists.size)
        val lumen = artists.first { it.name == "Lumen" }
        assertEquals(3, lumen.trackCount)
        assertEquals(2, lumen.albumCount)
    }

    @Test
    fun `los artistas sin id se agrupan por nombre`() {
        val tracks = listOf(
            track(id = 1, title = "A", artist = "Desconocido", artistId = 0L, albumId = 0L),
            track(id = 2, title = "B", artist = "Desconocido", artistId = 0L, albumId = 0L),
        )
        val artists = LibraryCatalog.groupArtists(tracks)

        assertEquals(1, artists.size)
        assertEquals(2, artists.first().trackCount)
    }

    @Test
    fun `los artistas se ordenan por nombre insensible a mayusculas`() {
        val tracks = listOf(
            track(id = 1, title = "A", artist = "zeta", artistId = 1L),
            track(id = 2, title = "B", artist = "Aster", artistId = 2L),
        )
        val names = LibraryCatalog.groupArtists(tracks).map { it.name }

        assertEquals(listOf("Aster", "zeta"), names)
    }

    // ── Búsqueda ─────────────────────────────────────────────────────────────

    @Test
    fun `la busqueda es insensible a mayusculas sobre titulo artista y album`() {
        val tracks = listOf(
            track(id = 1, title = "Neon Horizon", artist = "Lumen Drift", album = "Signal Bloom"),
            track(id = 2, title = "Violet Skyline", artist = "Cera Nox", album = "Nocturne Circuit"),
        )

        assertEquals(1, LibraryCatalog.search(tracks, "neon").size)
        assertEquals(1, LibraryCatalog.search(tracks, "CERA").size)
        assertEquals(1, LibraryCatalog.search(tracks, "nocturne").size)
    }

    @Test
    fun `una consulta vacia o en blanco devuelve todas las canciones`() {
        val tracks = listOf(
            track(id = 1, title = "A", artist = "X", album = "Y"),
            track(id = 2, title = "B", artist = "X", album = "Y"),
        )

        assertEquals(tracks, LibraryCatalog.search(tracks, ""))
        assertEquals(tracks, LibraryCatalog.search(tracks, "   "))
    }

    @Test
    fun `una busqueda sin coincidencias devuelve una lista vacia`() {
        val tracks = listOf(track(id = 1, title = "A", artist = "X", album = "Y"))

        assertTrue(LibraryCatalog.search(tracks, "zzz-no-existe").isEmpty())
    }

    @Test
    fun `la busqueda sobre una lista vacia devuelve vacio`() {
        assertTrue(LibraryCatalog.search(emptyList(), "algo").isEmpty())
    }

    // ── Ordenación ───────────────────────────────────────────────────────────

    @Test
    fun `las canciones se ordenan por titulo insensible a mayusculas`() {
        val tracks = listOf(
            track(id = 3, title = "beta", artist = "X", album = "Y"),
            track(id = 1, title = "Alpha", artist = "X", album = "Y"),
            track(id = 2, title = "gamma", artist = "X", album = "Y"),
        )
        val titles = LibraryCatalog.sortTracks(tracks).map { it.title }

        assertEquals(listOf("Alpha", "beta", "gamma"), titles)
    }

    @Test
    fun `titulos iguales se desempatan por id de forma determinista`() {
        val tracks = listOf(
            track(id = 9, title = "Same", artist = "X", album = "Y"),
            track(id = 2, title = "Same", artist = "X", album = "Y"),
            track(id = 5, title = "Same", artist = "X", album = "Y"),
        )
        val ids = LibraryCatalog.sortTracks(tracks).map { it.id }

        assertEquals(listOf(2L, 5L, 9L), ids)
    }

    @Test
    fun `ordenar una lista vacia no falla`() {
        assertTrue(LibraryCatalog.sortTracks(emptyList()).isEmpty())
    }

    // ── Duración ─────────────────────────────────────────────────────────────

    @Test
    fun `la duracion se formatea como minutos y segundos`() {
        assertEquals("3:00", LibraryCatalog.formatDuration(180_000L))
        assertEquals("0:05", LibraryCatalog.formatDuration(5_000L))
        assertEquals("4:12", LibraryCatalog.formatDuration(252_000L))
    }

    @Test
    fun `una hora o mas se formatea con horas`() {
        assertEquals("1:00:00", LibraryCatalog.formatDuration(3_600_000L))
        assertEquals("1:01:01", LibraryCatalog.formatDuration(3_661_000L))
    }

    @Test
    fun `duraciones negativas o nulas se muestran como cero`() {
        assertEquals("0:00", LibraryCatalog.formatDuration(0L))
        assertEquals("0:00", LibraryCatalog.formatDuration(-1_000L))
    }

    // ── Carátulas ────────────────────────────────────────────────────────────

    @Test
    fun `las canciones sin album no llevan uri de caratula`() {
        // La ausencia de carátula es un caso normal: la UI muestra el
        // sustituto visual del Design System.
        val tracks = listOf(track(id = 1, title = "A", artist = "X", album = "Y", albumId = 0L))

        assertNull(tracks.first().albumArtUri)
    }

    // ── Ordenación por criterios y dirección (FASE 6-2.3.4) ─────────────────

    private val sortSample = listOf(
        track(id = 3, title = "bravo", artist = "Zeta", album = "B", durationMs = 9_000L, dateAddedSeconds = 20L),
        track(id = 1, title = "Alfa", artist = "zeta", album = "b", durationMs = 60_000L, dateAddedSeconds = 100L),
        track(id = 2, title = "charlie", artist = "Alfa", album = "A", durationMs = 180_000L, dateAddedSeconds = 30L),
        track(id = 4, title = "delta", artist = "Beta", album = "C", durationMs = 120_000L, dateAddedSeconds = 10L),
    )

    @Test
    fun `TITLE ascendente ordena por titulo insensible a mayusculas con desempate por id`() {
        val ids = LibraryCatalog.sortTracks(sortSample, LibrarySortMode.TITLE, LibrarySortDirection.ASC)
            .map { it.id }
        assertEquals(listOf(1L, 3L, 2L, 4L), ids)
    }

    @Test
    fun `TITLE descendente invierte el orden completo`() {
        val ids = LibraryCatalog.sortTracks(sortSample, LibrarySortMode.TITLE, LibrarySortDirection.DESC)
            .map { it.id }
        assertEquals(listOf(4L, 2L, 3L, 1L), ids)
    }

    @Test
    fun `ARTIST ordena por artista con desempate por titulo`() {
        val asc = LibraryCatalog.sortTracks(sortSample, LibrarySortMode.ARTIST, LibrarySortDirection.ASC)
            .map { it.id }
        assertEquals(listOf(2L, 4L, 1L, 3L), asc) // Alfa, Beta, zeta, Zeta
        val desc = LibraryCatalog.sortTracks(sortSample, LibrarySortMode.ARTIST, LibrarySortDirection.DESC)
            .map { it.id }
        assertEquals(listOf(3L, 1L, 4L, 2L), desc)
    }

    @Test
    fun `ALBUM ordena por album con desempate por titulo`() {
        val asc = LibraryCatalog.sortTracks(sortSample, LibrarySortMode.ALBUM, LibrarySortDirection.ASC)
            .map { it.id }
        assertEquals(listOf(2L, 1L, 3L, 4L), asc) // A, b, B (Alfa antes que bravo), C
        val desc = LibraryCatalog.sortTracks(sortSample, LibrarySortMode.ALBUM, LibrarySortDirection.DESC)
            .map { it.id }
        assertEquals(listOf(4L, 3L, 1L, 2L), desc)
    }

    @Test
    fun `DURATION ordena numericamente por durationMs`() {
        val asc = LibraryCatalog.sortTracks(sortSample, LibrarySortMode.DURATION, LibrarySortDirection.ASC)
            .map { it.id }
        assertEquals(listOf(3L, 1L, 4L, 2L), asc) // 9 000, 60 000, 120 000, 180 000
        val desc = LibraryCatalog.sortTracks(sortSample, LibrarySortMode.DURATION, LibrarySortDirection.DESC)
            .map { it.id }
        assertEquals(listOf(2L, 4L, 1L, 3L), desc)
    }

    @Test
    fun `DATE_ADDED ordena numericamente por dateAddedSeconds`() {
        val asc = LibraryCatalog.sortTracks(sortSample, LibrarySortMode.DATE_ADDED, LibrarySortDirection.ASC)
            .map { it.id }
        assertEquals(listOf(4L, 3L, 2L, 1L), asc) // 10, 20, 30, 100 (numérico, no texto)
        val desc = LibraryCatalog.sortTracks(sortSample, LibrarySortMode.DATE_ADDED, LibrarySortDirection.DESC)
            .map { it.id }
        assertEquals(listOf(1L, 2L, 3L, 4L), desc)
    }

    @Test
    fun `los valores vacios no provocan errores y ordenan de forma estable`() {
        val tracks = listOf(
            track(id = 2, title = "", artist = "", album = ""),
            track(id = 1, title = "a", artist = "a", album = "a"),
        )
        LibrarySortMode.entries.forEach { mode ->
            LibrarySortDirection.entries.forEach { direction ->
                val sorted = LibraryCatalog.sortTracks(tracks, mode, direction)
                assertEquals("se perdieron pistas en $mode/$direction", 2, sorted.size)
            }
        }
    }

    @Test
    fun `los valores iguales mantienen un desempate determinista`() {
        val tracks = listOf(
            track(id = 7, title = "Igual", artist = "Mismo", album = "Uno", durationMs = 10L, dateAddedSeconds = 5L),
            track(id = 5, title = "Igual", artist = "Mismo", album = "Uno", durationMs = 10L, dateAddedSeconds = 5L),
            track(id = 6, title = "Igual", artist = "Mismo", album = "Uno", durationMs = 10L, dateAddedSeconds = 5L),
        )
        val first = LibraryCatalog.sortTracks(tracks, LibrarySortMode.TITLE, LibrarySortDirection.ASC).map { it.id }
        val second = LibraryCatalog.sortTracks(tracks, LibrarySortMode.TITLE, LibrarySortDirection.ASC).map { it.id }
        assertEquals(first, second)
        assertEquals(listOf(5L, 6L, 7L), first)
    }

    @Test
    fun `por defecto reproduce la ordenacion historica titulo ascendente`() {
        val expected = LibraryCatalog.sortTracks(sortSample)
        val explicit = LibraryCatalog.sortTracks(sortSample, LibrarySortMode.TITLE, LibrarySortDirection.ASC)
        assertEquals(expected.map { it.id }, explicit.map { it.id })
    }

    @Test
    fun `la busqueda conserva la ordenacion y limpiarla la restaura`() {
        val filtered = LibraryCatalog.search(sortSample, "alfa")
        val sortedFiltered = LibraryCatalog.sortTracks(filtered, LibrarySortMode.ARTIST, LibrarySortDirection.DESC)
        // Filtra id 1 (título "Alfa") e id 2 (artista "Alfa"); en DESC por
        // artista, "zeta" va antes que "Alfa".
        assertEquals(listOf(1L, 2L), sortedFiltered.map { it.id })
        // Limpiar la búsqueda vuelve a la lista completa, ordenada por la preferencia.
        val restored = LibraryCatalog.sortTracks(LibraryCatalog.search(sortSample, ""), LibrarySortMode.ARTIST, LibrarySortDirection.DESC)
        assertEquals(listOf(3L, 1L, 4L, 2L), restored.map { it.id })
    }
}
