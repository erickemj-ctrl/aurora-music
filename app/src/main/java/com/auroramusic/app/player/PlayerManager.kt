package com.auroramusic.app.player

import com.auroramusic.app.domain.library.Track
import com.auroramusic.app.domain.playback.PlaybackSessionDefaults
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Capa de coordinación del reproductor (FASE 4): **PlayerManager**.
 *
 * Singleton inyectado por Hilt: una única cola y un único [uiState] para
 * toda la app. Es la ÚNICA puerta de la UI hacia la reproducción:
 *
 * - Biblioteca, mini-barra y pantalla Reproductor hablan solo con esta
 *   clase (nunca con ExoPlayer ni con `MediaController`).
 * - Mantiene la cola en memoria ([PlaybackQueue]) y refleja los eventos
 *   del motor en [uiState] con los ocho estados de [PlaybackState].
 * - Cualquier fallo se convierte en [PlaybackState.ERROR] con mensaje:
 *   la UI lo muestra y la aplicación no se cae.
 *
 * Todas las llamadas al motor pasan por [runEngine]: una excepción
 * inesperada se transforma en estado de error, jamás en un crash.
 *
 * @param engine motor de reproducción (real en app, falso en pruebas).
 * @param sessionDefaults predeterminados persistidos para nuevas sesiones
 *   (FASE 6-2.3.1). Por defecto, los seguros OFF/OFF (mismo comportamiento
 *   histórico); la app inyecta el repositorio de preferencias.
 */
@Singleton
class PlayerManager @Inject constructor(
    private val engine: PlayerEngine,
    private val sessionDefaults: PlaybackSessionDefaults = PlaybackSessionDefaults.SAFE,
) {

    private val _uiState = MutableStateFlow(PlaybackUiState())
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    /** Cola en memoria (orden e índice activo). */
    private val queue = PlaybackQueue()

    // P3.7-C30: crossfade entre canciones.
    private val _crossfadeDurationMs = MutableStateFlow(0L)
    val crossfadeDurationMs: StateFlow<Long> = _crossfadeDurationMs.asStateFlow()
    private var crossfadeJob: kotlinx.coroutines.Job? = null
    private var isFadingOut = false

    fun setCrossfadeDuration(ms: Long) {
        _crossfadeDurationMs.value = ms.coerceIn(0L, 12_000L)
        if (ms <= 0L) {
            crossfadeJob?.cancel()
            engine.setVolume(1f)
            isFadingOut = false
        }
    }

    private fun startFadeOut(durationMs: Long) {
        if (durationMs <= 0L || isFadingOut) return
        isFadingOut = true
        crossfadeJob?.cancel()
        crossfadeJob = kotlinx.coroutines.MainScope().launch {
            val steps = (durationMs / 50L).toInt().coerceAtLeast(1)
            val stepDelay = durationMs / steps
            for (i in 0..steps) {
                val volume = 1f - (i.toFloat() / steps)
                engine.setVolume(volume)
                kotlinx.coroutines.delay(stepDelay)
            }
            engine.setVolume(0f)
            isFadingOut = false
        }
    }

    private fun startFadeIn(durationMs: Long) {
        if (durationMs <= 0L) return
        crossfadeJob?.cancel()
        isFadingOut = false
        engine.setVolume(0f)
        crossfadeJob = kotlinx.coroutines.MainScope().launch {
            val steps = (durationMs / 50L).toInt().coerceAtLeast(1)
            val stepDelay = durationMs / steps
            for (i in 0..steps) {
                val volume = i.toFloat() / steps
                engine.setVolume(volume)
                kotlinx.coroutines.delay(stepDelay)
            }
            engine.setVolume(1f)
        }
    }

    private val engineListener = object : PlayerEngine.Listener {
        override fun onStateChanged(state: PlaybackState) = onEngineStateChanged(state)
        override fun onMediaIndexChanged(index: Int) = onEngineIndexChanged(index)
        override fun onPositionChanged(positionMs: Long, durationMs: Long) =
            onEnginePositionChanged(positionMs, durationMs)
        override fun onError(message: String) = onEngineError(message)
    }

    init {
        engine.addListener(engineListener)
    }

    // ── Acciones de la UI ───────────────────────────────────────────────────

    /**
     * Carga [items] como cola nueva y arranca en [startIndex].
     *
     * Toda carga de cola nueva es una **sesión nueva** (FASE 6-2.3.1): se
     * aplican los predeterminados persistidos de aleatorio y repetición
     * (y se sincronizan con el motor). Los cambios de pista dentro de la
     * sesión ([playFromIndex], [next], [previous]) **no** tocan estos valores.
     *
     * El estado pasa a [PlaybackState.LOADING] antes de llamar al motor
     * (los eventos reales del motor lo sustituirán enseguida). Un índice
     * fuera de rango se acota; una lista vacía se ignora.
     */
    fun playQueue(items: List<Track>, startIndex: Int) {
        if (items.isEmpty()) return
        val index = queue.setQueue(items, startIndex)
        val shuffle = sessionDefaults.shuffleEnabled
        val repeat = sessionDefaults.repeatMode
        _uiState.value = PlaybackUiState(
            state = PlaybackState.LOADING,
            queue = queue.snapshot(),
            currentIndex = index,
            shuffleEnabled = shuffle,
            repeatMode = repeat,
        )
        runEngine {
            engine.setShuffleModeEnabled(shuffle)
            engine.setRepeatMode(repeat)
            // El motor recibe las ENTRADAS con su identidad (FASE 7D-2B.2.1):
            // cada QueueEntry conserva su entryId hasta Media3, donde se
            // convierte en MediaItem.mediaId (una entrada = una aparición =
            // un MediaItem; los duplicados no colisionan).
            engine.setQueue(queue.snapshot(), index, playWhenReady = true)
        }
    }

    /**
     * Reproduce la pista [index] de la cola ya cargada (tocar una fila de
     * la lista). Índice fuera de rango o cola vacía: no hace nada.
     */
    fun playFromIndex(index: Int) {
        if (queue.isEmpty() || index !in queue.tracks.indices) return
        queue.updateCurrentIndex(index)
        _uiState.value = _uiState.value.copy(
            state = PlaybackState.LOADING,
            currentIndex = index,
            positionMs = 0L,
            errorMessage = null,
        )
        runEngine {
            engine.seekTo(index, 0L)
            engine.play()
        }
    }

    /** Alterna reproducir/pausar (con cola vacía no hace nada). */
    fun togglePlayPause() {
        if (queue.isEmpty()) return
        // «Pausar» mientras esté en marcha (sonando, cargando o
        // preparándose); «reproducir» en cualquier otro estado (pausa,
        // fin de cola → reinicia, error → reintenta).
        val active = _uiState.value.isPlaybackActive
        runEngine {
            if (active) engine.pause() else engine.play()
        }
    }

    /** Siguiente pista: delegado al motor (misma semántica que la notificación). */
    fun next() {
        if (queue.isEmpty()) return
        runEngine { engine.seekToNext() }
    }

    /** Pista anterior: delegada al motor (misma semántica que la notificación). */
    fun previous() {
        if (queue.isEmpty()) return
        runEngine { engine.seekToPrevious() }
    }

    /** Busca en la pista actual (milisegundos; los negativos se acotan a 0). */
    fun seekTo(positionMs: Long) {
        if (queue.isEmpty()) return
        runEngine { engine.seekToPosition(positionMs.coerceAtLeast(0L)) }
    }

    /** Activa o desactiva el aleatorio (estado y motor quedan sincronizados). */
    fun toggleShuffle() {
        val enabled = !_uiState.value.shuffleEnabled
        _uiState.value = _uiState.value.copy(shuffleEnabled = enabled)
        runEngine { engine.setShuffleModeEnabled(enabled) }
    }

    /** Cicla el modo de repetición: Off → One → All → Off. */
    fun cycleRepeatMode() {
        val mode = _uiState.value.repeatMode.next()
        _uiState.value = _uiState.value.copy(repeatMode = mode)
        runEngine { engine.setRepeatMode(mode) }
    }

    // ── Operaciones incrementales de cola (FASE 7D-2B.2.4) ──────────────────

    /** Solicitudes pendientes: FIFO, una operación en vuelo por vez (§6). */
    private val pendingOps = ArrayDeque<() -> Unit>()

    /** Operación incremental en vuelo. */
    private var opInFlight = false

    /** `true` tras un resultado [QueueOpResult.INDETERMINATE]: mutaciones bloqueadas. */
    private var mutationsBlocked = false

    /** Operación indeterminada (entrada + `opId`) pendiente de resolución. */
    private var indeterminateRetry: (() -> Unit)? = null

    /**
     * `true` si existe una INCONSISTENCIA real modelo↔motor (la reconstrucción
     * falló): las mutaciones quedan bloqueadas hasta reconciliar (H-02b).
     */
    private var inconsistent = false

    /** Identificadores de operación: únicos y jamás reutilizados. */
    private var opCounter = 0L

    /**
     * Añade [track] al FINAL de la cola (FASE 7D-2B.2.4; D-01…D-04).
     *
     * Protocolo de confirmación (§5): la entrada se genera con identidad nueva
     * ([PlaybackQueue.append], modelo = intención) pero **no se publica** en
     * la UI hasta que Media3 confirma la inserción; jamás se muestra una cola
     * ficticia. Con cola vacía crea una cola de una entrada **sin autoplay**
     * (D-04). No altera la canción actual, la posición, `playWhenReady`,
     * Shuffle ni Repeat. Duplicados: cada llamada es una aparición nueva con
     * `entryId` propio (D-01).
     */
    fun addToQueue(track: Track) {
        pendingOps.addLast { executeAdd(track) }
        drainPendingOps()
    }

    /**
     * Elimina UNA aparición de la cola por identidad (FASE 7D-2B.2.5; D-01 y
     * D-03).
     *
     * La búsqueda es por [QueueEntry.entryId] (nunca por `Track.id`, URI ni
     * posición): los duplicados son independientes y solo desaparece la
     * aparición elegida (D-01). Con `entryId` inexistente es un **no-op
     * controlado** (sin cambios, sin error). Si la entrada eliminada es la
     * ACTIVA, el motor aplica la secuencia coordinada D-03 (sucesora efectiva
     * o detención) y su resultado se refleja en el modelo **por identidad**.
     * Protocolo de confirmación idéntico al de [addToQueue]: nada se publica
     * hasta que Media3 confirma; ante incertidumbre, bloqueo y reconciliación.
     */
    fun removeFromQueue(entryId: Long) {
        pendingOps.addLast { executeRemove(entryId) }
        drainPendingOps()
    }

    /**
     * Inserta [track] como siguiente canción EFECTIVA (FASE 7D-2B.2.6;
     * «Reproducir a continuación», D-02 y D-07).
     *
     * Con cola vacía se comporta como [addToQueue] (D-04: una entrada, sin
     * autoplay). El motor garantiza la garantía D-02 (también con Shuffle,
     * reordenando su cadena interna — jamás desactivándolo) y la política LIFO
     * entre inserciones consecutivas (D-07). Conserva la entrada activa, su
     * posición, `playWhenReady`, Shuffle y Repeat, y el orden relativo del
     * resto. Mismo protocolo de confirmación que [addToQueue]/[removeFromQueue]:
     * nada se publica hasta que Media3 confirma; ante incertidumbre, bloqueo y
     * reconciliación H-02/H-02b.
     */
    fun insertNext(track: Track) {
        pendingOps.addLast { executeInsertNext(track) }
        drainPendingOps()
    }

    /**
     * Mueve una aparición a otra posición del orden (FASE 7D-2B.2.7; «Reordenar»,
     * D-05 y D-10).
     *
     * Identificación por [QueueEntry.entryId] (los índices nunca son
     * identidad). El destino se **normaliza** en el modelo; origen inexistente
     * o destino idéntico = **no-op controlado** (sin tocar Shuffle ni nada).
     * Con movimiento real y Shuffle activo: **D-10** — se desactiva Shuffle en
     * el motor (atómico en el servicio) y se refleja de inmediato en el estado
     * publicado; jamás se reactiva solo. Mismo protocolo de confirmación que
     * el resto de operaciones: el nuevo orden se publica solo tras la
     * confirmación real del motor; ante fallo, reconciliación H-02/H-02b (sin
     * estados ficticios ni pérdida de la canción/posición actual).
     */
    fun moveQueueEntry(entryId: Long, destinationIndex: Int) {
        pendingOps.addLast { executeMove(entryId, destinationIndex) }
        drainPendingOps()
    }

    /**
     * Vía CONTROLADA de reconciliación y desbloqueo (H-02b): reintenta la
     * reconstrucción completa del motor desde el modelo; solo si el motor la
     * confirma se publica el estado y se reanudan las operaciones. El bloqueo
     * no se mantiene cuando el estado real ya se ha recuperado.
     */
    fun reconcileQueue() {
        if (opInFlight || !mutationsBlocked) return
        resolveBlockedState()
    }

    private fun drainPendingOps() {
        if (opInFlight) return
        if (mutationsBlocked) {
            resolveBlockedState()
            return
        }
        val op = pendingOps.removeFirstOrNull() ?: return
        op()
    }

    private fun resolveBlockedState() {
        if (inconsistent) {
            // Inconsistencia real: primero se reconstruye el motor desde el
            // modelo (H-02); solo después vuelven las mutaciones.
            opInFlight = true
            dispatchRestore()
            return
        }
        // Resolución idempotente de una operación indeterminada: se reenvía la
        // MISMA operación (misma opId). El servicio jamás la ejecuta dos veces;
        // si ya se aplicó, devuelve su resultado registrado (§6).
        val retry = indeterminateRetry ?: return
        opInFlight = true
        retry()
    }

    private fun executeAdd(track: Track) {
        opInFlight = true
        val entry = queue.append(track)
        dispatchAdd(entry, "add-${opCounter++}", attempt = 1)
    }

    private fun executeRemove(entryId: Long) {
        if (!queue.removeByEntryId(entryId)) {
            // §1.1: entrada inexistente → resultado controlado, sin cambios.
            drainPendingOps()
            return
        }
        opInFlight = true
        dispatchRemove(entryId, "rem-${opCounter++}", attempt = 1)
    }

    private fun dispatchRemove(entryId: Long, opId: String, attempt: Int) {
        try {
            engine.removeFromQueue(entryId, opId) { result, currentAfter ->
                when (result) {
                    QueueOpResult.APPLIED -> {
                        // Confirmado: la entrada activa REAL (sucesora efectiva
                        // de D-03) se refleja en el modelo por identidad.
                        applyEngineCurrent(currentAfter)
                        mutationsBlocked = false
                        indeterminateRetry = null
                        if (queue.isEmpty()) {
                            // D-09: cola vacía → estado lógico ENDED, sin
                            // referencias ficticias.
                            _uiState.value = _uiState.value.copy(
                                queue = emptyList(),
                                currentIndex = -1,
                                state = PlaybackState.ENDED,
                            )
                        } else {
                            publishQueue()
                        }
                        finishOp()
                    }
                    // Rechazo: reintento con la MISMA identidad (nunca una
                    // doble eliminación); agotados los intentos, reconciliación.
                    QueueOpResult.REJECTED ->
                        if (attempt < MAX_ADD_ATTEMPTS) {
                            dispatchRemove(entryId, "rem-${opCounter++}", attempt + 1)
                        } else {
                            resyncEngineAndPublish()
                        }
                    QueueOpResult.INDETERMINATE -> {
                        opInFlight = false
                        mutationsBlocked = true
                        indeterminateRetry = { dispatchRemove(entryId, opId, attempt = 1) }
                        onEngineError(INDETERMINATE_MESSAGE)
                    }
                }
            }
        } catch (error: Exception) {
            resyncEngineAndPublish()
        }
    }

    /**
     * Refleja en el modelo la entrada activa REAL reportada por el motor
     * (identidad, jamás índice).
     */
    private fun applyEngineCurrent(currentEntryId: Long?) {
        if (currentEntryId == null) return
        val index = queue.snapshot().indexOfFirst { it.entryId == currentEntryId }
        if (index >= 0) queue.updateCurrentIndex(index)
    }

    private fun executeInsertNext(track: Track) {
        opInFlight = true
        val entry = queue.insertNext(track)
        dispatchInsertNext(entry, "ins-${opCounter++}", attempt = 1)
    }

    private fun executeMove(entryId: Long, destinationIndex: Int) {
        val snapshot = queue.snapshot()
        val from = snapshot.indexOfFirst { it.entryId == entryId }
        // Entrada inexistente: no-op controlado, sin cambios (§3.3).
        if (from < 0) {
            drainPendingOps()
            return
        }
        // Destino normalizado en el modelo (§3.4).
        val to = destinationIndex.coerceIn(0, snapshot.lastIndex)
        // from == to: no-op; NO toca Shuffle ni ningún otro estado (§3.5).
        if (from == to) {
            drainPendingOps()
            return
        }
        opInFlight = true
        // D-10: reflejo INMEDIATO de Shuffle OFF en el estado publicado (el
        // motor lo desactiva de forma atómica dentro del CMD_MOVE y jamás se
        // reactiva solo). Si el movimiento fallara después, Shuffle permanece
        // desactivado: es el estado real del motor (§4).
        if (_uiState.value.shuffleEnabled) {
            _uiState.value = _uiState.value.copy(shuffleEnabled = false)
        }
        queue.moveEntry(entryId, to) // modelo = intención (sin publicar)
        dispatchMove(entryId, to, "mov-${opCounter++}", attempt = 1)
    }

    private fun dispatchMove(entryId: Long, to: Int, opId: String, attempt: Int) {
        try {
            engine.moveQueueEntry(entryId, to, opId) { result, _ ->
                when (result) {
                    QueueOpResult.APPLIED -> {
                        mutationsBlocked = false
                        indeterminateRetry = null
                        publishQueue()
                        finishOp()
                    }
                    QueueOpResult.REJECTED ->
                        if (attempt < MAX_ADD_ATTEMPTS) {
                            dispatchMove(entryId, to, "mov-${opCounter++}", attempt + 1)
                        } else {
                            resyncEngineAndPublish()
                        }
                    QueueOpResult.INDETERMINATE -> {
                        opInFlight = false
                        mutationsBlocked = true
                        indeterminateRetry = { dispatchMove(entryId, to, opId, attempt = 1) }
                        onEngineError(INDETERMINATE_MESSAGE)
                    }
                }
            }
        } catch (error: Exception) {
            resyncEngineAndPublish()
        }
    }

    private fun dispatchInsertNext(entry: QueueEntry, opId: String, attempt: Int) {
        try {
            engine.insertNext(entry, opId) { result, currentAfter ->
                when (result) {
                    QueueOpResult.APPLIED -> {
                        // Confirmado: la entrada activa real se refleja por
                        // identidad y se publica el estado coherente.
                        applyEngineCurrent(currentAfter)
                        mutationsBlocked = false
                        indeterminateRetry = null
                        publishQueue()
                        finishOp()
                    }
                    QueueOpResult.REJECTED ->
                        if (attempt < MAX_ADD_ATTEMPTS) {
                            dispatchInsertNext(entry, "ins-${opCounter++}", attempt + 1)
                        } else {
                            resyncEngineAndPublish()
                        }
                    QueueOpResult.INDETERMINATE -> {
                        opInFlight = false
                        mutationsBlocked = true
                        indeterminateRetry = { dispatchInsertNext(entry, opId, attempt = 1) }
                        onEngineError(INDETERMINATE_MESSAGE)
                    }
                }
            }
        } catch (error: Exception) {
            resyncEngineAndPublish()
        }
    }

    private fun dispatchAdd(entry: QueueEntry, opId: String, attempt: Int) {
        try {
            engine.addToQueue(entry, opId) { result ->
                when (result) {
                    QueueOpResult.APPLIED -> {
                        mutationsBlocked = false
                        indeterminateRetry = null
                        publishQueue()
                        finishOp()
                    }
                    // Rechazo: reintento con la MISMA entrada (misma identidad:
                    // nunca una doble inserción); agotados los intentos, se
                    // reconcilia el motor hacia el modelo.
                    QueueOpResult.REJECTED ->
                        if (attempt < MAX_ADD_ATTEMPTS) {
                            dispatchAdd(entry, "add-${opCounter++}", attempt + 1)
                        } else {
                            resyncEngineAndPublish()
                        }
                    // Resultado desconocido: NO se reconstruye nada; se bloquean
                    // nuevas mutaciones hasta resolver la consistencia (§6).
                    QueueOpResult.INDETERMINATE -> {
                        opInFlight = false
                        mutationsBlocked = true
                        indeterminateRetry = { dispatchAdd(entry, opId, attempt = 1) }
                        onEngineError(INDETERMINATE_MESSAGE)
                    }
                }
            }
        } catch (error: Exception) {
            // El motor no llegó a aceptar la operación: reconciliación.
            resyncEngineAndPublish()
        }
    }

    /**
     * Reconciliación ante rechazo definitivo (H-02): el motor se ajusta al
     * MODELO (la intención del usuario), nunca al revés, mediante una
     * RECONSTRUCCIÓN completa que preserva el estado real (posición, modos,
     * `playWhenReady`) y se VERIFICA antes de publicar.
     */
    private fun resyncEngineAndPublish() {
        inconsistent = true
        dispatchRestore()
    }

    /**
     * Reconstrucción verificada del motor desde el modelo (H-02). La
     * publicación ocurre SOLO con confirmación real ([QueueOpResult.APPLIED]);
     * ante un fallo no se publica ningún estado ficticio y la inconsistencia
     * real mantiene las mutaciones bloqueadas (H-02b).
     */
    private fun dispatchRestore() {
        val entries = queue.snapshot()
        val activeEntryId = queue.current()?.entryId
        try {
            engine.restoreQueue(entries, activeEntryId) { result ->
                when (result) {
                    QueueOpResult.APPLIED -> {
                        inconsistent = false
                        mutationsBlocked = false
                        indeterminateRetry = null
                        publishQueue()
                        finishOp()
                    }
                    QueueOpResult.REJECTED, QueueOpResult.INDETERMINATE -> {
                        inconsistent = true
                        mutationsBlocked = true
                        opInFlight = false
                        onEngineError(RESTORE_FAILED_MESSAGE)
                    }
                }
            }
        } catch (error: Exception) {
            inconsistent = true
            mutationsBlocked = true
            opInFlight = false
            onEngineError(error.message ?: FALLBACK_ERROR)
        }
    }

    /** Publica el estado confirmado del modelo en un único `copy()`. */
    private fun publishQueue() {
        val current = _uiState.value
        _uiState.value = current.copy(
            queue = queue.snapshot(),
            currentIndex = queue.currentIndex,
        )
    }

    private fun finishOp() {
        opInFlight = false
        drainPendingOps()
    }

    // ── Eventos del motor ───────────────────────────────────────────────────

    private fun onEngineStateChanged(state: PlaybackState) {
        val current = _uiState.value
        // Tras un error, el IDLE de recuperación del motor NO borra el
        // estado de error: solo una nueva carga (playQueue) lo limpia.
        if (current.state == PlaybackState.ERROR && state == PlaybackState.IDLE) return
        _uiState.value = current.copy(
            state = state,
            errorMessage = if (state == PlaybackState.ERROR) current.errorMessage else null,
        )
    }

    private fun onEngineIndexChanged(index: Int) {
        val previous = _uiState.value.currentIndex
        // Un índice fuera de la cola (p. ej. -1 tras un fallo) se ignora.
        if (!queue.updateCurrentIndex(index)) return
        // P3.7-C30: fade-in al cambiar de pista (crossfade).
        if (previous != index) {
            startFadeIn(_crossfadeDurationMs.value / 2)
        }
        _uiState.value = _uiState.value.copy(
            currentIndex = index,
            positionMs = if (previous != index) 0L else _uiState.value.positionMs,
        )
    }

    private fun onEnginePositionChanged(positionMs: Long, durationMs: Long) {
        // P3.7-C30: fade-out al acercarse al final de la pista.
        val crossfade = _crossfadeDurationMs.value
        if (crossfade > 0L && durationMs > 0L) {
            val remaining = durationMs - positionMs
            if (remaining in 1..crossfade && !isFadingOut) {
                startFadeOut(remaining)
            }
        }
        _uiState.value = _uiState.value.copy(
            positionMs = positionMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceAtLeast(0L),
        )
    }

    private fun onEngineError(message: String) {
        _uiState.value = _uiState.value.copy(
            state = PlaybackState.ERROR,
            errorMessage = message,
        )
    }

    /**
     * Ejecuta una acción del motor protegida: cualquier excepción se
     * transforma en estado [PlaybackState.ERROR] (nunca en crash).
     */
    private fun runEngine(action: () -> Unit) {
        try {
            action()
        } catch (error: Exception) {
            onEngineError(error.message ?: FALLBACK_ERROR)
        }
    }

    private companion object {
        const val FALLBACK_ERROR = "Fallo inesperado en el reproductor"

        /** Intentos de una operación incremental (1 + 1 reintento). */
        const val MAX_ADD_ATTEMPTS = 2

        const val INDETERMINATE_MESSAGE =
            "No se pudo confirmar la operación de cola: mutaciones bloqueadas hasta verificar la consistencia"

        const val RESTORE_FAILED_MESSAGE =
            "La reconstrucción de la cola no pudo confirmarse: mutaciones bloqueadas hasta reconciliar"
    }
}
