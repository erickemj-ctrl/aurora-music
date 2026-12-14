package com.auroramusic.app.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auroramusic.app.data.library.LibraryPreferencesRepository
import com.auroramusic.app.domain.library.Album
import com.auroramusic.app.domain.library.Artist
import com.auroramusic.app.domain.library.LibraryCatalog
import com.auroramusic.app.domain.library.LibrarySortDirection
import com.auroramusic.app.domain.library.LibrarySortMode
import com.auroramusic.app.domain.library.LocalMusicRepository
import com.auroramusic.app.domain.library.Track
import com.auroramusic.app.player.PlayerManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * ViewModel de la pantalla Biblioteca (FASE 3C → FASE 4).
 *
 * - **Sin consultas en composables**: MediaStore solo se toca aquí.
 * - Un único [Job] de carga: si llega otra petición mientras carga, la
 *   anterior se cancela (sin consultas simultáneas idénticas).
 * - El permiso se **revisa antes de cada consulta** (nunca se asume).
 * - Reacciona a cambios de permiso (concesión, denegación, vuelta de Ajustes)
 *   y a cambios del contenido multimedia (ContentObserver).
 * - La búsqueda filtra en memoria la lista ya recuperada (sin red, sin
 *   consultas nuevas).
 * - FASE 4: [onTrackSelected] envía la lista VISIBLE como cola al
 *   [PlayerManager] (el reproductor nunca consulta MediaStore).
 */
@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val repository: LocalMusicRepository,
    private val playerManager: PlayerManager,
    private val libraryPreferences: LibraryPreferencesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<LibraryUiState>(LibraryUiState.Loading)
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    /** Canciones completas en memoria (base de la búsqueda). */
    private var allTracks: List<Track> = emptyList()

    /** Álbumes agrupados (FASE 7E), derivados de [allTracks] sin consultas nuevas. */
    private val _albums = MutableStateFlow<List<Album>>(emptyList())
    val albums: StateFlow<List<Album>> = _albums.asStateFlow()

    /** Artistas agrupados (FASE 7E), derivados de [allTracks]. */
    private val _artists = MutableStateFlow<List<Artist>>(emptyList())
    val artists: StateFlow<List<Artist>> = _artists.asStateFlow()

    /** Álbum seleccionado para el detalle (sin argumentos de ruta codificados). */
    private val _selectedAlbum = MutableStateFlow<Album?>(null)
    val selectedAlbum: StateFlow<Album?> = _selectedAlbum.asStateFlow()

    /** Artista seleccionado para el detalle. */
    private val _selectedArtist = MutableStateFlow<Artist?>(null)
    val selectedArtist: StateFlow<Artist?> = _selectedArtist.asStateFlow()

    /**
     * Consulta de la pantalla Buscar (Etapa B): **independiente** de la de
     * Biblioteca ([query]). Vive en este ViewModel de actividad para
     * conservarse al cambiar de destino sin duplicar la carga del catálogo.
     */
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    /** Resultados de Buscar, derivados en memoria de [allTracks]. */
    private val _searchResults = MutableStateFlow<List<Track>>(emptyList())
    val searchResults: StateFlow<List<Track>> = _searchResults.asStateFlow()

    /** Consulta vigente de Biblioteca (sobrevive a recargas de la biblioteca). */
    private var query: String = ""

    /** Criterio de ordenación vigente (FASE 6-2.3.4, preferencia persistida). */
    private var sortMode: LibrarySortMode = LibrarySortMode.DEFAULT

    /** Dirección de ordenación vigente (preferencia persistida). */
    private var sortDirection: LibrarySortDirection = LibrarySortDirection.DEFAULT

    /** Único trabajo de carga en vuelo. */
    private var loadJob: Job? = null

    /** Permiso que corresponde solicitar en esta versión de Android. */
    val readPermission: String = repository.requiredReadPermission()

    init {
        // Primer acceso a Biblioteca: se COMPRUEBA el permiso (no se solicita).
        refresh()
        observeLibraryChanges()
        observeSortPreferences()
        observeExtraFolders()
    }

    // ── Permisos ────────────────────────────────────────────────────────────

    /**
     * Resultado del diálogo de permiso (Activity Result API).
     *
     * @param granted concedido.
     * @param permanentlyDenied `true` cuando el sistema no volverá a preguntar
     *   («no volver a preguntar» o denegación previa): entonces solo caben
     *   los ajustes de la aplicación.
     */
    fun onPermissionResult(granted: Boolean, permanentlyDenied: Boolean) {
        if (granted) {
            refresh()
        } else {
            _uiState.value = LibraryUiState.PermissionDenied(permanently = permanentlyDenied)
        }
    }

    /**
     * Revisado al reanudar la pantalla (p. ej. vuelta desde Ajustes): si el
     * permiso cambió, la biblioteca se recarga o el estado se corrige.
     */
    fun onScreenResumed() {
        when (val state = _uiState.value) {
            is LibraryUiState.PermissionDenied -> if (repository.hasReadPermission()) refresh()
            is LibraryUiState.Success, is LibraryUiState.Empty -> {
                if (!repository.hasReadPermission()) {
                    _uiState.value = LibraryUiState.PermissionRequired
                }
            }
            else -> Unit
        }
    }

    /** Botón «solicitar acceso»: dispara la consulta de permisos en la UI. */
    fun onRequestPermission() {
        _uiState.value = LibraryUiState.PermissionRequired
    }

    /** Reintento explícito (botón «Reintentar» o «Comprobar de nuevo»). */
    fun retry() = refresh()

    // ── Carga ───────────────────────────────────────────────────────────────

    /** Carga (o recarga) la biblioteca respetando el estado actual. */
    fun refresh() {
        if (!repository.hasReadPermission()) {
            _uiState.value = when (_uiState.value) {
                is LibraryUiState.PermissionDenied -> _uiState.value
                is LibraryUiState.Error -> _uiState.value
                else -> LibraryUiState.PermissionRequired
            }
            return
        }

        // Solo se muestra «cargando» si aún no hay datos que mostrar.
        if (_uiState.value !is LibraryUiState.Success) {
            _uiState.value = LibraryUiState.Loading
        }

        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            try {
                // El repositorio vuelve a verificar el permiso antes de consultar.
                val tracks = repository.getTracks(sortMode, sortDirection)
                allTracks = tracks
                if (tracks.isEmpty()) {
                    _uiState.value = LibraryUiState.Empty
                } else {
                    applyQuery(query)
                }
            } catch (cancellation: CancellationException) {
                throw cancellation // la cancelación nunca se enmascara
            } catch (security: SecurityException) {
                _uiState.value = LibraryUiState.PermissionDenied(permanently = false)
            } catch (error: IllegalStateException) {
                _uiState.value = LibraryUiState.Error(error.message ?: ERROR_FALLBACK)
            } catch (error: RuntimeException) {
                _uiState.value = LibraryUiState.Error(error.message ?: ERROR_FALLBACK)
            }
        }
    }

    // ── Búsqueda ────────────────────────────────────────────────────────────

    /** Filtra en memoria (sin consultas nuevas ni red). */
    fun onQueryChange(newQuery: String) {
        query = newQuery
        if (_uiState.value is LibraryUiState.Success) {
            applyQuery(newQuery)
        }
    }

    /**
     * Cambia la consulta de Buscar (Etapa B) sin tocar la de Biblioteca:
     * recalcula los resultados en memoria sobre [allTracks] ya cargadas.
     * Escribir nunca inicia reproducción por sí solo.
     */
    fun onSearchQueryChange(newQuery: String) {
        _searchQuery.value = newQuery
        _searchResults.value = computeSearchResults()
    }

    /** Resultados de Buscar con el criterio de ordenación vigente. */
    private fun computeSearchResults(): List<Track> =
        LibraryCatalog.sortTracks(
            LibraryCatalog.search(allTracks, _searchQuery.value),
            sortMode,
            sortDirection,
        )

    // ── Reproducción (FASE 4) ───────────────────────────────────────────────

    /**
     * Pulsar una fila de la lista visible: esa lista EXACTA se envía como
     * cola al [PlayerManager] y se reproduce desde [index]. Si el estado
     * no es `Success` o el índice no corresponde, no hace nada (sin
     * excepciones hacia la UI).
     */
    fun onTrackSelected(index: Int) {
        val visible = (_uiState.value as? LibraryUiState.Success)?.tracks ?: return
        if (index !in visible.indices) return
        playerManager.playQueue(visible, index)
    }

    // ── Categorías (FASE 7E): álbumes y artistas ────────────────────────────

    /** Selección de álbum para la pantalla de detalle. */
    fun selectAlbum(album: Album) {
        _selectedAlbum.value = album
    }

    /** Selección de artista para la pantalla de detalle. */
    fun selectArtist(artist: Artist) {
        _selectedArtist.value = artist
    }

    /**
     * Canciones de un álbum. Reproduce la MISMA clave de agrupación que
     * [LibraryCatalog.groupAlbums]: por `albumId` si existe (`> 0`) y por
     * nombre si no. Filtra [allTracks] en memoria (sin consultas nuevas).
     */
    fun tracksForAlbum(album: Album): List<Track> = allTracks.filter { track ->
        if (album.id > 0L) track.albumId == album.id else track.album == album.name
    }

    /** Canciones de un artista (misma clave que [LibraryCatalog.groupArtists]). */
    fun tracksForArtist(artist: Artist): List<Track> = allTracks.filter { track ->
        if (artist.id > 0L) track.artistId == artist.id else track.artist == artist.name
    }

    /**
     * Reproduce una lista concreta desde un índice, usando el flujo existente
     * [PlayerManager.playQueue] (mismo camino que [onTrackSelected]).
     */
    fun playFrom(tracks: List<Track>, index: Int) {
        if (index in tracks.indices) playerManager.playQueue(tracks, index)
    }

    private fun applyQuery(currentQuery: String) {
        val filtered = LibraryCatalog.search(allTracks, currentQuery)
        // Orden final SIEMPRE por el criterio vigente (también con búsqueda
        // activa): la búsqueda filtra, no restablece la ordenación.
        val visible = LibraryCatalog.sortTracks(filtered, sortMode, sortDirection)
        // Álbumes y artistas se derivan de TODAS las canciones (no del filtro
        // de búsqueda): una única agrupación reutilizada para recuentos y listas.
        val albums = LibraryCatalog.groupAlbums(allTracks)
        val artists = LibraryCatalog.groupArtists(allTracks)
        _albums.value = albums
        _artists.value = artists
        // Los resultados de Buscar se derivan del catálogo completo ya cargado
        // (una única fuente), con su propia consulta independiente.
        _searchResults.value = computeSearchResults()
        _uiState.value = LibraryUiState.Success(
            tracks = visible,
            totalTracks = allTracks.size,
            albumCount = albums.size,
            artistCount = artists.size,
            query = currentQuery,
        )
    }

    // ── Preferencias de ordenación (FASE 6-2.3.4) ────────────────────────────

    /**
     * Observa las preferencias persistidas: un cambio solo **reordena** la
     * lista visible (sin recargar MediaStore). La búsqueda vigente se
     * conserva y la cola de reproducción activa no se toca (la copia ya
     * está en `PlayerManager`).
     */
    private fun observeSortPreferences() {
        viewModelScope.launch {
            libraryPreferences.sortMode.collect { mode ->
                if (mode != sortMode) {
                    sortMode = mode
                    reorderVisible()
                }
            }
        }
        viewModelScope.launch {
            libraryPreferences.sortDirection.collect { direction ->
                if (direction != sortDirection) {
                    sortDirection = direction
                    reorderVisible()
                }
            }
        }
    }

    /**
     * P3.7-C7: al activar/quitar carpetas adicionales se recarga el catálogo
     * (el escaneo SAF corre dentro de `getTracks` en IO). Sin cambios de
     * búsqueda; si no hay permiso multimedia, `refresh` muestra el estado
     * de permiso habitual.
     */
    private fun observeExtraFolders() {
        viewModelScope.launch {
            combine(
                libraryPreferences.extraFoldersEnabled,
                libraryPreferences.extraFolderUris,
            ) { enabled, uris -> enabled to uris }
                .distinctUntilChanged()
                .collect { refresh() }
        }
    }

    /** Reordena lo visible sin consultas ni cambios de búsqueda. */
    private fun reorderVisible() {
        if (_uiState.value is LibraryUiState.Success) {
            applyQuery(query)
        }
    }

    // ── Actualización de la biblioteca ──────────────────────────────────────

    /**
     * ContentObserver del repositorio: cuando el contenido multimedia cambia
     * se recarga una sola vez (el flujo llega ya conflateado, así que las
     * ráfagas no producen recargas continuas).
     */
    private fun observeLibraryChanges() {
        viewModelScope.launch {
            repository.observeLibraryChanges().collect {
                if (repository.hasReadPermission() &&
                    _uiState.value is LibraryUiState.Success
                ) {
                    refresh()
                }
            }
        }
    }

    companion object {
        const val ERROR_FALLBACK = "No se pudo leer la biblioteca local"

        /** P3.7-C29: consulta pendiente para Buscar (se limpia al consumirla). */
        var pendingSearchQuery: String = ""
    }
}
