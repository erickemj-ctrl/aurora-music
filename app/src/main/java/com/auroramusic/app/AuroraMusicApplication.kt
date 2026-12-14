package com.auroramusic.app

import android.app.Application
import com.auroramusic.app.data.spotify.SpotifyRemoteController
import com.auroramusic.app.data.theme.ThemePreferencesRepository
import com.auroramusic.app.player.PlayerManager
import com.auroramusic.app.ui.widget.snapshotKey
import com.auroramusic.app.ui.widget.widgetDisplayFlow
import com.auroramusic.app.ui.widget.toWidgetSlice
import com.auroramusic.app.ui.widget.updateAllAuroraWidgets
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Punto de entrada de AURORA MUSIC.
 *
 * FASE 3B: [HiltAndroidApp] genera el grafo de dependencias de la aplicación.
 * Debe registrarse en `AndroidManifest.xml` mediante `android:name`
 * (ya estaba registrado desde FASE 3A: `.AuroraMusicApplication`).
 *
 * FASE 3A: deliberadamente sin Hilt ni grafo de dependencias — todavía no existían
 * repositorios ni ViewModels reales que inyectar.
 *
 * W2.5-B (frescura L-01): colector de proceso de solo lectura sobre el
 * `StateFlow` ya existente del reproductor y del tema. Las sesiones Glance
 * no permanecen vivas para propagar por sí solas los cambios iniciados en
 * la app (W2.4-C3), así que al cambiar la clave de frescura —pista,
 * portada, artista, activo o duración, sin posición: sin polling— se
 * recrean todas las instancias de widget con el estado vigente. No crea
 * reproductor, sesión ni fuente de verdad nuevas; con el proceso muerto
 * no hay colector (los widgets conservan su última imagen).
 */
@HiltAndroidApp
class AuroraMusicApplication : Application() {

    @Inject
    lateinit var playerManager: PlayerManager

    @Inject
    lateinit var spotifyRemote: SpotifyRemoteController

    @Inject
    lateinit var themePreferences: ThemePreferencesRepository

    private val widgetRefreshScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        widgetRefreshScope.launch {
            // P3.7-C19: el refresco sigue al motor al mando (Spotify incluido).
            widgetDisplayFlow(playerManager, spotifyRemote)
                .map { state -> state.toWidgetSlice().snapshotKey() }
                .distinctUntilChanged()
                .collect {
                    runCatching { updateAllAuroraWidgets(applicationContext) }
                }
        }
        widgetRefreshScope.launch {
            themePreferences.themeMode
                .distinctUntilChanged()
                .drop(1)
                .collect {
                    runCatching { updateAllAuroraWidgets(applicationContext) }
                }
        }
        // P3.6-C3 (Alternativa B): al alternar AMBIENT/FLAT en la app se
        // recrean los widgets en el nuevo modo (mismo patrón que el tema;
        // sin escrituras: este colector solo lee y refresca).
        widgetRefreshScope.launch {
            themePreferences.ambientEnabled
                .drop(1)
                .collect {
                    runCatching { updateAllAuroraWidgets(applicationContext) }
                }
        }
    }
}
