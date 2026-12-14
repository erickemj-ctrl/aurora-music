package com.auroramusic.app.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Única instancia de DataStore del proyecto (FASE 3B).
 *
 * El delegado se declara a nivel de fichero sobre `Context`: es la forma
 * oficial de garantizar que no se crea más de una instancia por proceso
 * (crear dos provocaría `IllegalStateException: There are multiple
 * DataStores active`).
 */
private val Context.auroraDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "aurora_settings",
)

/**
 * Módulo Hilt que expone el DataStore a la capa de datos.
 *
 * Solo se crea un módulo porque hay una responsabilidad real que proveer;
 * no se añaden módulos vacíos ni proveedores sin uso.
 */
@Module
@InstallIn(SingletonComponent::class)
object ThemeDataStoreModule {

    @Provides
    @Singleton
    fun provideThemeDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        context.auroraDataStore
}
