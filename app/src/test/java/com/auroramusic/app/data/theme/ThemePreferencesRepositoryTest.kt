package com.auroramusic.app.data.theme

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.preferencesOf
import com.auroramusic.app.domain.theme.ThemeMode
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas de persistencia de la preferencia de tema (FASE 3B, paso I).
 *
 * Usa un fichero temporal real con `PreferenceDataStoreFactory`, de modo que
 * se verifica la ESCRITURA y la RECUPERACIÓN en disco — no solo estado en
 * memoria. "Reabrir" la aplicación se simula cancelando el primer alcance
 * (libera el fichero) y creando un DataStore nuevo sobre el mismo archivo.
 *
 * LÍMITE DEL ENTORNO (verificado el 2026-12-06, no es un defecto del proyecto):
 * en **Windows**, DataStore escribe con `Files.move(..., ATOMIC_MOVE)`
 * (`FileMoves.android.kt`), que **no reemplaza un destino ya existente** en
 * la JVM de Windows. Por eso cada prueba hace UNA sola escritura por archivo.
 * En el dispositivo real (Linux/ext4) `rename()` sí sustituye el archivo, así
 * que el guardado múltiple normal de la app no se ve afectado.
 */
class ThemePreferencesRepositoryTest {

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
        File.createTempFile("aurora_theme_test", ".preferences_pb").also { tempFiles += it }

    private fun newScope(): CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun newRepository(scope: CoroutineScope, file: File): ThemePreferencesRepository =
        ThemePreferencesRepository(
            PreferenceDataStoreFactory.create(scope = scope, produceFile = { file }),
        )

    /** Escribe una vez, cancela el alcance y "reabre" el almacén sobre el mismo fichero. */
    private suspend fun writeAndReopen(file: File, mode: ThemeMode): ThemePreferencesRepository {
        val writeScope = newScope()
        newRepository(writeScope, file).setThemeMode(mode)
        writeScope.cancel()
        delay(300) // espera a que se libere el fichero
        return newRepository(newScope(), file)
    }

    @Test
    fun `sin preferencia guardada devuelve el tema por defecto DARK`() {
        runBlocking {
            val repository = newRepository(newScope(), tempFiles.first())

            assertEquals(ThemeMode.DARK, repository.themeMode.first())
        }
    }

    @Test
    fun `la preferencia guardada sobrevive a la reapertura del almacenamiento`() {
        runBlocking {
            val file = tempFiles.first()
            val reopened = writeAndReopen(file, ThemeMode.AMOLED)

            assertEquals(ThemeMode.AMOLED, reopened.themeMode.first())
        }
    }

    @Test
    fun `cada tema disponible se persiste y se recupera desde disco`() {
        runBlocking {
            // P3.7-C23: solo los cinco curados son escribibles (AMBIENT/FLAT
            // y archivados se rechazan; ver pruebas R01 más abajo).
            ThemeMode.WIDGET_SELECTOR_MODES.forEach { mode ->
                val file = newTempFile().also { it.delete() }
                val reopened = writeAndReopen(file, mode)

                assertEquals(mode, reopened.themeMode.first())
                delay(100)
            }
        }
    }

    @Test
    fun `el unico Premium curado se persiste y los archivados se rechazan`() {
        runBlocking {
            // P3.7-C23: de los Premium solo Aurora Luxe sigue en el selector.
            val file = newTempFile().also { it.delete() }
            val reopened = writeAndReopen(file, ThemeMode.AURORA_LUXE)
            assertEquals(ThemeMode.AURORA_LUXE, reopened.themeMode.first())

            listOf(
                ThemeMode.POLAR_PULSE,
                ThemeMode.BOREAL_HARMONY,
                ThemeMode.SOLAR_VEIL,
            ).forEach { archived ->
                assertThrows(IllegalArgumentException::class.java) {
                    runBlocking { reopened.setThemeMode(archived) }
                }
            }
            delay(100)
        }
    }

    @Test
    fun `un valor archivado ya guardado se lee migrado sin reescribir el almacen`() {
        runBlocking {
            val fake = InMemoryPreferencesDataStore(
                preferencesOf(
                    ThemePreferencesRepository.KEY_THEME_MODE to
                        ThemeMode.ARCTIC_SILVER.storageValue,
                ),
            )
            val repository = ThemePreferencesRepository(fake)

            // Efectivo: su curated más cercano (LIGHT)…
            assertEquals(ThemeMode.LIGHT, repository.themeMode.first())
            // …pero el valor crudo guardado no se toca.
            assertEquals(
                ThemeMode.ARCTIC_SILVER.storageValue,
                fake.snapshot()[ThemePreferencesRepository.KEY_THEME_MODE],
            )
        }
    }

    @Test
    fun `lee el valor recien escrito en la misma instancia`() {
        runBlocking {
            val repository = newRepository(newScope(), tempFiles.first())

            repository.setThemeMode(ThemeMode.LIGHT)

            assertEquals(ThemeMode.LIGHT, repository.themeMode.first())
        }
    }

    // ── P2.6 R01: rechazo de modos internos en el repositorio ──

    @Test
    fun `AMBIENT FLAT y archivados son rechazados sin escribir`() {
        val file = tempFiles.first()
        val repository = newRepository(newScope(), file)
        runBlocking {
            repository.setThemeMode(ThemeMode.LIGHT)
        }
        // Una escritura real por fichero en Windows: el rechazo no escribe,
        // así que el valor previo debe seguir intacto tras los intentos.
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.setThemeMode(ThemeMode.AMBIENT) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.setThemeMode(ThemeMode.FLAT) }
        }
        // P3.7-C23: los archivados tampoco se escriben ya.
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.setThemeMode(ThemeMode.ARCTIC_SILVER) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.setThemeMode(ThemeMode.COSMIC_PULSE) }
        }
        runBlocking {
            assertEquals(ThemeMode.LIGHT, repository.themeMode.first())
        }
    }

    // ── P2.6 R02/R03: ambient_enabled en fichero real ──

    @Test
    fun `ambient ausente devuelve true sin escritura anticipada`() {
        val file = tempFiles.first()
        val scope = newScope()
        val dataStore = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
        val repository = ThemePreferencesRepository(dataStore)
        runBlocking {
            assertEquals(true, repository.ambientEnabled.first { it != null })
            // Leer el defecto no crea la clave en disco.
            assertNull(dataStore.data.first()[ThemePreferencesRepository.KEY_AMBIENT_ENABLED])
        }
        scope.cancel()
    }

    @Test
    fun `ambient_enabled false persiste y se recupera tras reabrir`() {
        val file = tempFiles.first()
        val writeScope = newScope()
        runBlocking {
            newRepository(writeScope, file).setAmbientEnabled(false)
        }
        writeScope.cancel()
        runBlocking {
            delay(300)
            val reopened = newRepository(newScope(), file)
            assertEquals(false, reopened.ambientEnabled.first { it != null })
            // Y el tema histórico no fue tocado (ausente ⇒ DARK).
            assertEquals(ThemeMode.DARK, reopened.themeMode.first())
        }
    }

    // ── P2.6 R03/R04: aislamiento por clave y concurrencia (fake en memoria) ──

    @Test
    fun `cambiar el ambiente no modifica theme_mode en ningun snapshot`() {
        runBlocking {
            val fake = InMemoryPreferencesDataStore()
            val repository = ThemePreferencesRepository(fake)
            repository.setThemeMode(ThemeMode.LIGHT)

            repository.setAmbientEnabled(false)
            assertEquals(
                ThemeMode.LIGHT.storageValue,
                fake.snapshot()[ThemePreferencesRepository.KEY_THEME_MODE],
            )
            assertEquals(false, fake.snapshot()[ThemePreferencesRepository.KEY_AMBIENT_ENABLED])

            repository.setAmbientEnabled(true)
            assertEquals(
                ThemeMode.LIGHT.storageValue,
                fake.snapshot()[ThemePreferencesRepository.KEY_THEME_MODE],
            )

            // Cambios rápidos consecutivos: el último commit es el estado.
            repository.setAmbientEnabled(false)
            repository.setAmbientEnabled(true)
            repository.setAmbientEnabled(false)
            assertEquals(false, fake.snapshot()[ThemePreferencesRepository.KEY_AMBIENT_ENABLED])
            withTimeout(5_000) {
                assertEquals(false, repository.ambientEnabled.first { it == false })
            }
        }
    }

    @Test
    fun `cambiar el tema de widgets no modifica ambient_enabled`() {
        runBlocking {
            val fake = InMemoryPreferencesDataStore()
            val repository = ThemePreferencesRepository(fake)
            repository.setAmbientEnabled(false)

            repository.setThemeMode(ThemeMode.AURORA_LUXE)

            assertEquals(false, fake.snapshot()[ThemePreferencesRepository.KEY_AMBIENT_ENABLED])
            assertEquals(
                ThemeMode.AURORA_LUXE.storageValue,
                fake.snapshot()[ThemePreferencesRepository.KEY_THEME_MODE],
            )
            withTimeout(5_000) {
                assertEquals(false, repository.ambientEnabled.first { it == false })
            }
        }
    }

    @Test
    fun `ambas preferencias se recuperan de forma independiente al recrear`() {
        runBlocking {
            val fake = InMemoryPreferencesDataStore()
            val first = ThemePreferencesRepository(fake)
            first.setThemeMode(ThemeMode.AURORA_LUXE)
            first.setAmbientEnabled(false)

            val recreated = ThemePreferencesRepository(fake)
            assertEquals(ThemeMode.AURORA_LUXE, recreated.themeMode.first())
            withTimeout(5_000) {
                assertEquals(false, recreated.ambientEnabled.first { it == false })
            }
        }
    }

    @Test
    fun `escrituras concurrentes del ambiente no pierden coherencia`() {
        runBlocking {
            val fake = InMemoryPreferencesDataStore()
            val repository = ThemePreferencesRepository(fake)
            repository.setThemeMode(ThemeMode.DARK)

            // Lanzamientos realmente concurrentes sobre IO: el orden final
            // entre emisiones simultáneas no está garantizado; el invariante
            // verificable es coherencia estado↔almacén sin excepciones ni
            // pérdida de la clave de tema.
            val writes = (0 until 20).map { index ->
                async(Dispatchers.IO) { repository.setAmbientEnabled(index % 2 == 0) }
            }
            writes.awaitAll()

            val stored = fake.snapshot()[ThemePreferencesRepository.KEY_AMBIENT_ENABLED]
            assertTrue(stored != null)
            withTimeout(5_000) {
                assertEquals(stored, repository.ambientEnabled.first { it == stored })
            }
            assertEquals(
                ThemeMode.DARK.storageValue,
                fake.snapshot()[ThemePreferencesRepository.KEY_THEME_MODE],
            )
        }
    }
}
