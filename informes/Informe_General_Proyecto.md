# AURORA MUSIC — Informe General del Proyecto

**Versión analizada:** 0.1.0-beta.1 (release firmada)  
**Fecha:** 2026-12-14  
**Alcance:** Historia completa, arquitectura, metodología, calidad y guía para futuras actualizaciones

---

## 1. Resumen ejecutivo

AURORA MUSIC es un reproductor de música para Android que unifica la biblioteca local del dispositivo con la cuenta de Spotify del usuario. Sin anuncios, sin rastreadores, sin servidor propio. Código abierto bajo Apache 2.0.

**Estado actual:** 0.1.0-beta.1 publicada en GitHub con APK firmada, web de presentación, CI/CD y documentación completa.

| Métrica | Valor |
|---|---|
| Tests unitarios | 404 |
| Fases completadas | 30+ (P3.5 → C30) |
| Build release | 10,3 MB (R8+shrink desde 88 MB debug) |
| Archivos fuente Kotlin | ~60 |
| Líneas de código | ~15.000 |
| Dispositivos verificados | Pixel 7 Pro, Xiaomi Redmi Note 9 Pro |

---

## 2. Historia del proyecto

### Fases previas (P3.5–P3.7)
- **P3.5–P3.6**: Sistema visual (AMBIENT/FLAT), barra inferior, widgets Glance (W1/W2/W3).
- **P3.7-A–C9**: Biblioteca+Hotlist unificadas, hero dinámico, carpetas SAF, cola Play↔Pause, mini al borde.

### Fases Spotify (C10–C14)
- **C10**: Spotify Web API PKCE + Keystore, catálogo, emparejamiento local.
- **C10b–d**: Diagnósticos, fix paginación (`optString("next")` con JSON null), migración endpoint `/items`.
- **C11**: App Remote oficial (AAR `spotify-app-remote-release-0.8.0.aar`), conexión, errores tipados.
- **C11e**: Biblioteca de Spotify dentro de la Biblioteca (segmento embebido).
- **C12**: Ambient combinado local/Spotify, hero sobre `displayState`.
- **C13**: Inicio enriquecido, buscador Spotify, tarjetas de categorías.
- **C14**: Hotlist de Spotify independiente.

### Fases experiencia (C15–C19)
- **C15**: Hero premium acotado (crossfade aurora↔carátula, VU-meter, Ken Burns).
- **C16**: Nombre tintado en Ambiental.
- **C17**: Fondo adaptativo + mini tintada.
- **C18**: Mini premium (progreso fino, press-scale, spinner).
- **C19**: Widgets unificados, hápticos, mensaje `ACCOUNT_NOT_REGISTERED`.

### Fases features (C20–C25)
- **C20**: Cola de Spotify visible, salto por índice, menú contextual.
- **C21**: BYO Client ID (cada usuario su propia app de Spotify).
- **C22**: Letras opcionales (.lrc local + LRCLIB sincronizadas + caché).
- **C22b**: Icono de letra junto al corazón.
- **C23**: Temas de widgets curados a 5 con migración al leer.
- **C24**: Release firmada (keystore, R8, AAB) + smoke test en dispositivo.
- **C25**: Tiles 2×2 en Biblioteca Spotify.

### Fases cierre (C26–C30)
- **C26**: Documentación de lanzamiento (LICENSE, README, CHANGELOG, PRIVACY, CI).
- **C27**: Auditoría y reorganización del proyecto (raíz → `Aurora Music Project`).
- **C28**: Gestión de playlists de Spotify (crear, añadir canciones).
- **C29**: Diseño premium (fondo aurora, botones gradiente, tiles compactos, carrusel álbumes, géneros, mockup 3D).
- **C30**: Crossfade entre canciones + infraestructura GitHub (web, CI, issue templates).

---

## 3. Arquitectura

### 3.1 Motor de reproducción
- **`PlayerManager`**: orquestador único. Nunca se habla directamente con ExoPlayer ni MediaController.
- **`PlayerEngine`** (interfaz) → **`MediaControllerEngine`** (implementación Media3/MediaSession).
- **`PlaybackQueue`**: cola en memoria con `QueueEntry` (entryId = MediaItem.mediaId).
- **`AuroraPlaybackService`**: servicio en primer plano con MediaSession.

### 3.2 Spotify
- **`SpotifyAuthRepository`**: PKCE + Keystore (tokens cifrados), BYO Client ID.
- **`SpotifyApiClient`**: Web API (catálogo, playlists, álbumes, artistas, búsqueda).
- **`SpotifyRemoteController`**: App Remote (play/pausa/next/prev/seek/shuffle/repeat, `PlayerState`).
- **`SpotifyMatcher`**: emparejamiento local↔Spotify (por ISRC, título/artista).
- **`SpotifyHotlistRepository`**: Hotlist de Spotify (codec JSON propio, UUIDs por aparición).

### 3.3 UI / Design System
- **`ThemeCatalog`**: 14 descriptores (12 históricos + AMBIENT + FLAT).
- **`AuroraBackground`**: capas ambientales (tinte adaptativo, scrim).
- **`AuroraWidget`** (Glance): W1/W2/W3 con estado unificado y acciones reales.
- **Pantallas**: DemoScreen (Inicio), LibraryScreen, SearchScreen, HotlistScreen, PlayerScreen, NowPlayingBar, SettingsScreen, SpotifyLibraryScreen, SpotifyQueueScreen, LyricsSheet.

### 3.4 Persistencia
- **DataStore** (Preferences): `theme_mode`, `ambient_enabled`, `spotify_tokens_enc`, `spotify_client_id_override`, `spotify_hotlist_entries_v1`, hotlist local, playback defaults.
- **MediaStore + SAF**: catálogo local + carpetas adicionales.
- **Lyrics cache**: `files/lyrics_cache/` (SHA-256 por identidad de pista).

---

## 4. Metodología de trabajo

### 4.1 Protocolo por fase (obligatorio)

Cada fase sigue este flujo:

1. **Inventario**: revisar qué archivos se van a tocar, leer su estado actual.
2. **Backup externo verificado**: copia byte a byte de los archivos a modificar, con hashes SHA-256 en `Documents\P3.7-CXX_backup_externo\hashes\hashes_antes.txt`.
3. **Cambios quirúrgicos**: modificar solo lo necesario, sin tocar motores protegidos sin autorización expresa.
4. **Build + tests**: `assembleDebug` + `testDebugUnitTest` (404 tests). Si falla, corregir antes de continuar.
5. **Verificación física**: instalar en dispositivo (release para Pixel, debug para Xiaomi) y comprobar con capturas + logs.
6. **Evidencia**: carpeta `Documents\P3\P3.7-CXX-FV\` con capturas, `estado_final.txt`, `incidentes.txt`, `INDICE_EVIDENCIAS.md`, `manifiesto_SHA256.txt`.
7. **Informe**: `Documents\P3\Informe_P3.7-CXX_*.md` con cambios, verificación y limitaciones.

### 4.2 Reglas de protección

| Elemento | Regla |
|---|---|
| PlayerManager / Media3 / cola / MediaSession | Protegido — solo con autorización expresa |
| Navegación (AuroraApp / Destinations) | Protegido — solo con autorización expresa |
| HotlistRepository / DataStore locales | Protegido — solo con autorización expresa |
| Design System (colores, temas) | Protegido — solo con autorización expresa |
| Inicio / Biblioteca / Cola | Protegido — solo con autorización expresa |

### 4.3 Reglas de seguridad

- **Nunca** instalar APK sin verificar SHA-256 exacto antes.
- **Nunca** `uninstall`/`pm clear`/borrar datos sin confirmación.
- **Credenciales**: solo tecleadas por el usuario en navegador/Spotify. Tokens de Spotify nunca volcados (solo presencia de clave `spotify_tokens_enc`).
- **Keystore**: fuera del repo (`Documents\Aurora_Firmas\`). `.gitignore` excluye `*.jks`, `keystore/`, `keystore.properties`.
- **Secretos en GitHub**: `scan-secrets.ps1` como verificación; `releases.js`/`config.js` nunca contienen tokens.

### 4.4 Estándares de código

- **Kotlin puro** en capas: `data/` (repositorios), `domain/` (modelos puros, testeables en JVM), `ui/` (Compose), `player/` (motor), `designsystem/`, `navigation/`.
- **Sin KAPT** (solo KSP para Hilt).
- **Tests unitarios** para: dominio, repositorios, parsers, ViewModels, contratos de widgets. Sin instrumentados (limitación aceptada).
- **Naming**: `CXX` para fases, `PX_`/`MI_` para capturas de Pixel/Xiaomi, `INFORME_P3.7-CXX_*.md` para informes.

---

## 5. Proceso de release

### 5.1 Build release
```bash
./gradlew :app:assembleRelease :app:bundleRelease
```
- Firma vía `keystore.properties` (fuera del repo, apunta a `Documents\Aurora_Firmas\aurora-release.jks`).
- R8 + shrink habilitado (release ~10 MB vs debug ~88 MB).
- AAB para posible Play Store.

### 5.2 Verificación
1. `apksigner verify --print-certs` → confirmar SHA-1 (`9A:C8:20:2D:…:E2:42:76`).
2. Instalar en dispositivo con `install -r`.
3. Pull del APK instalado y comparar hash.
4. Smoke test: arranque, reproducción, navegación, funciones nuevas.

### 5.3 Publicación
1. Commit + push a `main`.
2. GitHub Actions: `Build and test` + `Validate`.
3. `gh release create v0.1.0-beta.1 <apk> --title "..." --notes "..."`.
4. `Deploy: sitio web (GitHub Pages)` (manual o automático al cambiar `website/**`).

---

## 6. Guía para futuras actualizaciones

### 6.1 Cómo añadir una función nueva
1. Abrir fase `CXX`: crear backup, inventario, implementar.
2. Si toca motor protegido → **pedir autorización primero**.
3. Añadir tests unitarios para la nueva lógica.
4. Verificar en ambos dispositivos (Pixel + Xiaomi).
5. Actualizar `CHANGELOG.md`, `README.md` y `releases.js` (si hay nueva versión).
6. Generar informe y evidencia.

### 6.2 Cómo crear una nueva release
1. Actualizar `versionName` y `versionCode` en `app/build.gradle.kts`.
2. Build release + verificación en dispositivo.
3. Commit + push (el CI valida).
4. `gh release create v<versión> <apk> --title "..." --notes "..."`.
5. Actualizar `releases.js` con los datos reales (versión, fecha, tamaño, SHA-256, notas).
6. Deploy de Pages si cambió `website/**`.

### 6.3 Backlog conocido (no bloqueante)

| Prioridad | Feature | Notas |
|---|---|---|
| Alta | Búsqueda unificada Local+Spotify | Unificar en Buscar |
| Media | Temporizador de sueño | Fácil (contador + pause) |
| Media | Modo claro/oscuro toggle | Accesibilidad |
| Media | Ordenar/filtrar biblioteca | Por título/artista/duración |
| Baja | Ecualizador | Cuidado con calidad de audio |
| Baja | Android Auto | Requiere revisión Google |
| Baja | Chromecast | SDK de Google |
| Baja | Edición de etiquetas ID3 | |
| Baja | Last.fm scrobbling | |

### 6.4 Riesgos vigentes

| Riesgo | Impacto | Mitigación |
|---|---|---|
| API de Spotify cambia endpoints | Alto | Monitorear changelog de Spotify; tests de contrato |
| SDK App Remote (0.8.0) desactualizado | Alto | Huellas hardcodeadas; monitorear releases del SDK |
| LRCLIB cae o cambia términos | Medio | Cache local; fuente alternativa |
| OEM matan servicio en segundo plano | Medio | Documentar en README; guía de batería |
| Flake de `HotlistRepositoryTest` | Bajo | Reintento en CI; investigar si falla 2 veces seguidas |
| Pérdida de keystore | Crítico | **Copia de seguridad fuera del PC** (obligatoria) |

---

## 7. Estructura del repositorio

```
Aurora Music Project/
├── app/                          # Código Android (Kotlin, Compose)
│   ├── src/main/java/…/          # Capas: data, domain, ui, player, designsystem, navigation
│   ├── src/main/res/             # Recursos (drawables, strings, layouts, widgets)
│   ├── src/test/java/            # Tests unitarios (404)
│   └── libs/                     # AAR de Spotify App Remote
├── website/                      # GitHub Pages (landing + mockup 3D)
│   ├── index.html                # Página principal
│   ├── pages/                    # mockup-3d, gallery, downloads, beta, changelog, support
│   ├── js/                       # config.js, main.js, releases.js
│   ├── css/                      # style.css
│   └── assets/                   # imágenes, favicon, logo
├── .github/                      # CI/CD + issue templates
│   ├── workflows/                # build.yml, pages.yml, validate.yml
│   └── ISSUE_TEMPLATE/           # bug_report, feature_request, general_feedback
├── docs/                         # 23 guías técnicas
├── scripts/                      # 7 scripts de publicación
├── templates/                    # Plantillas de comunicación
├── reports/                      # Quality control, delivery manifest
├── informes/                     # Informes del proyecto
├── README.md                     # Descripción + capturas + enlaces
├── README_Spotify.md             # Guía BYO para Spotify
├── CHANGELOG.md                  # Historial de versiones
├── LICENSE                       # Apache 2.0
├── NOTICE                        # Atribuciones + marcas
├── PRIVACY.md                    # Política de privacidad
├── CONTRIBUTING.md               # Cómo contribuir
├── SECURITY.md                   # Cómo reportar vulnerabilidades
└── .gitignore                    # Excluye secretos, builds, backups
```

---

*Informe generado el 2026-12-14. Actualizar al completar cada fase.*
