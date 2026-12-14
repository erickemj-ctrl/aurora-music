# Registro de cambios

Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/).
El proyecto sigue [versionado semántico](https://semver.org/lang/es/) en su serie 0.x (API inestable hasta 1.0).

## [Sin publicar]

## [0.1.0-beta.1] - 2026-12-13

Primera beta pública: reproductor local completo, integración real con Spotify (catálogo, búsqueda, App Remote, Hotlist propia), widgets, sistema Ambiental/Plano y letras opcionales, en build release firmada.

### Añadido

- **Reproductor local**: cola con Media3/MediaSession, shuffle y repetición, scrubbing, pantalla completa y mini reproductor con progreso fino.
- **Biblioteca local**: MediaStore más carpetas adicionales por SAF, ordenación, secciones (Canciones/Álbumes/Artistas) con carátulas y conteos, buscador local.
- **Hotlist**: lista personal persistente con añadidos por aparición (duplicados permitidos) y reproducción directa.
- **Widgets de inicio** (Glance, compacto y ampliado) con el estado unificado local/Spotify y acciones reales (play/pausa/siguiente/anterior).
- **Apariencia**: modos de app *Ambiental dinámico* (fondo, hero, mini y wordmark tintados por la carátula actual, local o de Spotify) y *Plano neutro* (`#181C27`); temas de widgets curados a 5 en el selector.
- **Spotify por PKCE** (sin `client_secret`): login en navegador, tokens cifrados en el dispositivo, Client ID propio opcional (BYO) con guía paso a paso.
- **Biblioteca de Spotify dentro de la Biblioteca**: índice con tarjetas Canciones/Álbumes/Artistas/Playlists, buscador por secciones, detalle de listas/álbumes/artistas, guardadas y seguidos.
- **Reproducción remota oficial (App Remote)**: play/pausa/siguiente/anterior/seek/shuffle/repeat, suscripción a `PlayerState`, reproducción con contexto y salto por índice, cola de Spotify visible con salto directo y menú contextual (reproducir / añadir a continuación / Hotlist).
- **Hotlist de Spotify**: almacén independiente con corazones en filas, mini y reproductor completo.
- **Inicio enriquecido**: hero dinámico con la reproducción actual, canciones recientes tocables y franja «Tu Spotify».
- **Letras opcionales**: botón en el reproductor; `.lrc` local junto al audio, caché propia y búsqueda en LRCLIB solo bajo demanda, con sincronización línea a línea.
- **Release firmada** con clave propia fuera del repo, R8/shrink y reglas específicas para el SDK de App Remote, Room/WorkManager y Gson.

### Cambios

- El selector de temas de widgets pasa de 12 opciones a 5 curadas; los valores archivados ya guardados migran al leer al curated más cercano sin reescribir el almacenamiento.
- El icono de letra vive junto al corazón en la fila de información del reproductor (antes en la cabecera).
- Mensaje específico «cuenta de Spotify no registrada» (403 del dashboard) en lugar del genérico HTTP.

### Corregido

- Paginación de la API de Spotify: `optString("next")` con JSON `null` rompía las listas.
- Detalle de playlist en modo desarrollo: endpoint `/items` (el de `/tracks` fue retirado en 2026) y conteos desde `items.total`.
- Crash de la release al abrir: R8 rompía `WorkDatabase` (Room vía WorkManager) y el constructor por reflexión del localizador de Spotify.
- Búsqueda de letras con duraciones extremas: LRCLIB responde 400 (no 404); el cliente ahora clasifica bien y reintenta sin duración.

### Limitaciones conocidas

- Ver «Limitaciones conocidas» en `README.md` (BYO de Spotify, Premium para el remoto, letras según `.lrc`/LRCLIB, interfaz solo en español).
