package com.auroramusic.app.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auroramusic.app.data.theme.ThemePreferencesRepository
import com.auroramusic.app.domain.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch

/**
 * ViewModel raíz de AURORA MUSIC (FASE 3B → P2.6).
 *
 * Responsabilidad: publicar la apariencia de la app y persistir las dos
 * preferencias independientes, con una única fuente de verdad
 * (el [StateFlow] del repositorio):
 *
 * - [themeMode]: modo de apariencia **derivado** de
 *   [ThemePreferencesRepository.ambientEnabled]
 *   (`true` → AMBIENT, `false` → FLAT). Sin emisión hasta que DataStore
 *   entrega el primer valor (la UI no pinta modo alguno antes: sin
 *   flash del modo contrario al arrancar). Nadie escribe este flujo a
 *   mano: no hay copia optimista ni segundo escritor.
 * - [storedThemeMode]: tema histórico almacenado de los widgets
 *   (flujo crudo del repositorio), solo para alimentar el selector de
 *   widgets en Ajustes. No determina la apariencia de la app.
 *
 * Los setters solo solicitan la escritura al repositorio (con guardas
 * de entrada); el estado visible se actualiza al emitir DataStore.
 */
/**
 * Solicitud de apertura del Full Player originada en un widget (P3.6-C3).
 * Un único registro (id + estado) persistido en el [SavedStateHandle]:
 * sobrevive rotación y muerte de proceso con estado guardado; el consumo
 * es idempotente (ver `AuroraApp`), nunca «exactamente una vez».
 */
data class OpenPlayerRequest(
    val id: String,
    val status: OpenPlayerRequestStatus,
)

enum class OpenPlayerRequestStatus {
    /** Recibida, aún sin procesar por la navegación. */
    PENDING,

    /** Navegada (o pop a PLAYER existente) y cerrada tras ejecutar la acción. */
    CONSUMED,

    /** Cerrada sin navegar: no había cola activa. */
    DISMISSED_NO_QUEUE,

    /** Cerrada sin navegar: PLAYER ya era el destino actual. */
    SATISFIED_ALREADY_OPEN,
}

/** Acción decidida para una solicitud de apertura (lógica pura, testeable en JVM). */
enum class OpenPlayerAction {
    /** NavHost aún no listo (sin ruta superior): no consumir, reintentar al cambiar la ruta. */
    WAIT,

    /** Sin cola: cerrar sin navegar. */
    DISMISS_NO_QUEUE,

    /** PLAYER ya es el destino actual: satisfacer sin navegar. */
    SATISFIED,

    /** PLAYER está en el back stack (no en el tope): regresar a esa entrada. */
    POP_TO_PLAYER,

    /** PLAYER ausente con cola disponible: navegar normalmente. */
    NAVIGATE_TO_PLAYER,
}

/**
 * P3.6-C3-G: decisión de consumo de una solicitud OPEN_PLAYER a partir del
 * estado del back stack. `topRoute` es la ruta de la entrada superior real
 * (de `currentBackStack`, no solo del estado de Compose) y `backStackRoutes`
 * las rutas de todas las entradas. La búsqueda es por destino/ruta, nunca
 * por `entry.id` (el `Int` de `popBackStack(Int, …)` es un *destinationId*,
 * no el id de entrada: pasar el id de entrada hacía fallar el pop en silencio).
 */
internal fun resolveOpenPlayerAction(
    topRoute: String?,
    hasQueue: Boolean,
    backStackRoutes: List<String>,
    playerRoute: String,
): OpenPlayerAction {
    if (topRoute == null) return OpenPlayerAction.WAIT
    if (!hasQueue) return OpenPlayerAction.DISMISS_NO_QUEUE
    if (topRoute == playerRoute) return OpenPlayerAction.SATISFIED
    return if (backStackRoutes.contains(playerRoute)) {
        OpenPlayerAction.POP_TO_PLAYER
    } else {
        OpenPlayerAction.NAVIGATE_TO_PLAYER
    }
}

@HiltViewModel
class AuroraAppViewModel @Inject constructor(
    private val themePreferences: ThemePreferencesRepository,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {

    // ── P3.6-C3: solicitud de apertura desde widget (único registro) ──
    private val openPlayerKey = "open_player_request_v1"
    private val _openPlayerRequest =
        MutableStateFlow(readOpenPlayerRequest(savedStateHandle[openPlayerKey]))
    val openPlayerRequest: StateFlow<OpenPlayerRequest?> = _openPlayerRequest.asStateFlow()

    /**
     * Registra una solicitud nueva (id único) ANTES de que el llamante limpie
     * el extra del intent. Devuelve el id para el cierre posterior.
     */
    fun registerOpenPlayerRequest(): String {
        val request = OpenPlayerRequest(
            id = UUID.randomUUID().toString(),
            status = OpenPlayerRequestStatus.PENDING,
        )
        savedStateHandle[openPlayerKey] = encodeOpenPlayerRequest(request)
        _openPlayerRequest.value = request
        return request.id
    }

    /** Cierre por id: solo si sigue siendo la solicitud vigente. */
    fun closeOpenPlayerRequest(id: String, status: OpenPlayerRequestStatus) {
        val current = _openPlayerRequest.value ?: return
        if (current.id != id || current.status != OpenPlayerRequestStatus.PENDING) return
        val closed = current.copy(status = status)
        savedStateHandle[openPlayerKey] = encodeOpenPlayerRequest(closed)
        _openPlayerRequest.value = closed
    }

    private fun encodeOpenPlayerRequest(request: OpenPlayerRequest): String =
        request.id + "|" + request.status.name

    private fun readOpenPlayerRequest(encoded: String?): OpenPlayerRequest? {
        if (encoded.isNullOrBlank()) return null
        val parts = encoded.split("|", limit = 2)
        if (parts.size != 2) return null
        val status = runCatching { OpenPlayerRequestStatus.valueOf(parts[1]) }
            .getOrNull() ?: return null
        return OpenPlayerRequest(id = parts[0], status = status)
    }

    /** Apariencia de la app derivada del flujo ambiental persistido. */
    val themeMode: Flow<ThemeMode> = themePreferences.ambientEnabled.mapNotNull { enabled ->
        when (enabled) {
            true -> ThemeMode.AMBIENT
            false -> ThemeMode.FLAT
            null -> null
        }
    }

    /** Tema histórico de widgets almacenado (para el selector de Ajustes). */
    val storedThemeMode: Flow<ThemeMode> = themePreferences.themeMode

    /** Estado observable de la preferencia ambiental (fuente del repo). */
    val ambientEnabled: StateFlow<Boolean?> = themePreferences.ambientEnabled

    /**
     * P3.6-C3-H: modo efectivo ya resuelto de forma síncrona si el repo lo
     * conoce (`null` en arranque en frío hasta la primera emisión). Se usa
     * como valor inicial del gate en [MainActivity]: tras una recreación
     * (rotación) el valor ya existe y la primera composición no depende de
     * que la recolección vuelva a emitir (que en recreación puede no
     * entregar a tiempo — pantalla negra observada en C3-G-F).
     */
    fun currentThemeMode(): ThemeMode? =
        themePreferences.ambientEnabled.value?.let { enabled ->
            if (enabled) ThemeMode.AMBIENT else ThemeMode.FLAT
        }

    /**
     * Persiste el tema de widgets. Ignora en silencio valores fuera de
     * [ThemeMode.WIDGET_SELECTOR_MODES] (P3.7-C23: internos AMBIENT/FLAT
     * y archivados): no toca el almacenamiento ni el modo publicado. La
     * última frontera de validación vive en el repositorio.
     */
    fun setThemeMode(mode: ThemeMode) {
        if (mode !in ThemeMode.WIDGET_SELECTOR_MODES) return
        viewModelScope.launch {
            runCatching { themePreferences.setThemeMode(mode) }
        }
    }

    /**
     * Solicitudes de escritura ambiental pendientes (intenciones, no estado:
     * la verdad sigue siendo el [StateFlow] del repositorio). El canal es
     * CONFLATED: si el consumidor está ocupado, los valores intermedios se
     * descartan y siempre queda el último; nunca se pierde la última
     * selección ni se reordenan las aceptadas.
     */
    private val ambientWriteRequests = Channel<Boolean>(Channel.CONFLATED)

    /**
     * Consumidor secuencial único (arranca perezosamente en la primera
     * solicitud válida): aplica las escrituras una a una y en orden, así
     * el orden final lo garantiza este ViewModel además de la
     * serialización propia de DataStore.
     */
    private val ambientWriteConsumer: Job by lazy {
        viewModelScope.launch {
            for (enabled in ambientWriteRequests) {
                try {
                    themePreferences.setAmbientEnabled(enabled)
                } catch (cancellation: CancellationException) {
                    // Cancelación cooperativa del ámbito: no tragarla.
                    throw cancellation
                } catch (failure: Exception) {
                    // Escritura fallida: la intención se pierde, pero el
                    // consumidor sigue vivo para las siguientes y lo
                    // publicado permanece coherente con lo persistido.
                }
            }
        }
    }

    /**
     * Solicita persistir la apariencia ambiental/plana.
     *
     * Corrección D1 (P2.6-B-C1): **sin guarda de igualdad contra lo
     * persistido**. Comparar contra `ambientEnabled.value` descartaba
     * una intención posterior válida que igualaba el valor aún vigente
     * mientras otra anterior seguía en vuelo (p. ej. false→true→false
     * rápidos), perdiendo la última intención. Ahora toda solicitud
     * llega al canal conflated, que conserva la última pendiente; una
     * solicitud redundante puede generar una escritura redundante
     * inocua. La UI se actualiza solo cuando DataStore emite (sin
     * optimismo) y la fuente única sigue siendo el repo.
     */
    fun setAmbientEnabled(enabled: Boolean) {
        ambientWriteConsumer
        ambientWriteRequests.trySend(enabled)
    }
}
