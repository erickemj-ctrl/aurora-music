package com.auroramusic.app.data.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** P3.7-C22: parser LRC puro (timestamps, offset, plano). */
class LrcParserTest {

    @Test
    fun `timestamps con fraccion y ordenacion`() {
        val parsed = LrcParser.parse(
            """
            [00:10.00]Tercera
            [00:01.5]Primera
            [00:05.05]Segunda
            """.trimIndent(),
        )!!

        assertTrue(parsed.synced)
        assertEquals(listOf(1500L, 5050L, 10000L), parsed.lines.map { it.timeMs })
        assertEquals(listOf("Primera", "Segunda", "Tercera"), parsed.lines.map { it.text })
    }

    @Test
    fun `varios timestamps en una linea duplican la linea`() {
        val parsed = LrcParser.parse("[00:01.00][00:20.00]Estribillo")!!

        assertEquals(2, parsed.lines.size)
        assertEquals(listOf(1000L, 20000L), parsed.lines.map { it.timeMs })
        assertTrue(parsed.lines.all { it.text == "Estribillo" })
    }

    @Test
    fun `metadatos se ignoran y el offset se aplica`() {
        val parsed = LrcParser.parse(
            """
            [ti:Titulo]
            [ar:Artista]
            [offset:1000]
            [00:05.00]Hola
            """.trimIndent(),
        )!!

        assertEquals(1, parsed.lines.size)
        assertEquals(4000L, parsed.lines[0].timeMs)
        assertEquals("Hola", parsed.lines[0].text)
    }

    @Test
    fun `lineas vacias con timestamp se conservan como pausa`() {
        val parsed = LrcParser.parse(
            """
            [00:01.00]A
            [00:03.00]
            [00:05.00]B
            """.trimIndent(),
        )!!

        assertEquals(3, parsed.lines.size)
        assertEquals("", parsed.lines[1].text)
    }

    @Test
    fun `sin timestamps cae a letra plana`() {
        val parsed = LrcParser.parse(
            """
            [ti:Titulo]
            Primera linea
            Segunda linea

            """.trimIndent(),
        )!!

        assertFalse(parsed.synced)
        assertEquals(listOf("Primera linea", "Segunda linea"), parsed.lines.map { it.text })
        assertTrue(parsed.lines.all { it.timeMs == null })
    }

    @Test
    fun `solo metadatos o vacio devuelve null`() {
        assertNull(LrcParser.parse("[ti:Solo]\n[ar:Nada]"))
        assertNull(LrcParser.parse("   \n\n"))
    }

    @Test
    fun `identidad de consulta estable y sensible a la pista`() {
        val query = LyricsQuery(
            title = "Move Your Body",
            artist = "Sia",
            album = "This Is Acting",
            durationMs = 245_000L,
            localTrackId = -1L,
            contentUri = "",
        )
        val same = query.copy(durationMs = 245_400L)
        val other = query.copy(title = "Cheap Thrills")

        assertEquals(query.identity, same.identity)
        assertEquals(query.cacheFileName, same.cacheFileName)
        assertNotEquals(query.cacheFileName, other.cacheFileName)
    }
}
