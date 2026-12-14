package com.auroramusic.app.data.theme

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.auroramusic.app.domain.theme.ThemeMode
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Repositorio de las preferencias de apariencia (FASE 3B → P2.6).
 *
 * Dos claves independientes en el mismo [DataStore]:
 * - `theme_mode` ([themeMode]): tema **de los widgets**. [setThemeMode]
 *   solo persiste los curados de [ThemeMode.WIDGET_SELECTOR_MODES]
 *   (P3.7-C23); al leer, un valor archivado ya guardado se devuelve
 *   migrado a su curated más cercano ([ThemeMode.curatedWidgetMode])
 *   sin reescribir el almacenamiento.
 * - `ambient_enabled` ([ambientEnabled]): apariencia **de la app**
 *   (`true` = ambiental dinámico, `false` = plano neutro; ausente
 *   ⇒ `true`, sin escritura eager al leer).
 *
 * Fallos de lectura de ambas claves degradan al valor seguro
 * (tema [ThemeMode.DEFAULT] / ambiente activado) sin lanzar: un error
 * de persistencia nunca impide arrancar la aplicación.
 * El [DataStore] se inyecta (una sola instancia, creada en
 * `ThemeDataStoreModule`) para poder probar con un almacén temporal.
 */
@Singleton
class ThemePreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Tema histórico de los widgets; nunca lanza (ver cabecera). */
    val themeMode: Flow<ThemeMode> = dataStore.data
        // Fallo de lectura → preferencias vacías → tema por defecto (DARK).
        // Se traga a propósito: un error de persistencia no debe impedir arrancar.
        .catch { emit(emptyPreferences()) }
        // P3.7-C23: migración al leer (archivado -> curated más cercano).
        .map { preferences ->
            ThemeMode.curatedWidgetMode(
                ThemeMode.fromStorageValue(preferences[KEY_THEME_MODE]),
            )
        }

    /**
     * Apariencia de la app derivada de DataStore (única fuente de verdad).
     * `null` hasta la primera emisión: permite a la UI no pintar ningún
     * modo hasta conocer el persistido (sin flash del modo contrario).
     * Clave ausente ⇒ `true` (ambiental dinámico por defecto).
     */
    val ambientEnabled: StateFlow<Boolean?> = run {
        val ambientFlow: Flow<Boolean?> = dataStore.data
            .catch { emit(emptyPreferences()) }
            .map { preferences -> preferences[KEY_AMBIENT_ENABLED] ?: true }
        ambientFlow.stateIn(scope, SharingStarted.Eagerly, null)
    }

    /**
     * Persiste el tema de widgets. Última frontera de protección de
     * `theme_mode`: rechaza (`require`) cualquier modo que no sea de
     * [ThemeMode.WIDGET_SELECTOR_MODES] **antes** de abrir el `edit`,
     * sin alterar el almacenamiento (P3.7-C23: ni internos ni archivados).
     */
    suspend fun setThemeMode(mode: ThemeMode) {
        require(mode in ThemeMode.WIDGET_SELECTOR_MODES) {
            "Tema no persistible en theme_mode: ${mode.storageValue}"
        }
        dataStore.edit { preferences ->
            preferences[KEY_THEME_MODE] = mode.storageValue
        }
    }

    /** Persiste exclusivamente `ambient_enabled` (sin tocar `theme_mode`). */
    suspend fun setAmbientEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_AMBIENT_ENABLED] = enabled
        }
    }

    companion object {
        /** Clave del tema histórico de widgets. No renombrar: hay datos guardados. */
        internal val KEY_THEME_MODE = stringPreferencesKey("theme_mode")

        /** Clave de apariencia de la app (P2.6). Ausente ⇒ ambiental (`true`). */
        internal val KEY_AMBIENT_ENABLED = booleanPreferencesKey("ambient_enabled")
    }
}
