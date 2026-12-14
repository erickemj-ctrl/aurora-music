package com.auroramusic.app.ui.widget

import android.content.Context
import android.content.Intent
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.action.ActionParameters
import com.auroramusic.app.MainActivity
import com.auroramusic.app.data.theme.ThemePreferencesRepository
import com.auroramusic.app.navigation.AuroraDestinations
import com.auroramusic.app.player.PlayerManager
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Punto de acceso Hilt para el widget (W1).
 *
 * El widget vive en el mismo proceso que la app y comparte los singletons ya
 * existentes (`PlayerManager` y el repositorio de tema): no crea otro
 * reproductor, otra sesión ni otra fuente de verdad. Sin este entry point,
 * un `ActionCallback` de Glance (instanciado por el framework) no podría
 * recibir inyección directa.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun playerManager(): PlayerManager
    fun themePreferences(): ThemePreferencesRepository

    /** P3.7-C19: control remoto de Spotify para acciones del widget. */
    fun spotifyRemote(): com.auroramusic.app.data.spotify.SpotifyRemoteController
}

internal fun widgetEntryPoint(context: Context): WidgetEntryPoint =
    EntryPointAccessors.fromApplication(
        context.applicationContext,
        WidgetEntryPoint::class.java,
    )

/**
 * P3.6-C3: intent de apertura directa del Full Player desde el área
 * principal del widget. `standard` se conserva: la reutilización la dan
 * los flags (tarea existente ⇒ `onNewIntent`; sin tarea ⇒ `onCreate`) y
 * la acción propia distingue su `PendingIntent` del de la apertura normal.
 */
internal fun openPlayerIntent(context: Context): Intent =
    Intent(context, MainActivity::class.java).apply {
        action = AuroraDestinations.OPEN_PLAYER_ACTION
        putExtra(AuroraDestinations.OPEN_PLAYER_EXTRA, true)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }

/** Play/Pause sobre la sesión real; refresca el widget al momento. */
class TogglePlayPauseAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val entryPoint = widgetEntryPoint(context)
        val playerManager = entryPoint.playerManager()
        val spotifyRemote = entryPoint.spotifyRemote()
        // Glance ejecuta el callback en un hilo de fondo y MediaController
        // solo puede usarse desde el hilo donde se creó (el principal):
        // las acciones del singleton se despachan al hilo principal.
        withContext(Dispatchers.Main) {
            if (widgetDrivesSpotify(playerManager, spotifyRemote)) {
                spotifyRemote.togglePlayPause()
            } else {
                playerManager.togglePlayPause()
            }
        }
        delay(REFRESH_DELAY_MS)
        updateAllAuroraWidgets(context)
    }
}

/** Siguiente pista con la operación existente del reproductor. */
class NextAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val entryPoint = widgetEntryPoint(context)
        val playerManager = entryPoint.playerManager()
        val spotifyRemote = entryPoint.spotifyRemote()
        withContext(Dispatchers.Main) {
            if (widgetDrivesSpotify(playerManager, spotifyRemote)) {
                spotifyRemote.next()
            } else {
                playerManager.next()
            }
        }
        delay(REFRESH_DELAY_MS)
        updateAllAuroraWidgets(context)
    }
}

/** Pista anterior con la operación existente del reproductor (solo ampliado, W2). */
class PreviousAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val entryPoint = widgetEntryPoint(context)
        val playerManager = entryPoint.playerManager()
        val spotifyRemote = entryPoint.spotifyRemote()
        withContext(Dispatchers.Main) {
            if (widgetDrivesSpotify(playerManager, spotifyRemote)) {
                spotifyRemote.previous()
            } else {
                playerManager.previous()
            }
        }
        delay(REFRESH_DELAY_MS)
        updateAllAuroraWidgets(context)
    }
}

/**
 * Clave de frescura de un slice para el colector de proceso (W2.5-B):
 * identidad de pista y estado, **sin** posición — así un cambio de pista o
 * de play/pause dispara un refresco y el avance de la barra no genera
 * actualizaciones periódicas (sin polling).
 */
internal data class WidgetSnapshotKey(
    val title: String?,
    val artist: String?,
    val artworkUri: String?,
    val isActive: Boolean,
    val durationMs: Long,
)

/** Clave de frescura de este slice (ver [WidgetSnapshotKey]). */
internal fun WidgetPlaybackSlice.snapshotKey(): WidgetSnapshotKey =
    WidgetSnapshotKey(title, artist, artworkUri, isActive, durationMs)

/**
 * Refresca **todas** las instancias colocadas de los cuatro providers
 * (W2.5-B): las sesiones Glance no viven lo suficiente para propagar por sí
 * solas los cambios iniciados en la app, así que cada acción sobre un
 * widget —y cada cambio de pista/estado observado por el colector de la
 * Application— recrea las sesiones con el estado vigente. Sin instancias,
 * es un no-op barato.
 */
internal suspend fun updateAllAuroraWidgets(context: Context) {
    val manager = GlanceAppWidgetManager(context)
    for (id in manager.getGlanceIds(AuroraWidget::class.java)) {
        AuroraWidget().update(context, id)
    }
    for (id in manager.getGlanceIds(AuroraSmallWidget::class.java)) {
        AuroraSmallWidget().update(context, id)
    }
    for (id in manager.getGlanceIds(AuroraMediumWidget::class.java)) {
        AuroraMediumWidget().update(context, id)
    }
    for (id in manager.getGlanceIds(AuroraLargeWidget::class.java)) {
        AuroraLargeWidget().update(context, id)
    }
}

/** Espera breve a que el comando encolado se refleje en el estado publicado. */
private const val REFRESH_DELAY_MS = 350L
