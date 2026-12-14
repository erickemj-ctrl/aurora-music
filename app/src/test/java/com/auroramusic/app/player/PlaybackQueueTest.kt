package com.auroramusic.app.player

import com.auroramusic.app.domain.library.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de la cola en memoria de FASE 4 ([PlaybackQueue]).
 *
 * Modelo puro: no toca Android ni MediaStore. Cubren construcción de la
 * cola, acotación del índice inicial, seguimiento del índice que reporta
 * el motor (aceptando solo los válidos) y vaciado.
 */
class PlaybackQueueTest {

    private fun track(id: Long) = Track(
        id = id,
        title = "Pista $id",
        artist = "Artista $id",
        album = "Álbum $id",
        albumId = 1L,
        artistId = 1L,
        durationMs = 180_000L,
        trackNumber = 1,
        dateAddedSeconds = 0L,
        contentUri = "content://media/external/audio/media/$id",
        albumArtUri = null,
    )

    private val threeTracks: List<Track>
        get() = listOf(track(1L), track(2L), track(3L))

    // ── Construcción de la cola ──────────────────────────────────────────────

    @Test
    fun `setQueue guarda el orden y el indice inicial`() {
        val queue = PlaybackQueue()

        val index = queue.setQueue(threeTracks, startIndex = 1)

        assertEquals(1, index)
        assertEquals(1, queue.currentIndex)
        assertEquals(3, queue.tracks.size)
        assertEquals(2L, queue.current()?.track?.id)
        assertFalse(queue.isEmpty())
    }

    @Test
    fun `setQueue acota un indice inicial fuera de rango`() {
        val queue = PlaybackQueue()

        assertEquals(0, queue.setQueue(threeTracks, startIndex = -7))
        assertEquals(0, queue.currentIndex)

        assertEquals(2, queue.setQueue(threeTracks, startIndex = 99))
        assertEquals(2, queue.currentIndex)

        assertEquals(1, queue.setQueue(threeTracks, startIndex = 1))
        assertEquals(1, queue.currentIndex)
    }

    @Test
    fun `setQueue con lista vacia vacia la cola`() {
        val queue = PlaybackQueue()
        queue.setQueue(threeTracks, 2)

        val index = queue.setQueue(emptyList(), 0)

        assertEquals(-1, index)
        assertEquals(-1, queue.currentIndex)
        assertTrue(queue.isEmpty())
        assertNull(queue.current())
    }

    @Test
    fun `snapshot devuelve la cola completa en orden`() {
        val queue = PlaybackQueue()
        queue.setQueue(threeTracks, 0)

        val snapshot = queue.snapshot()

        assertEquals(listOf(1L, 2L, 3L), snapshot.map { it.track.id })
    }

    // ── Seguimiento del índice del motor ────────────────────────────────────

    @Test
    fun `updateCurrentIndex acepta indices validos`() {
        val queue = PlaybackQueue()
        queue.setQueue(threeTracks, 0)

        assertTrue(queue.updateCurrentIndex(2))
        assertEquals(2, queue.currentIndex)
        assertEquals(3L, queue.current()?.track?.id)
    }

    @Test
    fun `updateCurrentIndex ignora indices fuera de la cola`() {
        val queue = PlaybackQueue()
        queue.setQueue(threeTracks, 0)

        assertFalse(queue.updateCurrentIndex(3))
        assertFalse(queue.updateCurrentIndex(-1))
        assertEquals(0, queue.currentIndex)
        assertEquals(1L, queue.current()?.track?.id)
    }

    @Test
    fun `updateCurrentIndex sobre cola vacia siempre falla`() {
        val queue = PlaybackQueue()

        assertFalse(queue.updateCurrentIndex(0))
        assertEquals(-1, queue.currentIndex)
    }

    @Test
    fun `clear vacia la cola y restablece el indice`() {
        val queue = PlaybackQueue()
        queue.setQueue(threeTracks, 2)

        queue.clear()

        assertTrue(queue.isEmpty())
        assertEquals(-1, queue.currentIndex)
        assertNull(queue.current())
        assertTrue(queue.snapshot().isEmpty())
    }

    // ── FASE 7D-2B.1: copias defensivas e identidad de entrada ───────────────

    @Test
    fun `setQueue copia la coleccion recibida y se aísla de mutaciones externas`() {
        val queue = PlaybackQueue()
        val origen = mutableListOf(track(1L), track(2L))

        queue.setQueue(origen, 0)
        origen.add(track(3L))
        origen[0] = track(9L)

        assertEquals(2, queue.tracks.size)
        assertEquals(listOf(1L, 2L), queue.snapshot().map { it.track.id })
    }

    @Test
    fun `snapshot no expone la lista interna ni permite alterar la cola`() {
        // Correccion de H-01 (7D-2B.1): la version anterior mutaba sobre
        // `snapshot().toMutableList()`. La copia intermedia hace que la
        // prueba sea incapaz de fallar aunque `snapshot()` exponga la lista
        // interna: mutar la copia nunca puede afectar a la cola, pase lo que
        // pase. Aqui se muta DIRECTAMENTE la referencia devuelta.
        val queue = PlaybackQueue()
        queue.setQueue(threeTracks, 0)
        val idsAntes = queue.snapshot().map { it.entryId }

        // (1) Identidad de referencia: dos instantaneas nunca son la misma
        //     lista (si `snapshot()` expusiera la interna, ambas llamadas
        //     devolverian la MISMA referencia). No depende de la mutabilidad
        //     del tipo devuelto.
        assertNotSame(queue.snapshot(), queue.snapshot())

        // (2) Mutacion directa de la referencia devuelta, sin copia previa.
        //     Se usa cast seguro (`as?`): si la coleccion no admite
        //     mutaciones, la sonda se rechaza sin romper la prueba por un
        //     motivo ajeno al contrato. La excepcion por si sola NO se toma
        //     como prueba de independencia: las comprobaciones finales valen
        //     igual para la mutacion permitida que para la rechazada.
        val devuelta = queue.snapshot()
        val idsDevueltos = devuelta.map { it.entryId }
        try {
            (devuelta as? MutableList<*>)?.removeAt(0)
        } catch (rechazo: RuntimeException) {
            // Coleccion inmutable: el intento queda rechazado.
        }

        // (3) La cola interna conserva tamano, orden, identidades y
        //     contenido, tanto si la mutacion tuvo efecto como si fue
        //     rechazada (con la lista interna expuesta, `removeAt` la
        //     habria vaciado parcialmente y estas fallarian).
        val despues = queue.snapshot()
        assertEquals(3, despues.size)
        assertEquals(listOf(1L, 2L, 3L), despues.map { it.track.id })
        assertEquals(idsAntes, despues.map { it.entryId })
        assertEquals(idsDevueltos, despues.map { it.entryId })
    }

    @Test
    fun `los duplicados son entradas independientes con identidad distinta`() {
        val queue = PlaybackQueue()
        val repetida = track(7L)

        queue.setQueue(listOf(repetida, repetida), 0)

        val ids = queue.snapshot().map { it.entryId }
        assertEquals(2, queue.snapshot().size)
        assertEquals(2, ids.toSet().size)
        assertEquals(listOf(7L, 7L), queue.snapshot().map { it.track.id })
        assertEquals(7L, queue.current()?.track?.id)
    }

    @Test
    fun `los entryId son unicos y jamas se reutilizan al reemplazar la cola`() {
        val queue = PlaybackQueue()
        queue.setQueue(threeTracks, 0)
        val idsPrimera = queue.snapshot().map { it.entryId }

        queue.clear()
        queue.setQueue(threeTracks, 0)
        val idsSegunda = queue.snapshot().map { it.entryId }

        assertEquals(idsPrimera.size, idsPrimera.toSet().size)
        assertEquals(idsSegunda.size, idsSegunda.toSet().size)
        assertTrue(idsPrimera.toSet().intersect(idsSegunda.toSet()).isEmpty())
    }

    // ── FASE 7D-2B.2.1: identidad por entrada hacia Media3 ────────────────────

    @Test
    fun `cada aparicion proyecta su propio mediaId aunque el Track coincida`() {
        val repetida = track(7L)
        val primera = QueueEntry(entryId = 11L, track = repetida)
        val segunda = QueueEntry(entryId = 12L, track = repetida)

        val specPrimera = primera.toMediaItemSpec()
        val specSegunda = segunda.toMediaItemSpec()

        // Dos apariciones del MISMO archivo: mediaId distintos (D-01).
        assertEquals("11", specPrimera.mediaId)
        assertEquals("12", specSegunda.mediaId)
        // La identidad de aparicion jamas es la de contenido (Track.id = 7).
        assertNotEquals("7", specPrimera.mediaId)
    }

    @Test
    fun `la proyeccion conserva la URI y los metadatos del Track original`() {
        val entrada = QueueEntry(entryId = 5L, track = track(7L))

        val spec = entrada.toMediaItemSpec()

        // Identidad de contenido intacta: URI de MediaStore y Track.id se
        // conservan; el entryId (5) no los sustituye.
        assertEquals("content://media/external/audio/media/7", spec.uriString)
        assertEquals(7L, spec.trackId)
        assertEquals("Pista 7", spec.title)
        assertEquals("Artista 7", spec.artist)
        assertEquals("Álbum 7", spec.album)
    }

    @Test
    fun `el orden y la cardinalidad de las entradas se conservan al proyectar`() {
        val queue = PlaybackQueue()
        queue.setQueue(threeTracks, 1)

        val specs = queue.snapshot().map { it.toMediaItemSpec() }

        assertEquals(3, specs.size)
        assertEquals(
            queue.snapshot().map { it.entryId.toString() },
            specs.map { it.mediaId },
        )
        assertEquals(listOf(1L, 2L, 3L), specs.map { it.trackId })
    }

    // ── FASE 7D-2B.2.4: append (addToQueue a nivel de modelo) ────────────────

    @Test
    fun `append agrega al final conservando identidades y orden`() {
        val queue = PlaybackQueue()
        queue.setQueue(threeTracks, 1)
        val idsAntes = queue.snapshot().map { it.entryId }

        val nueva = queue.append(track(9L))

        assertEquals(4, queue.snapshot().size)
        assertEquals(listOf(1L, 2L, 3L, 9L), queue.snapshot().map { it.track.id })
        assertEquals(idsAntes, queue.snapshot().take(3).map { it.entryId })
        assertEquals(nueva.entryId, queue.snapshot().last().entryId)
        assertEquals(1, queue.currentIndex) // la entrada activa no cambia
    }

    @Test
    fun `append con duplicados crea identidades distintas por aparicion`() {
        val queue = PlaybackQueue()
        val repetida = track(7L)

        val primera = queue.append(repetida)
        val segunda = queue.append(repetida)

        assertNotEquals(primera.entryId, segunda.entryId)
        assertEquals(listOf(7L, 7L), queue.snapshot().map { it.track.id })
    }

    @Test
    fun `append sobre cola vacia deja la entrada unica activa sin reproduccion`() {
        val queue = PlaybackQueue()

        val entrada = queue.append(track(5L))

        assertEquals(1, queue.snapshot().size)
        assertEquals(0, queue.currentIndex)
        assertEquals(entrada.entryId, queue.current()?.entryId)
        assertFalse(queue.isEmpty())
    }

    @Test
    fun `append jamas reutiliza entryIds aunque la cola se vacie`() {
        val queue = PlaybackQueue()
        val primera = queue.append(track(1L))

        queue.clear()
        val segunda = queue.append(track(1L))

        assertNotEquals(primera.entryId, segunda.entryId)
    }

    // ── FASE 7D-2B.2.5: removeByEntryId (identidad, nunca posición) ──────────

    @Test
    fun `removeByEntryId elimina solo la entrada indicada y conserva identidades`() {
        val queue = PlaybackQueue()
        queue.setQueue(threeTracks, 0)
        val idsAntes = queue.snapshot().map { it.entryId }

        assertTrue(queue.removeByEntryId(idsAntes[1]))

        assertEquals(listOf(1L, 3L), queue.snapshot().map { it.track.id })
        assertEquals(listOf(idsAntes[0], idsAntes[2]), queue.snapshot().map { it.entryId })
    }

    @Test
    fun `removeByEntryId ajusta el indice actual conservando su identidad`() {
        val queue = PlaybackQueue()
        queue.setQueue(threeTracks, 2) // activa: entrada con track 3
        val activa = queue.current()?.entryId
        val idsAntes = queue.snapshot().map { it.entryId }

        assertTrue(queue.removeByEntryId(idsAntes[0])) // una ANTERIOR a la activa

        assertEquals(1, queue.currentIndex)
        assertEquals(activa, queue.current()?.entryId) // misma entrada activa
    }

    @Test
    fun `removeByEntryId con entrada inexistente no modifica la cola`() {
        val queue = PlaybackQueue()
        queue.setQueue(threeTracks, 1)
        val idsAntes = queue.snapshot().map { it.entryId }

        assertFalse(queue.removeByEntryId(999L))

        assertEquals(idsAntes, queue.snapshot().map { it.entryId })
        assertEquals(1, queue.currentIndex)
    }

    @Test
    fun `removeByEntryId de la entrada actual la elimina y vaciar deja la cola sin referencias`() {
        val queue = PlaybackQueue()
        queue.setQueue(listOf(track(1L), track(2L)), 0)
        val actual = queue.current()?.entryId

        assertTrue(queue.removeByEntryId(actual!!))

        // Sin referencias a la entrada eliminada; la cola sigue coherente.
        assertTrue(actual !in queue.snapshot().map { it.entryId })
        assertEquals(1, queue.snapshot().size)
        assertTrue(queue.currentIndex in 0..queue.snapshot().lastIndex)

        val restante = queue.snapshot().single().entryId
        assertTrue(queue.removeByEntryId(restante))
        assertTrue(queue.isEmpty())
        assertEquals(-1, queue.currentIndex) // D-09: sin canción ficticia
        assertNull(queue.current())
    }

    // ── FASE 7D-2B.2.6: insertNext (orden lógico, LIFO, identidades) ─────────

    @Test
    fun `insertNext sobre cola vacia crea la entrada unica como activa`() {
        val queue = PlaybackQueue()

        val entrada = queue.insertNext(track(5L))

        assertEquals(1, queue.snapshot().size)
        assertEquals(0, queue.currentIndex)
        assertEquals(entrada.entryId, queue.current()?.entryId)
    }

    @Test
    fun `insertNext coloca la entrada justo despues de la activa`() {
        val queue = PlaybackQueue()
        queue.setQueue(threeTracks, 1) // activa: track 2
        val activa = queue.current()?.entryId

        val nueva = queue.insertNext(track(9L))

        assertEquals(listOf(1L, 2L, 9L, 3L), queue.snapshot().map { it.track.id })
        assertEquals(1, queue.currentIndex) // la activa no cambia de índice
        assertEquals(activa, queue.current()?.entryId)
        assertEquals(nueva.entryId, queue.snapshot()[2].entryId)
    }

    @Test
    fun `insertNext consecutivas cumplen LIFO tras la activa`() {
        val queue = PlaybackQueue()
        queue.setQueue(threeTracks, 0) // activa: track 1

        queue.insertNext(track(7L)) // B
        queue.insertNext(track(8L)) // C
        queue.insertNext(track(9L)) // D

        // A (actual) → D → C → B → resto (D-07).
        assertEquals(listOf(1L, 9L, 8L, 7L, 2L, 3L), queue.snapshot().map { it.track.id })
        assertEquals(0, queue.currentIndex)
    }

    @Test
    fun `insertNext con duplicados crea identidades distintas sin alterar las existentes`() {
        val queue = PlaybackQueue()
        queue.setQueue(threeTracks, 0)
        val idsAntes = queue.snapshot().map { it.entryId }
        val repetida = track(7L)

        val primera = queue.insertNext(repetida)
        val segunda = queue.insertNext(repetida)

        assertNotEquals(primera.entryId, segunda.entryId) // D-01
        val ids = queue.snapshot().map { it.entryId }
        assertEquals(5, ids.toSet().size)
        assertEquals(idsAntes, ids.minus(primera.entryId).minus(segunda.entryId))
        assertEquals(listOf(1L, 7L, 7L, 2L, 3L), queue.snapshot().map { it.track.id })
    }

    // ── FASE 7D-2B.2.7: moveEntry (reordenamiento por identidad, D-05) ──────

    @Test
    fun `moveEntry mueve delante y detras con la regla from-to`() {
        val queue = PlaybackQueue()
        queue.setQueue(threeTracks, 0)
        val ids = queue.snapshot().map { it.entryId }

        assertTrue(queue.moveEntry(ids[0], 2)) // primera al final
        assertEquals(listOf(2L, 3L, 1L), queue.snapshot().map { it.track.id })
        assertEquals(listOf(ids[1], ids[2], ids[0]), queue.snapshot().map { it.entryId })

        assertTrue(queue.moveEntry(ids[0], 0)) // de vuelta al principio
        assertEquals(listOf(1L, 2L, 3L), queue.snapshot().map { it.track.id })
    }

    @Test
    fun `moveEntry mueve la entrada activa y conserva su identidad`() {
        val queue = PlaybackQueue()
        queue.setQueue(threeTracks, 2) // activa: track 3
        val activa = queue.current()?.entryId

        assertTrue(queue.moveEntry(activa!!, 0)) // mover la ACTIVA al principio

        assertEquals(0, queue.currentIndex) // su índice cambió...
        assertEquals(activa, queue.current()?.entryId) // ...su identidad no
        assertEquals(listOf(3L, 1L, 2L), queue.snapshot().map { it.track.id })
    }

    @Test
    fun `moveEntry al mover otras entradas la activa conserva identidad e indice coherente`() {
        val queue = PlaybackQueue()
        queue.setQueue(threeTracks, 2) // activa: track 3 (índice 2)
        val activa = queue.current()?.entryId
        val ids = queue.snapshot().map { it.entryId }

        assertTrue(queue.moveEntry(ids[0], 1)) // mover una ANTERIOR

        assertEquals(activa, queue.current()?.entryId)
        assertEquals(2, queue.currentIndex) // sigue apuntando a la misma entrada
    }

    @Test
    fun `moveEntry con origen inexistente o destino invalido no modifica la cola`() {
        val queue = PlaybackQueue()
        queue.setQueue(threeTracks, 1)
        val antes = queue.snapshot().map { it.entryId }

        assertFalse(queue.moveEntry(999L, 0)) // origen inexistente
        assertFalse(queue.moveEntry(antes[0], -1)) // destino negativo
        assertFalse(queue.moveEntry(antes[0], 3)) // destino fuera de rango (sin acotar)

        assertEquals(antes, queue.snapshot().map { it.entryId })
        assertEquals(1, queue.currentIndex)
    }

    @Test
    fun `moveEntry con from igual a to es un no-op que no altera nada`() {
        val queue = PlaybackQueue()
        queue.setQueue(threeTracks, 1)
        val antes = queue.snapshot().map { it.entryId }

        assertTrue(queue.moveEntry(antes[1], 1))

        assertEquals(antes, queue.snapshot().map { it.entryId })
        assertEquals(1, queue.currentIndex)
    }

    @Test
    fun `moveEntry con duplicados mueve solo la aparicion elegida`() {
        val queue = PlaybackQueue()
        queue.setQueue(listOf(track(1L), track(7L), track(7L), track(2L)), 1)
        val ids = queue.snapshot().map { it.entryId }

        assertTrue(queue.moveEntry(ids[1], 3)) // la PRIMERA aparición del duplicado

        assertEquals(listOf(1L, 7L, 2L, 7L), queue.snapshot().map { it.track.id })
        assertEquals(listOf(ids[0], ids[2], ids[3], ids[1]), queue.snapshot().map { it.entryId })
    }
}
