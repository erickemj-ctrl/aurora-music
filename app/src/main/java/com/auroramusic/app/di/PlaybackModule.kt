package com.auroramusic.app.di

import android.content.Context
import com.auroramusic.app.data.playback.PlaybackPreferencesRepository
import com.auroramusic.app.domain.playback.PlaybackSessionDefaults
import com.auroramusic.app.player.MediaControllerEngine
import com.auroramusic.app.player.PlayerEngine
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Módulo Hilt del reproductor (FASE 4).
 *
 * Contiene UN solo proveedor: [PlayerEngine] → [MediaControllerEngine]
 * (singleton, porque [com.auroramusic.app.player.PlayerManager] también
 * lo es y mantiene una única cola para toda la aplicación).
 *
 * [com.auroramusic.app.player.PlayerManager] tiene constructor anotado
 * con `@Inject`, así que **no necesita proveedor** (mismo patrón que
 * `LibraryModule` en FASE 3C). No se crea ningún otro módulo.
 */
@Module
@InstallIn(SingletonComponent::class)
object PlaybackModule {

    @Provides
    @Singleton
    fun providePlayerEngine(@ApplicationContext context: Context): PlayerEngine =
        MediaControllerEngine(context)

    /**
     * FASE 6-2.3.1: los predeterminados de nuevas sesiones provienen del
     * repositorio de preferencias de reproducción (mismo DataStore `aurora_settings`).
     */
    @Provides
    @Singleton
    fun provideSessionDefaults(repository: PlaybackPreferencesRepository): PlaybackSessionDefaults =
        repository
}
