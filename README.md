# AURORA MUSIC

> Tu música, en formato aurora.

Reproductor de música para Android que unifica tu biblioteca **local** con tu cuenta de **Spotify** en una sola app premium, sin anuncios, sin rastreadores y de código abierto.

![Inicio](website/assets/images/screen-home.png)

## Características

- **Música local** — MediaStore + carpetas adicionales (SAF), cola completa, shuffle, repetición, MediaSession y widgets Glance.
- **Spotify integrado** — Catálogo, buscador, playlists, Hotlist propia y **App Remote oficial** (el audio suena en la app de Spotify, nunca embebido).
- **Gestión de playlists** — Crea playlists y añade canciones directamente desde Aurora.
- **Crossfade** — Transición suave entre canciones (0–12 s configurable).
- **Letras opcionales** — `.lrc` local o LRCLIB, sincronizadas, solo si las pides.
- **Fondo aurora** — Identidad visual premium con la aurora verde como firma.
- **Ambient en el reproductor** — El fondo se tiñe con la carátula que suena (solo en el reproductor).
- **BYO Spotify** — Cada usuario usa su propia app del Developer Dashboard (guía incluida).

## Capturas

| Inicio | Reproductor | Biblioteca |
|---|---|---|
| ![Home](website/assets/images/screen-home.png) | ![Player](website/assets/images/screen-player.png) | ![Library](website/assets/images/screen-library.png) |

**Mockup 3D del reproductor:** [Ver mockup](website/pages/mockup-3d.html)

## Requisitos

- Android 11 (API 30) o superior
- (Opcional) Spotify Premium para reproducción remota
- (Opcional) Tu propia app de Spotify (BYO, gratis, ~5 min)

## Instalación

1. Descarga la APK firmada de [Releases](https://github.com/erickemj-ctrl/aurora-music/releases).
2. Instálala (permite orígenes desconocidos si hace falta).
3. Para Spotify: registra tu app en el [Developer Dashboard](https://developer.spotify.com/dashboard) — guía en [`README_Spotify.md`](README_Spotify.md).

## Desarrollo

```bash
./gradlew :app:testDebugUnitTest   # tests (404)
./gradlew :app:assembleDebug       # APK debug
./gradlew :app:assembleRelease     # APK release firmada
```

## Estructura

```
Aurora Music Project/
├── app/                    # Código fuente Android
├── website/                # GitHub Pages (landing + mockup 3D)
├── .github/                # CI, issue templates
├── docs/                   # Documentación técnica
├── scripts/                # Scripts de publicación
└── templates/              # Plantillas de comunicación
```

## Licencia

Apache License 2.0 — ver [`LICENSE`](LICENSE).

---

**Versión:** 0.1.0-beta.1 · **Estado:** Lista para publicación
