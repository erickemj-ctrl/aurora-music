package com.auroramusic.app.data.theme

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Fake en memoria de [DataStore] para pruebas P2.6 (R01–R03).
 *
 * Permite múltiples escrituras secuenciales y comparación de snapshots
 * clave a clave, algo que el DataStore real de fichero no admite en JVM
 * sobre Windows (limitación `ATOMIC_MOVE` documentada en
 * [ThemePreferencesRepositoryTest]). Los `updateData` se serializan con
 * [Mutex], como hace el DataStore real.
 */
internal class InMemoryPreferencesDataStore(
    initial: Preferences = emptyPreferences(),
) : DataStore<Preferences> {

    private val mutex = Mutex()
    private val state = MutableStateFlow(initial)

    override val data: Flow<Preferences> = state

    override suspend fun updateData(
        transform: suspend (t: Preferences) -> Preferences,
    ): Preferences = mutex.withLock {
        val updated = transform(state.value)
        state.value = updated
        updated
    }

    /** Snapshot síncrono actual (para aserciones de aislamiento por clave). */
    fun snapshot(): Preferences = state.value
}
