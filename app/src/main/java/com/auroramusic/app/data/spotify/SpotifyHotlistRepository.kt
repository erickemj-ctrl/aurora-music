package com.auroramusic.app.data.spotify

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Hotlist de Spotify (P3.7-C14): selección personal de temas de Spotify,
 * **independiente** de la Hotlist local (`HotlistRepository`, que no se
 * toca). Mismo patrón: único `DataStore<Preferences>` con clave nueva,
 * escritura antes de publicar, identidad UUID por aparición y duplicados
 * permitidos. Los metadatos se persisten porque no hay catálogo local
 * contra el que resolverlos; la reproducción va por App Remote.
 */
@Singleton
class SpotifyHotlistRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mutex = Mutex()

    // `null` = todavía cargando (sin dato publicado): evita flash de vacío.
    private val _entries = MutableStateFlow<List<SpotifyHotlistEntry>?>(null)
    val entries: StateFlow<List<SpotifyHotlistEntry>?> = _entries.asStateFlow()

    init {
        scope.launch {
            dataStore.data
                .catch { emit(emptyPreferences()) }
                .collect { preferences ->
                    _entries.value = decode(preferences[KEY_ENTRIES])
                }
        }
    }

    /** Añade una aparición nueva al final; `null` si falló la persistencia. */
    suspend fun add(entry: SpotifyHotlistEntry): SpotifyHotlistEntry? = mutex.withLock {
        val current = _entries.value ?: decode(dataStore.data.first()[KEY_ENTRIES])
        val created = entry.copy(entryId = UUID.randomUUID().toString())
        if (persist(current + created)) created else null
    }

    /** Elimina solo la aparición [entryId]. */
    suspend fun remove(entryId: String): Boolean = mutex.withLock {
        val current = _entries.value ?: return@withLock false
        if (current.none { it.entryId == entryId }) return@withLock false
        persist(current.filterNot { it.entryId == entryId })
    }

    /** Elimina la primera aparición del tema [spotifyId] (alternancia del corazón). */
    suspend fun removeFirstBySpotifyId(spotifyId: String): Boolean = mutex.withLock {
        val current = _entries.value ?: return@withLock false
        val index = current.indexOfFirst { it.spotifyId == spotifyId }
        if (index < 0) return@withLock false
        persist(current.toMutableList().apply { removeAt(index) })
    }

    private suspend fun persist(newEntries: List<SpotifyHotlistEntry>): Boolean {
        return try {
            dataStore.edit { preferences -> preferences[KEY_ENTRIES] = encode(newEntries) }
            _entries.value = newEntries
            true
        } catch (error: Exception) {
            false
        }
    }

    companion object {
        /** Clave estable del almacén (no renombrar: hay datos guardados). */
        internal val KEY_ENTRIES = stringPreferencesKey("spotify_hotlist_entries_v1")

        // JSON mínimo propio (mismo formato en cable): `org.json` no es
        // usable en tests JVM (stub de Android), así que el codec es puro.
        internal fun encode(entries: List<SpotifyHotlistEntry>): String = buildString {
            append('[')
            entries.forEachIndexed { index, entry ->
                if (index > 0) append(',')
                append('{')
                append("\"e\":").append(jsonString(entry.entryId)).append(',')
                append("\"id\":").append(jsonString(entry.spotifyId)).append(',')
                append("\"uri\":").append(jsonString(entry.uri)).append(',')
                append("\"name\":").append(jsonString(entry.name)).append(',')
                append("\"artist\":").append(jsonString(entry.artistsText)).append(',')
                append("\"album\":").append(jsonString(entry.albumName)).append(',')
                append("\"img\":").append(jsonString(entry.imageUrl.orEmpty())).append(',')
                append("\"dur\":").append(entry.durationMs)
                append('}')
            }
            append(']')
        }

        /** Decodifica tolerando texto corrupto: lo inválido se ignora. */
        internal fun decode(raw: String?): List<SpotifyHotlistEntry> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val parser = JsonParser(raw)
                parser.expect('[')
                val out = mutableListOf<SpotifyHotlistEntry>()
                if (!parser.consumeIf(']')) {
                    while (true) {
                        parseEntry(parser)?.let { out += it }
                        if (parser.consumeIf(']')) break
                        parser.expect(',')
                    }
                }
                out
            }.getOrElse { emptyList() }
        }

        private fun parseEntry(parser: JsonParser): SpotifyHotlistEntry? {
            parser.expect('{')
            var entryId = ""
            var spotifyId = ""
            var uri = ""
            var name = ""
            var artist = ""
            var album = ""
            var img = ""
            var dur = 0L
            if (!parser.consumeIf('}')) {
                while (true) {
                    val key = parser.parseString()
                    parser.expect(':')
                    when (key) {
                        "e" -> entryId = parser.parseString()
                        "id" -> spotifyId = parser.parseString()
                        "uri" -> uri = parser.parseString()
                        "name" -> name = parser.parseString()
                        "artist" -> artist = parser.parseString()
                        "album" -> album = parser.parseString()
                        "img" -> img = parser.parseString()
                        "dur" -> dur = parser.parseLong()
                        else -> parser.skipValue()
                    }
                    if (parser.consumeIf('}')) break
                    parser.expect(',')
                }
            }
            if (entryId.isBlank() || spotifyId.isBlank() || uri.isBlank()) return null
            return SpotifyHotlistEntry(
                entryId = entryId,
                spotifyId = spotifyId,
                uri = uri,
                name = name.ifBlank { spotifyId },
                artistsText = artist,
                albumName = album,
                imageUrl = img.takeIf { it.isNotBlank() },
                durationMs = dur,
            )
        }

        private fun jsonString(value: String): String = buildString {
            append('"')
            for (char in value) {
                when (char) {
                    '"' -> append("\\\"")
                    '\\' -> append("\\\\")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> if (char.code < 0x20) {
                        append(String.format("\\u%04x", char.code))
                    } else {
                        append(char)
                    }
                }
            }
            append('"')
        }

        /** Parser mínimo para el formato propio (arrays de objetos planos). */
        private class JsonParser(private val text: String) {
            private var pos = 0

            private fun skipWhitespace() {
                while (pos < text.length && text[pos].isWhitespace()) pos++
            }

            fun expect(char: Char) {
                skipWhitespace()
                require(pos < text.length && text[pos] == char) { "expected $char" }
                pos++
            }

            fun consumeIf(char: Char): Boolean {
                skipWhitespace()
                if (pos < text.length && text[pos] == char) {
                    pos++
                    return true
                }
                return false
            }

            fun parseString(): String {
                skipWhitespace()
                require(pos < text.length && text[pos] == '"') { "expected string" }
                pos++
                val out = StringBuilder()
                while (pos < text.length) {
                    val char = text[pos++]
                    when (char) {
                        '"' -> return out.toString()
                        '\\' -> {
                            require(pos < text.length) { "bad escape" }
                            when (val escaped = text[pos++]) {
                                '"' -> out.append('"')
                                '\\' -> out.append('\\')
                                '/' -> out.append('/')
                                'n' -> out.append('\n')
                                'r' -> out.append('\r')
                                't' -> out.append('\t')
                                'b' -> out.append('\b')
                                'f' -> out.append('\u000C')
                                'u' -> {
                                    require(pos + 4 <= text.length) { "bad unicode" }
                                    out.append(
                                        text.substring(pos, pos + 4).toInt(16).toChar(),
                                    )
                                    pos += 4
                                }
                                else -> throw IllegalArgumentException("bad escape $escaped")
                            }
                        }
                        else -> out.append(char)
                    }
                }
                throw IllegalArgumentException("unterminated string")
            }

            fun parseLong(): Long {
                skipWhitespace()
                val start = pos
                if (pos < text.length && text[pos] == '-') pos++
                while (pos < text.length && text[pos].isDigit()) pos++
                require(pos > start) { "expected number" }
                return text.substring(start, pos).toLong()
            }

            fun skipValue() {
                skipWhitespace()
                require(pos < text.length) { "unexpected end" }
                when (text[pos]) {
                    '"' -> parseString()
                    '{', '[' -> {
                        var depth = 0
                        while (pos < text.length) {
                            when (val char = text[pos++]) {
                                '"' -> {
                                    // Saltar la cadena respetando escapes.
                                    while (pos < text.length) {
                                        val inner = text[pos++]
                                        if (inner == '\\') pos++
                                        if (inner == '"' || pos > text.length) break
                                    }
                                }
                                '{', '[' -> depth++
                                '}', ']' -> {
                                    depth--
                                    if (depth == 0) return
                                }
                            }
                        }
                        throw IllegalArgumentException("unterminated value")
                    }
                    else -> while (pos < text.length && text[pos] !in ",}]") pos++
                }
            }
        }
    }
}
