package com.auroramusic.app.player

import com.auroramusic.app.domain.library.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas de [PlayerManager] con el motor falso (FASE 4).
 *
 * Cubren: cola (carga e índices), play-from-index, delegación de
 * siguiente/anterior, aleatorio y repetición, transiciones de los ocho
 * estados, errores (eventos, IDLE posterior y excepciones del motor) y
 * los «no-op» que deben quedar en silencio (listas vacías, índices
 * inválidos) en lugar de crashear.
 *
 * La semántica real de siguiente/anterior la aporta Media3 (decisión
 * D-21); aquí se afirma que PlayerManager la DELEGA y que refleja
 * correctamente los eventos que el motor produce.
 */
class PlayerManagerTest {

    private lateinit var engine: FakePlayerEngine
    private lateinit var manager: PlayerManager

    @Before
    fun setUp() {
        engine = FakePlayerEngine()
        manager = PlayerManager(engine)
    }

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

    private val state: PlaybackState
        get() = manager.uiState.value.state

    // ── Cola: carga e índices ────────────────────────────────────────────────

    @Test
    fun `playQueue carga la cola y deja el estado en LOADING`() {
        manager.playQueue(threeTracks, startIndex = 1)

        val ui = manager.uiState.value
        assertEquals(PlaybackState.LOADING, ui.state)
        assertEquals(listOf(1L, 2L, 3L), ui.queue.map { it.track.id })
        assertEquals(1, ui.currentIndex)
        assertEquals(2L, ui.currentTrack?.id)
        assertTrue(ui.hasQueue)
        assertTrue(engine.commands.contains("setQueue(3, 1, true)"))
    }

    @Test
    fun `playQueue acota el indice inicial fuera de rango`() {
        manager.playQueue(threeTracks, startIndex = 42)

        assertEquals(2, manager.uiState.value.currentIndex)
        assertTrue(engine.commands.contains("setQueue(3, 2, true)"))
    }

    @Test
    fun `playQueue con lista vacia no toca el motor`() {
        manager.playQueue(emptyList(), 0)

        assertEquals(PlaybackState.IDLE, state)
        assertFalse(manager.uiState.value.hasQueue)
        assertTrue(engine.commands.isEmpty())
    }

    @Test
    fun `playQueue aplica los predeterminados de sesion nueva`() {
        manager.toggleShuffle()
        manager.cycleRepeatMode() // OFF → ONE (interruptores de la sesión previa)

        manager.playQueue(threeTracks, 0)

        // Nueva sesión (cola nueva): se aplican los predeterminados
        // persistidos (SAFE = OFF/OFF), NO los interruptores de la sesión
        // anterior. Regla FASE 6-2.3.1: los cambios dentro de una sesión
        // (playFromIndex/next/previous) no se ven afectados por este cambio.
        val ui = manager.uiState.value
        assertEquals(false, ui.shuffleEnabled)
        assertEquals(RepeatMode.OFF, ui.repeatMode)
    }

    @Test
    fun `playFromIndex reproduce desde el indice indicado`() {
        manager.playQueue(threeTracks, 0)

        manager.playFromIndex(2)

        val ui = manager.uiState.value
        assertEquals(2, ui.currentIndex)
        assertEquals(3L, ui.currentTrack?.id)
        assertEquals(0L, ui.positionMs)
        // El falso confirma play() de forma síncrona; en el motor real el
        // estado pasaría por LOADING → BUFFERING → PLAYING.
        assertEquals(PlaybackState.PLAYING, ui.state)
        assertTrue(engine.seekToCalls.contains(2 to 0L))
        assertEquals(1, engine.playCalls)
    }

    @Test
    fun `playFromIndex fuera de rango o con cola vacia no hace nada`() {
        manager.playQueue(threeTracks, 0)
        val commandsAfterLoad = engine.commands.size

        manager.playFromIndex(7)
        manager.playFromIndex(-1)

        assertEquals(commandsAfterLoad, engine.commands.size)
        assertEquals(0, manager.uiState.value.currentIndex)

        // Cola vacía: tampoco hay comandos ni excepción.
        val fresh = PlayerManager(FakePlayerEngine())
        fresh.playFromIndex(0)
        assertEquals(PlaybackState.IDLE, fresh.uiState.value.state)
    }

    // ── Transiciones de estado ──────────────────────────────────────────────

    @Test
    fun `los eventos del motor se reflejan en el estado`() {
        manager.playQueue(threeTracks, 0)

        engine.emitState(PlaybackState.BUFFERING)
        assertEquals(PlaybackState.BUFFERING, state)

        engine.emitState(PlaybackState.PLAYING)
        assertEquals(PlaybackState.PLAYING, state)
        assertTrue(manager.uiState.value.isPlaying)
        assertTrue(manager.uiState.value.isPlaybackActive)

        engine.emitState(PlaybackState.PAUSED)
        assertEquals(PlaybackState.PAUSED, state)
        assertFalse(manager.uiState.value.isPlaybackActive)

        engine.emitState(PlaybackState.READY)
        assertEquals(PlaybackState.READY, state)

        engine.emitState(PlaybackState.ENDED)
        assertEquals(PlaybackState.ENDED, state)

        engine.emitState(PlaybackState.IDLE)
        assertEquals(PlaybackState.IDLE, state)
    }

    @Test
    fun `el indice del motor actualiza la pista activa y reinicia la posicion`() {
        manager.playQueue(threeTracks, 0)
        engine.emitPosition(60_000L, 180_000L)
        assertEquals(60_000L, manager.uiState.value.positionMs)

        engine.emitIndex(2)

        val ui = manager.uiState.value
        assertEquals(2, ui.currentIndex)
        assertEquals(3L, ui.currentTrack?.id)
        assertEquals(0L, ui.positionMs)
    }

    @Test
    fun `un indice fuera de la cola se ignora sin corromper el estado`() {
        manager.playQueue(threeTracks, 0)

        engine.emitIndex(99)
        engine.emitIndex(-1)

        assertEquals(0, manager.uiState.value.currentIndex)
        assertEquals(1L, manager.uiState.value.currentTrack?.id)
    }

    @Test
    fun `la posicion y la duracion del motor actualizan el estado`() {
        manager.playQueue(threeTracks, 0)

        engine.emitPosition(1_500L, 200_000L)

        val ui = manager.uiState.value
        assertEquals(1_500L, ui.positionMs)
        assertEquals(200_000L, ui.durationMs)
    }

    // ── Transporte: play/pausa, siguiente, anterior, seek ───────────────────

    @Test
    fun `togglePlayPause pausa mientras este en marcha y reproduce despues`() {
        manager.playQueue(threeTracks, 0)
        // LOADING cuenta como «en marcha»: el primer toque pausa.
        manager.togglePlayPause()
        assertEquals(1, engine.pauseCalls)

        // El motor confirma la pausa: el siguiente toque reproduce.
        engine.emitState(PlaybackState.PAUSED)
        manager.togglePlayPause()
        assertEquals(1, engine.playCalls)
    }

    @Test
    fun `togglePlayPause con cola vacia no llama al motor`() {
        manager.togglePlayPause()

        assertTrue(engine.commands.isEmpty())
    }

    @Test
    fun `siguiente y anterior se delegan al motor`() {
        manager.playQueue(threeTracks, 0)

        manager.next()
        manager.previous()

        assertTrue(engine.commands.contains("seekToNext"))
        assertTrue(engine.commands.contains("seekToPrevious"))
    }

    @Test
    fun `siguiente y anterior con cola vacia no llaman al motor`() {
        manager.next()
        manager.previous()

        assertTrue(engine.commands.isEmpty())
    }

    @Test
    fun `seekTo acota las posiciones negativas a cero`() {
        manager.playQueue(threeTracks, 0)

        manager.seekTo(-500L)

        assertEquals(listOf(0L), engine.seekPositionCalls)
    }

    @Test
    fun `el fin de cola permite reiniciar con el boton de reproducir`() {
        manager.playQueue(threeTracks, 0)
        engine.emitState(PlaybackState.ENDED)

        manager.togglePlayPause()

        assertEquals(1, engine.playCalls)
    }

    // ── Aleatorio y repetición ──────────────────────────────────────────────

    @Test
    fun `toggleShuffle sincroniza estado y motor`() {
        manager.playQueue(threeTracks, 0)

        manager.toggleShuffle()
        assertTrue(manager.uiState.value.shuffleEnabled)
        assertTrue(engine.shuffleEnabled)

        manager.toggleShuffle()
        assertFalse(manager.uiState.value.shuffleEnabled)
        assertFalse(engine.shuffleEnabled)
    }

    @Test
    fun `cycleRepeatMode recorre Off-One-All-Off y lo envia al motor`() {
        manager.playQueue(threeTracks, 0)

        assertEquals(RepeatMode.OFF, manager.uiState.value.repeatMode)

        manager.cycleRepeatMode()
        assertEquals(RepeatMode.ONE, manager.uiState.value.repeatMode)
        assertEquals(RepeatMode.ONE, engine.appliedRepeatMode)

        manager.cycleRepeatMode()
        assertEquals(RepeatMode.ALL, manager.uiState.value.repeatMode)
        assertEquals(RepeatMode.ALL, engine.appliedRepeatMode)

        manager.cycleRepeatMode()
        assertEquals(RepeatMode.OFF, manager.uiState.value.repeatMode)
        assertEquals(RepeatMode.OFF, engine.appliedRepeatMode)
    }

    // ── Errores: sin crashes y estado recuperable ───────────────────────────

    @Test
    fun `un error del motor deja el estado ERROR con mensaje`() {
        manager.playQueue(threeTracks, 0)

        engine.emitError("Source error")

        val ui = manager.uiState.value
        assertEquals(PlaybackState.ERROR, ui.state)
        assertEquals("Source error", ui.errorMessage)
        assertTrue(ui.hasQueue)
    }

    @Test
    fun `tras un error el IDLE del motor no borra el error`() {
        manager.playQueue(threeTracks, 0)
        engine.emitError("Source error")

        engine.emitState(PlaybackState.IDLE)

        assertEquals(PlaybackState.ERROR, state)
        assertEquals("Source error", manager.uiState.value.errorMessage)
    }

    @Test
    fun `una nueva carga limpia el error anterior`() {
        manager.playQueue(threeTracks, 0)
        engine.emitError("Source error")

        manager.playQueue(threeTracks, 1)

        val ui = manager.uiState.value
        assertEquals(PlaybackState.LOADING, ui.state)
        assertNull(ui.errorMessage)
    }

    @Test
    fun `una excepcion del motor se convierte en ERROR sin crash`() {
        val throwingEngine = ThrowingPlayerEngine()
        val throwingManager = PlayerManager(throwingEngine)
        throwingManager.playQueue(threeTracks, 0)

        // setQueue del motor lanzó una excepción controlada.
        val ui = throwingManager.uiState.value
        assertEquals(PlaybackState.ERROR, ui.state)
        assertNotNull(ui.errorMessage)
    }

    @Test
    fun `un evento de error del motor con cola sigue mostrando la cola`() {
        manager.playQueue(threeTracks, 0)
        engine.emitState(PlaybackState.PLAYING)

        engine.emitError("Decoder failed")

        val ui = manager.uiState.value
        assertEquals(PlaybackState.ERROR, ui.state)
        assertEquals(listOf(1L, 2L, 3L), ui.queue.map { it.track.id })
        assertEquals("Decoder failed", ui.errorMessage)
    }

    // ── FASE 7D-2B.2.1: identidad por entrada hacia el motor ──────────────────

    @Test
    fun `las entradas llegan al motor con identidad por aparicion`() {
        val repetida = track(7L)
        manager.playQueue(listOf(repetida, repetida, track(8L)), 0)

        val recibidas = engine.queue
        // Una entrada = una aparicion: identidades distintas con el mismo
        // Track.id (duplicados, decision D-01).
        assertEquals(3, recibidas.map { it.entryId }.toSet().size)
        assertEquals(listOf(7L, 7L, 8L), recibidas.map { it.track.id })
        // El motor representa cada entrada con un mediaId propio
        // (mediaId = entryId.toString(), regla de MediaControllerEngine).
        assertEquals(recibidas.map { it.entryId.toString() }, engine.mediaIds)
        // Mismo orden y cardinalidad que la cola expuesta a la UI.
        assertEquals(
            manager.uiState.value.queue.map { it.entryId },
            recibidas.map { it.entryId },
        )
    }

    @Test
    fun `los callbacks del motor resuelven la entrada correcta con duplicados`() {
        manager.playQueue(listOf(track(3L), track(3L)), 0)
        val entradas = manager.uiState.value.queue

        engine.emitIndex(1)

        val activa = manager.uiState.value.currentEntry
        assertEquals(entradas[1].entryId, activa?.entryId)
        assertEquals(3L, manager.uiState.value.currentTrack?.id)
        // La misma cancion en el indice 0 es OTRA entrada: no se confunden.
        assertNotEquals(entradas[0].entryId, activa?.entryId)
    }

    @Test
    fun `las actualizaciones de estado no regeneran las identidades de entrada`() {
        manager.playQueue(threeTracks, 0)
        val idsAntes = manager.uiState.value.queue.map { it.entryId }

        engine.emitState(PlaybackState.PLAYING)
        engine.emitPosition(1_000L, 180_000L)
        engine.emitIndex(1)
        engine.emitState(PlaybackState.PAUSED)
        engine.emitError("aviso recuperable")

        val idsDespues = manager.uiState.value.queue.map { it.entryId }
        assertEquals(idsAntes, idsDespues)
        assertEquals(idsAntes.toSet().size, idsDespues.size)
    }

    // ── FASE 7D-2B.2.4: addToQueue (commit confirmado) ───────────────────────

    @Test
    fun `addToQueue sobre cola vacia crea una entrada sin autoplay`() {
        manager.addToQueue(track(5L))

        val ui = manager.uiState.value
        assertEquals(1, ui.queue.size)
        assertEquals(5L, ui.queue[0].track.id)
        assertEquals(0, ui.currentIndex)
        assertTrue(ui.hasQueue)
        assertNotNull(ui.currentEntry)
        // D-04: la cola se crea sin iniciar reproducción.
        assertFalse(engine.playWhenReady)
        assertEquals(0, engine.playCalls)
    }

    @Test
    fun `addToQueue conserva la cancion actual, la posicion, pwr, shuffle y repeat`() {
        manager.playQueue(threeTracks, 0)
        engine.emitPosition(60_000L, 180_000L)
        manager.toggleShuffle()
        manager.cycleRepeatMode() // OFF -> ONE
        val entradaActual = manager.uiState.value.currentEntry

        manager.addToQueue(track(9L))

        val ui = manager.uiState.value
        assertEquals(listOf(1L, 2L, 3L, 9L), ui.queue.map { it.track.id })
        assertEquals(entradaActual?.entryId, ui.currentEntry?.entryId)
        assertEquals(60_000L, ui.positionMs)
        assertTrue(ui.shuffleEnabled)
        assertEquals(RepeatMode.ONE, ui.repeatMode)
        assertTrue(engine.playWhenReady) // playWhenReady intacto
    }

    @Test
    fun `addToQueue en pausa no reanuda la reproduccion`() {
        manager.playQueue(threeTracks, 0)
        engine.emitState(PlaybackState.PAUSED)

        manager.addToQueue(track(9L))

        assertEquals(PlaybackState.PAUSED, state)
        assertEquals(0, engine.playCalls)
        assertEquals(4, manager.uiState.value.queue.size)
    }

    @Test
    fun `addToQueue con duplicados crea identidades distintas`() {
        val repetida = track(7L)

        manager.addToQueue(repetida)
        manager.addToQueue(repetida)

        val ids = manager.uiState.value.queue.map { it.entryId }
        assertEquals(2, ids.toSet().size)
        assertEquals(listOf(7L, 7L), manager.uiState.value.queue.map { it.track.id })
        assertEquals(2, engine.addToQueueCalls.size)
    }

    @Test
    fun `addToQueue no regenera las identidades existentes`() {
        manager.playQueue(threeTracks, 0)
        val idsAntes = manager.uiState.value.queue.map { it.entryId }

        manager.addToQueue(track(9L))

        val idsDespues = manager.uiState.value.queue.map { it.entryId }
        assertEquals(idsAntes, idsDespues.take(idsAntes.size))
        assertTrue(idsDespues.last() !in idsAntes)
    }

    @Test
    fun `un fallo del motor no publica una cola ficticia`() {
        val throwingEngine = ThrowingPlayerEngine()
        val throwingManager = PlayerManager(throwingEngine)

        throwingManager.addToQueue(track(1L))

        assertFalse(throwingManager.uiState.value.hasQueue)
        assertTrue(throwingManager.uiState.value.queue.isEmpty())
        assertEquals(PlaybackState.ERROR, throwingManager.uiState.value.state)
    }

    @Test
    fun `un rechazo del motor reintenta la misma entrada y luego reconcilia`() {
        engine.addToQueueResult = QueueOpResult.REJECTED

        manager.addToQueue(track(5L))

        // Reintento con la MISMA entrada (misma identidad: nunca doble inserción).
        assertEquals(2, engine.addToQueueCalls.size)
        assertEquals(
            engine.addToQueueCalls[0].first.entryId,
            engine.addToQueueCalls[1].first.entryId,
        )
        // Reconciliación (corrección H-02): el motor recibe la reconstrucción
        // completa verificada del modelo — antes era setQueue(modelo), que
        // perdía la posición de reproducción.
        assertEquals(1, engine.restoreQueueCalls.size)
        assertTrue(engine.commands.contains("restoreQueue(1, ${engine.addToQueueCalls[0].first.entryId})"))
        // Publicación solo al final, coherente con el motor.
        assertEquals(1, manager.uiState.value.queue.size)
        assertEquals(5L, manager.uiState.value.queue[0].track.id)
    }

    @Test
    fun `un resultado indeterminado bloquea nuevas mutaciones hasta resolverse`() {
        engine.holdAddResults = true
        manager.addToQueue(track(1L))
        assertEquals(1, engine.addToQueueCalls.size)

        engine.completePendingAddResults(QueueOpResult.INDETERMINATE)
        assertEquals(PlaybackState.ERROR, state)
        assertFalse(manager.uiState.value.hasQueue) // nada ficticio publicado

        // La nueva solicitud resuelve primero la MISMA operación (misma opId,
        // idempotente) y solo entonces ejecuta la nueva.
        engine.holdAddResults = false
        engine.addToQueueResult = QueueOpResult.APPLIED
        manager.addToQueue(track(2L))

        assertEquals(3, engine.addToQueueCalls.size)
        assertEquals(engine.addToQueueCalls[0].second, engine.addToQueueCalls[1].second)
        assertEquals(listOf(1L, 2L), manager.uiState.value.queue.map { it.track.id })
    }

    @Test
    fun `las operaciones rapidas se serializan FIFO`() {
        engine.holdAddResults = true

        manager.addToQueue(track(1L))
        manager.addToQueue(track(2L))

        // Solo una operación en vuelo: la segunda espera el resultado.
        assertEquals(1, engine.addToQueueCalls.size)

        engine.completePendingAddResults(QueueOpResult.APPLIED)
        assertEquals(2, engine.addToQueueCalls.size)

        engine.completePendingAddResults(QueueOpResult.APPLIED)
        assertEquals(listOf(1L, 2L), manager.uiState.value.queue.map { it.track.id })
    }

    // ── CORRECCIÓN H-02 / H-02b: reconstrucción verificada y bloqueo ─────────

    @Test
    fun `la reconstruccion restaura por identidad y publica solo tras confirmar`() {
        manager.playQueue(threeTracks, 0)
        val actual = manager.uiState.value.currentEntry
        engine.addToQueueResult = QueueOpResult.REJECTED // fuerza el camino de reconstrucción

        manager.addToQueue(track(9L))

        // Una única reconstrucción, con las entradas del modelo y la entrada
        // activa por IDENTIDAD (entryId), nunca por índice guardado.
        assertEquals(1, engine.restoreQueueCalls.size)
        val (entradas, activa) = engine.restoreQueueCalls[0]
        assertEquals(actual?.entryId, activa)
        assertEquals(
            manager.uiState.value.queue.map { it.entryId },
            entradas.map { it.entryId },
        )
        assertTrue(engine.commands.contains("restoreQueue(4, ${actual?.entryId})"))
        // Publicación coherente con el motor reconstruido (sin estados ajenos).
        assertEquals(listOf(1L, 2L, 3L, 9L), manager.uiState.value.queue.map { it.track.id })
    }

    @Test
    fun `una reconstruccion fallida no publica estado ficticio y bloquea mutaciones`() {
        engine.addToQueueResult = QueueOpResult.REJECTED
        engine.restoreQueueResult = QueueOpResult.REJECTED

        manager.addToQueue(track(5L))

        // Sin estado ficticio: la cola NO se publica como completada.
        assertTrue(manager.uiState.value.queue.isEmpty())
        assertFalse(manager.uiState.value.hasQueue)
        assertEquals(PlaybackState.ERROR, state)
        val addsAntes = engine.addToQueueCalls.size
        val restoresAntes = engine.restoreQueueCalls.size

        // Mutaciones BLOQUEADAS (H-02b): la nueva solicitud no llega como add;
        // solo se reintenta la reconstrucción (vía controlada).
        manager.addToQueue(track(6L))

        assertEquals(addsAntes, engine.addToQueueCalls.size)
        assertEquals(restoresAntes + 1, engine.restoreQueueCalls.size)
        assertTrue(manager.uiState.value.queue.isEmpty())
    }

    @Test
    fun `reconcileQueue desbloquea cuando el motor confirma la reconstruccion`() {
        engine.addToQueueResult = QueueOpResult.REJECTED
        engine.restoreQueueResult = QueueOpResult.REJECTED
        manager.addToQueue(track(5L))
        manager.addToQueue(track(6L))
        assertEquals(PlaybackState.ERROR, state)

        // Vía controlada de reconciliación y desbloqueo.
        engine.restoreQueueResult = QueueOpResult.APPLIED
        manager.reconcileQueue()

        // El estado ya recuperado se publica y las operaciones vuelven a fluir.
        assertEquals(listOf(5L, 6L), manager.uiState.value.queue.map { it.track.id })
        engine.addToQueueResult = QueueOpResult.APPLIED
        manager.addToQueue(track(7L))
        assertEquals(listOf(5L, 6L, 7L), manager.uiState.value.queue.map { it.track.id })
    }

    @Test
    fun `el desbloqueo tambien ocurre automaticamente al intentar una nueva operacion`() {
        engine.addToQueueResult = QueueOpResult.REJECTED
        engine.restoreQueueResult = QueueOpResult.REJECTED
        manager.addToQueue(track(5L))
        assertEquals(PlaybackState.ERROR, state)

        // Sin reconciliación explícita: basta con que la reconstrucción ya sea
        // posible para que la nueva solicitud se atienda (y el bloqueo cese).
        engine.restoreQueueResult = QueueOpResult.APPLIED
        manager.addToQueue(track(6L))

        assertEquals(listOf(5L, 6L), manager.uiState.value.queue.map { it.track.id })
        // Toda reconstrucción restauró la entrada activa por identidad.
        assertTrue(engine.restoreQueueCalls.isNotEmpty())
        assertTrue(engine.restoreQueueCalls.all { it.second != null })
    }

    // ── FASE 7D-2B.2.5: removeFromQueue (eliminación por identidad) ──────────

    @Test
    fun `removeFromQueue de una entrada no actual conserva todo el estado`() {
        manager.playQueue(threeTracks, 0)
        engine.emitPosition(60_000L, 180_000L)
        manager.toggleShuffle()
        manager.cycleRepeatMode() // OFF -> ONE
        val actual = manager.uiState.value.currentEntry

        manager.removeFromQueue(1L) // entrada NO actual

        val ui = manager.uiState.value
        assertEquals(listOf(1L, 3L), ui.queue.map { it.track.id })
        assertEquals(actual?.entryId, ui.currentEntry?.entryId) // actual intacta
        assertEquals(60_000L, ui.positionMs) // posición intacta
        assertTrue(ui.shuffleEnabled) // Shuffle intacto
        assertEquals(RepeatMode.ONE, ui.repeatMode) // Repeat intacto
        assertTrue(engine.playWhenReady) // playWhenReady intacto
        assertEquals(1, engine.removeFromQueueCalls.size)
        assertEquals(1L, engine.removeFromQueueCalls[0].first)
    }

    @Test
    fun `duplicados - eliminar una aparicion conserva la otra con su identidad`() {
        val repetida = track(7L)
        manager.addToQueue(repetida)
        manager.addToQueue(repetida)
        val ids = manager.uiState.value.queue.map { it.entryId }
        assertEquals(2, ids.toSet().size)

        manager.removeFromQueue(ids[0])

        val restante = manager.uiState.value.queue.single()
        assertEquals(ids[1], restante.entryId) // la otra aparición conserva su identidad
        assertEquals(7L, restante.track.id)
    }

    @Test
    fun `eliminar la actual refleja la sucesora efectiva y conserva Shuffle y Repeat`() {
        manager.playQueue(threeTracks, 0)
        manager.toggleShuffle()
        manager.cycleRepeatMode() // ON + ONE
        val ids = manager.uiState.value.queue.map { it.entryId }

        manager.removeFromQueue(ids[0]) // la entrada ACTIVA

        val ui = manager.uiState.value
        assertEquals(listOf(2L, 3L), ui.queue.map { it.track.id })
        // Sucesora efectiva (reportada por el motor) reflejada por identidad.
        assertEquals(ids[1], ui.currentEntry?.entryId)
        assertTrue(ui.shuffleEnabled)
        assertEquals(RepeatMode.ONE, ui.repeatMode)
        // La entrada eliminada no queda referenciada.
        assertTrue(ids[0] !in ui.queue.map { it.entryId })
    }

    @Test
    fun `eliminar la actual sin sucesor detiene y la cola vacia queda ENDED`() {
        manager.addToQueue(track(5L))
        val unica = manager.uiState.value.queue.single().entryId

        manager.removeFromQueue(unica)

        val ui = manager.uiState.value
        assertTrue(ui.queue.isEmpty())
        assertEquals(-1, ui.currentIndex)
        assertNull(ui.currentEntry) // sin canción ficticia
        assertFalse(ui.hasQueue)
        assertEquals(PlaybackState.ENDED, ui.state) // D-09
    }

    @Test
    fun `removeFromQueue con entryId inexistente es un no-op controlado`() {
        manager.playQueue(threeTracks, 0)
        val antes = manager.uiState.value

        manager.removeFromQueue(999L)

        assertEquals(antes.queue.map { it.entryId }, manager.uiState.value.queue.map { it.entryId })
        assertEquals(antes.state, state) // sin error, sin cambios
        assertTrue(engine.removeFromQueueCalls.isEmpty()) // nunca llega al motor
    }

    @Test
    fun `un rechazo del remove reintenta la misma identidad y luego reconcilia`() {
        engine.removeFromQueueResult = QueueOpResult.REJECTED
        manager.playQueue(threeTracks, 0)
        val idActual = manager.uiState.value.currentEntry?.entryId

        manager.removeFromQueue(idActual!!)

        // Reintentos con la MISMA identidad (nunca una segunda eliminación).
        assertEquals(2, engine.removeFromQueueCalls.size)
        assertEquals(idActual, engine.removeFromQueueCalls[0].first)
        assertEquals(idActual, engine.removeFromQueueCalls[1].first)
        // Reconciliación H-02 verificada y publicación coherente.
        assertEquals(1, engine.restoreQueueCalls.size)
        assertEquals(listOf(2L, 3L), manager.uiState.value.queue.map { it.track.id })
    }

    @Test
    fun `un reintento tras rechazo no elimina una segunda entrada`() {
        engine.removeFromQueueResult = QueueOpResult.REJECTED
        manager.playQueue(threeTracks, 0)

        manager.removeFromQueue(1L)

        assertEquals(2, engine.removeFromQueueCalls.size)
        assertEquals(1L, engine.removeFromQueueCalls[0].first)
        assertEquals(1L, engine.removeFromQueueCalls[1].first)
        // Solo UNA entrada menos: [0, 2] con identidades intactas.
        assertEquals(listOf(0L, 2L), manager.uiState.value.queue.map { it.entryId })
    }

    @Test
    fun `un remove indeterminado bloquea y se resuelve con la misma operacion`() {
        manager.playQueue(threeTracks, 0)
        val ids = manager.uiState.value.queue.map { it.entryId }
        engine.removeFromQueueResult = QueueOpResult.INDETERMINATE

        manager.removeFromQueue(ids[0])

        assertEquals(PlaybackState.ERROR, state)
        assertEquals(3, manager.uiState.value.queue.size) // nada ficticio publicado

        // La nueva solicitud resuelve primero la MISMA operación (misma opId)
        // y solo después ejecuta la nueva.
        engine.removeFromQueueResult = QueueOpResult.APPLIED
        manager.removeFromQueue(ids[1])

        assertEquals(3, engine.removeFromQueueCalls.size)
        assertEquals(engine.removeFromQueueCalls[0].second, engine.removeFromQueueCalls[1].second)
        assertEquals(listOf(3L), manager.uiState.value.queue.map { it.track.id })
    }

    @Test
    fun `un fallo del motor en remove no publica estado ficticio`() {
        val throwingEngine = ThrowingPlayerEngine()
        val throwingManager = PlayerManager(throwingEngine)
        throwingManager.playQueue(threeTracks, 0)

        throwingManager.removeFromQueue(throwingManager.uiState.value.currentEntry?.entryId ?: -1L)

        // ltimo estado CONFIRMADO (con la entrada todavía), sin fingir la baja.
        assertEquals(3, throwingManager.uiState.value.queue.size)
        assertEquals(PlaybackState.ERROR, throwingManager.uiState.value.state)
    }

    // ── FASE 7D-2B.2.6: insertNext (siguiente efectiva, LIFO, D-02/D-07) ─────

    @Test
    fun `insertNext sobre cola vacia crea una entrada sin autoplay`() {
        manager.insertNext(track(5L))

        val ui = manager.uiState.value
        assertEquals(1, ui.queue.size)
        assertEquals(5L, ui.queue[0].track.id)
        assertEquals(0, ui.currentIndex)
        assertTrue(ui.hasQueue)
        assertFalse(engine.playWhenReady) // D-04: sin autoplay
        assertEquals(0, engine.playCalls)
    }

    @Test
    fun `insertNext conserva actual, posicion, pwr, shuffle y repeat`() {
        manager.playQueue(threeTracks, 0)
        engine.emitPosition(60_000L, 180_000L)
        manager.toggleShuffle()
        manager.cycleRepeatMode() // ONE
        val actual = manager.uiState.value.currentEntry

        manager.insertNext(track(9L))

        val ui = manager.uiState.value
        // Insertada inmediatamente después de la activa en el orden lógico.
        assertEquals(listOf(1L, 9L, 2L, 3L), ui.queue.map { it.track.id })
        assertEquals(actual?.entryId, ui.currentEntry?.entryId) // actual intacta
        assertEquals(60_000L, ui.positionMs) // posición intacta
        assertTrue(ui.shuffleEnabled) // Shuffle NO se desactiva (D-10 reservado)
        assertEquals(RepeatMode.ONE, ui.repeatMode) // Repeat intacto
        assertTrue(engine.playWhenReady)
    }

    @Test
    fun `insertNext en pausa no reanuda la reproduccion`() {
        manager.playQueue(threeTracks, 0)
        engine.emitState(PlaybackState.PAUSED)

        manager.insertNext(track(9L))

        assertEquals(PlaybackState.PAUSED, state)
        assertEquals(0, engine.playCalls)
        assertEquals(listOf(1L, 9L, 2L, 3L), manager.uiState.value.queue.map { it.track.id })
    }

    @Test
    fun `insertNext consecutivas cumplen LIFO tras la cancion actual`() {
        manager.playQueue(threeTracks, 0) // activa: track 1

        manager.insertNext(track(7L)) // B
        manager.insertNext(track(8L)) // C
        manager.insertNext(track(9L)) // D

        // D-07: A (actual) → D → C → B → resto.
        assertEquals(listOf(1L, 9L, 8L, 7L, 2L, 3L), manager.uiState.value.queue.map { it.track.id })
        assertEquals(1L, manager.uiState.value.currentTrack?.id)
    }

    @Test
    fun `insertNext con duplicados crea identidades distintas`() {
        val repetida = track(7L)
        manager.playQueue(threeTracks, 0)

        manager.insertNext(repetida)
        manager.insertNext(repetida)

        val ids = manager.uiState.value.queue.map { it.entryId }
        assertEquals(5, ids.size)
        assertEquals(5, ids.toSet().size) // identidades únicas (D-01)
        assertEquals(listOf(1L, 7L, 7L, 2L, 3L), manager.uiState.value.queue.map { it.track.id })
    }

    @Test
    fun `insertNext refleja la entrada activa reportada por el motor`() {
        manager.playQueue(threeTracks, 0)
        val actual = manager.uiState.value.currentEntry
        engine.insertNextResult = QueueOpResult.APPLIED

        manager.insertNext(track(9L))

        assertEquals(1, engine.insertNextCalls.size)
        // La entrada activa real (reportada por el motor) se refleja por identidad.
        assertEquals(actual?.entryId, manager.uiState.value.currentEntry?.entryId)
    }

    @Test
    fun `un rechazo del insertNext reintenta la misma entrada y luego reconcilia`() {
        engine.insertNextResult = QueueOpResult.REJECTED
        manager.playQueue(threeTracks, 0)
        val idAntes = manager.uiState.value.queue.map { it.entryId }

        manager.insertNext(track(9L))

        assertEquals(2, engine.insertNextCalls.size)
        assertEquals(
            engine.insertNextCalls[0].first.entryId,
            engine.insertNextCalls[1].first.entryId,
        )
        assertEquals(1, engine.restoreQueueCalls.size) // H-02
        assertEquals(
            manager.uiState.value.queue.map { it.entryId },
            engine.restoreQueueCalls[0].first.map { it.entryId },
        )
        assertEquals(listOf(1L, 9L, 2L, 3L), manager.uiState.value.queue.map { it.track.id })
    }

    @Test
    fun `un insertNext indeterminado bloquea y se resuelve con la misma operacion`() {
        manager.playQueue(threeTracks, 0)
        engine.holdInsertResults = true

        manager.insertNext(track(7L))
        assertEquals(1, engine.insertNextCalls.size)

        engine.completePendingInsertResults(QueueOpResult.INDETERMINATE)
        assertEquals(PlaybackState.ERROR, state)
        assertEquals(3, manager.uiState.value.queue.size) // sin ficticio

        engine.holdInsertResults = false
        engine.insertNextResult = QueueOpResult.APPLIED
        manager.insertNext(track(8L))

        // Resolución idempotente (misma opId) y luego la nueva operación.
        assertEquals(3, engine.insertNextCalls.size)
        assertEquals(engine.insertNextCalls[0].second, engine.insertNextCalls[1].second)
        assertEquals(
            listOf(1L, 8L, 7L, 2L, 3L),
            manager.uiState.value.queue.map { it.track.id },
        )
    }

    @Test
    fun `un fallo del motor en insertNext no publica estado ficticio`() {
        val throwingEngine = ThrowingPlayerEngine()
        val throwingManager = PlayerManager(throwingEngine)
        throwingManager.playQueue(threeTracks, 0)

        throwingManager.insertNext(track(9L))

        // Estado CONFIRMADO previo (sin la entrada insertada), sin fingir.
        assertEquals(3, throwingManager.uiState.value.queue.size)
        assertEquals(listOf(1L, 2L, 3L), throwingManager.uiState.value.queue.map { it.track.id })
        assertEquals(PlaybackState.ERROR, throwingManager.uiState.value.state)
    }

    // ── FASE 7D-2B.2.7: moveQueueEntry (D-05/D-10) ───────────────────────────

    @Test
    fun `moveQueueEntry mueve hacia delante con la regla from-to`() {
        manager.playQueue(threeTracks, 0)
        val ids = manager.uiState.value.queue.map { it.entryId }

        manager.moveQueueEntry(ids[0], 2)

        assertEquals(listOf(2L, 3L, 1L), manager.uiState.value.queue.map { it.track.id })
        assertEquals(Triple<Long, Int, String>(ids[0], 2, engine.moveQueueEntryCalls[0].third),
                engine.moveQueueEntryCalls[0].let { Triple(it.first, it.second, it.third) })
    }

    @Test
    fun `moveQueueEntry mueve hacia atras`() {
        manager.playQueue(threeTracks, 0)
        val ids = manager.uiState.value.queue.map { it.entryId }

        manager.moveQueueEntry(ids[2], 0)

        assertEquals(listOf(3L, 1L, 2L), manager.uiState.value.queue.map { it.track.id })
    }

    @Test
    fun `mover la cancion actual conserva su identidad`() {
        manager.playQueue(threeTracks, 2) // activa: track 3
        val activa = manager.uiState.value.currentEntry?.entryId

        manager.moveQueueEntry(activa!!, 0)

        val ui = manager.uiState.value
        assertEquals(listOf(3L, 1L, 2L), ui.queue.map { it.track.id })
        assertEquals(activa, ui.currentEntry?.entryId) // MISMA canción actual
        assertEquals(0, ui.currentIndex) // su índice cambió: no es identidad
    }

    @Test
    fun `mover entradas anterior y posterior conserva la cancion actual`() {
        manager.playQueue(threeTracks, 1) // activa: track 2
        val activa = manager.uiState.value.currentEntry?.entryId
        val ids = manager.uiState.value.queue.map { it.entryId }

        manager.moveQueueEntry(ids[0], 1) // ANTERIOR a la actual
        assertEquals(activa, manager.uiState.value.currentEntry?.entryId)

        manager.moveQueueEntry(ids[2], 0) // POSTERIOR a la actual
        assertEquals(activa, manager.uiState.value.currentEntry?.entryId)
    }

    @Test
    fun `moveQueueEntry con duplicados mueve solo la aparicion elegida`() {
        manager.playQueue(listOf(track(1L), track(7L), track(7L), track(2L)), 1)
        val ids = manager.uiState.value.queue.map { it.entryId }

        manager.moveQueueEntry(ids[1], 3) // la PRIMERA aparición del duplicado

        assertEquals(listOf(1L, 7L, 2L, 7L), manager.uiState.value.queue.map { it.track.id })
        assertEquals(ids[1], manager.uiState.value.queue[3].entryId)
    }

    @Test
    fun `moveQueueEntry con from igual a to es un no-op que no desactiva Shuffle`() {
        manager.playQueue(threeTracks, 1)
        manager.toggleShuffle() // Shuffle ON
        val ids = manager.uiState.value.queue.map { it.entryId }
        val antes = manager.uiState.value

        manager.moveQueueEntry(ids[1], 1)

        assertTrue(manager.uiState.value.shuffleEnabled) // D-10: no-op no toca Shuffle
        assertEquals(antes.queue.map { it.entryId }, manager.uiState.value.queue.map { it.entryId })
        assertTrue(engine.moveQueueEntryCalls.isEmpty()) // ni llega al motor
    }

    @Test
    fun `moveQueueEntry normaliza destinos invalidos en el modelo`() {
        manager.playQueue(threeTracks, 0)
        val ids = manager.uiState.value.queue.map { it.entryId }

        manager.moveQueueEntry(ids[0], -5) // negativo → 0 (no-op tras normalizar)
        assertEquals(listOf(1L, 2L, 3L), manager.uiState.value.queue.map { it.track.id })

        manager.moveQueueEntry(ids[0], 99) // excesivo → último
        assertEquals(listOf(2L, 3L, 1L), manager.uiState.value.queue.map { it.track.id })
    }

    @Test
    fun `moveQueueEntry con Shuffle activo refleja D-10 de inmediato`() {
        manager.playQueue(threeTracks, 0)
        manager.toggleShuffle() // ON
        val ids = manager.uiState.value.queue.map { it.entryId }
        engine.holdMoveResults = true

        manager.moveQueueEntry(ids[0], 2)

        // D-10: Shuffle OFF se refleja de INMEDIATO (antes de la confirmación)
        // y jamás se reactiva.
        assertFalse(manager.uiState.value.shuffleEnabled)
        engine.completePendingMoveResults(QueueOpResult.APPLIED)
        assertFalse(manager.uiState.value.shuffleEnabled)
        assertEquals(listOf(2L, 3L, 1L), manager.uiState.value.queue.map { it.track.id })
    }

    @Test
    fun `un rechazo del move reintenta y luego reconcilia`() {
        engine.moveQueueEntryResult = QueueOpResult.REJECTED
        manager.playQueue(threeTracks, 0)
        val ids = manager.uiState.value.queue.map { it.entryId }

        manager.moveQueueEntry(ids[0], 2)

        assertEquals(2, engine.moveQueueEntryCalls.size)
        assertEquals(ids[0], engine.moveQueueEntryCalls[0].first) // misma identidad
        assertEquals(2, engine.moveQueueEntryCalls[0].second) // mismo destino
        assertEquals(1, engine.restoreQueueCalls.size) // reconciliación H-02
        assertEquals(listOf(2L, 3L, 1L), manager.uiState.value.queue.map { it.track.id })
    }

    @Test
    fun `un move indeterminado bloquea y se resuelve con la misma operacion`() {
        manager.playQueue(threeTracks, 0)
        val ids = manager.uiState.value.queue.map { it.entryId }
        engine.holdMoveResults = true

        manager.moveQueueEntry(ids[0], 2) // queda INDETERMINADO
        engine.completePendingMoveResults(QueueOpResult.INDETERMINATE)
        assertEquals(PlaybackState.ERROR, state)
        assertEquals(listOf(1L, 2L, 3L), manager.uiState.value.queue.map { it.track.id }) // sin ficticio

        // La nueva solicitud resuelve primero la MISMA operación (misma opId,
        // idempotente) y solo después ejecuta la nueva (un movimiento real).
        engine.holdMoveResults = false
        engine.moveQueueEntryResult = QueueOpResult.APPLIED
        manager.moveQueueEntry(ids[2], 0)

        assertEquals(3, engine.moveQueueEntryCalls.size)
        assertEquals(engine.moveQueueEntryCalls[0].third, engine.moveQueueEntryCalls[1].third) // misma opId
        assertEquals(listOf(3L, 2L, 1L), manager.uiState.value.queue.map { it.track.id })
    }

    @Test
    fun `FIFO global entre add, move, insert y remove`() {
        engine.holdAddResults = true
        engine.holdInsertResults = true
        engine.holdMoveResults = true
        manager.playQueue(threeTracks, 0) // ids 0,1,2
        val ids = manager.uiState.value.queue.map { it.entryId }

        manager.addToQueue(track(9L))       // en vuelo
        manager.moveQueueEntry(ids[0], 2)   // en espera
        manager.insertNext(track(8L))       // en espera
        manager.removeFromQueue(ids[1])     // en espera
        assertEquals(1, engine.addToQueueCalls.size + engine.insertNextCalls.size + engine.moveQueueEntryCalls.size + engine.removeFromQueueCalls.size)

        engine.holdAddResults = false
        engine.completePendingAddResults(QueueOpResult.APPLIED)
        engine.holdMoveResults = false
        engine.completePendingMoveResults(QueueOpResult.APPLIED)
        engine.holdInsertResults = false
        engine.completePendingInsertResults(QueueOpResult.APPLIED)

        // Orden FIFO aplicado: add(9) → move(t1 al índice 2) → insert(8 tras
        // la activa) → remove(ids[1]=t2). Resultado: [t3, t1, t8, t9].
        assertEquals(listOf(3L, 1L, 8L, 9L), manager.uiState.value.queue.map { it.track.id })
    }

    @Test
    fun `un fallo del motor en move no publica estado ficticio`() {
        val throwingEngine = ThrowingPlayerEngine()
        val throwingManager = PlayerManager(throwingEngine)
        throwingManager.playQueue(threeTracks, 0)

        throwingManager.moveQueueEntry(0L, 2)

        assertEquals(listOf(1L, 2L, 3L), throwingManager.uiState.value.queue.map { it.track.id })
        assertEquals(PlaybackState.ERROR, throwingManager.uiState.value.state)
    }

    /**
     * Motor cuyas acciones lanzan una excepción: verifica que
     * [PlayerManager.runEngine] la convierte en estado de error.
     */
    private class ThrowingPlayerEngine : PlayerEngine {
        override fun setQueue(entries: List<QueueEntry>, startIndex: Int, playWhenReady: Boolean) {
            throw IllegalStateException("motor roto")
        }

        override fun addToQueue(
            entry: QueueEntry,
            opId: String,
            onResult: (QueueOpResult) -> Unit,
        ) {
            throw IllegalStateException("motor roto")
        }

        override fun restoreQueue(
            entries: List<QueueEntry>,
            activeEntryId: Long?,
            onResult: (QueueOpResult) -> Unit,
        ) {
            throw IllegalStateException("motor roto")
        }

        override fun removeFromQueue(
            entryId: Long,
            opId: String,
            onResult: (QueueOpResult, Long?) -> Unit,
        ) {
            throw IllegalStateException("motor roto")
        }

        override fun insertNext(
            entry: QueueEntry,
            opId: String,
            onResult: (QueueOpResult, Long?) -> Unit,
        ) {
            throw IllegalStateException("motor roto")
        }

        override fun moveQueueEntry(
            entryId: Long,
            destinationIndex: Int,
            opId: String,
            onResult: (QueueOpResult, Long?) -> Unit,
        ) {
            throw IllegalStateException("motor roto")
        }

        override fun play() = Unit
        override fun pause() = Unit
        override fun seekTo(index: Int, positionMs: Long) = Unit
        override fun seekToPosition(positionMs: Long) = Unit
        override fun seekToNext() = Unit
        override fun seekToPrevious() = Unit
        override fun setRepeatMode(mode: RepeatMode) = Unit
        override fun setShuffleModeEnabled(enabled: Boolean) = Unit
        override fun addListener(listener: PlayerEngine.Listener) = Unit
        override fun removeListener(listener: PlayerEngine.Listener) = Unit
    }
}
