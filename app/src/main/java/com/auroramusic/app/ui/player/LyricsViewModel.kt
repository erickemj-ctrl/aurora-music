package com.auroramusic.app.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auroramusic.app.data.lyrics.Lyrics
import com.auroramusic.app.data.lyrics.LyricsException
import com.auroramusic.app.data.lyrics.LyricsQuery
import com.auroramusic.app.data.lyrics.LyricsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Estado de la capa de letra (P3.7-C22). La red solo ocurre en [LoadingOnline]. */
sealed interface LyricsUiState {
    /** Todavía no se ha mirado nada (p. ej. tras cambiar de pista). */
    data object Idle : LyricsUiState

    /** Comprobando `.lrc` local y caché propia (sin red). */
    data object CheckingLocal : LyricsUiState

    /** Sin letra local ni cacheada: se ofrece buscar en línea. */
    data object LocalMissing : LyricsUiState

    /** Búsqueda explícita en LRCLIB en curso. */
    data object LoadingOnline : LyricsUiState

    /** Letra lista para pintar. */
    data class Loaded(val lyrics: Lyrics) : LyricsUiState

    /** Se buscó en línea y no hay letra para esta pista. */
    data object NotFound : LyricsUiState

    /** Fallo de red/HTTP al buscar en línea. */
    data object Error : LyricsUiState
}

/**
 * Lógica de la capa de letra: primero local/caché (sin red) y, solo si el
 * usuario pulsa buscar, LRCLIB. Al cambiar de pista se cancela lo que haya
 * en vuelo y se vuelve a [LyricsUiState.Idle] hasta que la UI reabra.
 */
@HiltViewModel
class LyricsViewModel @Inject constructor(
    private val repository: LyricsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<LyricsUiState>(LyricsUiState.Idle)
    val state: StateFlow<LyricsUiState> = _state.asStateFlow()

    private var job: Job? = null
    private var currentIdentity: String? = null

    /**
     * Prepara la letra para [query]: mira local/caché sin red. Si la pista
     * no cambia, no repite trabajo (reabrir la capa no vuelve a buscar).
     */
    fun openFor(query: LyricsQuery) {
        if (query.identity == currentIdentity &&
            _state.value != LyricsUiState.Idle &&
            _state.value != LyricsUiState.LocalMissing &&
            _state.value != LyricsUiState.NotFound &&
            _state.value != LyricsUiState.Error
        ) {
            return
        }
        currentIdentity = query.identity
        job?.cancel()
        _state.value = LyricsUiState.CheckingLocal
        job = viewModelScope.launch {
            val lyrics = runCatching { repository.loadLocalOrCache(query) }.getOrNull()
            if (query.identity != currentIdentity) return@launch
            _state.value = if (lyrics != null) {
                LyricsUiState.Loaded(lyrics)
            } else {
                LyricsUiState.LocalMissing
            }
        }
    }

    /** Búsqueda explícita en LRCLIB (el botón «Buscar en línea»). */
    fun searchOnline(query: LyricsQuery) {
        currentIdentity = query.identity
        job?.cancel()
        _state.value = LyricsUiState.LoadingOnline
        job = viewModelScope.launch {
            try {
                val lyrics = repository.fetchOnline(query)
                if (query.identity != currentIdentity) return@launch
                _state.value = if (lyrics != null) {
                    LyricsUiState.Loaded(lyrics)
                } else {
                    LyricsUiState.NotFound
                }
            } catch (error: LyricsException) {
                if (query.identity != currentIdentity) return@launch
                _state.value = LyricsUiState.Error
            }
        }
    }
}
