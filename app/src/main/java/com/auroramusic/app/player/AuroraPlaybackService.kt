package com.auroramusic.app.player

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ShuffleOrder
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionCommands
import androidx.media3.session.SessionResult
import com.auroramusic.app.MainActivity
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture

/**
 * Servicio de reproducción en primer plano (FASE 4).
 *
 * `MediaSessionService` de Media3: gestiona la notificación multimedia,
 * los controles de pantalla bloqueado y los botones de Bluetooth. La
 * notificación la crea Media3 **automáticamente** (no se sobreescribe
 * `onUpdateNotification` ni se usa `media3-ui`).
 *
 * Configuración del reproductor:
 *
 * - Audio focus delegado a ExoPlayer (`handleAudioFocus = true`): no se
 *   implementa lógica propia de foco.
 * - `setHandleAudioBecomingNoisy(true)`: pausa al desconectar
 *   auriculares o Bluetooth.
 * - `setWakeMode(WAKE_MODE_LOCAL)`: mantiene la CPU durante la
 *   reproducción con pantalla bloqueada. Requiere el permiso `WAKE_LOCK`
 *   (declarado en el manifiesto): sin él, Media3 omite el wake lock con
 *   un aviso en log y la reproducción con pantalla apagada sería poco
 *   fiable (verificado por bytecode en FASE 4).
 * - `onTaskRemoved` NO se sobreescribe: el comportamiento por defecto de
 *   Media3 mantiene la reproducción en curso y detiene el servicio si no
 *   hay nada reproduciéndose (verificado por bytecode en FASE 4).
 *
 * Esta clase no usa Hilt: crea su propio `ExoPlayer` en `onCreate`
 * (hilo principal) y lo libera en `onDestroy`.
 */
class AuroraPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    /** ExoPlayer de la sesión (necesario para el `ShuffleOrder` de D-02). */
    private var exoPlayer: ExoPlayer? = null

    /**
     * Registro LRU de operaciones ya procesadas (FASE 7D-2B.2.4): garantiza la
     * idempotencia exigida por el protocolo — un reintento con el mismo `opId`
     * jamás ejecuta la inserción dos veces; devuelve el resultado registrado.
     */
    private val processedOps = object : LinkedHashMap<String, Int>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Int>?): Boolean =
            size > PROCESSED_OPS_MAX
    }

    /** Hilo principal: las verificaciones diferidas del motor. */
    private val mainHandler = Handler(Looper.getMainLooper())

    /**
     * Comandos personalizados de cola (FASE 7D-2B.2.4).
     *
     * IMPORTANTE (verificado en el spike 7D-2B.2.2-S1): el `onConnect` por
     * defecto de Media3 1.11.1 devuelve `SessionCommands.EMPTY` +
     * `Player.Commands.EMPTY`. Quien lo sobrescriba DEBE re-conceder los
     * comandos DEFAULT explícitamente; si propaga los de la super, el
     * controlador queda en modo solo lectura y las mutaciones se descartan
     * en silencio.
     */
    private val sessionCallback = object : MediaSession.Callback {

        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val commands: SessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                .buildUpon()
                .add(SessionCommand(CMD_ADD_TO_QUEUE, Bundle.EMPTY))
                .add(SessionCommand(CMD_REMOVE_FROM_QUEUE, Bundle.EMPTY))
                .add(SessionCommand(CMD_INSERT_NEXT, Bundle.EMPTY))
                .add(SessionCommand(CMD_MOVE, Bundle.EMPTY))
                .add(SessionCommand(CMD_QUERY_OP, Bundle.EMPTY))
                .build()
            return MediaSession.ConnectionResult.accept(
                commands,
                MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS,
            )
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            command: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> = when (command.customAction) {
            CMD_ADD_TO_QUEUE -> Futures.immediateFuture(handleAddToQueue(args))
            CMD_REMOVE_FROM_QUEUE -> handleRemoveFromQueue(args)
            CMD_INSERT_NEXT -> Futures.immediateFuture(handleInsertNext(args))
            CMD_MOVE -> Futures.immediateFuture(handleMove(args))
            CMD_QUERY_OP -> Futures.immediateFuture(handleQueryOp(args))
            else -> Futures.immediateFuture(SessionResult(SessionResult.RESULT_ERROR_NOT_SUPPORTED))
        }
    }

    override fun onCreate() {
        super.onCreate()

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .setSeekBackIncrementMs(SEEK_INCREMENT_MS)
            .setSeekForwardIncrementMs(SEEK_INCREMENT_MS)
            .build()
        exoPlayer = player

        // Tocar la notificación abre la aplicación (pantalla Reproductor).
        val sessionActivity = PendingIntent.getActivity(
            this,
            /* requestCode = */ 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivity)
            .setCallback(sessionCallback)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    // ── Gestión de cola: addToQueue (FASE 7D-2B.2.4) ──────────────────────────

    /**
     * `CMD_ADD_TO_QUEUE`: añade una aparición al final con verificación real.
     *
     * El `SessionResult` de éxito SOLO se devuelve tras comprobar el estado
     * del motor (cardinalidad, `mediaId` insertado y conservación de la
     * entrada activa, `playWhenReady`, Shuffle y Repeat). Idempotente por
     * `opId` (operaciones ya procesadas) y por `mediaId` (una aparición
     * jamás se inserta dos veces).
     */
    private fun handleAddToQueue(args: Bundle?): SessionResult {
        val opId = args?.getString(K_OP_ID)
        val mediaId = args?.getString(K_MEDIA_ID)
        val uri = args?.getString(K_URI)
        if (opId.isNullOrBlank() || mediaId.isNullOrBlank() || uri.isNullOrBlank()) {
            return result(SessionResult.RESULT_ERROR_BAD_VALUE, opId, mediaId)
        }
        // Idempotencia por operación: un reintento jamás se ejecuta dos veces.
        processedOps[opId]?.let { recorded -> return result(recorded, opId, mediaId) }

        val player = mediaSession?.player
            ?: return result(SessionResult.RESULT_ERROR_INVALID_STATE, opId, mediaId)

        // Idempotencia por identidad: si la aparición ya está en la Timeline,
        // la operación se aplicó (p. ej. respuesta perdida + reintento).
        if (indexOfMediaId(player, mediaId) >= 0) {
            return result(record(opId, SessionResult.RESULT_SUCCESS), opId, mediaId)
        }

        val item = MediaItem.Builder()
            .setMediaId(mediaId)
            .setUri(Uri.parse(uri))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(args.getString(K_TITLE))
                    .setArtist(args.getString(K_ARTIST))
                    .setAlbumTitle(args.getString(K_ALBUM))
                    .setExtras(Bundle().apply { putLong(TRACK_ID_EXTRA, args.getLong(K_TRACK_ID, -1L)) })
                    .apply {
                        args.getString(K_ARTWORK_URI)?.let { artwork ->
                            setArtworkUri(Uri.parse(artwork))
                        }
                    }
                    .build(),
            )
            .build()

        val countBefore = player.mediaItemCount
        val currentBefore = player.currentMediaItemIndex
        val currentIdBefore = safeMediaIdAt(player, currentBefore)
        val pwrBefore = player.playWhenReady
        val shuffleBefore = player.shuffleModeEnabled
        val repeatBefore = player.repeatMode

        if (countBefore == 0) {
            // D-04: cola creada con UNA entrada, sin autoplay.
            player.setMediaItem(item)
            player.playWhenReady = false
            player.prepare()
            val ok = player.mediaItemCount == 1 &&
                safeMediaIdAt(player, 0) == mediaId &&
                !player.playWhenReady
            return result(record(opId, verified(ok)), opId, mediaId)
        }

        player.addMediaItem(item) // al final: la actual y su posición no cambian
        val ok = player.mediaItemCount == countBefore + 1 &&
            safeMediaIdAt(player, player.mediaItemCount - 1) == mediaId &&
            player.currentMediaItemIndex == currentBefore &&
            safeMediaIdAt(player, player.currentMediaItemIndex) == currentIdBefore &&
            player.playWhenReady == pwrBefore &&
            player.shuffleModeEnabled == shuffleBefore &&
            player.repeatMode == repeatBefore
        return result(record(opId, verified(ok)), opId, mediaId)
    }

    /**
     * `CMD_INSERT_NEXT` (FASE 7D-2B.2.6): inserta una aparición como siguiente
     * canción EFECTIVA (D-02) con verificación real.
     *
     * Con cola vacía se comporta como `addToQueue` (D-04: una entrada, sin
     * autoplay). Con cola activa inserta en `currentMediaItemIndex + 1` y,
     * **si Shuffle está activo, reordena el `ShuffleOrder` del ExoPlayer**
     * (empalme: la nueva entrada queda inmediatamente después de la activa en
     * la cadena efectiva; jamás se desactiva Shuffle). Las inserciones
     * consecutivas resultan LIFO (D-07). No altera la entrada activa, su
     * posición, `playWhenReady`, Shuffle ni Repeat, y preserva el orden
     * relativo de las demás entradas. Confirmación SOLO con estado real
     * verificado, incluida la garantía D-02 (`next(activa) == insertada`).
     */
    private fun handleInsertNext(args: Bundle?): SessionResult {
        val opId = args?.getString(K_OP_ID)
        val mediaId = args?.getString(K_MEDIA_ID)
        val uri = args?.getString(K_URI)
        if (opId.isNullOrBlank() || mediaId.isNullOrBlank() || uri.isNullOrBlank()) {
            return result(SessionResult.RESULT_ERROR_BAD_VALUE, opId, mediaId)
        }
        // Idempotencia: un reintento jamás inserta dos veces.
        processedOps[opId]?.let { recorded -> return resultForInsert(recorded, opId, mediaId, inserted = false) }
        val player = mediaSession?.player
            ?: return result(SessionResult.RESULT_ERROR_INVALID_STATE, opId, mediaId)
        if (indexOfMediaId(player, mediaId) >= 0) {
            // Postcondición ya cumplida (respuesta perdida + reintento).
            return resultForInsert(record(opId, SessionResult.RESULT_SUCCESS), opId, mediaId, inserted = false)
        }

        val item = MediaItem.Builder()
            .setMediaId(mediaId)
            .setUri(Uri.parse(uri))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(args.getString(K_TITLE))
                    .setArtist(args.getString(K_ARTIST))
                    .setAlbumTitle(args.getString(K_ALBUM))
                    .setExtras(Bundle().apply { putLong(TRACK_ID_EXTRA, args.getLong(K_TRACK_ID, -1L)) })
                    .apply {
                        args.getString(K_ARTWORK_URI)?.let { artwork ->
                            setArtworkUri(Uri.parse(artwork))
                        }
                    }
                    .build(),
            )
            .build()

        val countBefore = player.mediaItemCount
        if (countBefore == 0) {
            // D-04: cola vacía → una entrada, SIN autoplay.
            player.setMediaItem(item)
            player.playWhenReady = false
            player.prepare()
            val ok = player.mediaItemCount == 1 &&
                safeMediaIdAt(player, 0) == mediaId &&
                !player.playWhenReady
            return resultForInsert(record(opId, verified(ok)), opId, mediaId, inserted = ok)
        }

        val currentBefore = player.currentMediaItemIndex
        val currentIdBefore = safeMediaIdAt(player, currentBefore)
        val posBefore = player.currentPosition
        val pwrBefore = player.playWhenReady
        val shuffleBefore = player.shuffleModeEnabled
        val repeatBefore = player.repeatMode

        // Posición de inserción: inmediatamente después de la activa en el
        // orden base; sin activa, al final (coherente con addToQueue).
        val insertAt = if (currentBefore in 0 until countBefore) currentBefore + 1 else countBefore
        player.addMediaItem(insertAt, item)

        // D-02 con Shuffle: la nueva entrada pasa a ser la siguiente EFECTIVA
        // reordenando el ShuffleOrder del ExoPlayer (nunca desactivando Shuffle).
        if (shuffleBefore) {
            exoPlayer?.let { spliceShuffleAfterCurrent(it, currentBefore, insertAt) }
        }

        // Verificación real, incluida la garantía D-02 y la integridad de la
        // cadena de Shuffle (permutación completa, sin duplicar ni perder).
        val order = if (shuffleBefore) exoPlayer?.shuffleOrder else null
        val d02Ok = !shuffleBefore || order?.getNextIndex(currentBefore) == insertAt
        val chainOk = !shuffleBefore || chainIsPermutation(order, player.mediaItemCount)
        val ok = player.mediaItemCount == countBefore + 1 &&
            safeMediaIdAt(player, insertAt) == mediaId &&
            player.currentMediaItemIndex == currentBefore &&
            safeMediaIdAt(player, player.currentMediaItemIndex) == currentIdBefore &&
            player.playWhenReady == pwrBefore &&
            player.shuffleModeEnabled == shuffleBefore &&
            player.repeatMode == repeatBefore &&
            player.currentPosition + POSITION_TOLERANCE_MS >= posBefore &&
            d02Ok && chainOk
        return resultForInsert(record(opId, verified(ok)), opId, mediaId, inserted = ok)
    }

    /**
     * Empalme del `ShuffleOrder` (D-02, verificado en 7D-2B.2.2-S1): la
     * entrada insertada queda INMEDIATAMENTE después de la activa en la
     * cadena efectiva; el orden relativo del resto se conserva. Las
     * inserciones consecutivas resultan LIFO (D-07).
     */
    private fun spliceShuffleAfterCurrent(player: ExoPlayer, cur: Int, newIdx: Int) {
        val old = player.shuffleOrder
        val n = player.mediaItemCount
        val order = IntArray(n)
        var q = 0
        var i = old.firstIndex
        while (i != C.INDEX_UNSET) {
            if (i != newIdx) {
                order[q++] = i
                if (i == cur) order[q++] = newIdx
            }
            i = old.getNextIndex(i)
        }
        if (q < n) {
            // Salvaguarda: la cadena debe cubrir todos los índices.
            for (j in 0 until n) {
                if (q >= n) break
                var seen = false
                for (k in 0 until q) if (order[k] == j) { seen = true; break }
                if (!seen) order[q++] = j
            }
        }
        player.shuffleOrder = ShuffleOrder.DefaultShuffleOrder(order, System.nanoTime())
    }

    /** La cadena de Shuffle es una permutación completa (sin duplicar ni perder). */
    private fun chainIsPermutation(order: ShuffleOrder?, n: Int): Boolean {
        if (order == null) return false
        val seen = BooleanArray(n)
        var count = 0
        var i = order.firstIndex
        while (i != C.INDEX_UNSET) {
            if (i < 0 || i >= n || seen[i]) return false
            seen[i] = true
            count++
            i = order.getNextIndex(i)
        }
        return count == n
    }

    /** Respuesta de `CMD_INSERT_NEXT` con la entrada activa real resultante. */
    private fun resultForInsert(code: Int, opId: String?, mediaId: String?, inserted: Boolean): SessionResult {
        val player = mediaSession?.player
        val extras = Bundle().apply {
            putString(K_OP_ID, opId)
            putString(K_MEDIA_ID, mediaId)
            putBoolean("inserted", inserted)
            putString(
                K_CURRENT_MEDIA_ID,
                player?.let { safeMediaIdAt(it, it.currentMediaItemIndex) } ?: "",
            )
        }
        return SessionResult(code, extras)
    }

    /**
     * `CMD_MOVE` (FASE 7D-2B.2.7): mueve UNA aparición a otra posición del
     * orden con verificación real (D-05/D-10).
     *
     * Identificación por `mediaId` = `entryId` resuelta a índice justo antes
     * de mover. Valida origen y destino (un destino inválido se RECHAZA
     * explícitamente: no se confía en la acotación silenciosa de Media3);
     * `from == to` es no-op y **no** toca Shuffle. Con Shuffle activo y un
     * movimiento real se desactiva aquí (atómico, D-10) y se verifica que
     * permanece desactivado. Conserva la entrada activa (aunque sea la
     * movida), su posición, `playWhenReady` y Repeat. La respuesta distingue
     * `applied` / `already` / `absent` / `invalid-target` / `noop` / `failed`.
     */
    private fun handleMove(args: Bundle?): SessionResult {
        val opId = args?.getString(K_OP_ID)
        val mediaId = args?.getString(K_MEDIA_ID)
        val to = args?.getInt(K_TO_INDEX, -1) ?: -1
        if (opId.isNullOrBlank() || mediaId.isNullOrBlank() || to < 0) {
            return resultForMove(SessionResult.RESULT_ERROR_BAD_VALUE, opId, mediaId, "invalid-target", moved = false)
        }
        // Idempotencia: un reintento jamás mueve dos veces (convención
        // idéntica a ADD/REMOVE/INSERT: moved=false en la repetición; el
        // motivo "already" distingue «ya aplicada» de «aplicada ahora»).
        processedOps[opId]?.let { recorded ->
            return resultForMove(recorded, opId, mediaId, "already", moved = false)
        }
        val player = mediaSession?.player
            ?: return resultForMove(SessionResult.RESULT_ERROR_INVALID_STATE, opId, mediaId, "failed", moved = false)

        val from = indexOfMediaId(player, mediaId)
        if (from < 0) {
            // Entrada inexistente: la cola no se modifica (§5).
            return resultForMove(record(opId, SessionResult.RESULT_ERROR_BAD_VALUE), opId, mediaId, "absent", moved = false)
        }
        if (to >= player.mediaItemCount) {
            // Destino inválido: rechazo explícito, jamás acotación silenciosa.
            return resultForMove(record(opId, SessionResult.RESULT_ERROR_BAD_VALUE), opId, mediaId, "invalid-target", moved = false)
        }
        if (from == to) {
            // No-op: no altera Shuffle ni ningún otro estado (§3.5).
            return resultForMove(record(opId, SessionResult.RESULT_SUCCESS), opId, mediaId, "noop", moved = false)
        }

        // Estado real previo (captura) para la verificación posterior.
        val countBefore = player.mediaItemCount
        val currentIdBefore = safeMediaIdAt(player, player.currentMediaItemIndex)
        val posBefore = player.currentPosition
        val pwrBefore = player.playWhenReady
        val repeatBefore = player.repeatMode

        // D-10: movimiento real con Shuffle activo → se desactiva AHORA
        // (atómico) y jamás se reactiva automáticamente.
        if (player.shuffleModeEnabled) player.shuffleModeEnabled = false

        player.moveMediaItem(from, to)

        // Verificación real de postcondiciones (índices SIEMPRE acotados).
        val ok = player.mediaItemCount == countBefore &&
            safeMediaIdAt(player, to) == mediaId &&
            safeMediaIdAt(player, player.currentMediaItemIndex) == currentIdBefore &&
            player.playWhenReady == pwrBefore &&
            player.repeatMode == repeatBefore &&
            !player.shuffleModeEnabled &&
            player.currentPosition + POSITION_TOLERANCE_MS >= posBefore
        return resultForMove(
            record(opId, verified(ok)),
            opId,
            mediaId,
            if (ok) "applied" else "failed",
            moved = ok,
        )
    }

    /** Respuesta de `CMD_MOVE` con motivo y entrada activa real resultante. */
    private fun resultForMove(
        code: Int,
        opId: String?,
        mediaId: String?,
        reason: String,
        moved: Boolean,
    ): SessionResult {
        val player = mediaSession?.player
        val extras = Bundle().apply {
            putString(K_OP_ID, opId)
            putString(K_MEDIA_ID, mediaId)
            putBoolean("moved", moved)
            putString("reason", reason)
            putBoolean("shuffle_active", player?.shuffleModeEnabled ?: false)
            putString(
                K_CURRENT_MEDIA_ID,
                player?.let { safeMediaIdAt(it, it.currentMediaItemIndex) } ?: "",
            )
        }
        return SessionResult(code, extras)
    }

    /**
     * `CMD_REMOVE_FROM_QUEUE` (FASE 7D-2B.2.5): elimina UNA aparición por
     * identidad (`mediaId` = `entryId`) con verificación real diferida.
     *
     * Si la entrada eliminada es la ACTIVA aplica la secuencia coordinada de
     * la decisión D-03: sucesora EFECTIVA (orden de Shuffle vigente) antes de
     * tocar nada, Repeat ONE desactivado SOLO para esta transición, eliminación,
     * avance a la sucesora (corrección por identidad si Media3 no llega) o
     * DETENCIÓN si no hay sucesora, restauración de Repeat ONE y verificación
     * completa. La respuesta se emite tras el asentamiento de la transición
     * [SETTLE_MS] y SOLO con estado real confirmado.
     */
    private fun handleRemoveFromQueue(args: Bundle?): ListenableFuture<SessionResult> {
        val opId = args?.getString(K_OP_ID)
        val mediaId = args?.getString(K_MEDIA_ID)
        if (opId.isNullOrBlank() || mediaId.isNullOrBlank()) {
            return Futures.immediateFuture(result(SessionResult.RESULT_ERROR_BAD_VALUE, opId, mediaId))
        }
        // Idempotencia por operación: un reintento jamás elimina dos veces.
        processedOps[opId]?.let { recorded ->
            return Futures.immediateFuture(resultWithCurrent(recorded, opId, mediaId, removed = false))
        }
        val player = mediaSession?.player
            ?: return Futures.immediateFuture(result(SessionResult.RESULT_ERROR_INVALID_STATE, opId, mediaId))

        val index = indexOfMediaId(player, mediaId)
        if (index < 0) {
            // §1.1: entrada inexistente → resultado controlado SIN modificar la
            // cola (cubre también el reintento tras respuesta perdida: la
            // postcondición «la entrada no está» ya se cumple).
            return Futures.immediateFuture(
                resultWithCurrent(record(opId, SessionResult.RESULT_SUCCESS), opId, mediaId, removed = false),
            )
        }

        // Estado real previo (captura) para la verificación posterior.
        val countBefore = player.mediaItemCount
        val currentBefore = player.currentMediaItemIndex
        val currentIdBefore = safeMediaIdAt(player, currentBefore)
        val posBefore = player.currentPosition
        val pwrBefore = player.playWhenReady
        val shuffleBefore = player.shuffleModeEnabled
        val repeatBefore = player.repeatMode
        val isCurrent = index == currentBefore

        // D-03.2: la transición prevalece sobre Repeat ONE (solo esta vez).
        val repeatOne = isCurrent && repeatBefore == Player.REPEAT_MODE_ONE
        if (repeatOne) player.repeatMode = Player.REPEAT_MODE_OFF

        // D-03.1: sucesora EFECTIVA determinada ANTES de modificar la cola.
        val hasNext = isCurrent && player.hasNextMediaItem()
        val expectedNextId =
            if (hasNext) safeMediaIdAt(player, player.nextMediaItemIndex) else null

        // D-03.3: eliminación de la aparición elegida (solo ella).
        player.removeMediaItem(index)

        // D-03.4-5: avance a la sucesora efectiva; corrección por identidad si
        // Media3 no termina en ella.
        if (hasNext && safeMediaIdAt(player, player.currentMediaItemIndex) != expectedNextId) {
            val idx = expectedNextId?.let { indexOfMediaId(player, it) } ?: -1
            if (idx >= 0) player.seekTo(idx, 0L)
        }

        // Verificación diferida (la transición real se produce de forma
        // asíncrona): la respuesta solo sale cuando el estado real coincide.
        val future = SettableFuture.create<SessionResult>()
        mainHandler.postDelayed({
            // D-03.7: Repeat ONE vuelve a aplicarse a la nueva entrada activa.
            if (repeatOne) player.repeatMode = Player.REPEAT_MODE_ONE

            val removedOk = player.mediaItemCount == countBefore - 1 &&
                indexOfMediaId(player, mediaId) < 0
            val transitionOk = when {
                // Entrada no actual: la activa se conserva con su identidad.
                !isCurrent -> safeMediaIdAt(player, player.currentMediaItemIndex) == currentIdBefore
                // D-03.5: avance a la siguiente efectiva.
                hasNext -> safeMediaIdAt(player, player.currentMediaItemIndex) == expectedNextId
                // D-03.6: sin sucesora efectiva → reproducción detenida.
                else -> player.mediaItemCount == 0 ||
                    player.playbackState == Player.STATE_ENDED ||
                    player.playbackState == Player.STATE_IDLE
            }
            val modesOk = player.playWhenReady == pwrBefore &&
                player.shuffleModeEnabled == shuffleBefore &&
                player.repeatMode == repeatBefore
            // La posición solo se exige inalterada cuando no hay transición.
            val positionOk = isCurrent ||
                player.currentPosition + POSITION_TOLERANCE_MS >= posBefore
            val ok = removedOk && transitionOk && modesOk && positionOk
            future.set(
                resultWithCurrent(
                    record(opId, verified(ok)),
                    opId,
                    mediaId,
                    removed = true,
                    ended = isCurrent && !hasNext,
                ),
            )
        }, SETTLE_MS)
        return future
    }

    /** Respuesta con la entrada activa REAL resultante (identidad, jamás índice). */
    private fun resultWithCurrent(
        code: Int,
        opId: String?,
        mediaId: String?,
        removed: Boolean,
        ended: Boolean = false,
    ): SessionResult {
        val player = mediaSession?.player
        val extras = Bundle().apply {
            putString(K_OP_ID, opId)
            putString(K_MEDIA_ID, mediaId)
            putBoolean("removed", removed)
            putBoolean("ended", ended)
            putString(
                K_CURRENT_MEDIA_ID,
                player?.let { safeMediaIdAt(it, it.currentMediaItemIndex) } ?: "",
            )
        }
        return SessionResult(code, extras)
    }

    /**
     * `CMD_QUERY_OP`: consulta verificable del resultado real de una operación
     * (usada por el controlador ante timeouts: nunca se da por hecha una
     * inserción sin evidencia del motor).
     */
    private fun handleQueryOp(args: Bundle?): SessionResult {
        val opId = args?.getString(K_OP_ID)
        val mediaId = args?.getString(K_MEDIA_ID)
        val player = mediaSession?.player
            ?: return result(SessionResult.RESULT_ERROR_INVALID_STATE, opId, mediaId)
        val recorded = opId?.let { processedOps[it] }
        val present = mediaId != null && indexOfMediaId(player, mediaId) >= 0
        val extras = Bundle().apply {
            putString(K_OP_ID, opId)
            putBoolean("op_processed", recorded != null)
            putInt("op_result", recorded ?: SessionResult.RESULT_ERROR_UNKNOWN)
            putBoolean("media_id_present", present)
            putInt("count", player.mediaItemCount)
            putBoolean("pwr", player.playWhenReady)
            putBoolean("shuffle", player.shuffleModeEnabled)
            putInt("repeat", player.repeatMode)
            putString(K_CURRENT_MEDIA_ID, safeMediaIdAt(player, player.currentMediaItemIndex) ?: "")
        }
        return SessionResult(SessionResult.RESULT_SUCCESS, extras)
    }

    private fun record(opId: String, code: Int): Int {
        processedOps[opId] = code
        return code
    }

    private fun verified(ok: Boolean): Int =
        if (ok) SessionResult.RESULT_SUCCESS else SessionResult.RESULT_ERROR_INVALID_STATE

    private fun result(code: Int, opId: String?, mediaId: String?): SessionResult {
        val extras = Bundle().apply {
            putString(K_OP_ID, opId)
            putString(K_MEDIA_ID, mediaId)
        }
        return SessionResult(code, extras)
    }

    /** Índice de una aparición por `mediaId` (nunca con índices inválidos). */
    private fun indexOfMediaId(player: androidx.media3.common.Player, mediaId: String): Int {
        for (index in 0 until player.mediaItemCount) {
            if (safeMediaIdAt(player, index) == mediaId) return index
        }
        return -1
    }

    /**
     * `mediaId` en un índice seguro. NUNCA se llama a `getMediaItemAt` con
     * `INDEX_UNSET` o fuera de rango: Media3 1.11.1 crashea en ese caso
     * (verificado en el spike 7D-2B.2.2-S1).
     */
    private fun safeMediaIdAt(player: androidx.media3.common.Player, index: Int): String? {
        if (index < 0 || index >= player.mediaItemCount) return null
        return player.getMediaItemAt(index).mediaId
    }

    override fun onDestroy() {
        mediaSession?.let { session ->
            session.player.release()
            session.release()
        }
        mediaSession = null
        super.onDestroy()
    }

    companion object {
        /** Avance/retroceso de los controles de notificación y BT: 10 s. */
        const val SEEK_INCREMENT_MS = 10_000L

        /** Comando: añadir una aparición al final de la cola. */
        const val CMD_ADD_TO_QUEUE = "com.auroramusic.app.queue.ADD_TO_QUEUE"

        /** Comando: eliminar una aparición por identidad (FASE 7D-2B.2.5). */
        const val CMD_REMOVE_FROM_QUEUE = "com.auroramusic.app.queue.REMOVE_FROM_QUEUE"

        /** Comando: insertar como siguiente canción efectiva (FASE 7D-2B.2.6). */
        const val CMD_INSERT_NEXT = "com.auroramusic.app.queue.INSERT_NEXT"

        /** Comando: reordenamiento manual de una entrada (FASE 7D-2B.2.7). */
        const val CMD_MOVE = "com.auroramusic.app.queue.MOVE"

        /** Índice de destino normalizado de un movimiento. */
        const val K_TO_INDEX = "to_index"

        /** Comando: consultar el resultado real de una operación. */
        const val CMD_QUERY_OP = "com.auroramusic.app.queue.QUERY_OP"

        /** Identificador único de operación (dedupe de reintentos). */
        const val K_OP_ID = "op_id"

        /** Identidad de aparición (`QueueEntry.entryId` → `MediaItem.mediaId`). */
        const val K_MEDIA_ID = "media_id"

        /** Entrada activa resultante (identidad) en las respuestas. */
        const val K_CURRENT_MEDIA_ID = "current_media_id"
        const val K_URI = "uri"
        const val K_TITLE = "title"
        const val K_ARTIST = "artist"
        const val K_ALBUM = "album"
        const val K_ARTWORK_URI = "artwork_uri"

        /** Identidad de contenido (`Track.id`, conservada en metadatos). */
        const val K_TRACK_ID = "track_id"

        /** Máximo de operaciones recordadas para la idempotencia. */
        const val PROCESSED_OPS_MAX = 32

        /**
         * Asentamiento de la transición antes de verificar una eliminación
         * (D-03): los estados de Media3 se actualizan de forma asíncrona.
         */
        const val SETTLE_MS = 600L

        /** Tolerancia de posición para verificaciones sin transición. */
        const val POSITION_TOLERANCE_MS = 1_000L
    }
}
