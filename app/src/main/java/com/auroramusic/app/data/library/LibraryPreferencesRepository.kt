package com.auroramusic.app.data.library

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.auroramusic.app.domain.library.LibrarySortDirection
import com.auroramusic.app.domain.library.LibrarySortMode
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/**
 * Preferencias de visualización de la biblioteca (FASE 6-2.3.3).
 *
 * - Mismo `DataStore<Preferences>` que el tema y la reproducción
 *   (`aurora_settings`): **un único DataStore** en la aplicación, claves
 *   nuevas e independientes.
 * - Responsabilidad exclusiva de **gestionar preferencias**: no contiene
 *   lógica de ordenación de canciones (eso es del catálogo/repositorio de
 *   biblioteca, en FASE 6-2.3.4).
 * - Valores predeterminados seguros: criterio [LibrarySortMode.TITLE] y
 *   dirección [LibrarySortDirection.ASC] — reproducen exactamente la
 *   ordenación histórica de la biblioteca (título ascendente); cualquier
 *   clave ausente o inválida degrada a esos valores.
 * - Caché síncrona ([StateFlow]): los setters la actualizan al escribir y la
 *   persistencia la re-siembra al arrancar. Sin estados duplicados: la caché
 *   es un reflejo de lo persistido, propiedad única de este repositorio.
 */
@Singleton
class LibraryPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _sortMode = MutableStateFlow(SAFE_SORT_MODE)
    private val _sortDirection = MutableStateFlow(SAFE_SORT_DIRECTION)

    /** Criterio de ordenación persistido (observable por la UI futura). */
    val sortMode: StateFlow<LibrarySortMode> = _sortMode.asStateFlow()

    /** Dirección de ordenación persistida (observable por la UI futura). */
    val sortDirection: StateFlow<LibrarySortDirection> = _sortDirection.asStateFlow()

    // P3.7-C7: carpetas adicionales (SAF) leídas además de MediaStore.
    private val _extraFoldersEnabled = MutableStateFlow(false)
    private val _extraFolderUris = MutableStateFlow<List<String>>(emptyList())

    /** `true` para escanear también las carpetas adicionales elegidas. */
    val extraFoldersEnabled: StateFlow<Boolean> = _extraFoldersEnabled.asStateFlow()

    /** URIs de árbol SAF elegidas por el usuario (sin duplicados). */
    val extraFolderUris: StateFlow<List<String>> = _extraFolderUris.asStateFlow()

    init {
        // Re-siembra de la caché con lo persistido (lectura tolerante a fallos,
        // una única suscripción que actualiza ambos valores).
        scope.launch {
            dataStore.data
                .catch { emit(emptyPreferences()) }
                .collect { preferences ->
                    _sortMode.value =
                        LibrarySortMode.fromStorageValue(preferences[KEY_SORT_MODE])
                    _sortDirection.value =
                        LibrarySortDirection.fromStorageValue(preferences[KEY_SORT_DIRECTION])
                    _extraFoldersEnabled.value =
                        preferences[KEY_EXTRA_FOLDERS_ENABLED] ?: false
                    _extraFolderUris.value =
                        preferences[KEY_EXTRA_FOLDER_URIS].orEmpty()
                            .filter { it.isNotBlank() }
                            .sorted()
                }
        }
    }

    /** Persiste el criterio de ordenación (actualiza la caché al vuelo). */
    suspend fun setSortMode(mode: LibrarySortMode) {
        _sortMode.value = mode
        dataStore.edit { preferences ->
            preferences[KEY_SORT_MODE] = mode.storageValue
        }
    }

    /** Persiste la dirección de ordenación (actualiza la caché al vuelo). */
    suspend fun setSortDirection(direction: LibrarySortDirection) {
        _sortDirection.value = direction
        dataStore.edit { preferences ->
            preferences[KEY_SORT_DIRECTION] = direction.storageValue
        }
    }

    /** Activa/desactiva el escaneo de carpetas adicionales (actualiza la caché). */
    suspend fun setExtraFoldersEnabled(enabled: Boolean) {
        _extraFoldersEnabled.value = enabled
        dataStore.edit { preferences ->
            preferences[KEY_EXTRA_FOLDERS_ENABLED] = enabled
        }
    }

    /** Añade una carpeta SAF elegida (sin duplicados; actualiza la caché). */
    suspend fun addExtraFolder(uri: String) {
        if (uri.isBlank() || uri in _extraFolderUris.value) return
        val updated = (_extraFolderUris.value + uri).sorted()
        _extraFolderUris.value = updated
        dataStore.edit { preferences ->
            preferences[KEY_EXTRA_FOLDER_URIS] = updated.toSet()
        }
    }

    /** Quita una carpeta SAF (actualiza la caché). */
    suspend fun removeExtraFolder(uri: String) {
        val updated = (_extraFolderUris.value - uri).sorted()
        _extraFolderUris.value = updated
        dataStore.edit { preferences ->
            preferences[KEY_EXTRA_FOLDER_URIS] = updated.toSet()
        }
    }

    companion object {
        /** Predeterminado seguro del criterio (título: ordenación histórica). */
        internal val SAFE_SORT_MODE = LibrarySortMode.TITLE

        /** Predeterminado seguro de la dirección (ascendente). */
        internal val SAFE_SORT_DIRECTION = LibrarySortDirection.ASC

        /** Claves estables del almacén (no renombrar: hay datos guardados). */
        internal val KEY_SORT_MODE = stringPreferencesKey("library_sort_mode")
        internal val KEY_SORT_DIRECTION = stringPreferencesKey("library_sort_direction")

        /** P3.7-C7: interruptor de carpetas adicionales (SAF). */
        internal val KEY_EXTRA_FOLDERS_ENABLED = booleanPreferencesKey("extra_folders_enabled")

        /** P3.7-C7: URIs de árbol SAF elegidas (conjunto de strings). */
        internal val KEY_EXTRA_FOLDER_URIS = stringSetPreferencesKey("extra_folder_uris")
    }
}
