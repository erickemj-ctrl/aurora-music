package com.auroramusic.app.data.lyrics

import java.security.MessageDigest

/**
 * Letras opcionales (P3.7-C22): fuentes locales (`.lrc` junto al audio),
 * caché de una búsqueda previa y LRCLIB (solo cuando el usuario pulsa
 * buscar). Modelos puros, sin Android, para poder probar el parser en JVM.
 */
enum class LyricsSource {
    LOCAL_FILE,
    CACHE,
    LRCLIB,
}

/** Una línea de letra; `timeMs == null` en letras planas sin sincronizar. */
data class LyricLine(
    val timeMs: Long?,
    val text: String,
)

/** Letra ya analizada, lista para pintar. */
data class Lyrics(
    val lines: List<LyricLine>,
    val synced: Boolean,
    val source: LyricsSource,
)

/**
 * Consulta de letra para la pista en reproducción (local real con
 * `contentUri`, o sintética de Spotify con id -1 y uri vacía).
 */
data class LyricsQuery(
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val localTrackId: Long = -1L,
    val contentUri: String = "",
) {
    /** Identidad estable para detectar cambio de pista y reutilizar caché. */
    val identity: String
        get() = listOf(
            localTrackId.toString(),
            title.trim().lowercase(),
            artist.trim().lowercase(),
            album.trim().lowercase(),
            (durationMs / 1000L).toString(),
        ).joinToString("|")

    /** Nombre de archivo de caché (hex SHA-256 de la identidad). */
    val cacheFileName: String
        get() {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(identity.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) } + ".lrc"
        }
}

/** Resultado crudo del parser, antes de asignarle fuente. */
internal data class ParsedLyrics(
    val lines: List<LyricLine>,
    val synced: Boolean,
)

/**
 * Parser LRC puro.
 *
 * - Timestamps `[mm:ss.xx]` (acepta `[mm:ss.xxx]`, `[mm:ss]`, varios por
 *   línea). La fracción se escala por dígitos: `.5`=500 ms, `.05`=50 ms.
 * - Etiquetas `[ti:]`, `[ar:]`, `[offset:+ms]`… se interpretan como
 *   metadatos: el offset global se resta a cada timestamp (convención LRC
 *   habitual), el resto se ignora.
 * - Las líneas con timestamp y texto vacío se conservan (pausas musicales).
 * - Sin ningún timestamp: letra plana con las líneas no-metadato.
 * - Devuelve `null` si no queda contenido útil.
 */
internal object LrcParser {

    private val TIMESTAMP_TOKEN = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val LINE_PATTERN = Regex("""^((?:\[\d{1,3}:\d{2}(?:[.:]\d{1,3})?])+)(.*)$""")
    private val OFFSET_PATTERN = Regex("""\[offset:\s*([+-]?\d+)]""", RegexOption.IGNORE_CASE)

    fun parse(raw: String): ParsedLyrics? {
        val offsetMs = OFFSET_PATTERN.find(raw)?.groupValues?.get(1)?.toLongOrNull() ?: 0L

        val timed = mutableListOf<LyricLine>()
        val plain = mutableListOf<String>()

        for (rawLine in raw.lineSequence()) {
            val line = rawLine.trimEnd('\r')
            if (line.isBlank()) {
                plain += ""
                continue
            }
            val match = LINE_PATTERN.matchEntire(line.trim())
            if (match == null) {
                // Metadatos LRC ([ti:], [ar:]…) fuera; el resto, texto plano.
                if (!isMetadataLine(line.trim())) plain += line.trim()
                continue
            }
            val stamps = match.groupValues[1]
            val text = match.groupValues[2].trim()
            for (token in TIMESTAMP_TOKEN.findAll(stamps)) {
                val minutes = token.groupValues[1].toLong()
                val seconds = token.groupValues[2].toLong()
                val fraction = token.groupValues.getOrNull(3).orEmpty()
                val millis = fraction.padEnd(3, '0').takeIf { it.isNotEmpty() }?.toLongOrNull() ?: 0L
                val timeMs = (minutes * 60_000L + seconds * 1_000L + millis - offsetMs)
                    .coerceAtLeast(0L)
                timed += LyricLine(timeMs = timeMs, text = text)
            }
        }

        if (timed.isNotEmpty()) {
            return ParsedLyrics(lines = timed.sortedBy { it.timeMs ?: 0L }, synced = true)
        }

        val trimmed = plain.dropLastWhile { it.isBlank() }
        if (trimmed.all { it.isBlank() }) return null
        return ParsedLyrics(
            lines = trimmed.map { LyricLine(timeMs = null, text = it) },
            synced = false,
        )
    }

    private fun isMetadataLine(line: String): Boolean =
        line.startsWith("[") && line.contains(":") && !line.contains("] ", ignoreCase = true) &&
            line.endsWith("]")
}
