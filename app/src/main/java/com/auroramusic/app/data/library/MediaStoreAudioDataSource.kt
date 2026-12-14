package com.auroramusic.app.data.library

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import com.auroramusic.app.domain.library.LibrarySortDirection
import com.auroramusic.app.domain.library.LibrarySortMode
import com.auroramusic.app.domain.library.Track
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

/**
 * Fuente de datos MediaStore de la biblioteca local (FASE 3C).
 *
 * Único punto del proyecto que consulta MediaStore. Responsabilidades:
 * - Consultar la colección de audio externa con proyección mínima.
 * - Leer el cursor con índices cacheados y **cerrarlo siempre** (`use`).
 * - Construir URIs `content://` (nunca rutas físicas).
 * - Observar cambios con un `ContentObserver` registrado/desregistrado
 *   correctamente (sin fugas).
 *
 * Las consultas se ejecutan fuera del hilo principal: el repositorio las
 * envuelve en `Dispatchers.IO`. Esta clase no hace I/O en su constructor.
 */
@Singleton
class MediaStoreAudioDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    /** Colección de audio del volumen primario externo (API 29+; minSdk 30). */
    private val audioCollection: Uri =
        MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

    /**
     * URI de carátula por álbum. `MediaStore.Audio.Albums.ALBUM_ART` está
     * obsoleto desde API 29 (documentación oficial: usar `loadThumbnail`);
     * el punto de entrada `content://media/external/audio/albumart/{id}`
     * sigue siendo el estándar de las apps de música. Si no existe carátula,
     * la carga falla y el Design System muestra el sustituto visual.
     */
    private val albumArtCollection: Uri =
        Uri.parse("content://media/external/audio/albumart")

    private val projection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.ARTIST_ID,
        MediaStore.Audio.Media.ALBUM,
        MediaStore.Audio.Media.ALBUM_ID,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.TRACK,
        MediaStore.Audio.Media.DATE_ADDED,
        MediaStore.Audio.Media.MIME_TYPE,
    )

    /**
     * Lee todas las pistas marcadas como música (`IS_MUSIC != 0`): excluye
     * tonos de llamada, notificaciones y alarmas.
     *
     * FASE 6-2.3.4: el `sortOrder` es la **proyección SQL** del criterio de
     * [LibrarySortMode]/[LibrarySortDirection] (pre-orden eficiente en la
     * consulta). El **orden final lo garantiza** `LibraryCatalog.sortTracks`
     * con el mismo criterio (comparador único), de modo que SQL y memoria
     * nunca divergen.
     */
    fun queryTracks(
        sortMode: LibrarySortMode = LibrarySortMode.DEFAULT,
        sortDirection: LibrarySortDirection = LibrarySortDirection.DEFAULT,
    ): List<Track> {
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = buildSortOrder(sortMode, sortDirection)

        val tracks = mutableListOf<Track>()
        val cursor: Cursor? = context.contentResolver.query(
            audioCollection,
            projection,
            selection,
            null,
            sortOrder,
        )
        cursor?.use {
            // Índices cacheados ANTES del bucle (recomendación oficial).
            val idIndex = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleIndex = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistIndex = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val artistIdIndex = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST_ID)
            val albumIndex = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdIndex = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationIndex = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val trackIndex = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val dateAddedIndex = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val mimeIndex = it.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)

            while (it.moveToNext()) {
                val id = it.getLong(idIndex)
                if (id <= 0L) continue // fila inválida: se descarta

                val albumId = it.getLong(albumIdIndex)
                val row = AudioRow(
                    id = id,
                    title = it.getStringOrNull(titleIndex),
                    artist = it.getStringOrNull(artistIndex),
                    album = it.getStringOrNull(albumIndex),
                    albumId = albumId,
                    artistId = it.getLong(artistIdIndex).coerceAtLeast(0L),
                    durationMs = it.getLong(durationIndex),
                    trackNumber = it.getInt(trackIndex),
                    dateAddedSeconds = it.getLong(dateAddedIndex),
                    mimeType = it.getStringOrNull(mimeIndex),
                )

                tracks += AudioRowMapper.toTrack(
                    row = row,
                    contentUri = uriFor(id).toString(),
                    albumArtUri = albumArtUriFor(albumId),
                )
            }
        }
        return tracks
    }

    /** URI `content://` de una canción concreta (nunca una ruta física). */
    private fun uriFor(id: Long): Uri =
        Uri.withAppendedPath(audioCollection, id.toString())

    /** URI de carátula o `null` si el archivo no declara álbum. */
    private fun albumArtUriFor(albumId: Long): String? =
        if (albumId > 0L) {
            Uri.withAppendedPath(albumArtCollection, albumId.toString()).toString()
        } else {
            null
        }

    /**
     * Flujo de avisos de cambio del contenido multimedia.
     *
     * - `callbackFlow`: registra el `ContentObserver` al recolectar y lo
     *   desregistra en `awaitClose` (cierre garantizado → sin fugas).
     * - Handler explícito del hilo principal: no depende del hilo llamante.
     * - `conflate()`: las ráfagas de eventos se fusionan, de modo que no se
     *   producen recargas continuas (la recarga la decide el ViewModel).
     */
    /**
     * Proyección SQL del criterio de ordenación (FASE 6-2.3.4).
     *
     * Cadena de desempate: el criterio elegido → título (insensible a
     * mayúsculas) → `_ID`, replicando el comparador único de
     * `LibraryCatalog.sortTracks` (que garantiza el orden final). La dirección
     * se aplica a toda la cadena (coherente con `DESC`).
     */
    private fun buildSortOrder(
        sortMode: LibrarySortMode,
        sortDirection: LibrarySortDirection,
    ): String {
        val sense = if (sortDirection == LibrarySortDirection.DESC) "DESC" else "ASC"
        val title = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE $sense"
        val id = "${MediaStore.Audio.Media._ID} $sense"
        return when (sortMode) {
            LibrarySortMode.TITLE -> "$title, $id"
            LibrarySortMode.ARTIST ->
                "${MediaStore.Audio.Media.ARTIST} COLLATE NOCASE $sense, $title, $id"
            LibrarySortMode.ALBUM ->
                "${MediaStore.Audio.Media.ALBUM} COLLATE NOCASE $sense, $title, $id"
            LibrarySortMode.DURATION ->
                "${MediaStore.Audio.Media.DURATION} $sense, $title, $id"
            LibrarySortMode.DATE_ADDED ->
                "${MediaStore.Audio.Media.DATE_ADDED} $sense, $title, $id"
        }
    }

    fun observeAudioChanges(): Flow<Unit> = callbackFlow {
        val handler = Handler(Looper.getMainLooper())
        val observer = object : android.database.ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }

            override fun onChange(selfChange: Boolean, uri: Uri?) {
                trySend(Unit)
            }
        }
        context.contentResolver.registerContentObserver(audioCollection, true, observer)
        awaitClose {
            context.contentResolver.unregisterContentObserver(observer)
        }
    }.conflate()

    /** `getString` devuelve `null` cuando la columna está ausente o vacía. */
    private fun Cursor.getStringOrNull(index: Int): String? =
        if (isNull(index)) null else getString(index)
}
