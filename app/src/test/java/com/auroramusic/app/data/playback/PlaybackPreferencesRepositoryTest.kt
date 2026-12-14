package com.auroramusic.app.data.playback

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.auroramusic.app.data.theme.ThemePreferencesRepository
import com.auroramusic.app.domain.theme.ThemeMode
import com.auroramusic.app.player.RepeatMode
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * Pruebas de persistencia de las preferencias de reproducción (FASE 6-2.3.1):
 * claves nuevas e independientes sobre el DataStore único `aurora_settings`,
 * con predeterminados seguros y degradación de valores inválidos.
 *
 * Usa ficheros temporales reales con `PreferenceDataStoreFactory` y el patrón
 * «escribir → cancelar alcance → reabrir» de `ThemePreferencesRepositoryTest`
 * (en el Temp de Windows, una segunda escritura sobre la misma instancia
 * falla en el rename atómico; en el dispositivo real no ocurre y las
 * escrituras del usuario están espaciadas).
 */
class PlaybackPreferencesRepositoryTest {

    private val tempFiles = mutableListOf<File>()

    @Before
    fun setUp() {
        // Se crea y elimina: DataStore debe poder crear el archivo por sí solo.
        newTempFile().delete()
    }

    @After
    fun tearDown() {
        tempFiles.forEach { it.delete() }
    }

    private fun newTempFile(): File =
        File.createTempFile("aurora_playback_test", ".preferences_pb").also { tempFiles += it }

    private fun newScope(): CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun newRepository(scope: CoroutineScope, file: File): PlaybackPreferencesRepository =
        PlaybackPreferencesRepository(
            PreferenceDataStoreFactory.create(scope = scope, produceFile = { file }),
        )

    /** Escribe una vez, cancela el alcance y «reabre» sobre el mismo fichero. */
    private suspend fun writeAndReopen(
        file: File,
        write: suspend (PlaybackPreferencesRepository) -> Unit,
    ): PlaybackPreferencesRepository {
        val writeScope = newScope()
        write(newRepository(writeScope, file))
        writeScope.cancel()
        delay(300) // espera a que se libere el fichero
        return newRepository(newScope(), file)
    }

    /** Escribe una vez y libera el fichero (sin dejar instancias vivas). */
    private suspend fun writeOnly(
        file: File,
        write: suspend (PlaybackPreferencesRepository) -> Unit,
    ) {
        val writeScope = newScope()
        write(newRepository(writeScope, file))
        writeScope.cancel()
        delay(300)
    }

    @Test
    fun `shuffle ausente devuelve el predeterminado desactivado`() = runBlocking {
        val repository = newRepository(newScope(), tempFiles.first())
        assertEquals(false, repository.defaultShuffleEnabled.first())
    }

    @Test
    fun `repeat ausente devuelve el predeterminado off`() = runBlocking {
        val repository = newRepository(newScope(), tempFiles.first())
        assertEquals(RepeatMode.OFF, repository.defaultRepeatMode.first())
    }

    @Test
    fun `shuffle true se persiste y se recupera`() = runBlocking {
        val reopened = writeAndReopen(tempFiles.first()) { it.setDefaultShuffleEnabled(true) }
        assertEquals(true, reopened.defaultShuffleEnabled.first { it })
    }

    @Test
    fun `repeat one se persiste y se recupera`() = runBlocking {
        val reopened = writeAndReopen(tempFiles.first()) { it.setDefaultRepeatMode(RepeatMode.ONE) }
        assertEquals(RepeatMode.ONE, reopened.defaultRepeatMode.first { it == RepeatMode.ONE })
    }

    @Test
    fun `repeat all se persiste y se recupera`() = runBlocking {
        val reopened = writeAndReopen(tempFiles.first()) { it.setDefaultRepeatMode(RepeatMode.ALL) }
        assertEquals(RepeatMode.ALL, reopened.defaultRepeatMode.first { it == RepeatMode.ALL })
    }

    @Test
    fun `un repeat desconocido degrada a off`() = runBlocking {
        val file = tempFiles.first()
        val scope = newScope()
        val store = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
        store.edit { it[PlaybackPreferencesRepository.KEY_DEFAULT_REPEAT_MODE] = "desconocido" }
        scope.cancel()
        delay(300)

        val reopened = newRepository(newScope(), file)
        assertEquals(RepeatMode.OFF, reopened.defaultRepeatMode.first { it == RepeatMode.OFF })
    }

    @Test
    fun `theme_mode no altera las preferencias de reproduccion`() = runBlocking {
        val file = tempFiles.first()
        val scope = newScope()
        val store = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
        store.edit { it[ThemePreferencesRepository.KEY_THEME_MODE] = "light" }
        scope.cancel()
        delay(300)

        // Las claves de reproducción siguen ausentes → predeterminados seguros.
        val repository = newRepository(newScope(), file)
        assertEquals(false, repository.defaultShuffleEnabled.first())
        assertEquals(RepeatMode.OFF, repository.defaultRepeatMode.first())
    }

    @Test
    fun `las preferencias de reproduccion no alteran theme_mode`() = runBlocking {
        val file = tempFiles.first()
        writeAndReopen(file) { it.setDefaultShuffleEnabled(true) }

        // La clave de tema sigue ausente → degrada a DARK (predeterminado).
        val themeRepository = ThemePreferencesRepository(
            PreferenceDataStoreFactory.create(scope = newScope(), produceFile = { file }),
        )
        assertEquals(ThemeMode.DARK, themeRepository.themeMode.first())
    }
}
