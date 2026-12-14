/* ============================================================
   AURORA MUSIC — Datos de versiones publicadas
   ============================================================ */

window.AURORA_RELEASES = [
  {
    version: "0.1.0-beta.1",
    build: 1,
    date: "2026-12-14",
    size: "10,3 MB",
    sha256: "165B3D7DF1F81CB525E3679DCC20AD420FF3A8094E8DB687CDF678F2144E0EF9",
    android: "Android 11 (API 30)+",
    url: "https://github.com/erickemj-ctrl/aurora-music/releases/tag/v0.1.0-beta.1",
    notes: [
      "Reproductor local completo (Media3, cola, shuffle, repetición, widgets)",
      "Spotify integrado: catálogo, buscador, App Remote oficial, Hotlist propia",
      "Gestión de playlists: crear y añadir canciones desde Aurora",
      "Crossfade entre canciones (0–12 s configurable)",
      "Letras opcionales (.lrc local + LRCLIB sincronizadas)",
      "Fondo aurora premium + Ambient en el reproductor",
      "Carrusel de álbumes estilo iPod + géneros/estados de ánimo",
      "Tiles compactos en Biblioteca local y Spotify",
      "BYO Client ID para Spotify (cada usuario su propia app)"
    ],
    fixed: [
      "R8: crash al abrir por WorkDatabase (Room vía WorkManager)",
      "R8: localizador de Spotify eliminado («no está instalado» falso)",
      "LRCLIB: clasificación correcta de 400 con duraciones extremas",
      "Paginación de la API de Spotify (optString con JSON null)"
    ],
    known: [
      "Spotify Premium requerido para reproducción remota",
      "BYO: cada usuario necesita su app de Spotify (5 min, gratis)",
      "Interfaz en español (localización en inglés pendiente)",
      "Algunos OEM agresivos pueden matar la reproducción en segundo plano"
    ]
  }
];
