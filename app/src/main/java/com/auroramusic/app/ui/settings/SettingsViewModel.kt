package com.auroramusic.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auroramusic.app.data.library.LibraryPreferencesRepository
import com.auroramusic.app.data.playback.PlaybackPreferencesRepository
import com.auroramusic.app.domain.library.LibrarySortDirection
import com.auroramusic.app.domain.library.LibrarySortMode
import com.auroramusic.app.player.RepeatMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

/**
 * ViewModel de Ajustes (FASE 6-2.3.1) — preferencias de reproducción.
 *
 * Sigue el patrón de `AuroraAppViewModel`: expone el estado persistido y
 * coordina su escritura, sin duplicar la fuente de datos (DataStore único
 * `aurora_settings` vía [PlaybackPreferencesRepository]). Los valores
 * persistidos son los **predeterminados de nuevas sesiones**; no tocan la
 * sesión de reproducción activa.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val playbackPreferences: PlaybackPreferencesRepository,
    private val libraryPreferences: LibraryPreferencesRepository,
) : ViewModel() {

    /** Predeterminado de aleatorio (persistido). */
    val defaultShuffleEnabled = playbackPreferences.defaultShuffleEnabled

    /** Predeterminado de repetición (persistido). */
    val defaultRepeatMode = playbackPreferences.defaultRepeatMode

    // P3.7-C30: crossfade entre canciones.
    val crossfadeDurationMs = playbackPreferences.crossfadeDurationMsFlow

    fun setCrossfadeDuration(ms: Long) {
        viewModelScope.launch {
            playbackPreferences.setCrossfadeDuration(ms)
        }
    }

    /** Criterio de ordenación de la biblioteca (persistido). */
    val sortMode = libraryPreferences.sortMode

    /** Dirección de ordenación de la biblioteca (persistida). */
    val sortDirection = libraryPreferences.sortDirection

    /** Carpetas adicionales SAF activadas (persistido, P3.7-C7). */
    val extraFoldersEnabled = libraryPreferences.extraFoldersEnabled

    /** URIs de árbol SAF elegidas por el usuario (persistido, P3.7-C7). */
    val extraFolderUris = libraryPreferences.extraFolderUris

    /** Persiste el predeterminado de aleatorio (sin escrituras repetidas). */
    fun setDefaultShuffleEnabled(enabled: Boolean) {
        if (playbackPreferences.defaultShuffleEnabled.value == enabled) return
        viewModelScope.launch {
            playbackPreferences.setDefaultShuffleEnabled(enabled)
        }
    }

    /** Persiste el predeterminado de repetición (sin escrituras repetidas). */
    fun setDefaultRepeatMode(mode: RepeatMode) {
        if (playbackPreferences.defaultRepeatMode.value == mode) return
        viewModelScope.launch {
            playbackPreferences.setDefaultRepeatMode(mode)
        }
    }

    /** Persiste el criterio de ordenación de la biblioteca (sin escrituras repetidas). */
    fun setSortMode(mode: LibrarySortMode) {
        if (libraryPreferences.sortMode.value == mode) return
        viewModelScope.launch {
            libraryPreferences.setSortMode(mode)
        }
    }

    /** Persiste la dirección de ordenación de la biblioteca (sin escrituras repetidas). */
    fun setSortDirection(direction: LibrarySortDirection) {
        if (libraryPreferences.sortDirection.value == direction) return
        viewModelScope.launch {
            libraryPreferences.setSortDirection(direction)
        }
    }

    /** Activa/desactiva el escaneo de carpetas adicionales (P3.7-C7). */
    fun setExtraFoldersEnabled(enabled: Boolean) {
        if (libraryPreferences.extraFoldersEnabled.value == enabled) return
        viewModelScope.launch {
            libraryPreferences.setExtraFoldersEnabled(enabled)
        }
    }

    /** Añade una carpeta SAF elegida con el selector del sistema (P3.7-C7). */
    fun addExtraFolder(uri: String) {
        viewModelScope.launch {
            libraryPreferences.addExtraFolder(uri)
        }
    }

    /** Quita una carpeta SAF de la lista elegida (P3.7-C7). */
    fun removeExtraFolder(uri: String) {
        viewModelScope.launch {
            libraryPreferences.removeExtraFolder(uri)
        }
    }
}
