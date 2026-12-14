package com.auroramusic.app.data.library

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.auroramusic.app.domain.library.LocalMusicRepository
import com.auroramusic.app.domain.library.LibraryCatalog
import com.auroramusic.app.domain.library.LibrarySortDirection
import com.auroramusic.app.domain.library.LibrarySortMode
import com.auroramusic.app.domain.library.Track
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Implementación del repositorio de biblioteca local (FASE 3C).
 *
 * - **Permisos**: decide el permiso según la versión de Android y lo
 *   verifica **justo antes** de consultar MediaStore (nunca asume que sigue
 *   concedido).
 * - **Hilo**: toda la consulta corre en `Dispatchers.IO`; la coroutine es
 *   cancelable (una cancelación interrumpe la espera del dispatcher).
 * - **Errores**: `SecurityException` (permiso perdido) y fallos reales de
 *   lectura se propagan para que el ViewModel muestre los estados
 *   correspondientes; nunca se devuelven datos ficticios como sustituto.
 * - **Orden**: reordena en memoria con [LibraryCatalog.sortTracks] para
 *   obtener el mismo orden en todos los dispositivos.
 */
@Singleton
class LocalMusicRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dataSource: MediaStoreAudioDataSource,
    private val libraryPreferences: LibraryPreferencesRepository,
    private val extraFolderScanner: ExtraFolderScanner,
) : LocalMusicRepository {

    override fun hasReadPermission(): Boolean {
        val permission = requiredReadPermission()
        return ContextCompat.checkSelfPermission(context, permission) ==
            PackageManager.PERMISSION_GRANTED
    }

    override fun requiredReadPermission(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+ (API 33+): permiso específico de audio.
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            // Android 11/12 (API 30–32): permiso de almacenamiento heredado.
            // El manifiesto lo limita con maxSdkVersion="32".
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    override suspend fun getTracks(
        sortMode: LibrarySortMode,
        sortDirection: LibrarySortDirection,
    ): List<Track> = withContext(Dispatchers.IO) {
        // Verificación inmediata antes de tocar MediaStore.
        if (!hasReadPermission()) {
            throw SecurityException("Permiso de lectura de audio no concedido")
        }
        val tracks = try {
            dataSource.queryTracks(sortMode, sortDirection)
        } catch (security: SecurityException) {
            // El permiso pudo revocarse entre la comprobación y la consulta.
            throw security
        } catch (error: RuntimeException) {
            // Fallo real de lectura (proveedor inaccesible, cursor corrupto…).
            throw IllegalStateException("No se pudo leer la biblioteca local", error)
        }
        // P3.7-C7: si el usuario activó carpetas adicionales, se escanean por
        // SAF y se fusionan deduplicando contra MediaStore (manda MediaStore:
        // la misma canción indexada y en carpeta elegida aparece una sola vez).
        val merged = if (
            libraryPreferences.extraFoldersEnabled.value &&
            libraryPreferences.extraFolderUris.value.isNotEmpty()
        ) {
            val mediaKeys = tracks.mapTo(HashSet()) { dedupeKey(it) }
            val extra = extraFolderScanner
                .scan(libraryPreferences.extraFolderUris.value)
                .filter { dedupeKey(it) !in mediaKeys }
            tracks + extra
        } else {
            tracks
        }
        // Orden final determinista: mismo criterio que la proyección SQL
        // (comparador único en LibraryCatalog).
        LibraryCatalog.sortTracks(merged, sortMode, sortDirection)
    }

    override fun observeLibraryChanges(): Flow<Unit> =
        dataSource.observeAudioChanges()

    /** Clave de deduplicación MediaStore↔SAF: título+artista normalizados y duración (s). */
    private fun dedupeKey(track: Track): String =
        "${track.title.lowercase()}|${track.artist.lowercase()}|${track.durationMs / 1000L}"
}
