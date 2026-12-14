package com.auroramusic.app.data.playback

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.auroramusic.app.domain.playback.PlaybackSessionDefaults
import com.auroramusic.app.player.RepeatMode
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
 * Preferencias de reproducción persistidas (FASE 6-2.3.1).
 *
 * - Mismo `DataStore<Preferences>` que el tema (`aurora_settings`): **un único
 *   DataStore** en la aplicación, claves nuevas e independientes.
 * - Responsabilidad separada de `ThemePreferencesRepository` (visual): aquí
 *   solo viven los predeterminados de reproducción.
 * - Valores predeterminados seguros: aleatorio **desactivado** y repetición
 *   **desactivada** (`RepeatMode.OFF`); cualquier clave ausente o inválida
 *   degrada a esos valores.
 * - Caché síncrona ([StateFlow]): los setters la actualizan al escribir y la
 *   persistencia la re-siembra al arrancar, de modo que el reproductor puede
 *   leer los predeterminados al comenzar una sesión sin bloquear la UI.
 */
@Singleton
class PlaybackPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : PlaybackSessionDefaults {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _defaultShuffleEnabled = MutableStateFlow(SAFE_SHUFFLE)
    private val _defaultRepeatMode = MutableStateFlow(SAFE_REPEAT)

    /** Predeterminado de aleatorio (observable por la UI de Ajustes). */
    val defaultShuffleEnabled: StateFlow<Boolean> = _defaultShuffleEnabled.asStateFlow()

    /** Predeterminado de repetición (observable por la UI de Ajustes). */
    val defaultRepeatMode: StateFlow<RepeatMode> = _defaultRepeatMode.asStateFlow()

    override val shuffleEnabled: Boolean get() = _defaultShuffleEnabled.value
    override val repeatMode: RepeatMode get() = _defaultRepeatMode.value

    // P3.7-C30: crossfade entre canciones (0 = desactivado, máx 12s).
    private val _crossfadeDurationMs = MutableStateFlow(0L)
    override val crossfadeDurationMsFlow: StateFlow<Long> = _crossfadeDurationMs.asStateFlow()
    override val crossfadeDurationMs: Long get() = _crossfadeDurationMs.value

    suspend fun setCrossfadeDuration(ms: Long) {
        _crossfadeDurationMs.value = ms.coerceIn(0L, 12_000L)
    }

    init {
        // Re-siembra de la caché con lo persistido (lectura tolerante a fallos,
        // una única suscripción que actualiza ambos valores).
        scope.launch {
            dataStore.data
                .catch { emit(emptyPreferences()) }
                .collect { preferences ->
                    _defaultShuffleEnabled.value =
                        preferences[KEY_DEFAULT_SHUFFLE] ?: SAFE_SHUFFLE
                    _defaultRepeatMode.value =
                        RepeatMode.fromStorageValue(preferences[KEY_DEFAULT_REPEAT_MODE])
                }
        }
    }

    /** Persiste el predeterminado de aleatorio (actualiza la caché al vuelo). */
    suspend fun setDefaultShuffleEnabled(enabled: Boolean) {
        _defaultShuffleEnabled.value = enabled
        dataStore.edit { preferences ->
            preferences[KEY_DEFAULT_SHUFFLE] = enabled
        }
    }

    /** Persiste el predeterminado de repetición (actualiza la caché al vuelo). */
    suspend fun setDefaultRepeatMode(mode: RepeatMode) {
        _defaultRepeatMode.value = mode
        dataStore.edit { preferences ->
            preferences[KEY_DEFAULT_REPEAT_MODE] = mode.storageValue
        }
    }

    companion object {
        /** Predeterminado seguro del aleatorio. */
        internal val SAFE_SHUFFLE = false

        /** Predeterminado seguro de la repetición. */
        internal val SAFE_REPEAT = RepeatMode.OFF

        /** Claves estables del almacén (no renombrar: hay datos guardados). */
        internal val KEY_DEFAULT_SHUFFLE = booleanPreferencesKey("default_shuffle_enabled")
        internal val KEY_DEFAULT_REPEAT_MODE = stringPreferencesKey("default_repeat_mode")
    }
}
