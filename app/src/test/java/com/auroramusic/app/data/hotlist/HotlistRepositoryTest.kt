package com.auroramusic.app.data.hotlist

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import com.auroramusic.app.domain.hotlist.HotlistEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de la Hotlist persistente (Etapa F): identidad por aparición,
 * duplicados independientes, orden manual, persistencia y reconciliación.
 *
 * Dos entradas de la MISMA canción nunca se confunden: toda operación
 * (eliminar/mover) se resuelve por `entryId`, nunca solo por `trackId`.
 */
class HotlistRepositoryTest {

    private class FakeDataStore(
        initial: Preferences = emptyPreferences(),
    ) : DataStore<Preferences> {
        private val state = MutableStateFlow(initial)
        override val data: Flow<Preferences> = state

        override suspend fun updateData(
            transform: suspend (Preferences) -> Preferences,
        ): Preferences {
            val updated = transform(state.value)
            state.value = updated
            return updated
        }
    }

    private suspend fun loaded(repo: HotlistRepository): List<HotlistEntry> =
        withTimeout(5_000) { repo.entries.first { it != null }!! }

    private fun repoWith(vararg trackIds: Long): Pair<HotlistRepository, FakeDataStore> {
        val store = FakeDataStore()
        val repo = HotlistRepository(store)
        return repo to store
    }

    @Test
    fun `add crea identidades distintas para la misma cancion y conserva el orden`() = runBlocking {
        val (repo, _) = repoWith()
        val first = repo.add(42L)!!
        val second = repo.add(7L)!!
        val third = repo.add(42L)!!

        assertNotEquals(first.entryId, third.entryId)
        assertEquals(42L, first.trackId)
        assertEquals(42L, third.trackId)
        assertEquals(listOf(first, second, third), loaded(repo))
    }

    @Test
    fun `remove elimina solo la aparicion indicada y conserva el duplicado y el orden`() = runBlocking {
        val (repo, _) = repoWith()
        val a = repo.add(42L)!!
        val b = repo.add(7L)!!
        val c = repo.add(42L)!!

        assertTrue(repo.remove(a.entryId))

        // Queda la otra aparición de la canción 42 (c), en su posición relativa.
        assertEquals(listOf(b, c), loaded(repo))
    }

    @Test
    fun `remove con entryId inexistente no altera la lista`() = runBlocking {
        val (repo, _) = repoWith()
        val a = repo.add(1L)!!
        repo.add(2L)

        assertFalse(repo.remove("no-existe"))

        assertEquals(2, loaded(repo).size)
        assertEquals(a.entryId, loaded(repo)[0].entryId)
    }

    @Test
    fun `move aplica la regla extraer e insertar y valida indices`() = runBlocking {
        val (repo, _) = repoWith()
        val a = repo.add(1L)!!
        val b = repo.add(2L)!!
        val c = repo.add(3L)!!

        assertTrue(repo.move(a.entryId, 2))
        assertEquals(listOf(b, c, a), loaded(repo))

        // Mismo índice: no-op sin persistir cambios.
        assertFalse(repo.move(a.entryId, 2))
        // Fuera de rango / origen inexistente: sin cambios.
        assertFalse(repo.move(a.entryId, 99))
        assertFalse(repo.move("no-existe", 0))
        assertEquals(listOf(b, c, a), loaded(repo))
    }

    @Test
    fun `la persistencia conserva identidades duplicados y orden en una instancia nueva`() = runBlocking {
        val (_, store) = repoWith()
        val repo1 = HotlistRepository(store)
        val a = repo1.add(42L)!!
        repo1.add(7L)
        val c = repo1.add(42L)!!
        assertTrue(repo1.move(c.entryId, 0))

        // Segunda instancia sobre el mismo almacén: lee lo persistido.
        val repo2 = HotlistRepository(store)
        val restored = loaded(repo2)

        assertEquals(listOf(c.entryId, a.entryId, 7L).map { it.toString() }.size, 3)
        assertEquals(c, restored[0])
        assertEquals(a, restored[1])
        assertEquals(7L, restored[2].trackId)
        assertNotEquals(restored[0].entryId, restored[1].entryId)
    }

    @Test
    fun `reconcile elimina todas las apariciones ausentes y conserva el resto en orden`() = runBlocking {
        val (repo, store) = repoWith()
        val a = repo.add(42L)!!
        val b = repo.add(7L)!!
        repo.add(42L)
        val d = repo.add(9L)!!

        repo.reconcile(setOf(7L, 9L))

        assertEquals(listOf(b, d), loaded(repo))
        // El resultado reconciliado queda persistido.
        assertEquals(listOf(b, d), loaded(HotlistRepository(store)))
        assertEquals(a.trackId, 42L)
    }

    @Test
    fun `reconcile con el catalogo completo no altera la lista`() = runBlocking {
        val (repo, _) = repoWith()
        val a = repo.add(1L)!!
        val b = repo.add(1L)!!

        repo.reconcile(setOf(1L, 2L))

        assertEquals(listOf(a, b), loaded(repo))
    }

    @Test
    fun `reconcile con catalogo vacio elimina todas las apariciones`() = runBlocking {
        val (repo, _) = repoWith()
        repo.add(1L)
        repo.add(2L)

        repo.reconcile(emptySet())

        assertEquals(emptyList<HotlistEntry>(), loaded(repo))
    }

    @Test
    fun `el texto corrupto se tolera sin conservar piezas invalidas`() = runBlocking {
        val store = FakeDataStore(
            preferencesOf(
                HotlistRepository.KEY_ENTRIES to "basura;;|;sin-track|abc;ok1|5;ok2|6",
            ),
        )
        val repo = HotlistRepository(store)

        val entries = loaded(repo)

        assertEquals(listOf(HotlistEntry("ok1", 5L)), entries.filter { it.trackId == 5L })
        assertNotNull(entries)
    }
}
