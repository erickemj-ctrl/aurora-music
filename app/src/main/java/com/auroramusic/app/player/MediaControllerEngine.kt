package com.auroramusic.app.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import androidx.media3.session.SessionToken
import com.auroramusic.app.domain.library.Track
import com.google.common.util.concurrent.ListenableFuture
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Implementación real de [PlayerEngine] sobre `MediaController` (FASE 4).
 *
 * `MediaController` es el cliente de [AuroraPlaybackService]
 * (`MediaSessionService`): todo el transporte (reproducir, pausar,
 * buscar, siguiente/anterior, repetir, aleatorio) viaja por la sesión,
 * de forma que la notificación, los controles de pantalla bloqueado y los
 * botones de Bluetooth ejecutan la MISMA lógica que la UI interna.
 *
 * Detalles:
 *
 * - La conexión con la sesión es **diferida**: los primeros comandos se
 *   encolan hasta que `MediaController.buildAsync()` resuelve (la sesión
 *   puede tardar en existir si el servicio aún no corre).
 * - El mapeo `Player` → [PlaybackState] ocurre aquí; la posición se
 *   publica en ticks de 500 ms mientras `isPlaying` es `true`.
 * - Un fallo de conexión o un `onPlayerError` de ExoPlayer se emiten
 *   como [Listener.onError]: nada se propaga como excepción.
 *
 * @param context contexto de aplicación (se usa `applicationContext`).
 */
internal class MediaControllerEngine(context: Context) : PlayerEngine {

    /** P3.7-C30: volumen para crossfade (0.0–1.0). */
    override fun setVolume(volume: Float) {
        runCatching { controller?.volume = volume.coerceIn(0f, 1f) }
    }

    private val appContext = context.applicationContext
    private val listeners = CopyOnWriteArraySet<PlayerEngine.Listener>()

    /** Comandos recibidos antes de que exista el controlador. */
    private val pendingCommands = ArrayDeque<(MediaController) -> Unit>()
    private var controller: MediaController? = null
    private var connectFuture: ListenableFuture<MediaController>? = null

    private val mainHandler = Handler(Looper.getMainLooper())

    /** Publica la posición de forma periódica mientras hay reproducción. */
    private val positionTicker = object : Runnable {
        override fun run() {
            val current = controller ?: return
            dispatchPosition(current)
            mainHandler.postDelayed(this, POSITION_TICK_MS)
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (events.containsAny(
                    Player.EVENT_PLAYBACK_STATE_CHANGED,
                    Player.EVENT_PLAY_WHEN_READY_CHANGED,
                    Player.EVENT_IS_PLAYING_CHANGED,
                )
            ) {
                dispatchState(player)
            }
            if (events.containsAny(
                    Player.EVENT_MEDIA_ITEM_TRANSITION,
                    Player.EVENT_POSITION_DISCONTINUITY,
                    Player.EVENT_TIMELINE_CHANGED,
                )
            ) {
                dispatchIndexAndPosition(player)
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val code = error.errorCodeName
            val detail = error.message
            notifyError(if (detail.isNullOrBlank()) code else "$code: $detail")
        }
    }

    // ── PlayerEngine ────────────────────────────────────────────────────────

    override fun setQueue(entries: List<QueueEntry>, startIndex: Int, playWhenReady: Boolean) {
        // Misma cardinalidad y mismo orden que la lista de entradas: una
        // entrada = un MediaItem (correspondencia posicional e inequívoca).
        val mediaItems = entries.map { it.toMediaItemSpec().toMediaItem() }
        withController { player ->
            player.setMediaItems(mediaItems, startIndex, 0L)
            player.playWhenReady = playWhenReady
            if (playWhenReady) player.play()
        }
    }

    /**
     * Añade una entrada al final mediante `CMD_ADD_TO_QUEUE` (FASE 7D-2B.2.4).
     *
     * Protocolo de confirmación (§5 del contrato): [onResult] recibe
     * [QueueOpResult.APPLIED] solo si el servicio verifica que Media3 aplicó
     * la inserción. Ante una demora mayor que [OP_TIMEOUT_MS] NO se reconstruye
     * nada: se consulta el resultado real (`CMD_QUERY_OP`) y se decide con
     * evidencia. Si ni la respuesta ni la consulta pueden obtenerse, se
     * reporta [QueueOpResult.INDETERMINATE] (el coordinador bloquea
     * mutaciones hasta resolver la consistencia).
     */
    override fun addToQueue(entry: QueueEntry, opId: String, onResult: (QueueOpResult) -> Unit) {
        val args = Bundle().apply {
            putString(AuroraPlaybackService.K_OP_ID, opId)
            putString(AuroraPlaybackService.K_MEDIA_ID, entry.entryId.toString())
            putString(AuroraPlaybackService.K_URI, entry.track.contentUri)
            putString(AuroraPlaybackService.K_TITLE, entry.track.title)
            putString(AuroraPlaybackService.K_ARTIST, entry.track.artist)
            putString(AuroraPlaybackService.K_ALBUM, entry.track.album)
            putString(AuroraPlaybackService.K_ARTWORK_URI, entry.track.albumArtUri)
            putLong(AuroraPlaybackService.K_TRACK_ID, entry.track.id)
        }
        withController { controller ->
            val settled = AtomicBoolean(false)
            val future = controller.sendCustomCommand(
                SessionCommand(AuroraPlaybackService.CMD_ADD_TO_QUEUE, Bundle.EMPTY),
                args,
            )
            val timeout = Runnable {
                if (settled.compareAndSet(false, true)) {
                    resolveByQuery(controller, opId, entry.entryId.toString(), onResult)
                }
            }
            mainHandler.postDelayed(timeout, OP_TIMEOUT_MS)
            future.addListener({
                mainHandler.removeCallbacks(timeout)
                if (!settled.compareAndSet(false, true)) return@addListener
                onResult(
                    try {
                        when (future.get().resultCode) {
                            SessionResult.RESULT_SUCCESS -> QueueOpResult.APPLIED
                            // Desconexión: resultado desconocido, no fallido.
                            SessionResult.RESULT_ERROR_SESSION_DISCONNECTED ->
                                QueueOpResult.INDETERMINATE
                            else -> QueueOpResult.REJECTED
                        }
                    } catch (error: Exception) {
                        notifyError(error.message ?: COMMAND_ERROR)
                        QueueOpResult.INDETERMINATE
                    },
                )
            }, appContext.mainExecutor)
        }
    }

    /**
     * Resolución ante demora: consulta el resultado/estado real y decide con
     * evidencia (jamás por convicción). Reglas §6 del contrato:
     * - la operación consta como procesada con éxito, o la aparición está en
     *   la Timeline → [QueueOpResult.APPLIED];
     * - consta como no aplicada y la aparición no existe → [QueueOpResult.REJECTED];
     * - en otro caso → [QueueOpResult.INDETERMINATE].
     */
    /**
     * Reconstruye la cola preservando el estado REAL de reproducción
     * (corrección H-02). Ver [PlayerEngine.restoreQueue]: el resultado solo es
     * [QueueOpResult.APPLIED] si la verificación real confirma identidad,
     * orden, cardinalidad, entrada activa, posición, `playWhenReady`, Shuffle
     * y Repeat. Una excepción a mitad de camino = [QueueOpResult.INDETERMINATE]
     * (no se puede afirmar el estado alcanzado).
     */
    override fun restoreQueue(
        entries: List<QueueEntry>,
        activeEntryId: Long?,
        onResult: (QueueOpResult) -> Unit,
    ) {
        withController { controller ->
            val applied = try {
                restoreQueueOnPlayer(controller, entries, activeEntryId)
            } catch (error: Exception) {
                notifyError(error.message ?: COMMAND_ERROR)
                null
            }
            onResult(
                when (applied) {
                    true -> QueueOpResult.APPLIED
                    false -> QueueOpResult.REJECTED
                    null -> QueueOpResult.INDETERMINATE
                },
            )
        }
    }

    /**
     * Elimina una aparición por identidad mediante `CMD_REMOVE_FROM_QUEUE`
     * (FASE 7D-2B.2.5). [onResult] recibe el resultado verificado y el `entryId`
     * de la entrada activa resultante (`null` si no queda ninguna). Mismo
     * protocolo que [addToQueue]: umbral de 2 s → consulta del estado real
     * (`CMD_QUERY_OP`, regla de postcondición: «la entrada ya no está» =
     * aplicada).
     */
    override fun removeFromQueue(
        entryId: Long,
        opId: String,
        onResult: (QueueOpResult, Long?) -> Unit,
    ) {
        val args = Bundle().apply {
            putString(AuroraPlaybackService.K_OP_ID, opId)
            putString(AuroraPlaybackService.K_MEDIA_ID, entryId.toString())
        }
        withController { controller ->
            val settled = AtomicBoolean(false)
            val future = controller.sendCustomCommand(
                SessionCommand(AuroraPlaybackService.CMD_REMOVE_FROM_QUEUE, Bundle.EMPTY),
                args,
            )
            val timeout = Runnable {
                if (settled.compareAndSet(false, true)) {
                    resolveRemoveByQuery(controller, opId, entryId.toString(), onResult)
                }
            }
            mainHandler.postDelayed(timeout, OP_TIMEOUT_MS)
            future.addListener({
                mainHandler.removeCallbacks(timeout)
                if (!settled.compareAndSet(false, true)) return@addListener
                try {
                    val response = future.get()
                    val current =
                        response.extras?.getString(AuroraPlaybackService.K_CURRENT_MEDIA_ID)
                            ?.toLongOrNull()
                    onResult(
                        when (response.resultCode) {
                            SessionResult.RESULT_SUCCESS -> QueueOpResult.APPLIED
                            SessionResult.RESULT_ERROR_SESSION_DISCONNECTED ->
                                QueueOpResult.INDETERMINATE
                            else -> QueueOpResult.REJECTED
                        },
                        current,
                    )
                } catch (error: Exception) {
                    notifyError(error.message ?: COMMAND_ERROR)
                    onResult(QueueOpResult.INDETERMINATE, null)
                }
            }, appContext.mainExecutor)
        }
    }

    /**
     * Resolución ante demora de una eliminación: si la operación consta como
     * procesada con éxito, o la aparición YA NO está en la Timeline
     * (postcondición cumplida), se considera aplicada; si la entrada sigue
     * presente sin registro, no se aplicó; en otro caso → INDETERMINATE.
     */
    private fun resolveRemoveByQuery(
        controller: MediaController,
        opId: String,
        mediaId: String,
        onResult: (QueueOpResult, Long?) -> Unit,
    ) {
        val args = Bundle().apply {
            putString(AuroraPlaybackService.K_OP_ID, opId)
            putString(AuroraPlaybackService.K_MEDIA_ID, mediaId)
        }
        val future = controller.sendCustomCommand(
            SessionCommand(AuroraPlaybackService.CMD_QUERY_OP, Bundle.EMPTY),
            args,
        )
        future.addListener({
            var result = QueueOpResult.INDETERMINATE
            var current: Long? = null
            try {
                val extras = future.get().extras
                if (extras != null) {
                    current = extras.getString(AuroraPlaybackService.K_CURRENT_MEDIA_ID)
                        ?.toLongOrNull()
                    val processedOk = extras.getBoolean("op_processed") &&
                        extras.getInt("op_result") == SessionResult.RESULT_SUCCESS
                    val absent = !extras.getBoolean("media_id_present")
                    result = when {
                        processedOk || absent -> QueueOpResult.APPLIED
                        else -> QueueOpResult.REJECTED
                    }
                }
            } catch (error: Exception) {
                notifyError(error.message ?: COMMAND_ERROR)
                result = QueueOpResult.INDETERMINATE
            }
            onResult(result, current)
        }, appContext.mainExecutor)
    }

    /**
     * Inserta una entrada como siguiente canción EFECTIVA mediante
     * `CMD_INSERT_NEXT` (FASE 7D-2B.2.6). [onResult] recibe el resultado
     * verificado y el `entryId` de la entrada activa resultante. Mismo
     * protocolo que [addToQueue]: umbral de 2 s → consulta del estado real
     * (`CMD_QUERY_OP`) sin asumir fallo; jamás se repite una inserción sin
     * consultar primero el estado.
     */
    override fun insertNext(
        entry: QueueEntry,
        opId: String,
        onResult: (QueueOpResult, Long?) -> Unit,
    ) {
        val args = Bundle().apply {
            putString(AuroraPlaybackService.K_OP_ID, opId)
            putString(AuroraPlaybackService.K_MEDIA_ID, entry.entryId.toString())
            putString(AuroraPlaybackService.K_URI, entry.track.contentUri)
            putString(AuroraPlaybackService.K_TITLE, entry.track.title)
            putString(AuroraPlaybackService.K_ARTIST, entry.track.artist)
            putString(AuroraPlaybackService.K_ALBUM, entry.track.album)
            putString(AuroraPlaybackService.K_ARTWORK_URI, entry.track.albumArtUri)
            putLong(AuroraPlaybackService.K_TRACK_ID, entry.track.id)
        }
        withController { controller ->
            val settled = AtomicBoolean(false)
            val future = controller.sendCustomCommand(
                SessionCommand(AuroraPlaybackService.CMD_INSERT_NEXT, Bundle.EMPTY),
                args,
            )
            val timeout = Runnable {
                if (settled.compareAndSet(false, true)) {
                    resolveInsertByQuery(controller, opId, entry.entryId.toString(), onResult)
                }
            }
            mainHandler.postDelayed(timeout, OP_TIMEOUT_MS)
            future.addListener({
                mainHandler.removeCallbacks(timeout)
                if (!settled.compareAndSet(false, true)) return@addListener
                try {
                    val response = future.get()
                    val current =
                        response.extras?.getString(AuroraPlaybackService.K_CURRENT_MEDIA_ID)
                            ?.toLongOrNull()
                    onResult(
                        when (response.resultCode) {
                            SessionResult.RESULT_SUCCESS -> QueueOpResult.APPLIED
                            SessionResult.RESULT_ERROR_SESSION_DISCONNECTED ->
                                QueueOpResult.INDETERMINATE
                            else -> QueueOpResult.REJECTED
                        },
                        current,
                    )
                } catch (error: Exception) {
                    notifyError(error.message ?: COMMAND_ERROR)
                    onResult(QueueOpResult.INDETERMINATE, null)
                }
            }, appContext.mainExecutor)
        }
    }

    /**
     * Resolución ante demora de una inserción: si la operación consta como
     * procesada con éxito, o la aparición YA está en la Timeline
     * (postcondición cumplida), se considera aplicada; si falta y no hay
     * registro, no se aplicó (reintento seguro); en otro caso → INDETERMINATE.
     */
    private fun resolveInsertByQuery(
        controller: MediaController,
        opId: String,
        mediaId: String,
        onResult: (QueueOpResult, Long?) -> Unit,
    ) {
        val args = Bundle().apply {
            putString(AuroraPlaybackService.K_OP_ID, opId)
            putString(AuroraPlaybackService.K_MEDIA_ID, mediaId)
        }
        val future = controller.sendCustomCommand(
            SessionCommand(AuroraPlaybackService.CMD_QUERY_OP, Bundle.EMPTY),
            args,
        )
        future.addListener({
            var result = QueueOpResult.INDETERMINATE
            var current: Long? = null
            try {
                val extras = future.get().extras
                if (extras != null) {
                    current = extras.getString(AuroraPlaybackService.K_CURRENT_MEDIA_ID)
                        ?.toLongOrNull()
                    val processedOk = extras.getBoolean("op_processed") &&
                        extras.getInt("op_result") == SessionResult.RESULT_SUCCESS
                    val present = extras.getBoolean("media_id_present")
                    result = when {
                        processedOk || present -> QueueOpResult.APPLIED
                        else -> QueueOpResult.REJECTED
                    }
                }
            } catch (error: Exception) {
                notifyError(error.message ?: COMMAND_ERROR)
                result = QueueOpResult.INDETERMINATE
            }
            onResult(result, current)
        }, appContext.mainExecutor)
    }

    /**
     * Mueve una aparición mediante `CMD_MOVE` (FASE 7D-2B.2.7). [onResult]
     * recibe el resultado verificado y el `entryId` de la entrada activa
     * resultante. Mismo protocolo que [addToQueue] (opId, umbral de 2 s,
     * consulta). La resolución ante demoras es **solo por `opId`**: el estado
     * de una operación de movimiento no puede inferirse de la presencia de la
     * entrada (ya existía antes), por lo que un movimiento jamás se repite sin
     * constancia registrada del servicio.
     */
    override fun moveQueueEntry(
        entryId: Long,
        destinationIndex: Int,
        opId: String,
        onResult: (QueueOpResult, Long?) -> Unit,
    ) {
        val args = Bundle().apply {
            putString(AuroraPlaybackService.K_OP_ID, opId)
            putString(AuroraPlaybackService.K_MEDIA_ID, entryId.toString())
            putInt(AuroraPlaybackService.K_TO_INDEX, destinationIndex)
        }
        withController { controller ->
            val settled = AtomicBoolean(false)
            val future = controller.sendCustomCommand(
                SessionCommand(AuroraPlaybackService.CMD_MOVE, Bundle.EMPTY),
                args,
            )
            val timeout = Runnable {
                if (settled.compareAndSet(false, true)) {
                    resolveMoveByQuery(controller, opId, onResult)
                }
            }
            mainHandler.postDelayed(timeout, OP_TIMEOUT_MS)
            future.addListener({
                mainHandler.removeCallbacks(timeout)
                if (!settled.compareAndSet(false, true)) return@addListener
                try {
                    val response = future.get()
                    val current =
                        response.extras?.getString(AuroraPlaybackService.K_CURRENT_MEDIA_ID)
                            ?.toLongOrNull()
                    onResult(
                        when (response.resultCode) {
                            SessionResult.RESULT_SUCCESS -> QueueOpResult.APPLIED
                            SessionResult.RESULT_ERROR_SESSION_DISCONNECTED ->
                                QueueOpResult.INDETERMINATE
                            else -> QueueOpResult.REJECTED
                        },
                        current,
                    )
                } catch (error: Exception) {
                    notifyError(error.message ?: COMMAND_ERROR)
                    onResult(QueueOpResult.INDETERMINATE, null)
                }
            }, appContext.mainExecutor)
        }
    }

    /**
     * Resolución ante demora de un movimiento (solo por `opId`): si el
     * servicio registró la operación, se usa su veredicto; si no consta, no
     * se aplicó (reintento seguro); si la consulta falla → INDETERMINATE.
     */
    private fun resolveMoveByQuery(
        controller: MediaController,
        opId: String,
        onResult: (QueueOpResult, Long?) -> Unit,
    ) {
        val args = Bundle().apply {
            putString(AuroraPlaybackService.K_OP_ID, opId)
        }
        val future = controller.sendCustomCommand(
            SessionCommand(AuroraPlaybackService.CMD_QUERY_OP, Bundle.EMPTY),
            args,
        )
        future.addListener({
            var result = QueueOpResult.INDETERMINATE
            var current: Long? = null
            try {
                val extras = future.get().extras
                if (extras != null) {
                    current = extras.getString(AuroraPlaybackService.K_CURRENT_MEDIA_ID)
                        ?.toLongOrNull()
                    val processedOk = extras.getBoolean("op_processed") &&
                        extras.getInt("op_result") == SessionResult.RESULT_SUCCESS
                    val processedBad = extras.getBoolean("op_processed") &&
                        extras.getInt("op_result") != SessionResult.RESULT_SUCCESS
                    result = when {
                        processedOk -> QueueOpResult.APPLIED
                        processedBad -> QueueOpResult.REJECTED
                        else -> QueueOpResult.REJECTED // sin registro: no aplicada
                    }
                }
            } catch (error: Exception) {
                notifyError(error.message ?: COMMAND_ERROR)
                result = QueueOpResult.INDETERMINATE
            }
            onResult(result, current)
        }, appContext.mainExecutor)
    }

    /**
     * Reconstrucción real sobre un [player] (corrección H-02): separada del
     * `MediaController` para poder verificarse contra Media3 real.
     *
     * Secuencia: (1-2) captura del estado real previo (posición incluida);
     * (3) reconstrucción de la Timeline con las entradas del modelo; (4) la
     * entrada activa se restaura **por identidad** (`entryId`), nunca por un
     * índice guardado; (5) restaurado de la posición con `seekTo`; (6)
     * restaurado de `playWhenReady`, Shuffle y Repeat; (7) verificación real.
     */
    internal fun restoreQueueOnPlayer(
        player: Player,
        entries: List<QueueEntry>,
        activeEntryId: Long?,
    ): Boolean {
        // 1-2: captura del estado real ANTES de reconstruir.
        val positionBefore = player.currentPosition
        val pwrBefore = player.playWhenReady
        val shuffleBefore = player.shuffleModeEnabled
        val repeatBefore = player.repeatMode

        // 4: índice destino por IDENTIDAD de la entrada activa.
        val startIndex = entries.indexOfFirst { it.entryId == activeEntryId }
            .let { if (it >= 0) it else 0 }

        // 3: reconstrucción de la Timeline.
        player.setMediaItems(entries.map { it.toMediaItemSpec().toMediaItem() }, startIndex, 0L)

        // 5: restaurado de la posición real mediante seekTo.
        player.seekTo(startIndex, positionBefore.coerceAtLeast(0L))

        // 6: restaurado de playWhenReady, Shuffle y Repeat.
        player.playWhenReady = pwrBefore
        player.shuffleModeEnabled = shuffleBefore
        player.repeatMode = repeatBefore

        // 7: verificación real (índices SIEMPRE acotados).
        val countOk = player.mediaItemCount == entries.size
        val orderOk = entries.indices.all { index ->
            safeMediaIdAt(player, index) == entries[index].entryId.toString()
        }
        val currentOk = activeEntryId == null ||
            safeMediaIdAt(player, player.currentMediaItemIndex) == activeEntryId.toString()
        val pwrOk = player.playWhenReady == pwrBefore
        val shuffleOk = player.shuffleModeEnabled == shuffleBefore
        val repeatOk = player.repeatMode == repeatBefore
        val positionOk = player.currentPosition + POSITION_TOLERANCE_MS >= positionBefore
        return countOk && orderOk && currentOk && pwrOk && shuffleOk && repeatOk && positionOk
    }

    /** `mediaId` con índice SIEMPRE acotado (jamás `INDEX_UNSET`). */
    private fun safeMediaIdAt(player: Player, index: Int): String? {
        if (index < 0 || index >= player.mediaItemCount) return null
        return player.getMediaItemAt(index).mediaId
    }

    private fun resolveByQuery(
        controller: MediaController,
        opId: String,
        mediaId: String,
        onResult: (QueueOpResult) -> Unit,
    ) {
        val args = Bundle().apply {
            putString(AuroraPlaybackService.K_OP_ID, opId)
            putString(AuroraPlaybackService.K_MEDIA_ID, mediaId)
        }
        val future = controller.sendCustomCommand(
            SessionCommand(AuroraPlaybackService.CMD_QUERY_OP, Bundle.EMPTY),
            args,
        )
        future.addListener({
            onResult(
                try {
                    val extras = future.get().extras
                    val present = extras?.getBoolean("media_id_present") == true
                    val processed = extras?.getBoolean("op_processed") == true
                    val recordedOk = extras?.getInt("op_result") == SessionResult.RESULT_SUCCESS
                    when {
                        present || (processed && recordedOk) -> QueueOpResult.APPLIED
                        extras != null && !present && (!processed || !recordedOk) ->
                            QueueOpResult.REJECTED
                        else -> QueueOpResult.INDETERMINATE
                    }
                } catch (error: Exception) {
                    notifyError(error.message ?: COMMAND_ERROR)
                    QueueOpResult.INDETERMINATE
                },
            )
        }, appContext.mainExecutor)
    }

    override fun play() = withController { player ->
        // Tras el fin de la cola, «reproducir» reinicia la pista activa.
        if (player.playbackState == Player.STATE_ENDED) player.seekToDefaultPosition()
        player.play()
    }

    override fun pause() = withController { it.pause() }

    override fun seekTo(index: Int, positionMs: Long) =
        withController { it.seekTo(index, positionMs) }

    override fun seekToPosition(positionMs: Long) =
        withController { it.seekTo(positionMs) }

    override fun seekToNext() = withController { it.seekToNext() }

    override fun seekToPrevious() = withController { it.seekToPrevious() }

    override fun setRepeatMode(mode: RepeatMode) = withController { player ->
        player.repeatMode = when (mode) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
        }
    }

    override fun setShuffleModeEnabled(enabled: Boolean) =
        withController { it.shuffleModeEnabled = enabled }

    override fun addListener(listener: PlayerEngine.Listener) {
        listeners.add(listener)
    }

    override fun removeListener(listener: PlayerEngine.Listener) {
        listeners.remove(listener)
    }

    // ── Conexión diferida con la sesión ─────────────────────────────────────

    /**
     * Ejecuta [block] con el controlador; si aún no existe, lo encola y
     * abre la conexión (un solo intento en vuelo; ante un fallo se
     * notifica el error y el siguiente comando vuelve a intentarlo).
     */
    private fun withController(block: (MediaController) -> Unit) {
        val current = controller
        if (current != null) {
            block(current)
            return
        }
        pendingCommands.addLast(block)
        connect()
    }

    private fun connect() {
        if (connectFuture != null) return
        val token = SessionToken(
            appContext,
            ComponentName(appContext, AuroraPlaybackService::class.java),
        )
        val future = MediaController.Builder(appContext, token).buildAsync()
        connectFuture = future
        future.addListener(
            {
                connectFuture = null
                val built = try {
                    future.get()
                } catch (error: Exception) {
                    // Se descartan los comandos encolados: el usuario ve
                    // el error y puede volver a intentarlo.
                    pendingCommands.clear()
                    notifyError(error.message ?: CONNECTION_ERROR)
                    return@addListener
                }
                controller = built
                built.addListener(playerListener)
                val queued = pendingCommands.toList()
                pendingCommands.clear()
                queued.forEach { command -> command(built) }
            },
            appContext.mainExecutor,
        )
    }

    // ── Publicación de eventos ──────────────────────────────────────────────

    /** Traduce el estado de `Player` a [PlaybackState] y lo publica. */
    private fun dispatchState(player: Player) {
        val state = when (player.playbackState) {
            Player.STATE_IDLE -> PlaybackState.IDLE
            Player.STATE_BUFFERING -> PlaybackState.BUFFERING
            Player.STATE_ENDED -> PlaybackState.ENDED
            else -> when {
                player.isPlaying -> PlaybackState.PLAYING
                // Listo y todavía sin movimiento (p. ej. pausa en el
                // instante de cargar): distinto de PAUSED para la UI.
                !player.playWhenReady && player.currentPosition == 0L ->
                    PlaybackState.READY
                else -> PlaybackState.PAUSED
            }
        }
        if (state == PlaybackState.PLAYING) startTicker() else stopTicker()
        listeners.forEach { it.onStateChanged(state) }
    }

    private fun dispatchIndexAndPosition(player: Player) {
        val index = player.currentMediaItemIndex
        listeners.forEach { it.onMediaIndexChanged(index) }
        dispatchPosition(player)
    }

    private fun dispatchPosition(player: Player) {
        val position = player.currentPosition.coerceAtLeast(0L)
        val duration = player.duration
        // Duración desconocida (TIME_UNSET es negativa) → 0 para la UI.
        val safeDuration = if (duration < 0L) 0L else duration
        listeners.forEach { it.onPositionChanged(position, safeDuration) }
    }

    private fun notifyError(message: String) {
        listeners.forEach { it.onError(message) }
    }

    private fun startTicker() {
        if (mainHandler.hasCallbacks(positionTicker)) return
        mainHandler.postDelayed(positionTicker, POSITION_TICK_MS)
    }

    private fun stopTicker() {
        mainHandler.removeCallbacks(positionTicker)
    }

    // ── Mapeo de pista → MediaItem ──────────────────────────────────────────

    /**
     * Convierte una proyección de entrada en `MediaItem`: URI `content://` de
     * MediaStore (nunca una ruta física) y metadatos para la notificación.
     *
     * `mediaId` identifica la **aparición** ([QueueEntry.entryId]); la
     * identidad de **contenido** ([Track.id]) se conserva en la URI y en
     * `MediaMetadata.extras` ([TRACK_ID_EXTRA]): archivo y aparición nunca se
     * confunden (FASE 7D-2B.2.1).
     */
    private fun MediaItemSpec.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setExtras(Bundle().apply { putLong(TRACK_ID_EXTRA, trackId) })
            .apply {
                artworkUriString?.let { artwork -> setArtworkUri(Uri.parse(artwork)) }
            }
            .build()
        return MediaItem.Builder()
            .setMediaId(mediaId)
            .setUri(Uri.parse(uriString))
            .setMediaMetadata(metadata)
            .build()
    }

    private companion object {
        /** Cadencia de actualización de la posición en la UI. */
        const val POSITION_TICK_MS = 500L
        const val CONNECTION_ERROR = "No se pudo conectar con el reproductor"

        /**
         * Umbral de detección de demora de una operación de cola (2 s,
         * FASE 7D-2B.2.4): superado, se consulta el resultado real antes de
         * responder. El timeout por sí solo NO autoriza reconstruir nada.
         */
        const val OP_TIMEOUT_MS = 2_000L
        const val COMMAND_ERROR = "No se pudo completar la operación de cola"

        /**
         * Tolerancia de verificación de posición tras la reconstrucción (H-02):
         * la posición restaurada puede avanzar si hay reproducción activa.
         */
        const val POSITION_TOLERANCE_MS = 1_000L
    }
}

// ── Identidad por entrada hacia Media3 (FASE 7D-2B.2.1) ──────────────────────

/**
 * Clave de `MediaMetadata.extras` en la que se conserva la identidad de
 * **contenido** ([Track.id] de MediaStore) dentro del `MediaItem`. La
 * identidad de **aparición** vive en `MediaItem.mediaId` (= `entryId`).
 */
internal const val TRACK_ID_EXTRA = "com.auroramusic.app.track_id"

/**
 * Proyección **pura** de una [QueueEntry] hacia su representación en Media3:
 * separa el contrato de identidad de su ensamblaje final (que necesita
 * Android: `Uri.parse`, `Bundle`) para poder verificarlo en JVM.
 *
 * La regla central de la migración de identidad (FASE 7D-2B.2.1):
 *
 * - `mediaId` = identidad de **aparición** ([QueueEntry.entryId]); dos
 *   apariciones del mismo archivo tienen `mediaId` distintos (decisión D-01).
 * - `trackId` + `uriString` + metadatos = identidad de **contenido**
 *   ([Track.id] de MediaStore): nunca se sustituye por el `entryId`.
 */
internal data class MediaItemSpec(
    /** Identidad de aparición (`MediaItem.mediaId`). */
    val mediaId: String,
    /** Identidad de contenido (`Track.id`, conservada en `extras`). */
    val trackId: Long,
    /** URI `content://` de MediaStore del archivo. */
    val uriString: String,
    val title: String,
    val artist: String,
    val album: String,
    val artworkUriString: String?,
)

/**
 * Proyecta la entrada a su [MediaItemSpec]. Una entrada = un elemento: al
 * proyectar una lista se conservan su **orden** y su **cardinalidad**, y las
 * identidades no se regeneran jamás durante la proyección.
 */
internal fun QueueEntry.toMediaItemSpec(): MediaItemSpec = MediaItemSpec(
    mediaId = entryId.toString(),
    trackId = track.id,
    uriString = track.contentUri,
    title = track.title,
    artist = track.artist,
    album = track.album,
    artworkUriString = track.albumArtUri,
)
