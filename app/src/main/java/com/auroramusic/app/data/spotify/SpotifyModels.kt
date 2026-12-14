package com.auroramusic.app.data.spotify

import com.auroramusic.app.domain.library.Track
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/** Playlist del usuario en Spotify (solo metadatos visibles en Aurora). */
data class SpotifyPlaylist(
    val id: String,
    val name: String,
    val trackCount: Int,
    val imageUrl: String?,
)

/** Tema de una lista/guardados de Spotify (metadatos; el audio no viene de la API). */
data class SpotifyTrackItem(
    val id: String,
    val uri: String,
    val name: String,
    val artistsText: String,
    val albumName: String,
    val durationMs: Long,
    val imageUrl: String?,
    val isrc: String?,
)

/** Álbum de Spotify (guardado o de un artista; solo metadatos). */
data class SpotifyAlbum(
    val id: String,
    val name: String,
    val artistName: String,
    val trackCount: Int,
    val imageUrl: String?,
)

/** Artista seguido (o resultado de búsqueda; solo metadatos). */
data class SpotifyArtist(
    val id: String,
    val name: String,
    val imageUrl: String?,
)

/** Resultado de `GET /search` (2026: límite 10 por tipo). */
data class SpotifySearchResults(
    val tracks: List<SpotifyTrackItem> = emptyList(),
    val albums: List<SpotifyAlbum> = emptyList(),
    val artists: List<SpotifyArtist> = emptyList(),
)

/**
 * Aparición en la Hotlist de Spotify (P3.7-C14): metadatos persistidos del
 * tema (no hay catálogo local contra el que resolverlos) + identidad propia
 * de aparición, como en la Hotlist local.
 */
data class SpotifyHotlistEntry(
    val entryId: String,
    val spotifyId: String,
    val uri: String,
    val name: String,
    val artistsText: String,
    val albumName: String,
    val imageUrl: String?,
    val durationMs: Long,
)

/**
 * Lista abierta de Spotify (playlist/álbum/guardadas/búsqueda) con su
 * emparejamiento local resuelto. Es también el contexto de cola que
 * consume la pantalla de cola de Spotify (P3.7-C20).
 */
data class SpotifyOpenedList(
    val title: String,
    /** `spotify:playlist:<id>`/`spotify:album:<id>` o null sin contexto remoto. */
    val contextUri: String?,
    val items: List<SpotifyTrackItem>,
    /** id de tema de Spotify → id de pista local emparejada. */
    val matchedLocalIds: Map<String, Long>,
)

/** Sesión conectada (nombre visible obtenido de `/me` tras el login). */
data class SpotifySession(
    val displayName: String,
)

/**
 * Emparejamiento Spotify↔local (función pura, testeable en JVM).
 *
 * El modelo local no expone ISRC de los archivos, así que el criterio es:
 * título y artista normalizados (minúsculas, sin espacios extremos) con
 * duración a ±[TOLERANCIA_MS]; manda la coincidencia exacta en segundos y
 * cada pista local se usa una sola vez. Un tema emparejado suena con Media3
 * desde el archivo local; uno sin emparejar solo puede abrirse/accederse
 * en la app de Spotify (el audio de Spotify no se reproduce en Aurora).
 */
object SpotifyMatcher {

    /** Tolerancia de duración para emparejar (ms). */
    const val TOLERANCIA_MS = 2_000L

    /**
     * Devuelve, por id de tema de Spotify, la pista local emparejada
     * (si existe). Cada pista local se asigna como máximo a un tema.
     */
    fun match(
        spotifyTracks: List<SpotifyTrackItem>,
        localTracks: List<Track>,
    ): Map<String, Track> {
        val usedIds = mutableSetOf<Long>()
        val result = mutableMapOf<String, Track>()
        for (spotify in spotifyTracks) {
            val exact = localTracks.firstOrNull {
                it.id !in usedIds && sameKey(spotify, it, exactDuration = true)
            }
            val chosen = exact ?: localTracks
                .filter { it.id !in usedIds && sameKey(spotify, it, exactDuration = false) }
                .minByOrNull { kotlin.math.abs(it.durationMs - spotify.durationMs) }
            if (chosen != null) {
                usedIds += chosen.id
                result[spotify.id] = chosen
            }
        }
        return result
    }

    private fun sameKey(spotify: SpotifyTrackItem, local: Track, exactDuration: Boolean): Boolean {
        if (!normalized(spotify.name).equals(normalized(local.title))) return false
        if (!normalized(spotify.artistsText).equals(normalized(local.artist))) return false
        val diff = kotlin.math.abs(local.durationMs - spotify.durationMs)
        return if (exactDuration) diff < 1_000L else diff <= TOLERANCIA_MS
    }

    private fun normalized(value: String): String = value.trim().lowercase()
}

/**
 * PKCE (RFC 7636) para el flujo de autorización de Spotify sin secreto:
 * el `client_id` es público; el `code_verifier` se genera por intento,
 * viaja solo en el canje del código y nunca se persiste a largo plazo.
 */
object SpotifyPkce {

    private val secureRandom = SecureRandom()

    /** `code_verifier` aleatorio válido (43 caracteres, alfabeto sin padding). */
    fun newVerifier(): String {
        val bytes = ByteArray(32)
        secureRandom.nextBytes(bytes)
        return base64Url(bytes)
    }

    /** `code_challenge` S256: BASE64URL(SHA256(verifier en ASCII)). */
    fun challengeFor(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(verifier.toByteArray(Charsets.US_ASCII))
        return base64Url(digest)
    }

    /** `state` anti-CSRF aleatorio opaco. */
    fun newState(): String {
        val bytes = ByteArray(24)
        secureRandom.nextBytes(bytes)
        return base64Url(bytes)
    }

    internal fun base64Url(bytes: ByteArray): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
}
