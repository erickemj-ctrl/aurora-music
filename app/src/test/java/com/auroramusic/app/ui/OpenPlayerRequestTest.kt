package com.auroramusic.app.ui

import androidx.lifecycle.SavedStateHandle
import com.auroramusic.app.data.theme.InMemoryPreferencesDataStore
import com.auroramusic.app.data.theme.ThemePreferencesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * P3.6-C3: máquina de solicitudes de apertura desde widget en el VM:
 * registro único persistido en `SavedStateHandle`, cierre idempotente por
 * id y restauración simulada con el mismo handle (muerte de proceso).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class OpenPlayerRequestTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        kotlinx.coroutines.Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        kotlinx.coroutines.Dispatchers.resetMain()
    }

    private fun viewModel(handle: SavedStateHandle = SavedStateHandle()) =
        AuroraAppViewModel(
            ThemePreferencesRepository(InMemoryPreferencesDataStore()),
            handle,
        )

    @Test
    fun `sin solicitud el estado es nulo`() = runTest(testDispatcher) {
        assertNull(viewModel().openPlayerRequest.first())
    }

    @Test
    fun `registrar crea una pendiente con id unico`() = runTest(testDispatcher) {
        val vm = viewModel()
        val id1 = vm.registerOpenPlayerRequest()
        val current = vm.openPlayerRequest.first()
        assertEquals(id1, current?.id)
        assertEquals(OpenPlayerRequestStatus.PENDING, current?.status)
        val id2 = vm.registerOpenPlayerRequest()
        assertNotEquals(id1, id2)
        assertEquals(id2, vm.openPlayerRequest.first()?.id)
    }

    @Test
    fun `cerrar solo afecta a la solicitud vigente`() = runTest(testDispatcher) {
        val vm = viewModel()
        val id = vm.registerOpenPlayerRequest()
        vm.closeOpenPlayerRequest("id-ajeno", OpenPlayerRequestStatus.CONSUMED)
        assertEquals(OpenPlayerRequestStatus.PENDING, vm.openPlayerRequest.first()?.status)
        vm.closeOpenPlayerRequest(id, OpenPlayerRequestStatus.DISMISSED_NO_QUEUE)
        assertEquals(
            OpenPlayerRequestStatus.DISMISSED_NO_QUEUE,
            vm.openPlayerRequest.first()?.status,
        )
        // Segundo cierre sobre la misma id: no-op (ya no está PENDING).
        vm.closeOpenPlayerRequest(id, OpenPlayerRequestStatus.CONSUMED)
        assertEquals(
            OpenPlayerRequestStatus.DISMISSED_NO_QUEUE,
            vm.openPlayerRequest.first()?.status,
        )
    }

    @Test
    fun `la solicitud sobrevive a una nueva instancia con el mismo handle`() = runTest(testDispatcher) {
        val handle = SavedStateHandle()
        val first = viewModel(handle)
        val id = first.registerOpenPlayerRequest()
        // Muerte de proceso simulada: nuevo VM leyendo el mismo estado guardado.
        val restored = viewModel(handle)
        val request = restored.openPlayerRequest.first()
        assertEquals(id, request?.id)
        assertEquals(OpenPlayerRequestStatus.PENDING, request?.status)
        assertTrue(request != null)
    }
}
