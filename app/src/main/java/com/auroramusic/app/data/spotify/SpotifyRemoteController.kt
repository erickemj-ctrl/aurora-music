package com.auroramusic.app.data.spotify

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import android.util.Log
import com.auroramusic.app.domain.library.Track
import com.auroramusic.app.player.PlaybackState
import com.auroramusic.app.player.PlaybackUiState
import com.auroramusic.app.player.PlayerManager
import com.auroramusic.app.player.QueueEntry
import com.auroramusic.app.player.RepeatMode
import com.spotify.android.appremote.api.ConnectionParams
import com.spotify.android.appremote.api.Connector
import com.spotify.android.appremote.api.PlayerApi
import com.spotify.android.appremote.api.SpotifyAppRemote
import com.spotify.protocol.client.Subscription
import com.spotify.protocol.types.PlayerState
import dagger.hilt.android.qualifiers.ApplicationContext
import java.lang.ref.WeakReference
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Id sintético (sin artefacto local): la UI lo usa para ocultar el corazón. */
const val SPOTIFY_SYNTHETIC_TRACK_ID: Long = -1L

private const val SPOTIFY_SYNTHETIC_ENTRY_ID: Long = -1L

/** Fallo de App Remote clasificado para la UI (sin abrir nunca Spotify). */
enum class SpotifyRemoteError {
    NOT_INSTALLED,
    NOT_AUTHORIZED,
    PREMIUM_REQUIRED,
    NOT_CONNECTED,
    GENERIC,
}

/**
 * Estado de reproducción de Spotify según el último [PlayerState] real.
 * `positionMs` se interpola entre eventos (ticker) sin inventar cambios:
 * la base y el instante siempre proceden del último estado recibido.
 */
data class SpotifyPlaybackState(
    val isActive: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val artworkUrl: String? = null,
    val trackUri: String? = null,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val isPaused: Boolean = true,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
) {
    /**
     * Proyección a la forma única que consumen Mini y Full Player. Con
     * cola sintética de una entrada: el botón de cola y el corazón se
     * ocultan en modo Spotify (sin id local ni cola local que mostrar).
     */
    fun toPlaybackUiState(): PlaybackUiState {
        if (!isActive) return PlaybackUiState()
        val track = Track(
            id = SPOTIFY_SYNTHETIC_TRACK_ID,
            title = title,
            artist = artist,
            album = album,
            albumId = 0L,
            artistId = 0L,
            durationMs = durationMs,
            trackNumber = 0,
            dateAddedSeconds = 0L,
            contentUri = "",
            albumArtUri = artworkUrl,
        )
        return PlaybackUiState(
            state = if (isPaused) PlaybackState.PAUSED else PlaybackState.PLAYING,
            queue = listOf(QueueEntry(SPOTIFY_SYNTHETIC_ENTRY_ID, track)),
            currentIndex = 0,
            positionMs = positionMs,
            durationMs = durationMs,
            shuffleEnabled = shuffleEnabled,
            repeatMode = repeatMode,
        )
    }
}

/**
 * URL HTTPS de carátula desde el `raw` del `ImageUri` del protocolo.
 * El `raw` puede venir como `spotify:image:<id>` o como id pelado: se
 * conserva solo el último segmento (verificado en dispositivo: sin
 * esto la carátula no cargaba y se veía el icono de reserva).
 */
/**
 * ¿Debe la UI mostrar/gobernar Spotify? Solo cuando está activo y es el
 * último motor en sonar (verificado en dispositivo: si Spotify pausado
 * por exclusividad volviera a mostrarse al pausar lo local, el play de
 * la mini reanudaría el motor equivocado).
 */
internal fun spotifyDrivesDisplay(
    localPlaybackActive: Boolean,
    spotifyActive: Boolean,
    lastEngineSpotify: Boolean,
): Boolean = spotifyActive && lastEngineSpotify

internal fun spotifyArtworkUrl(raw: String?): String? =
    raw?.substringAfterLast(':')?.takeIf { it.isNotBlank() }
        ?.let { "https://i.scdn.co/image/$it" }

/** Protocolo App Remote: repeatMode entero 0=off, 1=track, 2=context. */
internal fun spotifyRepeatToAurora(value: Int): RepeatMode = when (value) {
    1 -> RepeatMode.ONE
    2 -> RepeatMode.ALL
    else -> RepeatMode.OFF
}

/** Inverso de [spotifyRepeatToAurora] para `PlayerApi.setRepeat`. */
internal fun auroraToSpotifyRepeat(mode: RepeatMode): Int = when (mode) {
    RepeatMode.OFF -> 0
    RepeatMode.ONE -> 1
    RepeatMode.ALL -> 2
}

/** Clasificación de errores del SDK por clase/mensaje (sin textos libres). */
internal fun mapSpotifyRemoteError(error: Throwable): SpotifyRemoteError {
    val name = error.javaClass.simpleName
    val text = "$name ${error.message.orEmpty()}"
    return when {
        name.contains("CouldNotFindSpotifyApp") ||
            text.contains("not installed", ignoreCase = true) ||
            text.contains("no such", ignoreCase = true) -> SpotifyRemoteError.NOT_INSTALLED

        name.contains("UserNotAuthorized") ||
            name.contains("AuthenticationFailed") ||
            name.contains("NotLoggedIn") -> SpotifyRemoteError.NOT_AUTHORIZED

        text.contains("premium", ignoreCase = true) ||
            text.contains("unauthorized", ignoreCase = true) -> SpotifyRemoteError.PREMIUM_REQUIRED

        name.contains("Disconnected") ||
            name.contains("ConnectionTerminated") -> SpotifyRemoteError.NOT_CONNECTED

        else -> SpotifyRemoteError.GENERIC
    }
}

/**
 * Control de reproducción de Spotify vía **App Remote oficial** (P3.7-C11).
 *
 * - Conexión perezosa: se conecta al primer comando explícito del usuario.
 *   La autorización `app-remote-control` se obtiene en el login PKCE de
 *   Aurora (`SpotifyConfig.SCOPES`); el SDK nunca abre el reproductor de
 *   Spotify y Aurora conserva el primer plano. Requiere package + SHA-1
 *   registrados en el dashboard (identidad Android de la app).
 * - La reproducción se ordena con `PlayerApi.play(uri)` (contexto de
 *   playlist o tema suelto) y el estado visible proviene **siempre** de la
 *   suscripción a `PlayerState`, nunca de supuestos.
 * - Motores independientes y exclusivos: al sonar Spotify se pausa el
 *   motor local, y si el motor local pasa a sonar se pausa Spotify.
 * - Si la conexión se pierde, el siguiente comando reconecta; los fallos
 *   se emiten por [errors] sin bloquear la UI.
 */
@Singleton
class SpotifyRemoteController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val playerManager: PlayerManager,
    private val auth: SpotifyAuthRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _state = MutableStateFlow(SpotifyPlaybackState())

    /** Estado real recibido de Spotify (último `PlayerState`). */
    val state: StateFlow<SpotifyPlaybackState> = _state.asStateFlow()

    private val _errors = MutableSharedFlow<SpotifyRemoteError>(extraBufferCapacity = 4)

    /** Errores tipados para mostrar en Aurora (la UI nunca salta a Spotify). */
    val errors: SharedFlow<SpotifyRemoteError> = _errors.asSharedFlow()

    private val _lastEngineSpotify = MutableStateFlow(false)

    /**
     * `true` si Spotify fue el último motor en sonar (fuente única de
     * prioridad para UI y Ambient, P3.7-C12): se activa con cualquier
     * `PlayerState` no pausado y se cede a lo local al sonar lo local.
     */
    val lastEngineSpotify: StateFlow<Boolean> = _lastEngineSpotify.asStateFlow()

    /**
     * Activity anfitriona para `connect`: la vista de autorización del SDK
     * se lanza desde ella; con el contexto de aplicación no llega a
     * mostrarse (la conexión quedaba en silencio sin callback).
     */
    private var hostActivityRef: WeakReference<Activity>? = null

    private var remote: SpotifyAppRemote? = null
    private var subscription: Subscription<PlayerState>? = null
    private var connecting = false
    private var pendingAction: ((SpotifyAppRemote) -> Unit)? = null

    /** Generación del intento de conexión (descarta callbacks tardíos). */
    private var connectGeneration = 0

    private var connectStartedUptimeMs = 0L

    @Volatile
    private var basePositionMs = 0L

    @Volatile
    private var baseUptimeMs = 0L

    @Volatile
    private var playbackSpeed = 1f

    private var tickerJob: Job? = null

    init {
        // Exclusividad: si la música local pasa a sonar, Spotify se pausa
        // y la prioridad de pantalla/Ambient pasa a lo local (C12).
        scope.launch {
            playerManager.uiState.collect { local ->
                if (local.isPlaybackActive) {
                    _lastEngineSpotify.value = false
                    if (_state.value.isActive && !_state.value.isPaused) {
                        pauseInternal()
                    }
                }
            }
        }
    }

    /** Registra la Activity principal para autorizar/conectar el SDK. */
    fun attachActivity(activity: Activity) {
        hostActivityRef = WeakReference(activity)
    }

    private val _queueContext = MutableStateFlow<SpotifyOpenedList?>(null)

    /**
     * Contexto de cola vigente (P3.7-C20): lista desde la que se inició la
     * reproducción en Spotify. Fuente única en el singleton para que la
     * pantalla de cola (otra entrada de navegación) lea el mismo contexto.
     */
    val queueContext: StateFlow<SpotifyOpenedList?> = _queueContext.asStateFlow()

    /** Fija el contexto de cola al reproducir desde una lista/búsqueda. */
    fun setQueueContext(list: SpotifyOpenedList?) {
        _queueContext.value = list
    }

    /** Reproduce un contexto (`spotify:playlist:…`) o un tema (`spotify:track:…`). */
    fun play(uri: String) {
        if (uri.isBlank()) return
        // Exclusividad: el motor local cede el altavoz a Spotify.
        if (playerManager.uiState.value.isPlaybackActive) {
            playerManager.togglePlayPause()
        }
        ensureConnected { appRemote ->
            appRemote.playerApi.play(uri)
                .setErrorCallback { error -> onRemoteError(error) }
        }
    }

    /**
     * Reproduce un contexto (playlist/álbum) saltando al índice dado tras
     * iniciar el contexto (`PlayerApi.skipToIndex`). Índice 0: solo play.
     */
    fun playContextAt(contextUri: String, index: Int) {
        if (playerManager.uiState.value.isPlaybackActive) {
            playerManager.togglePlayPause()
        }
        ensureConnected { appRemote ->
            val api = appRemote.playerApi
            api.play(contextUri)
                .setResultCallback {
                    if (index > 0) {
                        api.skipToIndex(contextUri, index)
                            .setErrorCallback { error -> onRemoteError(error) }
                    }
                }
                .setErrorCallback { error -> onRemoteError(error) }
        }
    }

    /** Añade un tema a continuación de la reproducción actual de Spotify. */
    fun queue(uri: String) {
        ensureConnected { appRemote ->
            appRemote.playerApi.queue(uri)
                .setErrorCallback { error -> onRemoteError(error) }
        }
    }

    /** Salta al tema [index] del contexto (o lo reproduce suelto sin contexto). */
    fun jumpTo(contextUri: String?, trackUri: String, index: Int) {
        if (contextUri != null) {
            playContextAt(contextUri, index)
        } else {
            play(trackUri)
        }
    }

    fun togglePlayPause() {
        val current = _state.value
        if (!current.isActive) return
        ensureConnected { appRemote ->
            val call = if (current.isPaused) {
                appRemote.playerApi.resume()
            } else {
                appRemote.playerApi.pause()
            }
            call.setErrorCallback { error -> onRemoteError(error) }
        }
    }

    fun next() = command { it.skipNext() }

    fun previous() = command { it.skipPrevious() }

    fun seekTo(positionMs: Long) {
        if (!_state.value.isActive) return
        basePositionMs = positionMs.coerceAtLeast(0L)
        baseUptimeMs = SystemClock.uptimeMillis()
        command { it.seekTo(positionMs) }
    }

    fun toggleShuffle() {
        val target = !_state.value.shuffleEnabled
        command { it.setShuffle(target) }
    }

    fun cycleRepeatMode() {
        val target = auroraToSpotifyRepeat(_state.value.repeatMode.next())
        command { it.setRepeat(target) }
    }

    /** Cierra la sesión remota (logout o descarte): cancela suscripción y conexión. */
    fun disconnectRemote() {
        tickerJob?.cancel()
        tickerJob = null
        subscription?.cancel()
        subscription = null
        remote?.let { appRemote ->
            runCatching { SpotifyAppRemote.disconnect(appRemote) }
        }
        remote = null
        pendingAction = null
        connectGeneration++
        connecting = false
        _queueContext.value = null
        _state.value = SpotifyPlaybackState()
    }

    private fun pauseInternal() {
        remote?.playerApi?.pause()
            ?.setErrorCallback { error -> onRemoteError(error) }
    }

    private fun command(block: (PlayerApi) -> Unit) {
        if (!_state.value.isActive && remote?.isConnected != true) return
        ensureConnected { appRemote ->
            runCatching { block(appRemote.playerApi) }
                .onFailure { error -> onRemoteError(error) }
        }
    }

    private fun ensureConnected(onReady: (SpotifyAppRemote) -> Unit) {
        val current = remote
        if (current != null && current.isConnected) {
            onReady(current)
            return
        }
        if (!SpotifyAppRemote.isSpotifyInstalled(context)) {
            Log.e(TAG, "Spotify no está instalado")
            emitError(SpotifyRemoteError.NOT_INSTALLED)
            return
        }
        pendingAction = onReady
        if (connecting) {
            val elapsed = SystemClock.uptimeMillis() - connectStartedUptimeMs
            if (elapsed <= CONNECT_TIMEOUT_MS) return
            // Sin respuesta del SDK (verificado en dispositivo: la vista
            // de autorización integrada no llega a mostrarse): se abandona
            // el intento y se reintenta con generación nueva.
            Log.e(TAG, "timeout de conexión tras ${elapsed}ms; se reintenta")
            connectGeneration++
            connecting = false
            emitError(SpotifyRemoteError.NOT_CONNECTED)
        }
        connecting = true
        connectStartedUptimeMs = SystemClock.uptimeMillis()
        val generation = ++connectGeneration
        val params = ConnectionParams.Builder(auth.effectiveClientId.value)
            .setRedirectUri(SpotifyConfig.REDIRECT_URI)
            // Autorización vía nuestro PKCE (scope `app-remote-control` en
            // SpotifyConfig.SCOPES, flujo SSO documentado por Spotify).
            // La vista integrada del SDK (showAuthView) no se muestra en
            // las versiones actuales de Spotify y dejaba connect() en
            // silencio sin callback; sin scope concedido, connect() falla
            // rápido con UserNotAuthorized y Aurora guía la reconexión.
            .showAuthView(false)
            .build()
        val connectContext = hostActivityRef?.get() ?: context.applicationContext
        Log.i(TAG, "connect() con contexto: ${connectContext.javaClass.simpleName}")
        SpotifyAppRemote.connect(
            connectContext,
            params,
            object : Connector.ConnectionListener {
                override fun onConnected(appRemote: SpotifyAppRemote) {
                    if (generation != connectGeneration) {
                        runCatching { SpotifyAppRemote.disconnect(appRemote) }
                        return
                    }
                    Log.i(TAG, "App Remote conectado")
                    remote = appRemote
                    connecting = false
                    subscribeToPlayerState(appRemote)
                    val action = pendingAction
                    pendingAction = null
                    action?.invoke(appRemote)
                }

                override fun onFailure(error: Throwable) {
                    if (generation != connectGeneration) return
                    Log.e(TAG, "onFailure: ${error.javaClass.simpleName}: ${error.message}")
                    connecting = false
                    pendingAction = null
                    emitError(mapSpotifyRemoteError(error))
                }
            },
        )
    }

    private fun subscribeToPlayerState(appRemote: SpotifyAppRemote) {
        subscription?.cancel()
        val newSubscription = appRemote.playerApi.subscribeToPlayerState()
        subscription = newSubscription
        newSubscription
            .setEventCallback { playerState -> onPlayerState(playerState) }
            .setErrorCallback { error ->
                Log.e(TAG, "suscripción PlayerState: ${error.javaClass.simpleName}: ${error.message}")
                emitError(mapSpotifyRemoteError(error))
            }
    }

    private fun onPlayerState(playerState: PlayerState) {
        val track = playerState.track
        if (track == null) {
            tickerJob?.cancel()
            tickerJob = null
            _state.value = SpotifyPlaybackState()
            return
        }
        playbackSpeed = playerState.playbackSpeed
        basePositionMs = playerState.playbackPosition
        baseUptimeMs = SystemClock.uptimeMillis()
        if (!playerState.isPaused) _lastEngineSpotify.value = true
        val artistsText = track.artists
            ?.mapNotNull { it.name?.takeIf { name -> name.isNotBlank() } }
            ?.joinToString(", ")
            ?.takeIf { it.isNotBlank() }
            ?: track.artist?.name.orEmpty()
        _state.value = SpotifyPlaybackState(
            isActive = true,
            title = track.name.orEmpty(),
            artist = artistsText,
            album = track.album?.name.orEmpty(),
            artworkUrl = spotifyArtworkUrl(track.imageUri?.raw),
            trackUri = track.uri,
            durationMs = track.duration,
            positionMs = playerState.playbackPosition,
            isPaused = playerState.isPaused,
            shuffleEnabled = playerState.playbackOptions?.isShuffling == true,
            repeatMode = spotifyRepeatToAurora(playerState.playbackOptions?.repeatMode ?: 0),
        )
        Log.i(
            TAG,
            "PlayerState: ${track.name} | paused=${playerState.isPaused} " +
                "pos=${playerState.playbackPosition} repeatRaw=${playerState.playbackOptions?.repeatMode}",
        )
        ensureTicker()
    }

    /** Interpolación local entre eventos (Spotify emite al cambiar, no por segundo). */
    private fun interpolatedPositionMs(): Long {
        val current = _state.value
        if (!current.isActive) return 0L
        if (current.isPaused) return basePositionMs.coerceAtMost(current.durationMs)
        val elapsed = (SystemClock.uptimeMillis() - baseUptimeMs).coerceAtLeast(0L)
        val advanced = basePositionMs + (elapsed * playbackSpeed.coerceAtLeast(0f)).toLong()
        return if (current.durationMs > 0L) advanced.coerceAtMost(current.durationMs) else advanced
    }

    private fun ensureTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            while (true) {
                delay(TICK_MS)
                val current = _state.value
                if (!current.isActive) continue
                val pos = interpolatedPositionMs()
                if (pos != current.positionMs) {
                    _state.value = current.copy(positionMs = pos)
                }
            }
        }
    }

    private fun onRemoteError(error: Throwable) {
        Log.e(TAG, "error remoto: ${error.javaClass.simpleName}: ${error.message}")
        emitError(mapSpotifyRemoteError(error))
        if (mapSpotifyRemoteError(error) == SpotifyRemoteError.NOT_CONNECTED) {
            // Conexión perdida: se reconecta bajo demanda en el próximo comando.
            remote = null
            subscription = null
        }
    }

    private fun emitError(error: SpotifyRemoteError) {
        scope.launch { _errors.emit(error) }
    }

    private companion object {
        const val TAG = "SpotifyRemote"
        const val TICK_MS = 500L
        const val CONNECT_TIMEOUT_MS = 15_000L
    }
}
