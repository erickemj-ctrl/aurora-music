package com.auroramusic.app.player

/**
 * Doble falso de [PlayerEngine] para las pruebas JVM de FASE 4.
 *
 * Simula un motor con cola: registra cada comando recibido (para afirmar
 * la delegación) y permite emitir eventos al estilo de
 * [MediaControllerEngine]. La navegación siguiente/anterior con
 * repetición se aproxima AQUÍ solo para poder verificar que
 * [PlayerManager] sigue el índice correcto; la semántica real es la de
 * Media3 (`Timeline`, verificada por bytecode en la auditoría previa de
 * FASE 4) y no se duplica en el código de producción.
 */
class FakePlayerEngine : PlayerEngine {

    /** Comandos recibidos, en orden de llegada. */
    val commands = mutableListOf<String>()

    /**
     * Entradas recibidas, con identidad de aparición (FASE 7D-2B.2.1): el
     * doble conserva los [QueueEntry] tal cual llegan, sin regenerar nunca
     * sus `entryId`.
     */
    var queue: List<QueueEntry> = emptyList()
    var currentIndex: Int = -1

    /**
     * Representación de los `MediaItem.mediaId` que el motor real crearía:
     * misma regla que producción ([MediaControllerEngine], `mediaId` =
     * `entryId.toString()`). Permite verificar que cada aparición llega con
     * identidad distinta sin simular pruebas reales de Media3.
     */
    val mediaIds: List<String>
        get() = queue.map { it.entryId.toString() }

    /** Modo de repetición realmente aplicado al «motor» (sin choque de JVM con el interfaz). */
    var appliedRepeatMode: RepeatMode = RepeatMode.OFF

    var shuffleEnabled: Boolean = false
    var playWhenReady: Boolean = false

    val seekToCalls = mutableListOf<Pair<Int, Long>>()
    val seekPositionCalls = mutableListOf<Long>()
    var playCalls = 0
    var pauseCalls = 0

    private val listeners = mutableListOf<PlayerEngine.Listener>()

    override fun setQueue(entries: List<QueueEntry>, startIndex: Int, playWhenReady: Boolean) {
        commands += "setQueue(${entries.size}, $startIndex, $playWhenReady)"
        queue = entries
        currentIndex = startIndex
        this.playWhenReady = playWhenReady
    }

    /** Llamadas a [addToQueue] (entrada + `opId`), en orden de llegada. */
    val addToQueueCalls = mutableListOf<Pair<QueueEntry, String>>()

    /** Resultado que el doble devuelve en [addToQueue]. */
    var addToQueueResult: QueueOpResult = QueueOpResult.APPLIED

    /** `true` para retener los resultados (pruebas de FIFO y de indeterminación). */
    var holdAddResults = false

    private val pendingAddCallbacks = mutableListOf<(QueueOpResult) -> Unit>()

    override fun addToQueue(entry: QueueEntry, opId: String, onResult: (QueueOpResult) -> Unit) {
        commands += "addToQueue(${entry.entryId}, $opId)"
        addToQueueCalls += entry to opId
        // Comportamiento idempotente del motor real: solo APPLIED inserta.
        if (addToQueueResult == QueueOpResult.APPLIED) queue = queue + entry
        if (holdAddResults) {
            pendingAddCallbacks += onResult
        } else {
            onResult(addToQueueResult)
        }
    }

    /** Completa los resultados retenidos con [result]. */
    fun completePendingAddResults(result: QueueOpResult) {
        val callbacks = pendingAddCallbacks.toList()
        pendingAddCallbacks.clear()
        callbacks.forEach { it(result) }
    }

    /** Llamadas a [insertNext] (entrada + `opId`), en orden. */
    val insertNextCalls = mutableListOf<Pair<QueueEntry, String>>()

    /** Resultado que el doble devuelve en [insertNext]. */
    var insertNextResult: QueueOpResult = QueueOpResult.APPLIED

    /** `true` para retener los resultados de [insertNext] (pruebas de FIFO). */
    var holdInsertResults = false

    private val pendingInsertCallbacks = mutableListOf<Pair<QueueEntry, (QueueOpResult, Long?) -> Unit>>()

    override fun insertNext(
        entry: QueueEntry,
        opId: String,
        onResult: (QueueOpResult, Long?) -> Unit,
    ) {
        commands += "insertNext(${entry.entryId}, $opId)"
        insertNextCalls += entry to opId
        if (holdInsertResults) {
            pendingInsertCallbacks += entry to onResult
        } else {
            deliverInsert(entry, insertNextResult, onResult)
        }
    }

    /** Como el motor real: la inserción solo se aplica con APPLIED. */
    private fun deliverInsert(entry: QueueEntry, result: QueueOpResult, onResult: (QueueOpResult, Long?) -> Unit) {
        if (result == QueueOpResult.APPLIED) {
            // Comportamiento del motor real: inserta tras la activa; las
            // inserciones consecutivas resultan LIFO (D-07).
            val at = if (queue.isEmpty() || currentIndex < 0) queue.size else currentIndex + 1
            queue = queue.toMutableList().apply { add(at, entry) }
            if (queue.size == 1) currentIndex = 0
        }
        onResult(result, queue.getOrNull(currentIndex)?.entryId)
    }

    /** Completa los resultados de [insertNext] retenidos. */
    fun completePendingInsertResults(result: QueueOpResult) {
        val pendientes = pendingInsertCallbacks.toList()
        pendingInsertCallbacks.clear()
        pendientes.forEach { (entry, callback) -> deliverInsert(entry, result, callback) }
    }

    /** Llamadas a [moveQueueEntry] (entryId + destino + `opId`), en orden. */
    val moveQueueEntryCalls = mutableListOf<Triple<Long, Int, String>>()

    /** Resultado que el doble devuelve en [moveQueueEntry]. */
    var moveQueueEntryResult: QueueOpResult = QueueOpResult.APPLIED

    /** `true` para retener los resultados de [moveQueueEntry] (pruebas FIFO). */
    var holdMoveResults = false

    private val pendingMoveCallbacks = mutableListOf<(QueueOpResult, Long?) -> Unit>()

    override fun moveQueueEntry(
        entryId: Long,
        destinationIndex: Int,
        opId: String,
        onResult: (QueueOpResult, Long?) -> Unit,
    ) {
        commands += "moveQueueEntry($entryId, $destinationIndex, $opId)"
        moveQueueEntryCalls += Triple(entryId, destinationIndex, opId)
        if (holdMoveResults) {
            pendingMoveCallbacks += onResult
        } else {
            deliverMove(entryId, destinationIndex, moveQueueEntryResult, onResult)
        }
    }

    /** Como el motor real: el movimiento solo se aplica con APPLIED. */
    private fun deliverMove(
        entryId: Long,
        destinationIndex: Int,
        result: QueueOpResult,
        onResult: (QueueOpResult, Long?) -> Unit,
    ) {
        if (result == QueueOpResult.APPLIED) {
            // Regla from → to idéntica a la de Media3 y del modelo.
            val from = queue.indexOfFirst { it.entryId == entryId }
            if (from >= 0 && destinationIndex in queue.indices && from != destinationIndex) {
                val activaId = queue.getOrNull(currentIndex)?.entryId
                val entrada = queue.toMutableList().removeAt(from)
                queue = queue.toMutableList().apply { add(destinationIndex, entrada) }
                currentIndex = activaId?.let { id -> queue.indexOfFirst { it.entryId == id } } ?: -1
            }
        }
        onResult(result, queue.getOrNull(currentIndex)?.entryId)
    }

    /** Completa los resultados de [moveQueueEntry] retenidos. */
    fun completePendingMoveResults(result: QueueOpResult) {
        val pendientes = pendingMoveCallbacks.toList()
        pendingMoveCallbacks.clear()
        pendientes.forEach { callback -> callback(result, queue.getOrNull(currentIndex)?.entryId) }
    }

    /** Llamadas a [restoreQueue] (entradas + entrada activa esperada). */
    val restoreQueueCalls = mutableListOf<Pair<List<QueueEntry>, Long?>>()

    /** Resultado que el doble devuelve en [restoreQueue]. */
    var restoreQueueResult: QueueOpResult = QueueOpResult.APPLIED

    override fun restoreQueue(
        entries: List<QueueEntry>,
        activeEntryId: Long?,
        onResult: (QueueOpResult) -> Unit,
    ) {
        commands += "restoreQueue(${entries.size}, $activeEntryId)"
        restoreQueueCalls += entries to activeEntryId
        if (restoreQueueResult == QueueOpResult.APPLIED) {
            // El motor "reconstruido" queda como el modelo (identidades iguales).
            queue = entries
            currentIndex = entries.indexOfFirst { it.entryId == activeEntryId }
        }
        onResult(restoreQueueResult)
    }

    /** Llamadas a [removeFromQueue] (entryId + `opId`), en orden. */
    val removeFromQueueCalls = mutableListOf<Pair<Long, String>>()

    /** Resultado que el doble devuelve en [removeFromQueue]. */
    var removeFromQueueResult: QueueOpResult = QueueOpResult.APPLIED

    /** `true` para NO eliminar en el doble aunque el resultado sea APPLIED. */
    var skipRemoveEffect = false

    override fun removeFromQueue(
        entryId: Long,
        opId: String,
        onResult: (QueueOpResult, Long?) -> Unit,
    ) {
        commands += "removeFromQueue($entryId, $opId)"
        removeFromQueueCalls += entryId to opId
        var currentAfter: Long? = null
        if (removeFromQueueResult == QueueOpResult.APPLIED && !skipRemoveEffect) {
            val index = queue.indexOfFirst { it.entryId == entryId }
            if (index >= 0) {
                queue = queue.filterNot { it.entryId == entryId }
                currentIndex = when {
                    queue.isEmpty() -> -1
                    index < currentIndex -> currentIndex - 1
                    else -> currentIndex.coerceAtMost(queue.lastIndex)
                }
            }
            currentAfter = queue.getOrNull(currentIndex)?.entryId
        }
        onResult(removeFromQueueResult, currentAfter)
    }

    override fun play() {
        commands += "play"
        playCalls++
        playWhenReady = true
        emitState(PlaybackState.PLAYING)
    }

    override fun pause() {
        commands += "pause"
        pauseCalls++
        playWhenReady = false
        emitState(PlaybackState.PAUSED)
    }

    override fun seekTo(index: Int, positionMs: Long) {
        commands += "seekTo($index, $positionMs)"
        seekToCalls += index to positionMs
        if (index in queue.indices) {
            currentIndex = index
            emitIndex(index)
        }
    }

    override fun seekToPosition(positionMs: Long) {
        commands += "seekToPosition($positionMs)"
        seekPositionCalls += positionMs
    }

    override fun seekToNext() {
        commands += "seekToNext"
        val target = nextIndex()
        if (target != null && target != currentIndex) {
            currentIndex = target
            emitIndex(target)
        }
    }

    override fun seekToPrevious() {
        commands += "seekToPrevious"
        val target = previousIndex()
        if (target != null && target != currentIndex) {
            currentIndex = target
            emitIndex(target)
        }
    }

    override fun setRepeatMode(mode: RepeatMode) {
        commands += "setRepeatMode($mode)"
        appliedRepeatMode = mode
    }

    override fun setShuffleModeEnabled(enabled: Boolean) {
        commands += "setShuffleModeEnabled($enabled)"
        shuffleEnabled = enabled
    }

    override fun addListener(listener: PlayerEngine.Listener) {
        listeners += listener
    }

    override fun removeListener(listener: PlayerEngine.Listener) {
        listeners -= listener
    }

    // ── Emisión de eventos (simula los callbacks reales) ────────────────────

    fun emitState(state: PlaybackState) {
        listeners.forEach { it.onStateChanged(state) }
    }

    fun emitIndex(index: Int) {
        listeners.forEach { it.onMediaIndexChanged(index) }
    }

    fun emitPosition(positionMs: Long, durationMs: Long) {
        listeners.forEach { it.onPositionChanged(positionMs, durationMs) }
    }

    fun emitError(message: String) {
        listeners.forEach { it.onError(message) }
    }

    // ── Aproximación de la semántica de Timeline (solo simulación) ──────────

    private fun nextIndex(): Int? {
        if (queue.isEmpty()) return null
        return when (appliedRepeatMode) {
            RepeatMode.ONE -> currentIndex
            RepeatMode.ALL -> if (currentIndex >= queue.lastIndex) 0 else currentIndex + 1
            RepeatMode.OFF -> if (currentIndex >= queue.lastIndex) null else currentIndex + 1
        }
    }

    private fun previousIndex(): Int? {
        if (queue.isEmpty()) return null
        return when (appliedRepeatMode) {
            RepeatMode.ONE -> currentIndex
            RepeatMode.ALL -> if (currentIndex <= 0) queue.lastIndex else currentIndex - 1
            RepeatMode.OFF -> if (currentIndex <= 0) null else currentIndex - 1
        }
    }
}
