package com.auroramusic.app.ui.spotify

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auroramusic.app.data.spotify.SpotifyApiClient
import com.auroramusic.app.data.spotify.SpotifyApiException
import com.auroramusic.app.data.spotify.SpotifyAuthRepository
import com.auroramusic.app.data.spotify.SpotifyMatcher
import com.auroramusic.app.data.spotify.SpotifyOpenedList
import com.auroramusic.app.data.spotify.SpotifyAlbum
import com.auroramusic.app.data.spotify.SpotifyArtist
import com.auroramusic.app.data.spotify.SpotifyPlaylist
import com.auroramusic.app.data.spotify.SpotifyRemoteController
import com.auroramusic.app.data.spotify.SpotifySearchResults
import com.auroramusic.app.data.spotify.SpotifyRemoteError
import com.auroramusic.app.data.spotify.SpotifyTrackItem
import com.auroramusic.app.domain.library.LibrarySortDirection
import com.auroramusic.app.domain.library.LibrarySortMode
import com.auroramusic.app.domain.library.LocalMusicRepository
import com.auroramusic.app.domain.library.Track
import com.auroramusic.app.player.PlayerManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Mensaje transitorio para la UI (la pantalla lo mapea a recurso). */
enum class SpotifyMessage {
    /** La app oficial de Spotify no está instalada en el teléfono. */
    NOT_INSTALLED,

    /** App Remote sin conexión/autorización: conectar e iniciar sesión en Spotify. */
    REMOTE_NOT_CONNECTED,

    /** La cuenta no puede reproducir aquí (Premium requerido / 403 de la API). */
    PREMIUM_REQUIRED,

    /** Error genérico de red/API. */
    GENERIC_ERROR,

    /**
     * La lista no es accesible (403 al leer sus temas): en modo desarrollo
     * Spotify solo permite leer playlists propias.
     */
    PLAYLIST_UNAVAILABLE,

    /** La cuenta no está en la allowlist de modo desarrollo de esta app (403). */
    ACCOUNT_NOT_REGISTERED,

    // ── P3.7-C28: gestión de playlists ──────────────────────────────────────

    /** Playlist creada y tema añadido con éxito. */
    PLAYLIST_CREATED,

    /** Tema añadido a playlist existente con éxito. */
    PLAYLIST_ADDED,

    /** Error al crear playlist o añadir tema. */
    PLAYLIST_ERROR,
}

/** Acción pendiente de playlist: el tema a añadir y su destino. */
data class SpotifyPlaylistAction(
    val item: SpotifyTrackItem,
)

/** Categoría visible en el índice de Spotify (P3.7-C13). */
enum class SpotifyCategory {
    PLAYLISTS,
    ALBUMS,
    ARTISTS,
}

/**
 * Estado de la pantalla «Tu biblioteca de Spotify» (P3.7-C10).
 *
 * - Sesión: delega en [SpotifyAuthRepository] (PKCE + tokens cifrados).
 * - Catálogo: playlists/guardadas de la Web API (metadatos; el audio de
 *   Spotify **no** se reproduce en Aurora).
 * - Emparejamiento: cada tema se cruza con el catálogo local
 *   ([LocalMusicRepository], MediaStore + carpetas extra) para saber si
 *   puede sonar **en Aurora** desde el archivo local.
 * - Control remoto: **App Remote** (`SpotifyRemoteController`) ordena a
 *   la app oficial de Spotify que suene en segundo plano; Aurora conserva
 *   el primer plano y refleja el estado real (`PlayerState`).
 */
@HiltViewModel
class SpotifyViewModel @Inject constructor(
    private val auth: SpotifyAuthRepository,
    private val api: SpotifyApiClient,
    private val catalog: LocalMusicRepository,
    private val playerManager: PlayerManager,
    private val remoteController: SpotifyRemoteController,
) : ViewModel() {

    init {
        // Errores de App Remote → mensajes en Aurora (nunca saltar a Spotify).
        viewModelScope.launch {
            remoteController.errors.collect { error ->
                _message.value = when (error) {
                    SpotifyRemoteError.NOT_INSTALLED -> SpotifyMessage.NOT_INSTALLED
                    SpotifyRemoteError.NOT_AUTHORIZED,
                    SpotifyRemoteError.NOT_CONNECTED -> SpotifyMessage.REMOTE_NOT_CONNECTED
                    SpotifyRemoteError.PREMIUM_REQUIRED -> SpotifyMessage.PREMIUM_REQUIRED
                    SpotifyRemoteError.GENERIC -> SpotifyMessage.GENERIC_ERROR
                }
                if (error == SpotifyRemoteError.GENERIC) {
                    _errorDetail.value = "SpotifyRemote"
                }
            }
        }
    }

    /** Sesión conectada (null = desconectado). */
    val session = auth.session

    /** `true` si hay Client ID efectivo (el del usuario o el incluido). */
    val isConfigured: StateFlow<Boolean> = auth.effectiveClientId
        .map { it.isNotBlank() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    /** Client ID propio guardado ("" = el incluido en la app). */
    val clientIdOverride: StateFlow<String> = auth.clientIdOverride

    /**
     * Guarda el Client ID propio (BYO). Si cambia habiendo sesión, los
     * tokens del Client ID anterior ya no sirven: se desconecta para
     * reconectar con la app nueva (el usuario lo ve en la propia tarjeta).
     */
    fun setClientIdOverride(value: String) {
        viewModelScope.launch {
            val trimmed = value.trim()
            val changed = trimmed != auth.clientIdOverride.value
            auth.setClientIdOverride(trimmed)
            if (changed && auth.session.value != null) {
                disconnect()
            }
        }
    }

    private val _playlists = MutableStateFlow<List<SpotifyPlaylist>>(emptyList())

    /** Playlists del usuario (vacía hasta cargar). */
    val playlists: StateFlow<List<SpotifyPlaylist>> = _playlists.asStateFlow()

    private val _category = MutableStateFlow(SpotifyCategory.PLAYLISTS)

    /** Categoría del índice (tarjetas Canciones/Álbumes/Artistas/Playlists). */
    val category: StateFlow<SpotifyCategory> = _category.asStateFlow()

    private val _albums = MutableStateFlow<List<SpotifyAlbum>>(emptyList())

    /** Álbumes guardados (vacía hasta cargar la categoría Álbumes). */
    val albums: StateFlow<List<SpotifyAlbum>> = _albums.asStateFlow()

    private val _artists = MutableStateFlow<List<SpotifyArtist>>(emptyList())

    /** Artistas seguidos (vacía hasta cargar la categoría Artistas). */
    val artists: StateFlow<List<SpotifyArtist>> = _artists.asStateFlow()

    private val _artistAlbumsTitle = MutableStateFlow<String?>(null)

    /** Nombre del artista cuyos álbumes se muestran, o null en la lista de artistas. */
    val artistAlbumsTitle: StateFlow<String?> = _artistAlbumsTitle.asStateFlow()

    private val _artistAlbums = MutableStateFlow<List<SpotifyAlbum>>(emptyList())

    /** Álbumes del artista abierto (ver [artistAlbumsTitle]). */
    val artistAlbums: StateFlow<List<SpotifyAlbum>> = _artistAlbums.asStateFlow()

    private val _searchResults = MutableStateFlow<SpotifySearchResults?>(null)

    /** Resultados de búsqueda vigentes (null = sin búsqueda activa). */
    val searchResults: StateFlow<SpotifySearchResults?> = _searchResults.asStateFlow()

    private val _loading = MutableStateFlow(false)

    /** Carga en curso (listas o detalle). */
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _opened = MutableStateFlow<SpotifyOpenedList?>(null)

    /** Lista abierta en detalle, o null si se está en el índice de playlists. */
    val opened: StateFlow<SpotifyOpenedList?> = _opened.asStateFlow()

    private val _message = MutableStateFlow<SpotifyMessage?>(null)

    /** Mensaje transitorio (error de red/dispositivo o confirmación remota). */
    val message: StateFlow<SpotifyMessage?> = _message.asStateFlow()

    private val _httpStatus = MutableStateFlow<Int?>(null)

    /** Último status HTTP de la API (diagnóstico visible cuando es genérico). */
    val httpStatus: StateFlow<Int?> = _httpStatus.asStateFlow()

    private val _errorDetail = MutableStateFlow<String?>(null)

    /** Detalle de fallo sin respuesta HTTP (transporte/token), para diagnóstico. */
    val errorDetail: StateFlow<String?> = _errorDetail.asStateFlow()

    /** Último catálogo local cargado para emparejar y reproducir en Aurora. */
    private var catalogTracks: List<Track> = emptyList()

    /** URL de autorización para abrir en el navegador del sistema (o null sin configurar). */
    suspend fun createLoginUrl(): String? = auth.createLoginUrl()

    /** Desconecta la sesión y limpia el estado de esta pantalla. */
    fun disconnect() {
        viewModelScope.launch {
            remoteController.disconnectRemote()
            auth.disconnect()
            _playlists.value = emptyList()
            _albums.value = emptyList()
            _artists.value = emptyList()
            _artistAlbums.value = emptyList()
            _artistAlbumsTitle.value = null
            _searchResults.value = null
            _category.value = SpotifyCategory.PLAYLISTS
            _opened.value = null
            _message.value = null
        }
    }

    /** Carga las playlists del usuario conectado. */
    fun loadPlaylists() {
        if (_loading.value) return
        viewModelScope.launch {
            _httpStatus.value = null
            _errorDetail.value = null
            _loading.value = true
            try {
                _playlists.value = api.fetchPlaylists()
            } catch (error: Exception) {
                _message.value = error.toUserMessage()
            } finally {
                _loading.value = false
            }
        }
    }

    /** Cambia la categoría del índice y carga su contenido si falta. */
    fun selectCategory(category: SpotifyCategory) {
        _category.value = category
        _artistAlbumsTitle.value = null
        _artistAlbums.value = emptyList()
        when (category) {
            SpotifyCategory.PLAYLISTS -> loadPlaylists()
            SpotifyCategory.ALBUMS -> if (_albums.value.isEmpty()) loadSavedAlbums()
            SpotifyCategory.ARTISTS -> if (_artists.value.isEmpty()) loadFollowingArtists()
        }
    }

    /** Carga los álbumes guardados del usuario. */
    fun loadSavedAlbums() {
        if (_loading.value) return
        viewModelScope.launch {
            _httpStatus.value = null
            _errorDetail.value = null
            _loading.value = true
            try {
                _albums.value = api.fetchSavedAlbums()
            } catch (error: Exception) {
                _message.value = error.toUserMessage()
            } finally {
                _loading.value = false
            }
        }
    }

    /** Carga los artistas seguidos del usuario. */
    fun loadFollowingArtists() {
        if (_loading.value) return
        viewModelScope.launch {
            _httpStatus.value = null
            _errorDetail.value = null
            _loading.value = true
            try {
                _artists.value = api.fetchFollowingArtists()
            } catch (error: Exception) {
                _message.value = error.toUserMessage()
            } finally {
                _loading.value = false
            }
        }
    }

    /** Abre los álbumes de un artista (su detalle; top-tracks está retirado). */
    fun openArtistAlbums(artist: SpotifyArtist) {
        if (_loading.value) return
        viewModelScope.launch {
            _httpStatus.value = null
            _errorDetail.value = null
            _loading.value = true
            try {
                val albums = api.fetchArtistAlbums(artist.id)
                _artistAlbumsTitle.value = artist.name
                _artistAlbums.value = albums
            } catch (error: Exception) {
                _message.value = error.toUserMessage()
            } finally {
                _loading.value = false
            }
        }
    }

    /** Vuelve de los álbumes de un artista a la lista de artistas. */
    fun closeArtistAlbums() {
        _artistAlbumsTitle.value = null
        _artistAlbums.value = emptyList()
    }

    /** Abre un álbum: descarga sus temas y los empareja con lo local. */
    fun openAlbum(album: SpotifyAlbum) {
        loadTracks(
            title = album.name,
            contextUri = "spotify:album:${album.id}",
        ) { api.fetchAlbumTracks(album.id) }
    }

    /** Busca en el catálogo (título/artista/álbum); vacía limpia resultados. */
    fun loadSearch(query: String) {
        if (query.isBlank()) {
            _searchResults.value = null
            return
        }
        viewModelScope.launch {
            _httpStatus.value = null
            _errorDetail.value = null
            try {
                val results = api.searchCatalog(query)
                _searchResults.value = results
            } catch (error: Exception) {
                _searchResults.value = SpotifySearchResults()
                _message.value = error.toUserMessage()
            }
        }
    }

    /** Abre una playlist: descarga sus temas y los empareja con lo local. */
    fun openPlaylist(playlist: SpotifyPlaylist) {
        loadTracks(
            title = playlist.name,
            contextUri = "spotify:playlist:${playlist.id}",
        ) { api.fetchPlaylistTracks(playlist.id) }
    }

    /** Abre las canciones guardadas del usuario y las empareja con lo local. */
    fun openSavedTracks(title: String) {
        loadTracks(title = title, contextUri = null) { api.fetchSavedTracks() }
    }

    /** Vuelve al índice de playlists. */
    fun closeOpened() {
        _opened.value = null
    }

    /** Reproduce en Aurora la pista local emparejada con ese tema de Spotify. */
    fun playLocal(spotifyTrackId: String) {
        val localId = _opened.value?.matchedLocalIds?.get(spotifyTrackId) ?: return
        val index = catalogTracks.indexOfFirst { it.id == localId }
        if (index >= 0) {
            playerManager.playQueue(catalogTracks, index)
        }
    }

    /**
     * Reproduce esa lista entera vía App Remote (contexto). Sin mensaje de
     * éxito supuesto: el estado visible llega por `PlayerState`; los
     * fallos llegan por [SpotifyRemoteController.errors].
     */
    fun playRemotePlaylist(contextUri: String) {
        _opened.value?.let { remoteController.setQueueContext(it) }
        remoteController.play(contextUri)
    }

    /**
     * Reproduce ese tema vía App Remote (sin salir de Aurora). Desde una
     * lista abierta con contexto y en posición >0, reproduce el contexto
     * y salta a ese índice (siguiente/anterior y cola coherentes); desde
     * búsqueda, fija la cola en los resultados y suena el tema suelto.
     */
    fun playRemoteTrack(item: SpotifyTrackItem) {
        val openedList = _opened.value
        val openedIndex = openedList?.items?.indexOfFirst { it.id == item.id } ?: -1
        if (openedList != null && openedIndex >= 0) {
            remoteController.setQueueContext(openedList)
            val contextUri = openedList.contextUri
            if (contextUri != null) {
                remoteController.playContextAt(contextUri, openedIndex)
            } else {
                remoteController.play(item.uri)
            }
        } else {
            val results = _searchResults.value?.tracks
            if (results != null && results.any { it.id == item.id }) {
                remoteController.setQueueContext(
                    SpotifyOpenedList(
                        title = "",
                        contextUri = null,
                        items = results,
                        matchedLocalIds = emptyMap(),
                    ),
                )
            }
            remoteController.play(item.uri)
        }
    }

    /** Contexto de cola vigente (pantalla de cola de Spotify). */
    val queueContext: StateFlow<SpotifyOpenedList?> = remoteController.queueContext

    /** Estado en vivo de Spotify (resaltado del tema actual en la cola). */
    val remoteState: StateFlow<com.auroramusic.app.data.spotify.SpotifyPlaybackState> =
        remoteController.state

    /** Salta al tema [index] del contexto de cola vigente. */
    fun jumpToQueueIndex(index: Int) {
        val context = remoteController.queueContext.value ?: return
        val item = context.items.getOrNull(index) ?: return
        remoteController.jumpTo(context.contextUri, item.uri, index)
    }

    /** Añade el tema a continuación de lo que suena en Spotify. */
    fun addNextToQueue(item: SpotifyTrackItem) {
        remoteController.queue(item.uri)
    }

    // ── P3.7-C28: gestión de playlists de Spotify ──────────────────────────

    /** Estado del diálogo de playlist (crear/añadir). */
    private val _playlistAction = MutableStateFlow<SpotifyPlaylistAction?>(null)
    val playlistAction: StateFlow<SpotifyPlaylistAction?> = _playlistAction.asStateFlow()

    /** Abre el diálogo para añadir [item] a una playlist existente o nueva. */
    fun openPlaylistDialog(item: SpotifyTrackItem) {
        _playlistAction.value = SpotifyPlaylistAction(item = item)
    }

    /** Cierra el diálogo de playlist. */
    fun closePlaylistDialog() {
        _playlistAction.value = null
    }

    /**
     * Crea una playlist nueva y añade [item] a ella.
     * Recarga las playlists al terminar para reflejar la nueva.
     */
    fun createPlaylistAndAdd(name: String, item: SpotifyTrackItem) {
        viewModelScope.launch {
            try {
                val playlist = api.createPlaylist(name)
                api.addTracksToPlaylist(playlist.id, listOf(item.uri))
                _playlists.value = api.fetchPlaylists()
                _message.value = SpotifyMessage.PLAYLIST_CREATED
            } catch (error: Exception) {
                Log.e("SpotifyVM", "createPlaylistAndAdd: ${error.message}")
                _message.value = SpotifyMessage.PLAYLIST_ERROR
            }
            _playlistAction.value = null
        }
    }

    /** Añade [item] a la playlist [playlistId] existente. */
    fun addToPlaylist(playlistId: String, item: SpotifyTrackItem) {
        viewModelScope.launch {
            try {
                api.addTracksToPlaylist(playlistId, listOf(item.uri))
                _message.value = SpotifyMessage.PLAYLIST_ADDED
            } catch (error: Exception) {
                Log.e("SpotifyVM", "addToPlaylist: ${error.message}")
                _message.value = SpotifyMessage.PLAYLIST_ERROR
            }
            _playlistAction.value = null
        }
    }

    /** Consume el mensaje transitorio tras mostrarlo. */
    fun consumeMessage() {
        _message.value = null
        _httpStatus.value = null
        _errorDetail.value = null
    }

    private fun loadTracks(
        title: String,
        contextUri: String?,
        fetch: suspend () -> List<SpotifyTrackItem>,
    ) {
        if (_loading.value) return
        viewModelScope.launch {
            _httpStatus.value = null
            _errorDetail.value = null
            _loading.value = true
            try {
                val items = fetch()
                val local = runCatching {
                    catalog.getTracks(LibrarySortMode.TITLE, LibrarySortDirection.ASC)
                }.getOrDefault(emptyList())
                catalogTracks = local
                val matched = SpotifyMatcher.match(items, local)
                    .mapValues { (_, track) -> track.id }
                _opened.value = SpotifyOpenedList(
                    title = title,
                    contextUri = contextUri,
                    items = items,
                    matchedLocalIds = matched,
                )
            } catch (error: Exception) {
                // 403 aquí = playlist no propia (modo desarrollo); no es Premium.
                // (Salvo cuenta no registrada, que clasifica toUserMessage.)
                _message.value = if (
                    error is SpotifyApiException && error.status == 403 &&
                    !error.message.orEmpty().contains("not registered", ignoreCase = true)
                ) {
                    SpotifyMessage.PLAYLIST_UNAVAILABLE
                } else {
                    error.toUserMessage()
                }
            } finally {
                _loading.value = false
            }
        }
    }

    private fun Exception.toUserMessage(): SpotifyMessage {
        if (this is SpotifyApiException) {
            // P3.7-C19: cuenta fuera de la allowlist de desarrollo (mensaje
            // claro en vez del genérico con código HTTP).
            if (message.orEmpty().contains("not registered", ignoreCase = true)) {
                _httpStatus.value = status
                _errorDetail.value = null
                return SpotifyMessage.ACCOUNT_NOT_REGISTERED
            }
            // P3.7-C10b: el status queda visible en la UI para diagnosticar
            // en el dispositivo (scopes, modo desarrollador, Premium…).
            // P3.7-C10c: status 0 = fallo de transporte/token; su mensaje
            // (la clase de la excepción) va como detalle visible.
            if (status == 0) {
                _httpStatus.value = null
                _errorDetail.value = message
            } else {
                _httpStatus.value = status
                _errorDetail.value = null
            }
            return when (status) {
                403 -> SpotifyMessage.PREMIUM_REQUIRED
                else -> SpotifyMessage.GENERIC_ERROR
            }
        }
        _httpStatus.value = null
        _errorDetail.value = "${javaClass.simpleName}: $message"
        return SpotifyMessage.GENERIC_ERROR
    }
}
