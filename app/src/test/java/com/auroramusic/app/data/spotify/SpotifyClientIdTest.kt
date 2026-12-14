package com.auroramusic.app.data.spotify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** P3.7-C21: Client ID propio (BYO) — resolución y validación puras. */
class SpotifyClientIdTest {

    @Test
    fun `sin override se usa el incluido`() {
        assertEquals(SpotifyConfig.CLIENT_ID, resolveEffectiveClientId(null))
        assertEquals(SpotifyConfig.CLIENT_ID, resolveEffectiveClientId(""))
        assertEquals(SpotifyConfig.CLIENT_ID, resolveEffectiveClientId("   "))
    }

    @Test
    fun `con override manda el del usuario recortado`() {
        assertEquals(
            "a".repeat(32),
            resolveEffectiveClientId("  " + "a".repeat(32) + " "),
        )
    }

    @Test
    fun `validacion 32 hexadecimales`() {
        assertTrue(isValidSpotifyClientId("e0e3f10e4c3941169479386868343b0c"))
        assertTrue(isValidSpotifyClientId("A".repeat(32)))
        assertFalse(isValidSpotifyClientId("short"))
        assertFalse(isValidSpotifyClientId("g".repeat(32)))
        assertFalse(isValidSpotifyClientId("a".repeat(33)))
        assertFalse(isValidSpotifyClientId(""))
    }
}
