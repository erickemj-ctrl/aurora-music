package com.auroramusic.app.domain.library

import kotlinx.coroutines.flow.Flow

/**
 * Repositorio de la biblioteca musical local (FASE 3C).
 *
 * Interfaz en `domain` (la implementación vive en `data`): la UI y el
 * ViewModel dependen de esta interfaz, nunca de MediaStore.
 *
 * Diseño deliberadamente pequeño: no hay caso de uso intermedio todavía y no
 * se añaden abstracciones sin consumidor.
 */
interface LocalMusicRepository {

    /**
     * Permiso de lectura de audio vigente según la versión de Android
     * (`READ_MEDIA_AUDIO` en API 33+, `READ_EXTERNAL_STORAGE` en API 30–32).
     * No lanza: solo consulta el estado actual.
     */
    fun hasReadPermission(): Boolean

    /**
     * Cadena del permiso que corresponde solicitar en esta versión de Android.
     * La UI la usa con Activity Result API; el repositorio la usa para
     * verificar (**fuente única de verdad**, sin lógica duplicada).
     */
    fun requiredReadPermission(): String

    /**
     * Consulta MediaStore y devuelve las canciones ordenadas por título.
     *
     * - `suspend`: la consulta corre fuera del hilo principal
     *   (`Dispatchers.IO`) y respeta la cancelación de la coroutine.
     * - Lanza [SecurityException] si el permiso no está concedido **en el
     *   momento de la consulta** (verificación justo antes de consultar).
     * - Lanza [IllegalStateException] ante un fallo de lectura real, para que
     *   la UI pueda mostrar el estado `Error`.
     */
    suspend fun getTracks(
        sortMode: LibrarySortMode = LibrarySortMode.DEFAULT,
        sortDirection: LibrarySortDirection = LibrarySortDirection.DEFAULT,
    ): List<Track>

    /**
     * Señales de que el contenido multimedia del dispositivo ha cambiado
     * (incorporaciones/eliminaciones), derivadas de un `ContentObserver`
     * registrado sobre la colección de audio.
     *
     * El observador se registra al recolectar y **se cancela** al dejar de
     * recolectar (sin fugas). La UI decide cuándo recargar.
     */
    fun observeLibraryChanges(): Flow<Unit>
}
