package com.auroramusic.app.domain.playback

import com.auroramusic.app.player.RepeatMode

/**
 * Preferencias del usuario para **nuevas sesiones** de reproducción (FASE 6-2.3.1).
 *
 * Separa dos conceptos que no deben divergir:
 * - Este contrato: el valor **persistido** por el usuario (predeterminados).
 * - El estado efectivo del reproductor (`shuffleEnabled`/`repeatMode` en
 *   `PlaybackUiState`), que el usuario controla durante la sesión con los
 *   botones shuffle/repeat.
 *
 * La implementación en app es `PlaybackPreferencesRepository` (DataStore);
 * en pruebas basta un valor fijo. Los valores son **síncronos**: se leen al
 * comenzar una sesión nueva sin bloquear la UI.
 */
interface PlaybackSessionDefaults {

    /** Aleatorio aplicado al iniciar una nueva sesión. */
    val shuffleEnabled: Boolean

    /** Modo de repetición aplicado al iniciar una nueva sesión. */
    val repeatMode: RepeatMode

    /** P3.7-C30: duración del crossfade en ms (0 = desactivado). */
    val crossfadeDurationMs: Long

    /** P3.7-C30: flujo reactivo del crossfade para la UI. */
    val crossfadeDurationMsFlow: kotlinx.coroutines.flow.StateFlow<Long>

    companion object {
        /**
         * Predeterminados seguros (aleatorio desactivado, repetición
         * desactivada, crossfade 0) — coinciden con el comportamiento
         * histórico de la aplicación y con la degradación de valores
         * ausentes/inválidos.
         */
        val SAFE: PlaybackSessionDefaults = object : PlaybackSessionDefaults {
            override val shuffleEnabled: Boolean = false
            override val repeatMode: RepeatMode = RepeatMode.OFF
            override val crossfadeDurationMs: Long = 0L
            override val crossfadeDurationMsFlow: kotlinx.coroutines.flow.StateFlow<Long> =
                kotlinx.coroutines.flow.MutableStateFlow(0L)
        }
    }
}
