package com.auroramusic.app.data.spotify

import android.util.Log
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

/**
 * Cliente mínimo de la Web API de Spotify (solo metadatos de catálogo).
 *
 * El audio **nunca** viene de esta API y tampoco se controla por ella:
 * la reproducción remota es App Remote (`SpotifyRemoteController`, que
 * ordena a la app oficial de Spotify que suene en segundo plano). Los
 * temas emparejados con archivos locales se reproducen en Aurora con
 * Media3 desde el catálogo local (ver `SpotifyMatcher`).
 */
@Singleton
class SpotifyApiClient @Inject constructor(
    private val auth: SpotifyAuthRepository,
) {

    /** Playlists del usuario conectado (paginado completo, con tope defensivo). */
    suspend fun fetchPlaylists(): List<SpotifyPlaylist> {
        val out = mutableListOf<SpotifyPlaylist>()
        var url: String? = "${SpotifyConfig.API_BASE}/me/playlists?limit=50&offset=0"
        while (url != null && out.size < MAX_ITEMS) {
            val page = getJson(url)
            val items = page.optJSONArray("items") ?: JSONArray()
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val id = item.optString("id")
                if (id.isBlank()) continue
                out += SpotifyPlaylist(
                    id = id,
                    name = item.optString("name").ifBlank { id },
                    // API 2026: el resumen trae `items` (paginación) en vez de `tracks`.
                    trackCount = (item.optJSONObject("items") ?: item.optJSONObject("tracks"))
                        ?.optInt("total", 0) ?: 0,
                    imageUrl = firstImageUrl(item.optJSONArray("images")),
                )
            }
            url = page.nextPageUrl()
        }
        return out
    }

    /** Temas de una playlist (metadatos; se saltan episodios y nulos). */
    suspend fun fetchPlaylistTracks(playlistId: String): List<SpotifyTrackItem> {
        val out = mutableListOf<SpotifyTrackItem>()
        // API 2026: `/playlists/{id}/tracks` retirado en modo desarrollo (403);
        // el reemplazo es `/playlists/{id}/items` con la clave `item` por fila.
        var url: String? =
            "${SpotifyConfig.API_BASE}/playlists/$playlistId/items?limit=50&offset=0"
        while (url != null && out.size < MAX_ITEMS) {
            val page = getJson(url)
            val items = page.optJSONArray("items") ?: JSONArray()
            for (i in 0 until items.length()) {
                val row = items.optJSONObject(i) ?: continue
                val track = row.optJSONObject("item") ?: row.optJSONObject("track") ?: continue
                parseTrack(track)?.let { out += it }
            }
            url = page.nextPageUrl()
        }
        return out
    }

    /** Canciones guardadas del usuario (`/me/tracks`). */
    suspend fun fetchSavedTracks(): List<SpotifyTrackItem> {
        val out = mutableListOf<SpotifyTrackItem>()
        var url: String? = "${SpotifyConfig.API_BASE}/me/tracks?limit=50&offset=0"
        while (url != null && out.size < MAX_ITEMS) {
            val page = getJson(url)
            val items = page.optJSONArray("items") ?: JSONArray()
            for (i in 0 until items.length()) {
                val track = items.optJSONObject(i)?.optJSONObject("track") ?: continue
                parseTrack(track)?.let { out += it }
            }
            url = page.nextPageUrl()
        }
        return out
    }

    /** Álbumes guardados del usuario (`/me/albums`, items envuelven el álbum). */
    suspend fun fetchSavedAlbums(): List<SpotifyAlbum> {
        val out = mutableListOf<SpotifyAlbum>()
        var url: String? = "${SpotifyConfig.API_BASE}/me/albums?limit=50&offset=0"
        while (url != null && out.size < MAX_ITEMS) {
            val page = getJson(url)
            val items = page.optJSONArray("items") ?: JSONArray()
            for (i in 0 until items.length()) {
                val album = items.optJSONObject(i)?.optJSONObject("album") ?: continue
                parseAlbum(album)?.let { out += it }
            }
            url = page.nextPageUrl()
        }
        return out
    }

    /**
     * Artistas seguidos (`/me/following?type=artist`). La paginación viene
     * anidada en `artists` (no en la raíz); requiere scope `user-follow-read`.
     */
    suspend fun fetchFollowingArtists(): List<SpotifyArtist> {
        val out = mutableListOf<SpotifyArtist>()
        var url: String? = "${SpotifyConfig.API_BASE}/me/following?type=artist&limit=50&offset=0"
        while (url != null && out.size < MAX_ITEMS) {
            val root = getJson(url)
            val page = root.optJSONObject("artists") ?: root
            val items = page.optJSONArray("items") ?: JSONArray()
            for (i in 0 until items.length()) {
                val artist = items.optJSONObject(i) ?: continue
                parseArtist(artist)?.let { out += it }
            }
            url = page.nextPageUrl()
        }
        return out
    }

    /** Temas de un álbum (`/albums/{id}/tracks`; filas = temas directos). */
    suspend fun fetchAlbumTracks(albumId: String): List<SpotifyTrackItem> {
        val out = mutableListOf<SpotifyTrackItem>()
        var url: String? = "${SpotifyConfig.API_BASE}/albums/$albumId/tracks?limit=50&offset=0"
        while (url != null && out.size < MAX_ITEMS) {
            val page = getJson(url)
            val items = page.optJSONArray("items") ?: JSONArray()
            for (i in 0 until items.length()) {
                val row = items.optJSONObject(i) ?: continue
                val track = row.optJSONObject("track") ?: row.optJSONObject("item") ?: row
                parseTrack(track)?.let { out += it }
            }
            url = page.nextPageUrl()
        }
        return out
    }

    /** Álbumes de un artista (`/artists/{id}/albums`). */
    suspend fun fetchArtistAlbums(artistId: String): List<SpotifyAlbum> {
        val out = mutableListOf<SpotifyAlbum>()
        var url: String? = "${SpotifyConfig.API_BASE}/artists/$artistId/albums?limit=50&offset=0"
        while (url != null && out.size < MAX_ITEMS) {
            val page = getJson(url)
            val items = page.optJSONArray("items") ?: JSONArray()
            for (i in 0 until items.length()) {
                val album = items.optJSONObject(i) ?: continue
                parseAlbum(album)?.let { out += it }
            }
            url = page.nextPageUrl()
        }
        return out
    }

    /**
     * Búsqueda en el catálogo (`/search`, 2026: límite 10 por tipo).
     * Consulta vacía: resultado vacío sin llamada.
     */
    suspend fun searchCatalog(query: String): SpotifySearchResults {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return SpotifySearchResults()
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        val root = getJson(
            "${SpotifyConfig.API_BASE}/search?q=$encoded&type=track,album,artist&limit=10",
        )
        fun sectionItems(type: String): JSONArray =
            root.optJSONObject(type)?.optJSONArray("items") ?: JSONArray()
        val tracks = mutableListOf<SpotifyTrackItem>()
        val trackItems = sectionItems("tracks")
        for (i in 0 until trackItems.length()) {
            trackItems.optJSONObject(i)?.let { parseTrack(it) }?.let { tracks += it }
        }
        val albums = mutableListOf<SpotifyAlbum>()
        val albumItems = sectionItems("albums")
        for (i in 0 until albumItems.length()) {
            albumItems.optJSONObject(i)?.let { parseAlbum(it) }?.let { albums += it }
        }
        val artists = mutableListOf<SpotifyArtist>()
        val artistItems = sectionItems("artists")
        for (i in 0 until artistItems.length()) {
            artistItems.optJSONObject(i)?.let { parseArtist(it) }?.let { artists += it }
        }
        return SpotifySearchResults(tracks = tracks, albums = albums, artists = artists)
    }

    // P3.7-C11: el control de reproducción ya no va por Web API (`/me/player`).
    // La reproducción remota es exclusivamente App Remote
    // (`SpotifyRemoteController`); este cliente queda solo para catálogo.

    // ── Internos ─────────────────────────────────────────────────────────────

    private fun parseAlbum(album: JSONObject): SpotifyAlbum? {
        val id = album.optString("id")
        if (id.isBlank()) return null
        val artistName = album.optJSONArray("artists")?.optJSONObject(0)
            ?.optString("name").orEmpty()
        return SpotifyAlbum(
            id = id,
            name = album.optString("name").ifBlank { id },
            artistName = artistName,
            trackCount = album.optJSONObject("tracks")?.optInt("total", 0) ?: 0,
            imageUrl = firstImageUrl(album.optJSONArray("images")),
        )
    }

    private fun parseArtist(artist: JSONObject): SpotifyArtist? {
        val id = artist.optString("id")
        if (id.isBlank()) return null
        return SpotifyArtist(
            id = id,
            name = artist.optString("name").ifBlank { id },
            imageUrl = firstImageUrl(artist.optJSONArray("images")),
        )
    }

    private fun parseTrack(track: JSONObject): SpotifyTrackItem? {
        val uri = track.optString("uri")
        val id = track.optString("id")
        if (id.isBlank() || !uri.startsWith("spotify:track:")) return null
        val artists = track.optJSONArray("artists")
        val artistsText = (0 until (artists?.length() ?: 0))
            .mapNotNull { artists?.optJSONObject(it)?.optString("name") }
            .joinToString(", ")
        val album = track.optJSONObject("album")
        return SpotifyTrackItem(
            id = id,
            uri = uri,
            name = track.optString("name").ifBlank { id },
            artistsText = artistsText,
            albumName = album?.optString("name").orEmpty(),
            durationMs = track.optLong("duration_ms", 0L),
            imageUrl = firstImageUrl(album?.optJSONArray("images")),
            isrc = track.optJSONObject("external_ids")?.optString("isrc")
                ?.takeIf { it.isNotBlank() },
        )
    }

    /**
     * URL `next` de paginación, o null al final de las páginas.
     * Ojo: `optString` devuelve la cadena "null" cuando el JSON trae null.
     */
    private fun JSONObject.nextPageUrl(): String? =
        optString("next").takeIf { it.isNotBlank() && it != "null" }

    private fun firstImageUrl(images: JSONArray?): String? =
        images?.optJSONObject(0)?.optString("url")?.takeIf { it.isNotBlank() }

    private suspend fun getJson(url: String): JSONObject {
        val result = try {
            SpotifyHttp.request(
                method = "GET",
                url = url,
                bearerToken = auth.accessTokenOrNull()
                    ?: throw SpotifyApiException(401, "no_token"),
            )
        } catch (error: SpotifyApiException) {
            throw error
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            // P3.7-C10c: fallo de transporte/token antes de respuesta HTTP;
            // se registra y se clasifica con status 0 para ver el detalle.
            Log.e(TAG, "GET transport error: ${error.javaClass.simpleName}: ${error.message}")
            throw SpotifyApiException(0, error.javaClass.simpleName)
        }
        if (result.status !in 200..299) {
            // P3.7-C10b: log solo diagnóstico (status + cuerpo de error, sin tokens).
            Log.e(TAG, "GET HTTP ${result.status}: ${result.body.take(300)}")
            throw SpotifyApiException(result.status, result.body.take(200))
        }
        return runCatching { JSONObject(result.body) }
            .getOrElse { throw SpotifyApiException(result.status, "invalid_json") }
    }

    // ── P3.7-C28: gestión de playlists (crear / añadir tracks) ──────────────

    private suspend fun postJson(url: String, body: String): JSONObject {
        val result = try {
            SpotifyHttp.request(
                method = "POST",
                url = url,
                bearerToken = auth.accessTokenOrNull()
                    ?: throw SpotifyApiException(401, "no_token"),
                jsonBody = body,
            )
        } catch (error: SpotifyApiException) {
            throw error
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e(TAG, "POST transport error: ${error.javaClass.simpleName}: ${error.message}")
            throw SpotifyApiException(0, error.javaClass.simpleName)
        }
        if (result.status !in 200..299) {
            Log.e(TAG, "POST HTTP ${result.status}: ${result.body.take(300)}")
            throw SpotifyApiException(result.status, result.body.take(200))
        }
        return runCatching { JSONObject(result.body) }
            .getOrElse { throw SpotifyApiException(result.status, "invalid_json") }
    }

    /**
     * Crea una playlist en la cuenta del usuario conectado.
     * `POST /me/playlists` (usa el usuario autenticado, sin user ID).
     * Devuelve la [SpotifyPlaylist] creada (id real de Spotify).
     */
    suspend fun createPlaylist(
        name: String,
        isPublic: Boolean = false,
    ): SpotifyPlaylist {
        val body = JSONObject().apply {
            put("name", name)
            put("public", isPublic)
            put("description", "Creada desde Aurora Music")
        }.toString()
        val json = postJson("${SpotifyConfig.API_BASE}/me/playlists", body)
        return SpotifyPlaylist(
            id = json.optString("id"),
            name = json.optString("name").ifBlank { name },
            trackCount = 0,
            imageUrl = null,
        )
    }

    /**
     * Añade temas a una playlist existente (hasta 100 por llamada).
     * `POST /playlists/{id}/tracks` con un array de URIs de Spotify.
     * Devuelve `true` si la operación fue exitosa.
     */
    suspend fun addTracksToPlaylist(
        playlistId: String,
        trackUris: List<String>,
    ): Boolean {
        if (trackUris.isEmpty()) return true
        val body = JSONObject().apply {
            put("uris", JSONArray(trackUris))
        }.toString()
        postJson("${SpotifyConfig.API_BASE}/playlists/$playlistId/tracks", body)
        return true
    }

    private suspend fun fetchCurrentUserId(): String {
        val json = getJson("${SpotifyConfig.API_BASE}/me")
        return json.optString("id").takeIf { it.isNotBlank() }
            ?: throw SpotifyApiException(0, "no_user_id")
    }

    private companion object {
        const val TAG = "SpotifyApi"
        /** Tope defensivo de elementos por colección (paginación acotada). */
        const val MAX_ITEMS = 1_000
    }
}
