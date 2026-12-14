package com.auroramusic.app.di

import com.auroramusic.app.data.library.LocalMusicRepositoryImpl
import com.auroramusic.app.domain.library.LocalMusicRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Módulo Hilt de la biblioteca local (FASE 3C).
 *
 * Contiene UN solo enlace (`@Binds`): la interfaz de dominio
 * [LocalMusicRepository] → su implementación en `data`.
 *
 * - [com.auroramusic.app.data.library.MediaStoreAudioDataSource] tiene
 *   constructor anotado con `@Inject`, así que **no necesita proveedor**.
 * - No se crea ningún otro módulo (sin módulos vacíos) y **no se duplica**
 *   el DataStore de temas: `ThemeDataStoreModule` sigue intacto y sin
 *   cambios, como exige FASE 3C.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class LibraryModule {

    @Binds
    @Singleton
    abstract fun bindLocalMusicRepository(
        implementation: LocalMusicRepositoryImpl,
    ): LocalMusicRepository
}
