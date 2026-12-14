package com.auroramusic.app.ui.demo

/**
 * Datos 100 % ficticios para la demostración visual (FASE 3A y FASE 3B).
 *
 * Nombres de pistas, artistas, álbumes y playlists inventados; sin relación
 * con ningún catálogo real. No representan funciones implementadas (no hay
 * biblioteca, permisos ni reproducción).
 */
data class DemoTrack(
    val title: String,
    val artist: String,
    val duration: String,
)

val DemoTracks = listOf(
    DemoTrack("Neon Horizon", "Lumen Drift", "4:12"),
    DemoTrack("Violet Skyline", "Cera Nox", "3:48"),
    DemoTrack("Turquoise Pulse", "Halcyon Byte", "5:03"),
    DemoTrack("Magenta Skies", "Aster Vale", "2:57"),
)

/** Pista ficticia del panel "Reproduciendo ahora" (progreso 01:42 / 04:12). */
val DemoNowPlaying = DemoTrack("Zero Gravity", "Solaris Kane", "4:12")

// ── FASE 3B: contenido de la pantalla Biblioteca (igualmente ficticio) ───────

data class DemoAlbum(
    val title: String,
    val artist: String,
)

data class DemoArtist(
    val name: String,
)

data class DemoPlaylist(
    val name: String,
    val trackCount: Int,
)

val DemoAlbums = listOf(
    DemoAlbum("Signal Bloom", "Lumen Drift"),
    DemoAlbum("Nocturne Circuit", "Cera Nox"),
    DemoAlbum("Tidal Grammar", "Halcyon Byte"),
)

val DemoArtists = listOf(
    DemoArtist("Lumen Drift"),
    DemoArtist("Cera Nox"),
    DemoArtist("Halcyon Byte"),
    DemoArtist("Aster Vale"),
)

val DemoPlaylists = listOf(
    DemoPlaylist("Late Night Drive", 12),
    DemoPlaylist("Violet Hours", 8),
)

/** Filtra las pistas de demostración por título o intérprete (búsqueda local). */
fun filterDemoTracks(query: String): List<DemoTrack> {
    val normalized = query.trim()
    if (normalized.isEmpty()) return DemoTracks
    return DemoTracks.filter {
        it.title.contains(normalized, ignoreCase = true) ||
            it.artist.contains(normalized, ignoreCase = true)
    }
}
