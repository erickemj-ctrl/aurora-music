# API CONFIGURATION — AURORA MUSIC

> Versión 1.0 · 2026-12-04 · FASE 0
> Todas las APIs de este documento fueron **verificadas** (HTTP + documentación oficial)
> el 2026-12-04. No hay endpoints ni flujos inventados.

---

## 1. Resumen de integraciones

| API | Uso en AURORA | Autenticación | ¿Requiere clave? | Estado |
|---|---|---|---|---|
| **MusicBrainz** | Metadatos de artistas, álbumes, canciones | Ninguna (con User-Agent obligatorio) | No | ✅ Verificada |
| **Cover Art Archive** | Carátulas de álbumes | Ninguna | No | ✅ Verificada |
| **Spotify Web API** | Búsqueda, catálogo, recomendaciones | OAuth 2.0 con **PKCE** | Sí (Client ID) | ✅ Verificada |
| **Open-Meteo** | Referencia (no forma parte del alcance) | Ninguna | No | ✅ Verificada (solo referencia) |

---

## 2. MusicBrainz

**Base URL:** `https://musicbrainz.org/ws/2/`
**Documentación:** `https://musicbrainz.org/doc/MusicBrainz_API`
**Rate limiting:** `https://musicbrainz.org/doc/MusicBrainz_API/Rate_Limiting`

### 2.1 Requisitos

- **User-Agent obligatorio** en cada petición. Sin él se recibe `403`.
  Formato recomendado: `AuroraMusic/1.0 ( correo@dominio.com )`
- **1 petición por segundo** por dirección IP. La documentación oficial advierte
  que las peticiones que lo superen pueden recibir `503`.
- El código de estado `204` significa *no encontrado* (no es un error de red).

### 2.2 Endpoints usados

| Endpoint | Método | Uso |
|---|---|---|
| `/ws/2/recording?query=...&fmt=json&limit=N` | GET | Buscar canciones |
| `/ws/2/release?query=...&fmt=json&limit=N` | GET | Buscar álbumes |
| `/ws/2/artist?query=...&fmt=json&limit=N` | GET | Buscar artistas |
| `/ws/2/recording/{mbid}?inc=releases+artist-credits&fmt=json` | GET | Detalle de una canción |
| `/ws/2/release/{mbid}?inc=recordings+artist-credits&fmt=json` | GET | Detalle de un álbum |
| `/ws/2/artist/{mbid}?inc=release-groups+aliases&fmt=json` | GET | Detalle de un artista |

> `fmt=json` es obligatorio para obtener JSON (por defecto devuelve XML).

### 2.3 Ejemplo de petición

```http
GET /ws/2/recording?query=artist:%22Radiohead%22%20AND%20recording:%22Creep%22&fmt=json&limit=5
User-Agent: AuroraMusic/1.0 ( tu@correo.com )
Accept: application/json
```

### 2.4 Estrategia de uso en AURORA

- Caché agresiva en Room: un mismo `mbid` **nunca** se vuelve a pedir.
- Cola serial con delay ≥ 1000 ms entre peticiones (implementar en `core:network`).
- Los fallos de MusicBrainz **no rompen** la UI: se muestra el dato local si existe.

---

## 3. Cover Art Archive

**Base URL:** `https://coverartarchive.org/`
**Documentación:** `https://musicbrainz.org/doc/Cover_Art_Archive`

### 3.1 Endpoint principal

| Endpoint | Devuelve |
|---|---|
| `GET /release/{mbid}` | JSON con la lista de imágenes disponibles |
| `GET /release/{mbid}/front-500` | Imagen JPEG/PNG de la portada (500 px) |
| `GET /release/{mbid}/front` | Portada en tamaño original |

### 3.2 Notas

- Responde con redirección (`307`/`302`) hacia el almacén de imágenes.
- **No** exige User-Agent, pero conviene enviar el mismo que MusicBrainz.
- `404` = no hay carátula para ese `mbid` (situación normal, no es un error).
- Las imágenes son pesadas → usar **Coil** con caché en disco y placeholders.

### 3.3 Estrategia

1. Buscar carátula por `release mbid` de MusicBrainz.
2. Si `404`, recurrir a la carátula del artwork local o a un placeholder.
3. Guardar la URL resuelta en Room para no repetir la consulta.

---

## 4. Spotify Web API

**Base URL:** `https://api.spotify.com/v1/`
**Autorización:** `https://accounts.spotify.com/`
**Documentación oficial verificada:** `https://developer.spotify.com/documentation/web-api/tutorials/code-pkce-flow`

### 4.1 Flujo elegido: Authorization Code con **PKCE**

Se eligió PKCE (no *Client Credentials* ni *Implicit*) porque:

- PKCE **no requiere client secret**, por lo que es seguro en una app distribuida.
- *Implicit grant* está **deprecated** por Spotify.
- *Client Credentials* solo da acceso a catálogo sin usuario (no sirve para
  playlists, favoritos ni estado del usuario).

#### Pasos del flujo PKCE

```
1. GET  https://accounts.spotify.com/authorize
        ?client_id=...
        &response_type=code
        &redirect_uri=com.auroramusic.app://callback
        &scope=user-read-private user-read-email playlist-read-private
        &code_challenge=...
        &code_challenge_method=S256

2. El usuario autentica en el navegador de Spotify.

3. Spotify redirige a: com.auroramusic.app://callback?code=...

4. POST https://accounts.spotify.com/api/token
        Content-Type: application/x-www-form-urlencoded
        grant_type=authorization_code
        &code=...
        &redirect_uri=com.auroramusic.app://callback
        &client_id=...
        &code_verifier=...

5. Respuesta: { access_token, token_type, expires_in, refresh_token, scope }

6. GET  https://accounts.spotify.com/api/token   (para refrescar)
        grant_type=refresh_token&refresh_token=...&client_id=...
```

#### `code_challenge` (S256)

```
code_verifier  = base64url(random 43–128 bytes)
code_challenge = base64url(SHA256(code_verifier ASCII))
```

El `code_verifier` se guarda en **DataStore** hasta completar el intercambio.

### 4.2 Alcance mínimo (`scope`)

| Scope | Necesario para |
|---|---|
| `user-read-private` | Datos del perfil |
| `user-read-email` | Email del perfil |
| `playlist-read-private` | Listas del usuario |
| `user-library-read` | Canciones guardadas |

> Pedir **solo** los scopes estrictamente necesarios (principio de mínimo privilegio).

### 4.3 Endpoints usados (previstos)

| Endpoint | Método | Uso |
|---|---|---|
| `/v1/search?q=...&type=track,album,artist&limit=N` | GET | Búsqueda global |
| `/v1/tracks/{id}` | GET | Detalle de canción |
| `/v1/albums/{id}` | GET | Detalle de álbum |
| `/v1/artists/{id}` | GET | Detalle de artista |
| `/v1/artists/{id}/top-tracks?market=XX` | GET | Canciones destacadas |
| `/v1/me` | GET | Perfil del usuario |
| `/v1/me/player` | GET | Estado de reproducción |

### 4.4 Manejo de errores

| Código | Significado | Acción |
|---|---|---|
| `401` | Token expirado/inválido | Refrescar token y reintentar una vez |
| `403` | Scope insuficiente | Pedir el scope en la siguiente autorización |
| `404` | Recurso no existe | Mostrar estado vacío |
| `410` | Endpoint obsoleto / sin token | **Verificado el 2026-12-04**: `HEAD /v1` devuelve 410 sin autorización. Comportamiento esperado. |
| `429` | Rate limit | Respetar el header `Retry-After` |

### 4.5 Configuración en la app

```properties
# local.properties (NO versionar)
SPOTIFY_CLIENT_ID=xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
```

```kotlin
// BuildConfig generado en FASE 7
SPOTIFY_CLIENT_ID
SPOTIFY_REDIRECT_URI = "com.auroramusic.app://callback"
```

> ⚠️ El Client ID **no es un secreto** (PKCE existe precisamente para eso), pero
> conviene no fijarlo en un repositorio público. Ver `KNOWN_ISSUES.md` (KI-05).

---

## 5. Open-Meteo (solo referencia)

**Base URL:** `https://api.open-meteo.com/`
**Estado:** ✅ HTTP 200 verificado el 2026-12-04.

No forma parte del alcance de AURORA MUSIC. Se documenta únicamente como
referencia de una API pública sin clave, sin rate limiting agresivo y con
respuesta JSON simple.

---

## 6. Configuración de red común (`core:network`)

```kotlin
// Interceptor obligatorio para todas las llamadas
User-Agent: AuroraMusic/1.0 ( contact@auroramusic.app )
Accept: application/json
```

| Ajuste | Valor |
|---|---|
| Timeout de conexión | 15 s |
| Timeout de lectura | 30 s |
| Reintentos | 2 (solo en errores 5xx y `UnknownHostException`) |
| Caché OkHttp | 10 MB en disco |
| Logging | Solo en `BuildConfig.DEBUG` |
| Certificados | Predeterminados del sistema (sin `trustAll` en producción) |

---

## 7. Orden de configuración por fase

| Fase | Acción |
|---|---|
| FASE 1 | Crear `local.properties` (solo `sdk.dir`) y `.env`/`local.properties` vacío |
| FASE 3 | Definir las interfaces de MusicBrainz + Cover Art (sin clave) |
| FASE 6 | Implementar clientes MusicBrainz + Cover Art con cola y caché |
| FASE 7 | Solicitar Client ID en Spotify Developer Dashboard → configurar PKCE |
| FASE 11 | Verificar que no hay secretos en el APK de release |

---

## 8. Checklist de seguridad

- [ ] Ningún token se guarda en log en modo release
- [ ] `refresh_token` guardado solo en DataStore (cifrado con EncryptedDataStore si aplica)
- [ ] `local.properties` en `.gitignore`
- [ ] `*.jks` y `keystore/` en `.gitignore`
- [ ] `SPOTIFY_CLIENT_ID` no hardcodeado en un repositorio público
- [ ] User-Agent de MusicBrainz presente en **todas** las peticiones
- [ ] Delay ≥ 1 s entre peticiones a MusicBrainz
- [ ] Revisión de los ToS de Spotify antes de la FASE 7 (ver KI-05)
