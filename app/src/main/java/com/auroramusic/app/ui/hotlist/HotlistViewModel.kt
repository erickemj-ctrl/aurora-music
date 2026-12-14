package com.auroramusic.app.ui.hotlist

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auroramusic.app.data.hotlist.HotlistRepository
import com.auroramusic.app.domain.hotlist.HotlistEntry
import com.auroramusic.app.domain.library.LocalMusicRepository
import com.auroramusic.app.domain.library.Track
import com.auroramusic.app.player.PlayerManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Entrada de Hotlist ya resuelta contra el catálogo actual (presentación).
 *
 * La identidad de la aparición es [entryId]; [track] son los metadatos
 * actuales de la canción (nunca persistidos en Hotlist).
 */
data class ResolvedHotlistEntry(
    val entryId: String,
    val track: Track,
)

/**
 * ViewModel de la Hotlist (selección personal; Etapa F).
 *
 * - Las entradas y su orden/duplicados son la verdad persistida
 *   ([HotlistRepository]); los metadatos visuales se resuelven contra una
 *   foto del catálogo local obtenida del mismo repositorio singleton que usa
 *   Biblioteca (sin segunda fuente de verdad ni de reproducción).
 * - La reconciliación con canciones desaparecidas se ejecuta **solo tras una
 *   carga satisfactoria del catálogo** (incluido un catálogo legítimamente
 *   vacío); ante error/permiso se conserva intacta la selección persistida.
 * - Añadir/eliminar/reordenar delegan en el repositorio (persistencia antes
 *   de publicar estado). Abrir Hotlist nunca inicia reproducción.
 */
@HiltViewModel
class HotlistViewModel @Inject constructor(
    private val hotlistRepository: HotlistRepository,
    private val catalogRepository: LocalMusicRepository,
    private val playerManager: PlayerManager,
) : ViewModel() {

    /** Entradas persistidas en orden manual (`null` = aún cargando). */
    val entries: StateFlow<List<HotlistEntry>?> = hotlistRepository.entries

    private val _catalogLoaded = MutableStateFlow(false)

    /** `true` cuando el catálogo pudo cargarse al menos una vez. */
    val catalogLoaded: StateFlow<Boolean> = _catalogLoaded.asStateFlow()

    private val catalogById = MutableStateFlow<Map<Long, Track>>(emptyMap())

    /** Entradas resueltas contra el catálogo actual, en orden manual. */
    val resolvedEntries: StateFlow<List<ResolvedHotlistEntry>> =
        combine(hotlistRepository.entries, catalogById) { entries, byId ->
            entries.orEmpty().mapNotNull { entry ->
                byId[entry.trackId]?.let { track -> ResolvedHotlistEntry(entry.entryId, track) }
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch { loadCatalogAndReconcile() }
        viewModelScope.launch {
            catalogRepository.observeLibraryChanges().collect {
                loadCatalogAndReconcile()
            }
        }
    }

    /** Añade una aparición nueva de la canción (sin reproducirla). */
    fun add(trackId: Long) {
        viewModelScope.launch { hotlistRepository.add(trackId) }
    }

    /** Elimina solo la aparición indicada. */
    fun remove(entryId: String) {
        viewModelScope.launch { hotlistRepository.remove(entryId) }
    }

    /** Mueve la aparición al índice indicado (validado por el repositorio). */
    fun move(entryId: String, destinationIndex: Int) {
        viewModelScope.launch { hotlistRepository.move(entryId, destinationIndex) }
    }

    /** Reproduce desde la lista resuelta de Hotlist con el flujo existente. */
    fun playFrom(index: Int) {
        val tracks = resolvedEntries.value.map { it.track }
        if (index in tracks.indices) {
            playerManager.playQueue(tracks, index)
        }
    }

    private suspend fun loadCatalogAndReconcile() {
        try {
            val tracks = catalogRepository.getTracks()
            catalogById.value = tracks.associateBy { it.id }
            _catalogLoaded.value = true
            hotlistRepository.reconcile(tracks.map { it.id }.toSet())
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            // Sin catálogo no se reconcilia: la selección persistida queda
            // intacta (nunca se borra ante errores transitorios).
        }
    }
}

/**
 * [HotlistViewModel] compartido con scope de actividad (mismo patrón que
 * Biblioteca): una única instancia para Hotlist y para las acciones de
 * añadir desde Biblioteca y sus detalles.
 */
@Composable
internal fun rememberHotlistViewModel(): HotlistViewModel {
    val activity = LocalContext.current as ComponentActivity
    return hiltViewModel(viewModelStoreOwner = activity)
}
