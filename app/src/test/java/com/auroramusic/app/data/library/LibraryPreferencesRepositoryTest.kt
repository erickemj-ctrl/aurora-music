package com.auroramusic.app.data.library

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.auroramusic.app.data.playback.PlaybackPreferencesRepository
import com.auroramusic.app.data.theme.ThemePreferencesRepository
import com.auroramusic.app.domain.library.LibrarySortDirection
import com.auroramusic.app.domain.library.LibrarySortMode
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
 * Pruebas de persistencia de las preferencias de biblioteca (FASE 6-2.3.3):
 * claves `library_sort_mode`/`library_sort_direction` sobre el DataStore único
 * `aurora_settings`, independientes del tema y de la reproducción.
 *
 * Usa ficheros temporales reales con `PreferenceDataStoreFactory` y el patrón
 * «escribir → cancelar alcance → reabrir» del proyecto (en el Temp de Windows
 * una segunda escritura sobre la misma instancia falla en el rename atómico;
 * en el dispositivo real no ocurre).
 */
class LibraryPreferencesRepositoryTest {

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
        File.createTempFile("aurora_library_test", ".preferences_pb").also { tempFiles += it }

    private fun newScope(): CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun newRepository(scope: CoroutineScope, file: File): LibraryPreferencesRepository =
        LibraryPreferencesRepository(
            PreferenceDataStoreFactory.create(scope = scope, produceFile = { file }),
        )

    /** Escribe una vez, cancela el alcance y «reabre» sobre el mismo fichero. */
    private suspend fun writeAndReopen(
        file: File,
        write: suspend (LibraryPreferencesRepository) -> Unit,
    ): LibraryPreferencesRepository {
        val writeScope = newScope()
        write(newRepository(writeScope, file))
        writeScope.cancel()
        delay(300) // espera a que se libere el fichero
        return newRepository(newScope(), file)
    }

    // ── Valores predeterminados ──────────────────────────────────────────────

    @Test
    fun `criterio ausente devuelve el predeterminado title`() = runBlocking {
        val repository = newRepository(newScope(), tempFiles.first())
        assertEquals(LibrarySortMode.TITLE, repository.sortMode.first())
    }

    @Test
    fun `direccion ausente devuelve el predeterminado asc`() = runBlocking {
        val repository = newRepository(newScope(), tempFiles.first())
        assertEquals(LibrarySortDirection.ASC, repository.sortDirection.first())
    }

    // ── Persistencia por criterio ────────────────────────────────────────────

    @Test
    fun `title se persiste y se recupera`() = runBlocking {
        val reopened = writeAndReopen(tempFiles.first()) { it.setSortMode(LibrarySortMode.TITLE) }
        assertEquals(LibrarySortMode.TITLE, reopened.sortMode.first())
    }

    @Test
    fun `artist se persiste y se recupera sin alterar la direccion`() = runBlocking {
        val reopened = writeAndReopen(tempFiles.first()) { it.setSortMode(LibrarySortMode.ARTIST) }
        assertEquals(LibrarySortMode.ARTIST, reopened.sortMode.first { it == LibrarySortMode.ARTIST })
        // La otra clave permanece en su valor predeterminado.
        assertEquals(LibrarySortDirection.ASC, reopened.sortDirection.first())
    }

    @Test
    fun `album se persiste y se recupera`() = runBlocking {
        val reopened = writeAndReopen(tempFiles.first()) { it.setSortMode(LibrarySortMode.ALBUM) }
        assertEquals(LibrarySortMode.ALBUM, reopened.sortMode.first { it == LibrarySortMode.ALBUM })
    }

    @Test
    fun `duration se persiste y se recupera`() = runBlocking {
        val reopened = writeAndReopen(tempFiles.first()) { it.setSortMode(LibrarySortMode.DURATION) }
        assertEquals(LibrarySortMode.DURATION, reopened.sortMode.first { it == LibrarySortMode.DURATION })
    }

    @Test
    fun `date_added se persiste y se recupera`() = runBlocking {
        val reopened = writeAndReopen(tempFiles.first()) { it.setSortMode(LibrarySortMode.DATE_ADDED) }
        assertEquals(LibrarySortMode.DATE_ADDED, reopened.sortMode.first { it == LibrarySortMode.DATE_ADDED })
    }

    // ── Persistencia por dirección ───────────────────────────────────────────

    @Test
    fun `asc se persiste y se recupera`() = runBlocking {
        val reopened = writeAndReopen(tempFiles.first()) { it.setSortDirection(LibrarySortDirection.ASC) }
        assertEquals(LibrarySortDirection.ASC, reopened.sortDirection.first())
    }

    @Test
    fun `desc se persiste y se recupera sin alterar el criterio`() = runBlocking {
        val reopened = writeAndReopen(tempFiles.first()) { it.setSortDirection(LibrarySortDirection.DESC) }
        assertEquals(LibrarySortDirection.DESC, reopened.sortDirection.first { it == LibrarySortDirection.DESC })
        // La otra clave permanece en su valor predeterminado.
        assertEquals(LibrarySortMode.TITLE, reopened.sortMode.first())
    }

    // ── Valores inválidos ────────────────────────────────────────────────────

    @Test
    fun `un criterio desconocido degrada a title`() = runBlocking {
        val file = tempFiles.first()
        val scope = newScope()
        val store = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
        store.edit { it[LibraryPreferencesRepository.KEY_SORT_MODE] = "desconocido" }
        scope.cancel()
        delay(300)

        val reopened = newRepository(newScope(), file)
        assertEquals(LibrarySortMode.TITLE, reopened.sortMode.first())
    }

    @Test
    fun `una direccion desconocida degrada a asc`() = runBlocking {
        val file = tempFiles.first()
        val scope = newScope()
        val store = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
        store.edit { it[LibraryPreferencesRepository.KEY_SORT_DIRECTION] = "desconocido" }
        scope.cancel()
        delay(300)

        val reopened = newRepository(newScope(), file)
        assertEquals(LibrarySortDirection.ASC, reopened.sortDirection.first())
    }

    // ── Independencia entre preferencias ─────────────────────────────────────

    @Test
    fun `cambiar la ordenacion no altera theme_mode`() = runBlocking {
        val file = tempFiles.first()
        writeAndReopen(file) { it.setSortMode(LibrarySortMode.ARTIST) }

        val themeRepository = ThemePreferencesRepository(
            PreferenceDataStoreFactory.create(scope = newScope(), produceFile = { file }),
        )
        assertEquals(ThemeMode.DARK, themeRepository.themeMode.first())
    }

    @Test
    fun `cambiar la ordenacion no altera las preferencias de reproduccion`() = runBlocking {
        val file = tempFiles.first()
        writeAndReopen(file) { it.setSortMode(LibrarySortMode.ALBUM) }

        val playbackRepository = PlaybackPreferencesRepository(
            PreferenceDataStoreFactory.create(scope = newScope(), produceFile = { file }),
        )
        assertEquals(false, playbackRepository.defaultShuffleEnabled.first())
        assertEquals(RepeatMode.OFF, playbackRepository.defaultRepeatMode.first())
    }

    @Test
    fun `cambiar el tema no altera la ordenacion`() = runBlocking {
        val file = tempFiles.first()
        val scope = newScope()
        val store = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
        store.edit { it[ThemePreferencesRepository.KEY_THEME_MODE] = "light" }
        scope.cancel()
        delay(300)

        val reopened = newRepository(newScope(), file)
        assertEquals(LibrarySortMode.TITLE, reopened.sortMode.first())
        assertEquals(LibrarySortDirection.ASC, reopened.sortDirection.first())
    }

    @Test
    fun `cambiar las preferencias de reproduccion no altera la ordenacion`() = runBlocking {
        val file = tempFiles.first()
        val scope = newScope()
        val store = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
        store.edit { it[PlaybackPreferencesRepository.KEY_DEFAULT_SHUFFLE] = true }
        scope.cancel()
        delay(300)

        val reopened = newRepository(newScope(), file)
        assertEquals(LibrarySortMode.TITLE, reopened.sortMode.first())
        assertEquals(LibrarySortDirection.ASC, reopened.sortDirection.first())
    }

    @Test
    fun `ambas claves de ordenacion se guardan y recuperan juntas`() = runBlocking {
        val file = tempFiles.first()
        // Una única transacción de escritura con las dos claves (patrón
        // estable del proyecto): ambas deben coexistir en `aurora_settings`.
        val scope = newScope()
        val store = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
        store.edit {
            it[LibraryPreferencesRepository.KEY_SORT_MODE] = LibrarySortMode.DURATION.storageValue
            it[LibraryPreferencesRepository.KEY_SORT_DIRECTION] = LibrarySortDirection.DESC.storageValue
        }
        scope.cancel()
        delay(300)

        val reopened = newRepository(newScope(), file)
        assertEquals(LibrarySortMode.DURATION, reopened.sortMode.first { it == LibrarySortMode.DURATION })
        assertEquals(LibrarySortDirection.DESC, reopened.sortDirection.first { it == LibrarySortDirection.DESC })
    }
}
