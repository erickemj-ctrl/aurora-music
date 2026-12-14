package com.auroramusic.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.auroramusic.app.data.spotify.SpotifyAuthRepository
import com.auroramusic.app.designsystem.AuroraTheme
import com.auroramusic.app.designsystem.ThemeCatalog
import com.auroramusic.app.domain.theme.ThemeMode
import com.auroramusic.app.navigation.AuroraApp
import com.auroramusic.app.navigation.AuroraDestinations
import com.auroramusic.app.ui.AuroraAppViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

/**
 * Única Activity de AURORA MUSIC.
 *
 * - Edge-to-edge: la interfaz se dibuja bajo las barras del sistema.
 * - [AuroraAppViewModel] inyectado por Hilt: expone el tema persistido.
 * - El tema se aplica AQUÍ, en la raíz, de modo que un cambio afecta de
 *   forma inmediata a todos los destinos de navegación.
 * - **FASE 4D:** la apariencia de las barras del sistema (iconos claros/
 *   oscuros, sin scrim) sigue el **tema de AURORA** y no el modo día/noche
 *   del sistema operativo. Se reaplica en cada cambio de tema, en caliente,
 *   sin reiniciar la aplicación.
 * - `collectAsStateWithLifecycle` recoge el Flow respetando el ciclo de vida
 *   (deja de recolectar cuando la Activity no está visible).
 * - Sin primera emisión de apariencia aún → no se compone tema alguno
 *   (se ve el `windowBackground` neutro) hasta que DataStore responda;
 *   nunca se pinta el modo contrario al persistido.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val appViewModel: AuroraAppViewModel by viewModels()

    // P3.7-C10: retorno del login de Spotify (deep link del navegador).
    @Inject lateinit var spotifyAuth: SpotifyAuthRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // P3.6-C3: solicitud de apertura desde widget (arranque en frío):
        // se registra en estado guardado antes de limpiar el extra.
        handleOpenPlayerIntent(intent)
        handleSpotifyRedirect(intent)
        // Estado inicial seguro (DARK) mientras DataStore responde.
        applySystemBars(ThemeMode.DEFAULT)
        setContent {
            // P2.6: el modo de apariencia se deriva de `ambient_enabled`.
            // Hasta la primera emisión no se compone tema alguno (se ve el
            // `windowBackground` neutro): así nunca aparece el modo
            // contrario al persistido ni un estado provisional inventado.
            // P3.6-C3-H: semilla síncrona desde el modo ya resuelto por el
            // repo (recreación con proceso vivo); en frío sigue siendo null
            // y el gate espera la primera emisión como hasta ahora.
            val appMode by appViewModel.themeMode.collectAsStateWithLifecycle(
                initialValue = appViewModel.currentThemeMode(),
            )
            val storedThemeMode by appViewModel.storedThemeMode.collectAsStateWithLifecycle(
                initialValue = ThemeMode.DEFAULT,
            )
            val ambientEnabled by appViewModel.ambientEnabled.collectAsStateWithLifecycle()
            val openPlayerRequest by appViewModel.openPlayerRequest.collectAsStateWithLifecycle()

            // FASE 4D/5B-3.2: barras del sistema ligadas al tema real de AURORA
            // (cada descriptor declara su luminosidad con `isLight`).
            LaunchedEffect(appMode) {
                appMode?.let { applySystemBars(it) }
            }

            appMode?.let { mode ->
                AuroraTheme(themeMode = mode) {
                    AuroraApp(
                        storedThemeMode = storedThemeMode,
                        ambientEnabled = ambientEnabled ?: true,
                        onThemeModeChange = appViewModel::setThemeMode,
                        onAmbientEnabledChange = appViewModel::setAmbientEnabled,
                        openPlayerRequest = openPlayerRequest,
                        onOpenPlayerRequestHandled = appViewModel::closeOpenPlayerRequest,
                    )
                }
            }
        }
    }

    /**
     * P3.6-C3: re-entrega de intents con la instancia existente
     * (`FLAG_ACTIVITY_SINGLE_TOP` desde el widget): misma solicitud que en
     * `onCreate`, sin crear otra actividad ni tocar la reproducción.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOpenPlayerIntent(intent)
        handleSpotifyRedirect(intent)
    }

    /**
     * P3.7-C10: si el intent es el retorno del login de Spotify
     * (`aurora-music://auth-callback`), se canjea el código PKCE en
     * segundo plano; el resultado se refleja en el flujo de sesión.
     */
    private fun handleSpotifyRedirect(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme != "aurora-music") return
        lifecycleScope.launch {
            spotifyAuth.handleRedirect(data)
        }
    }

    /**
     * Registra la solicitud de apertura del Full Player si el intent la trae
     * y retira el extra de la actividad (para que recreaciones/restauraciones
     * no la re-disparen). El registro persiste en el `SavedStateHandle` del
     * ViewModel **antes** de limpiar el intent.
     */
    private fun handleOpenPlayerIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(AuroraDestinations.OPEN_PLAYER_EXTRA, false) != true) return
        appViewModel.registerOpenPlayerRequest()
        val cleaned = Intent(intent).apply {
            removeExtra(AuroraDestinations.OPEN_PLAYER_EXTRA)
        }
        setIntent(cleaned)
    }

    /**
     * Configura las barras del sistema según [themeMode] (FASE 4D → 5B-3.2).
     *
     * - Temas oscuros: iconos **claros** sobre barras transparentes.
     * - Temas claros (`descriptor.isLight`): iconos **oscuros** sobre barras
     *   transparentes.
     *
     * Se usa [SystemBarStyle] de AndroidX EdgeToEdge con scrims transparentes:
     * a diferencia de `SystemBarStyle.auto`, estas variantes **no leen el modo
     * noche del sistema**, de modo que la selección del usuario dentro de la
     * app nunca queda sobrescrita por el sistema operativo.
     *
     * `isNavigationBarContrastEnforced = false` elimina el scrim de contraste
     * que el sistema puede imponer sobre la barra de navegación: la app ya
     * pinta su propio fondo por tema detrás de las barras.
     */
    private fun applySystemBars(themeMode: ThemeMode) {
        val transparent = android.graphics.Color.TRANSPARENT
        val style = if (ThemeCatalog.resolve(themeMode).isLight) {
            SystemBarStyle.light(transparent, transparent)
        } else {
            SystemBarStyle.dark(transparent)
        }
        enableEdgeToEdge(
            statusBarStyle = style,
            navigationBarStyle = style,
        )
        window.isNavigationBarContrastEnforced = false
    }
}
