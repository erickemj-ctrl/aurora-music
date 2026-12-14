package com.auroramusic.app.data.lyrics

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Fallo de búsqueda en línea (transporte/HTTP) para clasificar en la UI. */
internal class LyricsException(
    val status: Int,
    message: String,
) : Exception(message)

/**
 * Letras opcionales (P3.7-C22), en orden y siempre a demanda del usuario:
 *
 * 1. **Local**: archivo `.lrc` junto al audio (misma carpeta y nombre base).
 * 2. **Caché propia**: una letra ya buscada una vez en LRCLIB se guarda en
 *    `filesDir/lyrics_cache` y se reutiliza sin red.
 * 3. **LRCLIB**: solo cuando el usuario pulsa buscar. API pública sin clave
 *    (`https://lrclib.net/api/get`); se identifica con User-Agent propio.
 *    Sin resultados (404) devuelve `null`; fallos de red lanzan
 *    [LyricsException]. Nunca se llama en segundo plano por iniciativa
 *    propia: quien decide es el botón «Buscar en línea» de la UI.
 */
@Singleton
class LyricsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    /** Letra local o cacheada, sin tocar la red. `null` si no hay ninguna. */
    suspend fun loadLocalOrCache(query: LyricsQuery): Lyrics? = withContext(Dispatchers.IO) {
        readSidecar(query)?.let { raw ->
            LrcParser.parse(raw)?.let { parsed -> return@withContext parsed.toLyrics(LyricsSource.LOCAL_FILE) }
        }
        val cached = cacheFile(query)
        if (cached.isFile) {
            runCatching { cached.readText(Charsets.UTF_8) }.getOrNull()?.let { raw ->
                LrcParser.parse(raw)?.let { parsed -> return@withContext parsed.toLyrics(LyricsSource.CACHE) }
            }
        }
        null
    }

    /**
     * Busca la letra en LRCLIB (única llamada de red, explícita) y la cachea.
     * `null` = sin resultados en LRCLIB para esta pista.
     */
    suspend fun fetchOnline(query: LyricsQuery): Lyrics? = withContext(Dispatchers.IO) {
        // P3.7-C24 (smoke en Pixel): con duraciones extremas (compilaciones
        // de 1 h) LRCLIB responde 400 en vez de 404; sin duración responde
        // 404 correctamente. Si la primera búsqueda incluía duración y no
        // hubo resultado, se reintenta una vez sin ella.
        val withDuration = requestOnlineOnce(query, includeDuration = true)
        if (withDuration != null || query.durationMs <= 0L) {
            withDuration
        } else {
            requestOnlineOnce(query, includeDuration = false)
        }
    }

    private fun requestOnlineOnce(query: LyricsQuery, includeDuration: Boolean): Lyrics? {
        val url = buildOnlineUrl(query, includeDuration)
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val status = connection.responseCode
            // 404 = sin resultados. 400 = LRCLIB rechazó la consulta (en la
            // práctica, duración no admitida): también "no encontrada" aquí.
            if (status == 404 || status == 400) return null
            if (status !in 200..299) {
                Log.e(TAG, "LRCLIB HTTP $status")
                throw LyricsException(status, "http_$status")
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = runCatching { JSONObject(body) }
                .getOrElse { throw LyricsException(status, "invalid_json") }

            // Ojo: optString devuelve la cadena "null" con JSON null.
            val syncedRaw = json.optNullableString("syncedLyrics")
            val plainRaw = json.optNullableString("plainLyrics")
            val raw = syncedRaw?.takeIf { it.isNotBlank() } ?: plainRaw
            if (raw.isNullOrBlank()) return null

            val parsed = LrcParser.parse(raw) ?: return null
            runCatching {
                val target = cacheFile(query)
                target.parentFile?.mkdirs()
                target.writeText(raw, Charsets.UTF_8)
            }
            parsed.toLyrics(LyricsSource.LRCLIB)
        } catch (error: LyricsException) {
            throw error
        } catch (error: Exception) {
            Log.e(TAG, "LRCLIB transport error: ${error.javaClass.simpleName}: ${error.message}")
            throw LyricsException(0, error.javaClass.simpleName)
        } finally {
            connection.disconnect()
        }
    }

    private fun ParsedLyrics.toLyrics(source: LyricsSource): Lyrics =
        Lyrics(lines = lines, synced = synced, source = source)

    private fun JSONObject.optNullableString(field: String): String? {
        if (isNull(field)) return null
        return optString(field).takeIf { it.isNotBlank() && it != "null" }
    }

    private fun buildOnlineUrl(query: LyricsQuery, includeDuration: Boolean): String {
        val params = mutableListOf<Pair<String, String>>()
        if (query.title.isNotBlank()) params += "track_name" to query.title
        if (query.artist.isNotBlank()) params += "artist_name" to query.artist
        if (query.album.isNotBlank()) params += "album_name" to query.album
        if (includeDuration && query.durationMs > 0) {
            params += "duration" to ((query.durationMs + 500L) / 1000L).toString()
        }
        val queryString = params.joinToString("&") { (key, value) ->
            "${URLEncoder.encode(key, "UTF-8")}=${URLEncoder.encode(value, "UTF-8")}"
        }
        return "https://lrclib.net/api/get?$queryString"
    }

    /**
     * Busca el `.lrc` hermano del audio: misma carpeta y nombre base. La
     * ruta física se resuelve desde `file://` o la columna DATA de
     * MediaStore; si no se puede resolver (p. ej. SAF), devuelve `null` y
     * la UI seguirá con caché/LRCLIB.
     */
    private fun readSidecar(query: LyricsQuery): String? {
        if (query.localTrackId < 0L || query.contentUri.isBlank()) return null
        val audioPath = resolveAudioPath(query.contentUri) ?: return null
        val audio = File(audioPath)
        val parent = audio.parentFile ?: return null
        val base = audio.nameWithoutExtension
        val candidates = listOf(File(parent, "$base.lrc"), File(parent, "$base.LRC"))
        val sidecar = candidates.firstOrNull { it.isFile } ?: return null
        return runCatching { sidecar.readText(Charsets.UTF_8) }.getOrNull()
    }

    private fun resolveAudioPath(contentUri: String): String? {
        val uri = runCatching { Uri.parse(contentUri) }.getOrNull() ?: return null
        if (uri.scheme == "file") return uri.path
        return try {
            context.contentResolver.query(
                uri,
                arrayOf(MediaStore.Audio.Media.DATA),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        } catch (error: Exception) {
            Log.w(TAG, "DATA query failed: ${error.javaClass.simpleName}")
            null
        }
    }

    private fun cacheFile(query: LyricsQuery): File =
        File(File(context.filesDir, CACHE_DIR), query.cacheFileName)

    private companion object {
        const val TAG = "Lyrics"
        const val CACHE_DIR = "lyrics_cache"
        const val USER_AGENT: String = "AuroraMusic/1.0 (LRCLIB client)"
    }
}
