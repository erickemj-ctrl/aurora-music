package com.auroramusic.app.data.hotlist

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.auroramusic.app.domain.hotlist.HotlistEntry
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
 * Persistencia de la Hotlist (selección personal; Etapa F).
 *
 * - Mismo `DataStore<Preferences>` que el resto de la app (`aurora_settings`):
 *   **un único DataStore**, con una clave nueva e independiente.
 * - La lista ordenada (con duplicados) se codifica como texto
 *   `entryId|trackId` unido por `;` — un `Set` no serviría (perdería orden y
 *   repeticiones, ambos obligatorios).
 * - **Sin estados ficticios**: cada mutación escribe primero en DataStore y
 *   solo publica la nueva lista en la caché si la escritura tuvo éxito; ante
 *   un fallo, la caché (y por tanto la UI) conserva el último estado real.
 * - La identidad de cada aparición es un UUID generado al añadirla: único,
 *   estable y conservado entre reinicios sin reutilizar identidades de la
 *   cola ni depender del `Track.id` (que solo identifica la canción).
 *
 * @param dataStore único DataStore de la aplicación (inyectado por Hilt).
 */
@Singleton
class HotlistRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Serializa las mutaciones: dos altas simultáneas nunca se pisan. */
    private val mutex = Mutex()

    // `null` = todavía cargando (sin dato publicado): evita flash de vacío.
    private val _entries = MutableStateFlow<List<HotlistEntry>?>(null)
    val entries: StateFlow<List<HotlistEntry>?> = _entries.asStateFlow()

    init {
        // Re-siembra de la caché con lo persistido (lectura tolerante a fallos).
        scope.launch {
            dataStore.data
                .catch { emit(emptyPreferences()) }
                .collect { preferences ->
                    _entries.value = decode(preferences[KEY_ENTRIES])
                }
        }
    }

    /** Añade una aparición nueva al final. Devuelve la entrada creada o `null` si falló la persistencia. */
    suspend fun add(trackId: Long): HotlistEntry? = mutex.withLock {
        val current = _entries.value ?: decode(dataStore.data.first()[KEY_ENTRIES])
        val entry = HotlistEntry(entryId = UUID.randomUUID().toString(), trackId = trackId)
        if (persist(current + entry)) entry else null
    }

    /** Elimina solo la aparición [entryId]; `true` si persistió el cambio. */
    suspend fun remove(entryId: String): Boolean = mutex.withLock {
        val current = _entries.value ?: return@withLock false
        if (current.none { it.entryId == entryId }) return@withLock false
        persist(current.filterNot { it.entryId == entryId })
    }

    /**
     * Mueve la aparición [entryId] hasta [destinationIndex] (regla «extraer e
     * insertar para quedar en el destino», validada en rango). No-op si el
     * origen no existe o el destino es el actual.
     */
    suspend fun move(entryId: String, destinationIndex: Int): Boolean = mutex.withLock {
        val current = _entries.value ?: return@withLock false
        val from = current.indexOfFirst { it.entryId == entryId }
        if (from < 0 || destinationIndex !in current.indices || from == destinationIndex) {
            return@withLock false
        }
        val reordered = current.toMutableList().apply {
            val entry = removeAt(from)
            add(destinationIndex, entry)
        }
        persist(reordered)
    }

    /**
     * Reconcilia con el catálogo actual: elimina las apariciones cuya canción
     * ya no existe, conservando el orden relativo del resto, y persiste el
     * resultado solo si cambió. Debe llamarse únicamente con un catálogo
     * cargado con éxito (nunca en estados transitorios de carga/error/permiso).
     */
    suspend fun reconcile(validTrackIds: Set<Long>) {
        mutex.withLock {
            val current = _entries.value ?: return@withLock
            val reconciled = current.filter { it.trackId in validTrackIds }
            if (reconciled.size != current.size) {
                persist(reconciled)
            }
        }
    }

    /** Escribe primero y publica después: ante fallo, la caché conserva el estado real. */
    private suspend fun persist(newEntries: List<HotlistEntry>): Boolean {
        return try {
            val encoded = encode(newEntries)
            dataStore.edit { preferences -> preferences[KEY_ENTRIES] = encoded }
            _entries.value = newEntries
            true
        } catch (error: Exception) {
            false
        }
    }

    companion object {
        /** Clave estable del almacén (no renombrar: hay datos guardados). */
        internal val KEY_ENTRIES = stringPreferencesKey("hotlist_entries_v1")

        private const val SEPARATOR = ";"
        private const val FIELD_SEPARATOR = "|"

        internal fun encode(entries: List<HotlistEntry>): String =
            entries.joinToString(SEPARATOR) { "${it.entryId}$FIELD_SEPARATOR${it.trackId}" }

        /** Decodifica tolerando texto corrupto: las piezas inválidas se ignoran. */
        internal fun decode(raw: String?): List<HotlistEntry> {
            if (raw.isNullOrBlank()) return emptyList()
            return raw.split(SEPARATOR).mapNotNull { piece ->
                val parts = piece.split(FIELD_SEPARATOR)
                val entryId = parts.getOrNull(0)?.trim()
                val trackId = parts.getOrNull(1)?.trim()?.toLongOrNull()
                if (entryId.isNullOrBlank() || trackId == null) {
                    null
                } else {
                    HotlistEntry(entryId = entryId, trackId = trackId)
                }
            }
        }
    }
}
