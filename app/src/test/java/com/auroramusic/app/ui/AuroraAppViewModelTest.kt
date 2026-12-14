package com.auroramusic.app.ui

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import com.auroramusic.app.data.theme.InMemoryPreferencesDataStore
import com.auroramusic.app.data.theme.ThemePreferencesRepository
import com.auroramusic.app.domain.theme.ThemeMode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/**
 * P2.6/P2.6-B-C1: contrato del ViewModel raíz — derivación AMBIENT/FLAT,
 * guardas y, sobre todo, la corrección D1 (última intención).
 *
 * Las pruebas T1–T6 son deterministas: un fake con puerta bloquea la
 * primera escritura en un [CompletableDeferred] (sin `delay` ni sleeps),
 * el dispatcher de test controla al consumidor del VM paso a paso y cada
 * fase se verifica antes de liberar la siguiente. La migración de la
 * antigua prueba «sin escritura con el valor ya vigente» a T4 es
 * intencional: sin guarda contra lo persistido, una solicitud redundante
 * sí escribe (inocuo) — el contrato que manda es no perder intenciones.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AuroraAppViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModelWith(
        initial: Preferences = emptyPreferences(),
    ): Pair<AuroraAppViewModel, InMemoryPreferencesDataStore> {
        val fake = InMemoryPreferencesDataStore(initial)
        return AuroraAppViewModel(ThemePreferencesRepository(fake)) to fake
    }

    // ── Derivación y guardas (sin lanzar coroutines del VM) ──

    @Test
    fun `sin ambient_enabled deriva AMBIENT`() = runBlocking {
        val (viewModel, _) = viewModelWith()
        assertEquals(ThemeMode.AMBIENT, viewModel.themeMode.first())
    }

    @Test
    fun `con ambient_enabled false la primera emision es FLAT y nunca AMBIENT`() = runBlocking {
        val initial = preferencesOf(
            ThemePreferencesRepository.KEY_AMBIENT_ENABLED to false,
        )
        val (viewModel, _) = viewModelWith(initial)
        assertEquals(ThemeMode.FLAT, viewModel.themeMode.first())
    }

    @Test
    fun `storedThemeMode refleja el tema guardado migrado al curated`() = runBlocking {
        // P3.7-C23: Arctic Silver archivado se lee como su curated LIGHT.
        val initial = preferencesOf(
            ThemePreferencesRepository.KEY_THEME_MODE to ThemeMode.ARCTIC_SILVER.storageValue,
        )
        val (viewModel, _) = viewModelWith(initial)
        assertEquals(ThemeMode.LIGHT, viewModel.storedThemeMode.first())
    }

    @Test
    fun `setThemeMode ignora AMBIENT y FLAT sin escribir ni cambiar lo publicado`() = runBlocking {
        val initial = preferencesOf(
            ThemePreferencesRepository.KEY_THEME_MODE to ThemeMode.SOLAR_VEIL.storageValue,
            ThemePreferencesRepository.KEY_AMBIENT_ENABLED to false,
        )
        val (viewModel, fake) = viewModelWith(initial)
        assertEquals(ThemeMode.FLAT, viewModel.themeMode.first())

        viewModel.setThemeMode(ThemeMode.AMBIENT)
        viewModel.setThemeMode(ThemeMode.FLAT)
        // P3.7-C23: un archivado tampoco se escribe desde el ViewModel.
        viewModel.setThemeMode(ThemeMode.COSMIC_PULSE)

        // El valor crudo guardado no se reescribe (Solar Veil sigue en disco)…
        assertEquals(
            ThemeMode.SOLAR_VEIL.storageValue,
            fake.snapshot()[ThemePreferencesRepository.KEY_THEME_MODE],
        )
        assertEquals(false, fake.snapshot()[ThemePreferencesRepository.KEY_AMBIENT_ENABLED])
        // …pero el efectivo es su curated migrado (Aurora Luxe).
        assertEquals(ThemeMode.AURORA_LUXE, viewModel.storedThemeMode.first())
        assertEquals(ThemeMode.FLAT, viewModel.themeMode.first())
    }

    // ── Secuencia D1 con escritura bloqueada ──

    /**
     * Ejecuta el patrón del defecto: primera solicitud consumida y bloqueada
     * en la puerta, segunda solicitud enviada mientras tanto, liberación.
     * Termina cuando la segunda escritura está aplicada.
     */
    private suspend fun TestScope.runBlockedDoubleToggle(
        viewModel: AuroraAppViewModel,
        fake: GatedPreferencesDataStore,
        first: Boolean,
        second: Boolean,
    ) {
        viewModel.setAmbientEnabled(first)
        advanceUntilIdle()
        fake.firstWriteEntered.await()
        // La escritura sigue bloqueada y nada se ha aplicado todavía;
        // la segunda intención entra ahora en el canal conflated.
        viewModel.setAmbientEnabled(second)
        fake.openGate()
        fake.appliedCount.first { it >= 2 }
        advanceUntilIdle()
    }

    @Test
    fun `T1 false a true a false con escritura bloqueada termina en false`() =
        runTest(testDispatcher) {
            val fake = GatedPreferencesDataStore(
                preferencesOf(
                    ThemePreferencesRepository.KEY_AMBIENT_ENABLED to false,
                    ThemePreferencesRepository.KEY_THEME_MODE to ThemeMode.ARCTIC_SILVER.storageValue,
                ),
            )
            val viewModel = AuroraAppViewModel(ThemePreferencesRepository(fake))
            assertEquals(ThemeMode.FLAT, viewModel.themeMode.first())

            viewModel.setAmbientEnabled(true)
            advanceUntilIdle()
            fake.firstWriteEntered.await()
            // Bloqueada a mitad: persistido sigue false.
            assertEquals(false, fake.snapshot()[ThemePreferencesRepository.KEY_AMBIENT_ENABLED])

            // La intención que la guarda antigua descartaba (D1):
            viewModel.setAmbientEnabled(false)
            fake.openGate()
            fake.appliedCount.first { it >= 2 }
            advanceUntilIdle()

            assertEquals(listOf(true, false), fake.appliedAmbientValues())
            assertEquals(false, fake.snapshot()[ThemePreferencesRepository.KEY_AMBIENT_ENABLED])
            assertEquals(false, viewModel.ambientEnabled.first { it == false })
            // first{} con predicado: espera la emisión derivada (el colector
            // IO del repo puede publicar tras el latch del fake).
            assertEquals(ThemeMode.FLAT, viewModel.themeMode.first { it == ThemeMode.FLAT })
        }

    @Test
    fun `T2 true a false a true con escritura bloqueada termina en true`() =
        runTest(testDispatcher) {
            val fake = GatedPreferencesDataStore(
                preferencesOf(
                    ThemePreferencesRepository.KEY_AMBIENT_ENABLED to true,
                ),
            )
            val viewModel = AuroraAppViewModel(ThemePreferencesRepository(fake))
            assertEquals(ThemeMode.AMBIENT, viewModel.themeMode.first())

            viewModel.setAmbientEnabled(false)
            advanceUntilIdle()
            fake.firstWriteEntered.await()
            assertEquals(true, fake.snapshot()[ThemePreferencesRepository.KEY_AMBIENT_ENABLED])

            viewModel.setAmbientEnabled(true)
            fake.openGate()
            fake.appliedCount.first { it >= 2 }
            advanceUntilIdle()

            assertEquals(listOf(false, true), fake.appliedAmbientValues())
            assertEquals(true, fake.snapshot()[ThemePreferencesRepository.KEY_AMBIENT_ENABLED])
            assertEquals(ThemeMode.AMBIENT, viewModel.themeMode.first { it == ThemeMode.AMBIENT })
        }

    @Test
    fun `T3 cinco solicitudes alternadas con escritura bloqueada`() =
        runTest(testDispatcher) {
            val fake = GatedPreferencesDataStore(
                preferencesOf(
                    ThemePreferencesRepository.KEY_AMBIENT_ENABLED to false,
                ),
            )
            val viewModel = AuroraAppViewModel(ThemePreferencesRepository(fake))
            assertEquals(ThemeMode.FLAT, viewModel.themeMode.first())

            // 1ª true: consumida y bloqueada en la puerta.
            viewModel.setAmbientEnabled(true)
            advanceUntilIdle()
            fake.firstWriteEntered.await()
            // 2ª–5ª (false, true, false, true): conflan en el slot; manda la 5ª.
            viewModel.setAmbientEnabled(false)
            viewModel.setAmbientEnabled(true)
            viewModel.setAmbientEnabled(false)
            viewModel.setAmbientEnabled(true)
            assertEquals(false, fake.snapshot()[ThemePreferencesRepository.KEY_AMBIENT_ENABLED])

            fake.openGate()
            fake.appliedCount.first { it >= 2 }
            advanceUntilIdle()

            // Solo dos escrituras: la bloqueada (true) y la última pendiente (true).
            assertEquals(listOf(true, true), fake.appliedAmbientValues())
            assertEquals(true, fake.snapshot()[ThemePreferencesRepository.KEY_AMBIENT_ENABLED])
            assertEquals(ThemeMode.AMBIENT, viewModel.themeMode.first { it == ThemeMode.AMBIENT })
        }

    @Test
    fun `T4 solicitud redundante sin pendiente escribe el mismo valor sin perderlo`() =
        runTest(testDispatcher) {
            val fake = GatedPreferencesDataStore(emptyPreferences())
            val viewModel = AuroraAppViewModel(ThemePreferencesRepository(fake))
            assertEquals(ThemeMode.AMBIENT, viewModel.themeMode.first())
            assertNull(fake.snapshot()[ThemePreferencesRepository.KEY_AMBIENT_ENABLED])

            // Sin guarda: la solicitud redundante llega y se persiste (inocuo).
            viewModel.setAmbientEnabled(true)
            advanceUntilIdle()
            fake.firstWriteEntered.await()
            fake.openGate()
            fake.appliedCount.first { it >= 1 }
            advanceUntilIdle()

            assertEquals(listOf(true), fake.appliedAmbientValues())
            assertEquals(true, fake.snapshot()[ThemePreferencesRepository.KEY_AMBIENT_ENABLED])
            assertEquals(ThemeMode.AMBIENT, viewModel.themeMode.first { it == ThemeMode.AMBIENT })
        }

    @Test
    fun `T5 durante los toggles theme_mode y storedThemeMode no cambian`() =
        runTest(testDispatcher) {
            val fake = GatedPreferencesDataStore(
                preferencesOf(
                    ThemePreferencesRepository.KEY_AMBIENT_ENABLED to false,
                    ThemePreferencesRepository.KEY_THEME_MODE to ThemeMode.SOLAR_VEIL.storageValue,
                ),
            )
            val viewModel = AuroraAppViewModel(ThemePreferencesRepository(fake))
            assertEquals(ThemeMode.AURORA_LUXE, viewModel.storedThemeMode.first()) // P3.7-C23: efectivo curado (crudo intacto)

            runBlockedDoubleToggle(viewModel, fake, first = true, second = false)

            assertEquals(
                ThemeMode.SOLAR_VEIL.storageValue,
                fake.snapshot()[ThemePreferencesRepository.KEY_THEME_MODE],
            )
            assertEquals(ThemeMode.AURORA_LUXE, viewModel.storedThemeMode.first()) // P3.7-C23: efectivo curado (crudo intacto)
            // Y los internos siguen rechazados por el setter de temas:
            viewModel.setThemeMode(ThemeMode.AMBIENT)
            viewModel.setThemeMode(ThemeMode.FLAT)
            assertEquals(
                ThemeMode.SOLAR_VEIL.storageValue,
                fake.snapshot()[ThemePreferencesRepository.KEY_THEME_MODE],
            )
        }

    @Test
    fun `T6 tras la secuencia el consumidor sigue procesando solicitudes`() =
        runTest(testDispatcher) {
            val fake = GatedPreferencesDataStore(
                preferencesOf(
                    ThemePreferencesRepository.KEY_AMBIENT_ENABLED to false,
                ),
            )
            val viewModel = AuroraAppViewModel(ThemePreferencesRepository(fake))
            assertEquals(ThemeMode.FLAT, viewModel.themeMode.first())

            runBlockedDoubleToggle(viewModel, fake, first = true, second = false)
            assertEquals(false, fake.snapshot()[ThemePreferencesRepository.KEY_AMBIENT_ENABLED])

            // Tercera solicitud posterior (ya sin puerta): debe procesarse.
            viewModel.setAmbientEnabled(true)
            fake.appliedCount.first { it >= 3 }
            advanceUntilIdle()

            assertEquals(listOf(true, false, true), fake.appliedAmbientValues())
            assertEquals(true, fake.snapshot()[ThemePreferencesRepository.KEY_AMBIENT_ENABLED])
            assertEquals(ThemeMode.AMBIENT, viewModel.themeMode.first { it == ThemeMode.AMBIENT })
            // Y una cuarta, para descartar un consumidor que murió tras la 2ª:
            viewModel.setAmbientEnabled(false)
            fake.appliedCount.first { it >= 4 }
            advanceUntilIdle()
            assertEquals(false, fake.snapshot()[ThemePreferencesRepository.KEY_AMBIENT_ENABLED])
            assertEquals(ThemeMode.FLAT, viewModel.themeMode.first { it == ThemeMode.FLAT })
        }

    // ── P3.6-C3-H (diagnóstico R-21): recreación del ViewModel ────────────

    @Test
    fun `H1 una segunda instancia de ViewModel emite el tema sin pasar por nulo`() =
        runTest(testDispatcher) {
            // Simula la recreación por rotación: el repositorio (singleton de
            // proceso) ya resolvió AMBIENT; un VM nuevo observa el mismo
            // StateFlow y debe recibir el modo en su primera emisión (el gate
            // visual de MainActivity no debería quedar esperando).
            val (first, fake) = viewModelWith()
            assertEquals(ThemeMode.AMBIENT, first.themeMode.first())
            val recreated = AuroraAppViewModel(ThemePreferencesRepository(fake))
            assertEquals(ThemeMode.AMBIENT, recreated.themeMode.first())
            assertEquals(true, recreated.ambientEnabled.first())
        }

    @Test
    fun `H3 la semilla sincrona refleja el modo ya resuelto por el repo`() =
        runTest(testDispatcher) {
            // Proceso vivo ya resuelto (AMBIENT): la RECREACIÓN comparte el
            // repositorio singleton, cuyo StateFlow ya tiene valor — la
            // semilla debe ser AMBIENT de inmediato, sin esperar al flow.
            val fake = InMemoryPreferencesDataStore()
            val repo = ThemePreferencesRepository(fake)
            val first = AuroraAppViewModel(repo)
            assertEquals(ThemeMode.AMBIENT, first.themeMode.first())
            val recreated = AuroraAppViewModel(repo)
            assertEquals(ThemeMode.AMBIENT, recreated.currentThemeMode())

            // Con FLAT persistido, la semilla es FLAT (nunca el modo contrario).
            val flatRepo = ThemePreferencesRepository(
                InMemoryPreferencesDataStore(
                    preferencesOf(
                        ThemePreferencesRepository.KEY_AMBIENT_ENABLED to false,
                    ),
                ),
            )
            val flat = AuroraAppViewModel(flatRepo)
            assertEquals(ThemeMode.FLAT, flat.themeMode.first())
            assertEquals(ThemeMode.FLAT, flat.currentThemeMode())
        }

    @Test
    fun `H2 la solicitud OPEN_PLAYER restaurada sigue pendiente tras recrear`() =
        runTest(testDispatcher) {
            val handle = androidx.lifecycle.SavedStateHandle()
            val first = AuroraAppViewModel(
                ThemePreferencesRepository(InMemoryPreferencesDataStore()),
                handle,
            )
            val id = first.registerOpenPlayerRequest()
            // Recreación: nuevo VM con el mismo estado guardado (proceso vivo).
            val recreated = AuroraAppViewModel(
                ThemePreferencesRepository(InMemoryPreferencesDataStore()),
                handle,
            )
            val restored = recreated.openPlayerRequest.first()
            assertEquals(id, restored?.id)
            assertEquals(OpenPlayerRequestStatus.PENDING, restored?.status)
        }
}

/**
 * DataStore fake con puerta determinista: la primera escritura se bloquea
 * en [releaseFirstWrite] tras señalar [firstWriteEntered]; las siguientes
 * pasan. Registra los valores de `ambient_enabled` aplicados en orden.
 * No altera `InMemoryPreferencesDataStore` (que sigue para el repo).
 */
private class GatedPreferencesDataStore(
    initial: Preferences,
) : DataStore<Preferences> {

    private val mutex = Mutex()
    private val state = MutableStateFlow(initial)
    private val applied = mutableListOf<Boolean?>()

    val firstWriteEntered = CompletableDeferred<Unit>()
    private val releaseFirstWrite = CompletableDeferred<Unit>()
    val appliedCount = MutableStateFlow(0)

    override val data: Flow<Preferences> = state

    override suspend fun updateData(
        transform: suspend (t: Preferences) -> Preferences,
    ): Preferences = mutex.withLock {
        if (applied.isEmpty()) {
            firstWriteEntered.complete(Unit)
            releaseFirstWrite.await()
        }
        val updated = transform(state.value)
        state.value = updated
        applied += updated[ThemePreferencesRepository.KEY_AMBIENT_ENABLED]
        appliedCount.value = applied.size
        updated
    }

    fun openGate() {
        releaseFirstWrite.complete(Unit)
    }

    fun snapshot(): Preferences = state.value

    fun appliedAmbientValues(): List<Boolean?> = applied.toList()
}
