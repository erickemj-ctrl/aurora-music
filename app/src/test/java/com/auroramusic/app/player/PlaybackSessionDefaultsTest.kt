package com.auroramusic.app.player

import com.auroramusic.app.domain.library.Track
import com.auroramusic.app.domain.playback.PlaybackSessionDefaults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de aplicación de preferencias a nuevas sesiones (FASE 6-2.3.1).
 *
 * Reglas verificadas:
 * - Una sesión nueva (carga de cola nueva, [PlayerManager.playQueue]) recibe
 *   los predeterminados configurados.
 * - Cambiar la preferencia NO altera una sesión activa.
 * - Cambiar de canción dentro de la cola, avanzar o retroceder NO
 *   reinicializa los valores de la sesión.
 * - Una nueva cola aplica las preferencias vigentes en ese momento.
 */
class PlaybackSessionDefaultsTest {

    /** Predeterminados mutables para simular cambios de preferencia. */
    private class FakeSessionDefaults(
        override var shuffleEnabled: Boolean = false,
        override var repeatMode: RepeatMode = RepeatMode.OFF,
    ) : PlaybackSessionDefaults

    private fun track(id: Long) = Track(
        id = id,
        title = "Pista $id",
        artist = "Artista",
        album = "Álbum",
        albumId = 0L,
        artistId = 0L,
        durationMs = 1000L,
        trackNumber = 1,
        dateAddedSeconds = 0L,
        contentUri = "content://media/external/audio/media/$id",
        albumArtUri = null,
    )

    private val threeTracks = listOf(track(1), track(2), track(3))

    @Test
    fun `una sesion nueva recibe la configuracion guardada`() {
        val defaults = FakeSessionDefaults(shuffleEnabled = true, repeatMode = RepeatMode.ONE)
        val engine = FakePlayerEngine()
        val manager = PlayerManager(engine, defaults)

        manager.playQueue(threeTracks, 0)

        val ui = manager.uiState.value
        assertEquals(true, ui.shuffleEnabled)
        assertEquals(RepeatMode.ONE, ui.repeatMode)
        assertTrue(engine.commands.contains("setShuffleModeEnabled(true)"))
        assertTrue(engine.commands.contains("setRepeatMode(ONE)"))
    }

    @Test
    fun `cambiar la preferencia no altera una sesion activa`() {
        val defaults = FakeSessionDefaults(shuffleEnabled = true, repeatMode = RepeatMode.ONE)
        val manager = PlayerManager(FakePlayerEngine(), defaults)
        manager.playQueue(threeTracks, 0)

        // El usuario cambia la preferencia en Ajustes durante la reproducción.
        defaults.shuffleEnabled = false
        defaults.repeatMode = RepeatMode.OFF

        val ui = manager.uiState.value
        assertEquals(true, ui.shuffleEnabled)
        assertEquals(RepeatMode.ONE, ui.repeatMode)
    }

    @Test
    fun `cambiar de cancion dentro de la cola no reinicializa las preferencias`() {
        val defaults = FakeSessionDefaults(shuffleEnabled = true, repeatMode = RepeatMode.ALL)
        val manager = PlayerManager(FakePlayerEngine(), defaults)
        manager.playQueue(threeTracks, 0)

        defaults.shuffleEnabled = false
        defaults.repeatMode = RepeatMode.OFF

        manager.playFromIndex(2)

        val ui = manager.uiState.value
        assertEquals(true, ui.shuffleEnabled)
        assertEquals(RepeatMode.ALL, ui.repeatMode)
    }

    @Test
    fun `avanzar y retroceder conserva el estado efectivo de la sesion`() {
        val defaults = FakeSessionDefaults(shuffleEnabled = true, repeatMode = RepeatMode.ONE)
        val manager = PlayerManager(FakePlayerEngine(), defaults)
        manager.playQueue(threeTracks, 0)

        manager.next()
        manager.previous()

        val ui = manager.uiState.value
        assertEquals(true, ui.shuffleEnabled)
        assertEquals(RepeatMode.ONE, ui.repeatMode)
    }

    @Test
    fun `una nueva cola aplica las preferencias actuales`() {
        val defaults = FakeSessionDefaults(shuffleEnabled = false, repeatMode = RepeatMode.OFF)
        val manager = PlayerManager(FakePlayerEngine(), defaults)

        manager.playQueue(threeTracks, 0)
        assertEquals(false, manager.uiState.value.shuffleEnabled)
        assertEquals(RepeatMode.OFF, manager.uiState.value.repeatMode)

        // El usuario cambia las preferencias y comienza otra cola.
        defaults.shuffleEnabled = true
        defaults.repeatMode = RepeatMode.ALL
        manager.playQueue(threeTracks, 1)

        assertEquals(true, manager.uiState.value.shuffleEnabled)
        assertEquals(RepeatMode.ALL, manager.uiState.value.repeatMode)
    }
}
