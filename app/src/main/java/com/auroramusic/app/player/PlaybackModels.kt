package com.auroramusic.app.player

import com.auroramusic.app.domain.library.Track

/**
 * Estados de reproducción de FASE 4.
 *
 * Conjunto fijado por la fase: Idle, Loading, Ready, Playing, Paused,
 * Buffering, Ended y Error. La traducción de los estados reales de Media3
 * (`Player.STATE_*` + `isPlaying`) a este enum la realiza
 * [MediaControllerEngine]; [PlayerManager] la conserva en su `StateFlow`
 * para que la UI nunca tenga que entender ExoPlayer.
 */
enum class PlaybackState {
    /** Sin cola cargada (o motor en reposo). */
    IDLE,

    /** Cola enviada al motor, esperando el primer estado real. */
    LOADING,

    /** Audio decodificado y listo, aún sin reproducción activa. */
    READY,

    /** Reproduciendo audible. */
    PLAYING,

    /** En pausa (o suprimida temporalmente por el sistema). */
    PAUSED,

    /** Cargando datos (inicio de pista o reanudación). */
    BUFFERING,

    /** Último elemento terminado (fin de la cola). */
    ENDED,

    /** Error de reproducción; el detalle vive en `errorMessage`. */
    ERROR,
}

/**
 * Modo de repetición (FASE 4).
 *
 * Se envía tal cual a Media3 (`Player.REPEAT_MODE_OFF/ONE/ALL`): la
 * semántica de siguiente/anterior con cada modo es la de `Timeline` de
 * Media3 (verificada por bytecode en la auditoría previa de FASE 4), de
 * modo que notificación, botones de Bluetooth y UI interna coinciden
 * siempre (decisión D-21).
 */
enum class RepeatMode {
    /** Sin repetición: la cola se detiene en el último elemento. */
    OFF,

    /** Repite la pista actual. */
    ONE,

    /** Repite toda la cola (envuelve al principio). */
    ALL;

    /** Ciclo de los controles de la UI: Off → One → All → Off. */
    fun next(): RepeatMode = when (this) {
        OFF -> ONE
        ONE -> ALL
        ALL -> OFF
    }

    /**
     * Identificador estable de persistencia (FASE 6-2.3.1). No usar índices
     * de menú: el valor guardado debe ser estable entre versiones.
     */
    val storageValue: String
        get() = when (this) {
            OFF -> "off"
            ONE -> "one"
            ALL -> "all"
        }

    companion object {
        /**
         * Convierte el valor persistido en el modo correspondiente.
         *
         * Cualquier valor desconocido, corrupto o ausente degrada de forma
         * segura a [OFF] (mismo criterio que `ThemeMode.fromStorageValue`).
         */
        fun fromStorageValue(value: String?): RepeatMode = when (value) {
            "off" -> OFF
            "one" -> ONE
            "all" -> ALL
            else -> OFF
        }
    }
}

/**
 * Entrada individual de la cola de reproducción (FASE 7D-2B.1).
 *
 * Distingue **apariciones**: dos entradas pueden representar el mismo
 * [Track] (duplicados permitidos, decisión D-01) y ser, sin embargo,
 * elementos diferentes de la cola.
 *
 * @param entryId identidad única y estable de la entrada, generado
 *   **exclusivamente** por [PlaybackQueue] (contador monótono que no se
 *   reinicia). No confundir con [Track.id], que identifica el archivo de
 *   MediaStore. Sirve además como clave estable de las listas de Compose y
 *   como `MediaItem.mediaId` de Media3 (FASE 7D-2B.2.1): una entrada = una
 *   aparición = un `MediaItem` con identidad propia.
 * @param track canción de la biblioteca ([com.auroramusic.app.domain.library.Track]
 *   es inmutable: compartir la instancia es seguro).
 */
data class QueueEntry(
    val entryId: Long,
    val track: Track,
)

/**
 * Estado completo del reproductor expuesto a la UI (FASE 4 → FASE 7D-2B.1).
 *
 * Es un `data class` inmutable: cada evento del motor produce una copia
 * nueva en el `StateFlow` de [PlayerManager]. La UI (mini-barra,
 * pantalla Reproductor, Biblioteca) solo lee este estado.
 *
 * @param state uno de los ocho [PlaybackState].
 * @param queue entradas de la cola, en orden de reproducción.
 * @param currentIndex índice activo dentro de [queue] (`-1` si no hay cola).
 * @param positionMs posición actual de la pista activa.
 * @param durationMs duración de la pista activa (`0` si es desconocida).
 * @param shuffleEnabled aleatorio activo (se aplica también en el motor).
 * @param repeatMode modo de repetición vigente.
 * @param errorMessage detalle del último error, o `null` si no hay error.
 */
data class PlaybackUiState(
    val state: PlaybackState = PlaybackState.IDLE,
    val queue: List<QueueEntry> = emptyList(),
    val currentIndex: Int = -1,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val errorMessage: String? = null,
) {
    /** Entrada activa, o `null` cuando la cola está vacía o el índice es inválido. */
    val currentEntry: QueueEntry? get() = queue.getOrNull(currentIndex)

    /** Pista activa, o `null` cuando la cola está vacía. */
    val currentTrack: Track? get() = currentEntry?.track

    /** `true` cuando hay al menos una pista en la cola. */
    val hasQueue: Boolean get() = queue.isNotEmpty()

    /** Atajo de UI: `true` solo en [PlaybackState.PLAYING]. */
    val isPlaying: Boolean get() = state == PlaybackState.PLAYING

    /**
     * `true` mientras la reproducción está «en marcha» (sonando, cargando
     * o preparándose): los controles muestran «pausar» y [PlayerManager]
     * pausa al pulsar. [PlaybackState.READY], [PlaybackState.PAUSED],
     * [PlaybackState.ENDED] e [PlaybackState.IDLE] quedan fuera.
     */
    val isPlaybackActive: Boolean
        get() = state == PlaybackState.PLAYING ||
            state == PlaybackState.BUFFERING ||
            state == PlaybackState.LOADING
}
