package com.auroramusic.app.player

import com.auroramusic.app.domain.library.Track

/**
 * Abstracción del motor de reproducción (FASE 4).
 *
 * [PlayerManager] y la UI **nunca** tocan ExoPlayer: todo pasa por esta
 * interfaz. La implementación real ([MediaControllerEngine]) se apoya en
 * `MediaController`, el cliente de `MediaSessionService`; en las pruebas
 * JVM se sustituye por un doble falso con la misma conducta observable.
 *
 * La navegación (siguiente/anterior), el aleatorio y la repetición se
 * **delegan al motor**: los controles de la notificación, de la pantalla
 * bloqueado y de Bluetooth llegan directamente a Media3, de modo que
 * ejecutan exactamente la misma lógica que los botones internos
 * (decisión D-21).
 */
/**
 * Resultado verificado de una operación incremental del motor (FASE 7D-2B.2.4).
 *
 * La operación **no** se considera aplicada por el solo hecho de enviarla:
 * [APPLIED] solo llega cuando Media3 ha aplicado y verificado el cambio.
 */
enum class QueueOpResult {
    /** Media3 aplicó y verificó la operación. */
    APPLIED,

    /** Media3 rechazó la operación: NO se aplicó. */
    REJECTED,

    /**
     * No pudo determinarse si se aplicó (timeout/desconexión sin respuesta):
     * el coordinador debe bloquear nuevas mutaciones hasta verificar la
     * consistencia (protocolo de 7D-2B.2.4).
     */
    INDETERMINATE,
}

interface PlayerEngine {

    /** P3.7-C30: volumen 0.0–1.0 para crossfade. */
    fun setVolume(volume: Float)

    /**
     * Carga la cola y, opcionalmente, arranca la reproducción.
     *
     * Recibe **entradas** (FASE 7D-2B.2.1), no pistas sueltas: cada
     * [QueueEntry] transporta su identidad de aparición (`entryId`), que el
     * motor debe representar como `MediaItem.mediaId`. Una entrada = una
     * aparición = un `MediaItem` con `mediaId` propio; dos apariciones del
     * mismo [Track] (duplicados, decisión D-01) tienen `mediaId` distintos.
     * La identidad de contenido ([Track.id]) se conserva en la URI y en los
     * metadatos: nunca se sustituye por la de la aparición.
     *
     * @param entries entradas de la cola en orden de reproducción, con su
     *   `entryId` (la identidad no se descarta antes de llegar a Media3).
     * @param startIndex índice de inicio, ya acotado por la cola.
     * @param playWhenReady `true` para empezar a reproducir.
     */
    fun setQueue(entries: List<QueueEntry>, startIndex: Int, playWhenReady: Boolean)

    /**
     * Añade una entrada al FINAL de la cola del motor (FASE 7D-2B.2.4).
     *
     * Protocolo de confirmación: [onResult] solo recibe [QueueOpResult.APPLIED]
     * cuando Media3 **ha aplicado y verificado** la inserción (cardinalidad,
     * `mediaId` de la nueva entrada y conservación de la actual, posición,
     * `playWhenReady`, Shuffle y Repeat). Con cola vacía la operación crea una
     * cola de una entrada **sin autoplay** (decisión D-04).
     *
     * El motor garantiza idempotencia por `opId` y `mediaId`: un reintento
     * jamás inserta dos veces la misma aparición. Ante una demora, el motor
     * consulta el resultado real antes de responder (nunca responde por
     * convicción).
     *
     * @param entry entrada con identidad (`entryId` → `MediaItem.mediaId`).
     * @param opId identificador único de la operación (dedupe de reintentos).
     * @param onResult resultado verificado, siempre en el hilo principal y
     *   como máximo una vez.
     */
    fun addToQueue(entry: QueueEntry, opId: String, onResult: (QueueOpResult) -> Unit)

    /**
     * Inserta una entrada como siguiente canción EFECTIVA (FASE 7D-2B.2.6;
     * «Reproducir a continuación», D-02 y D-07).
     *
     * El motor garantiza que la entrada insertada sea la siguiente en
     * reproducirse **también con Shuffle activo** (reordenación interna del
     * `ShuffleOrder` en el servicio; jamás desactivando Shuffle, que queda
     * reservado al futuro reordenamiento D-10). Con cola vacía se comporta
     * como [addToQueue] (D-04: una entrada, sin autoplay). Inserciones
     * consecutivas = LIFO: la última insertada suena primero (D-07). No
     * altera la entrada activa, su posición, `playWhenReady`, Shuffle ni
     * Repeat; preserva el orden relativo de las demás entradas.
     *
     * Protocolo de confirmación idéntico al de [addToQueue] (opId único,
     * idempotencia, consulta ante demoras, verificación real).
     *
     * @param entry entrada nueva con identidad (`entryId` → `mediaId`).
     * @param opId identificador único de operación (dedupe de reintentos).
     * @param onResult resultado verificado + `entryId` de la entrada activa
     *   resultante, en el hilo principal.
     */
    fun insertNext(entry: QueueEntry, opId: String, onResult: (QueueOpResult, Long?) -> Unit)

    /**
     * Mueve una aparición a otra posición del orden de reproducción
     * (FASE 7D-2B.2.7; «Reordenar», D-05 y D-10).
     *
     * Identificación por [QueueEntry.entryId] resuelta a índice justo antes de
     * mover (los índices nunca son identidad). Regla `from → to` idéntica a la
     * del modelo: la entrada queda finalmente en [destinationIndex]. Si el
     * movimiento es real y Shuffle está activo, el motor **desactiva Shuffle**
     * (D-10) y lo verifica; jamás lo reactiva. Conserva la entrada activa
     * (aunque sea la movida), su posición, `playWhenReady`, Repeat y el estado
     * de reproducción; no provoca transiciones ni reinicios. `from == to` es
     * no-op (y no toca Shuffle). El destino se valida antes de ejecutar: no se
     * confía en excepciones de Media3 (un destino inválido se acota/reescribe
     * sin excepción en el motor).
     *
     * Protocolo de confirmación idéntico al de [addToQueue].
     *
     * @param entryId identidad de la aparición a mover.
     * @param destinationIndex destino normalizado (válido).
     * @param opId identificador único de operación (dedupe de reintentos).
     * @param onResult resultado verificado + `entryId` de la entrada activa
     *   resultante, en el hilo principal.
     */
    fun moveQueueEntry(
        entryId: Long,
        destinationIndex: Int,
        opId: String,
        onResult: (QueueOpResult, Long?) -> Unit,
    )

    /**
     * Reconstruye la cola completa preservando el estado REAL de reproducción
     * (corrección H-02, FASE 7D-2B.2.4-fix).
     *
     * Secuencia (atómica, hilo principal): captura el estado real previo
     * (posición incluida), reconstruye la Timeline con las [entries], restaura
     * la entrada activa **por identidad** ([activeEntryId]), restaura la
     * posición con `seekTo`, restaura `playWhenReady`, Shuffle y Repeat, y
     * **verifica** cardinalidad, orden, identidad de las entradas y estado.
     * [onResult] solo recibe [QueueOpResult.APPLIED] si la verificación real
     * confirma todo lo anterior; nunca se publica un estado que no coincida
     * con el motor.
     *
     * @param entries cola lógica (modelo) a reconstruir, con identidades.
     * @param activeEntryId `entryId` de la entrada activa esperada, o `null`
     *   si no hay entrada activa.
     * @param onResult resultado verificado en el hilo principal.
     */
    fun restoreQueue(
        entries: List<QueueEntry>,
        activeEntryId: Long?,
        onResult: (QueueOpResult) -> Unit,
    )

    /**
     * Elimina UNA aparición de la cola por identidad (FASE 7D-2B.2.5).
     *
     * Identificación siempre por [QueueEntry.entryId] (`mediaId`), jamás por
     * `Track.id`, URI ni posición (decisión D-01). Si la entrada eliminada es
     * la ACTIVA, el motor aplica la secuencia coordinada de la decisión D-03:
     * determina la siguiente entrada EFECTIVA (orden de Shuffle vigente, no el
     * índice del orden base), desactiva temporalmente Repeat ONE para que la
     * transición prevalezca sobre él, elimina, permite el avance a la sucesora
     * (o DETIENE la reproducción si no existe ninguna) y restaura Repeat ONE
     * sobre la nueva entrada activa. Verificado todo ello antes de responder.
     *
     * Protocolo de confirmación (idéntico al de [addToQueue]): `opId` único,
     * idempotencia (una aparición jamás se elimina dos veces), consulta del
     * estado real ante demoras y [QueueOpResult.APPLIED] solo con evidencia.
     *
     * @param entryId identidad de la aparición a eliminar.
     * @param opId identificador único de operación (dedupe de reintentos).
     * @param onResult resultado verificado + `entryId` de la entrada activa
     *   resultante (`null` si no queda ninguna), en el hilo principal.
     */
    fun removeFromQueue(entryId: Long, opId: String, onResult: (QueueOpResult, Long?) -> Unit)

    /** Reproduce (o reanuda) desde la posición actual. */
    fun play()

    /** Pausa la reproducción. */
    fun pause()

    /** Salta al índice indicado de la cola, en la posición indicada. */
    fun seekTo(index: Int, positionMs: Long)

    /** Busca dentro de la pista actual (milisegundos). */
    fun seekToPosition(positionMs: Long)

    /** Siguiente según la semántica de Media3 (repeat/aleatorio vigentes). */
    fun seekToNext()

    /** Anterior según la semántica de Media3 (regla de los 3 s incluida). */
    fun seekToPrevious()

    /** Fija el modo de repetición en el motor. */
    fun setRepeatMode(mode: RepeatMode)

    /** Activa o desactiva el aleatorio en el motor. */
    fun setShuffleModeEnabled(enabled: Boolean)

    /** Registra un observador de eventos (admitido más de una vez). */
    fun addListener(listener: Listener)

    /** Retira un observador registrado. */
    fun removeListener(listener: Listener)

    /** Observador de eventos del motor (todos los métodos son opcionales). */
    interface Listener {

        /** Cambio de estado de reproducción, ya traducido a [PlaybackState]. */
        fun onStateChanged(state: PlaybackState)

        /** Cambio de pista activa: índice dentro de la cola. */
        fun onMediaIndexChanged(index: Int)

        /** Posición y duración actuales (ticks periódicos mientras suena). */
        fun onPositionChanged(positionMs: Long, durationMs: Long)

        /** Error recuperable para la UI: el motor nunca lanza excepciones. */
        fun onError(message: String)
    }
}
