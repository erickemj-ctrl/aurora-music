package com.auroramusic.app.domain.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas del modelo de dominio [LibrarySortMode] y [LibrarySortDirection]
 * (FASE 6-2.3.3): identificadores estables, degradación segura y etiquetas
 * preparadas para localización.
 */
class LibrarySortModeTest {

    @Test
    fun `los identificadores de criterio son estables y unicos`() {
        assertEquals(
            listOf("title", "artist", "album", "duration", "date_added"),
            LibrarySortMode.entries.map { it.storageValue },
        )
        assertEquals(
            LibrarySortMode.entries.size,
            LibrarySortMode.entries.map { it.storageValue }.toSet().size,
        )
    }

    @Test
    fun `los identificadores de direccion son estables y unicos`() {
        assertEquals(listOf("asc", "desc"), LibrarySortDirection.entries.map { it.storageValue })
    }

    @Test
    fun `el criterio predeterminado es titulo y la direccion ascendente`() {
        assertEquals(LibrarySortMode.TITLE, LibrarySortMode.DEFAULT)
        assertEquals(LibrarySortDirection.ASC, LibrarySortDirection.DEFAULT)
    }

    @Test
    fun `ida y vuelta persistido-criterio no pierde informacion`() {
        LibrarySortMode.entries.forEach { mode ->
            assertEquals(mode, LibrarySortMode.fromStorageValue(mode.storageValue))
        }
    }

    @Test
    fun `ida y vuelta persistido-direccion no pierde informacion`() {
        LibrarySortDirection.entries.forEach { direction ->
            assertEquals(direction, LibrarySortDirection.fromStorageValue(direction.storageValue))
        }
    }

    @Test
    fun `un criterio desconocido degrada a titulo`() {
        assertEquals(LibrarySortMode.TITLE, LibrarySortMode.fromStorageValue("desconocido"))
        assertEquals(LibrarySortMode.TITLE, LibrarySortMode.fromStorageValue("TITLE"))
        assertEquals(LibrarySortMode.TITLE, LibrarySortMode.fromStorageValue(""))
        assertEquals(LibrarySortMode.TITLE, LibrarySortMode.fromStorageValue(null))
    }

    @Test
    fun `una direccion desconocida degrada a ascendente`() {
        assertEquals(LibrarySortDirection.ASC, LibrarySortDirection.fromStorageValue("desconocido"))
        assertEquals(LibrarySortDirection.ASC, LibrarySortDirection.fromStorageValue("ASC"))
        assertEquals(LibrarySortDirection.ASC, LibrarySortDirection.fromStorageValue(""))
        assertEquals(LibrarySortDirection.ASC, LibrarySortDirection.fromStorageValue(null))
    }

    @Test
    fun `las etiquetas son estables y unicas (preparadas para localizacion)`() {
        LibrarySortMode.entries.forEach { mode ->
            assertTrue("labelKey en blanco", mode.labelKey.isNotBlank())
        }
        assertEquals(
            LibrarySortMode.entries.size,
            LibrarySortMode.entries.map { it.labelKey }.toSet().size,
        )
    }
}
