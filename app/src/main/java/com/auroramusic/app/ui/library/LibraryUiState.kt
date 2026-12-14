package com.auroramusic.app.ui.library

import com.auroramusic.app.domain.library.Track

/**
 * Estados explícitos de la pantalla Biblioteca (FASE 3C).
 *
 * Un único tipo sellado: la UI renderiza exactamente UN estado, lo que
 * elimina combinaciones imposibles (p. ej. «cargando + vacío»).
 *
 * - [Loading] consulta en curso (nunca bloquea la navegación).
 * - [PermissionRequired] el usuario todavía no ha decidido: se explica y se
 *   ofrece solicitar el permiso (la app NO lo pide al iniciar).
 * - [PermissionDenied] denegado; `permanently=true` cuando el sistema ya no
 *   volverá a mostrar el diálogo («no volver a preguntar») → ajustes.
 * - [Empty] permiso concedido pero el dispositivo no tiene canciones locales.
 * - [Success] biblioteca real cargada; `tracks` son las canciones visibles
 *   (filtradas por `query`) junto a los recuentos totales.
 * - [Error] fallo real de lectura de MediaStore.
 */
sealed interface LibraryUiState {

    data object Loading : LibraryUiState

    data object PermissionRequired : LibraryUiState

    data class PermissionDenied(val permanently: Boolean) : LibraryUiState

    data object Empty : LibraryUiState

    data class Success(
        /** Canciones visibles (todas si `query` está vacío). */
        val tracks: List<Track>,
        /** Recuento total de canciones de la biblioteca. */
        val totalTracks: Int,
        val albumCount: Int,
        val artistCount: Int,
        /** Consulta de búsqueda vigente (vacía = sin filtro). */
        val query: String,
    ) : LibraryUiState

    data class Error(val message: String) : LibraryUiState
}

/**
 * Recuentos de la cuadrícula de categorías (valores reales o marcadores de
 * «no implementado», según la categoría).
 */
data class LibraryCategoryCounts(
    val songs: Int,
    val albums: Int,
    val artists: Int,
)
