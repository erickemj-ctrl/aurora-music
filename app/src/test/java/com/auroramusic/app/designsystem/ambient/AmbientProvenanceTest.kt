package com.auroramusic.app.designsystem.ambient

import com.auroramusic.app.designsystem.AmbientSurfaceParams
import com.auroramusic.app.designsystem.AmbientSurfaces
import com.auroramusic.app.designsystem.resolveArtistRepresentativeUri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * P2.5: procedencia e intensidades por superficie. Los valores son las
 * referencias iniciales aprobadas para evaluación (no constantes cerradas
 * de producto): este test fija el contrato superficie→parámetros y la
 * cadena de fallback del artista.
 */
class AmbientProvenanceTest {

    @Test
    fun `parametros por superficie segun la tabla P2_5`() {
        assertEquals(AmbientSurfaceParams(0.60f, 0.35f), AmbientSurfaces.ALBUM)
        assertEquals(AmbientSurfaceParams(0.60f, 0.35f), AmbientSurfaces.ARTIST)
        assertEquals(AmbientSurfaceParams(0.70f, 0.30f), AmbientSurfaces.PLAYER)
        assertEquals(AmbientSurfaceParams(0.30f, 0.45f), AmbientSurfaces.LIBRARY)
        assertEquals(AmbientSurfaceParams(0.20f, 0.55f), AmbientSurfaces.SEARCH)
        assertEquals(AmbientSurfaceParams(0.35f, 0.45f), AmbientSurfaces.HOTLIST)
        assertEquals(AmbientSurfaceParams(0.25f, 0.55f), AmbientSurfaces.QUEUE)
        assertEquals(AmbientSurfaceParams(0.15f, 0.40f), AmbientSurfaces.MINI)
        // Global P2.4 sin superficie propia: imagen plena + scrim 0,35.
        assertEquals(AmbientSurfaceParams(1.00f, 0.35f), AmbientSurfaces.GLOBAL)
        // Todos en rango valido y con scrim de legibilidad presente.
        val all = listOf(
            AmbientSurfaces.ALBUM, AmbientSurfaces.ARTIST, AmbientSurfaces.PLAYER,
            AmbientSurfaces.LIBRARY, AmbientSurfaces.SEARCH, AmbientSurfaces.HOTLIST,
            AmbientSurfaces.QUEUE, AmbientSurfaces.MINI,
        )
        assertTrue(all.all { it.ambientAlpha in 0f..1f && it.scrimAlpha in 0.30f..0.55f })
    }

    @Test
    fun `artista usa la primera pista con portada`() {
        assertEquals(
            "content://media/7",
            resolveArtistRepresentativeUri(
                listOf(null, "", "content://media/7", "content://media/8"),
            ),
        )
        assertEquals(
            "content://media/1",
            resolveArtistRepresentativeUri(listOf("content://media/1", "content://media/2")),
        )
    }

    @Test
    fun `artista sin ninguna portada resuelve a null para fallback actual o neutro`() {
        assertNull(resolveArtistRepresentativeUri(listOf(null, null)))
        assertNull(resolveArtistRepresentativeUri(listOf("", "  ")))
        assertNull(resolveArtistRepresentativeUri(emptyList()))
    }
}
