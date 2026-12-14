package com.auroramusic.app.player

import com.auroramusic.app.domain.library.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas del contrato de estado de FASE 4B ([PlaybackUiState] y [PlaybackState]).
 *
 * Modelo puro, sin Android: son las propiedades que leen directamente las
 * pantallas Reproductor y Cola (indicador de pista actual, botón play/pausa,
 * conmutador de cola, tratamiento de Loading/Buffering/Error). Complementan
 * `PlayerManagerTest` (que las cubre a través del gestor) fijando la
 * semántica de cada estado por separado.
 */
class PlaybackModelsTest {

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

    /** Entradas equivalentes (FASE 7D-2B.1) con identidades 1, 2 y 3. */
    private fun threeEntries(): List<QueueEntry> =
        threeTracks.mapIndexed { index, track -> QueueEntry((index + 1).toLong(), track) }

    // ── Pista activa e indicadores de cola ───────────────────────────────────

    @Test
    fun `currentTrack devuelve la pista del indice activo`() {
        val state = PlaybackUiState(queue = threeEntries(), currentIndex = 1)

        assertEquals(2L, state.currentTrack?.id)
        assertTrue(state.hasQueue)
    }

    @Test
    fun `currentTrack es null sin cola o con indice fuera de rango`() {
        assertNull(PlaybackUiState().currentTrack)
        assertNull(
            PlaybackUiState(queue = threeEntries(), currentIndex = -1).currentTrack,
        )
        assertNull(
            PlaybackUiState(queue = threeEntries(), currentIndex = 99).currentTrack,
        )
    }

    @Test
    fun `hasQueue solo es true cuando hay pistas`() {
        assertFalse(PlaybackUiState().hasQueue)
        assertTrue(PlaybackUiState(queue = threeEntries()).hasQueue)
    }

    // ── Play/pausa: qué estados muestran «pausar» ────────────────────────────

    @Test
    fun `isPlaying es true solo en PLAYING`() {
        PlaybackState.entries.forEach { candidate ->
            val state = PlaybackUiState(state = candidate)
            assertEquals(
                "isPlaying en $candidate",
                candidate == PlaybackState.PLAYING,
                state.isPlaying,
            )
        }
    }

    @Test
    fun `isPlaybackActive es true en PLAYING, BUFFERING y LOADING`() {
        listOf(
            PlaybackState.PLAYING,
            PlaybackState.BUFFERING,
            PlaybackState.LOADING,
        ).forEach { candidate ->
            assertTrue(
                "isPlaybackActive en $candidate",
                PlaybackUiState(state = candidate).isPlaybackActive,
            )
        }
    }

    @Test
    fun `isPlaybackActive es false en IDLE, READY, PAUSED y ENDED`() {
        listOf(
            PlaybackState.IDLE,
            PlaybackState.READY,
            PlaybackState.PAUSED,
            PlaybackState.ENDED,
        ).forEach { candidate ->
            assertFalse(
                "isPlaybackActive en $candidate",
                PlaybackUiState(state = candidate).isPlaybackActive,
            )
        }
    }

    // ── Estados por defecto y errores ────────────────────────────────────────

    @Test
    fun `los valores por defecto son IDLE sin cola ni error`() {
        val state = PlaybackUiState()

        assertEquals(PlaybackState.IDLE, state.state)
        assertFalse(state.hasQueue)
        assertEquals(-1, state.currentIndex)
        assertEquals(0L, state.positionMs)
        assertEquals(0L, state.durationMs)
        assertFalse(state.shuffleEnabled)
        assertEquals(RepeatMode.OFF, state.repeatMode)
        assertNull(state.errorMessage)
    }

    @Test
    fun `un estado de error conserva la cola y la pista activa`() {
        // La UI de Reproductor/Cola debe seguir pudiendo mostrar la cola
        // mientras muestra el mensaje de error en línea.
        val state = PlaybackUiState(
            state = PlaybackState.ERROR,
            queue = threeEntries(),
            currentIndex = 2,
            errorMessage = "Fallo del motor",
        )

        assertEquals("Fallo del motor", state.errorMessage)
        assertTrue(state.hasQueue)
        assertEquals(3L, state.currentTrack?.id)
        assertFalse(state.isPlaybackActive)
    }

    @Test
    fun `currentEntry expone la entrada activa y su identidad`() {
        val state = PlaybackUiState(queue = threeEntries(), currentIndex = 1)

        assertEquals(2L, state.currentEntry?.entryId)
        assertEquals(2L, state.currentTrack?.id)
    }

    @Test
    fun `las identidades de entrada no cambian al reconstruir el estado`() {
        val entradas = threeEntries()
        val state = PlaybackUiState(queue = entradas, currentIndex = 0)

        val reconstruido = state.copy(currentIndex = 2)

        assertEquals(entradas.map { it.entryId }, reconstruido.queue.map { it.entryId })
    }

    @Test
    fun `los ocho estados de reproduccion existen en el enum`() {
        // Ancla de contrato: la UI hace `when` exhaustivo sobre estos estados.
        assertEquals(8, PlaybackState.entries.size)
        assertEquals(
            setOf(
                PlaybackState.IDLE,
                PlaybackState.LOADING,
                PlaybackState.READY,
                PlaybackState.PLAYING,
                PlaybackState.PAUSED,
                PlaybackState.BUFFERING,
                PlaybackState.ENDED,
                PlaybackState.ERROR,
            ),
            PlaybackState.entries.toSet(),
        )
    }
}
