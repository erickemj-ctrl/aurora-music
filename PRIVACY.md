# Política de privacidad — Aurora Music

Aurora Music es un reproductor local-first, sin cuentas del proyecto, sin publicidad y sin analítica. Esta nota describe qué datos se procesan y qué sale del dispositivo.

Última actualización: 13 de diciembre de 2026.

## Qué se queda en tu dispositivo

- Tu biblioteca de audio se lee de MediaStore y de las carpetas que tú autorices (SAF). Los archivos no se modifican ni se suben a ningún servidor.
- Ajustes, Hotlist, ordenación y preferencias se guardan localmente (DataStore).
- Si conectas Spotify, la sesión (tokens) se guarda **cifrada** con una clave en el Android Keystore del dispositivo. El `client_secret` no existe: el login usa PKCE con un identificador público de aplicación.
- Las letras buscadas en línea se guardan en una caché local de la app (carpeta interna del almacenamiento privado).

## Qué sale a internet (y cuándo)

| Destino | Qué datos | Cuándo |
|---|---|---|
| `api.spotify.com` / `accounts.spotify.com` | Tu solicitud de login (en el navegador) y las consultas de catálogo con tu token | Solo si conectas Spotify y usas su segmento/buscador |
| La app oficial de Spotify (App Remote) | Órdenes de reproducción (play/pausa/…) y la lectura de su estado | Solo al reproducir/controlar Spotify desde Aurora; el audio lo reproduce la app de Spotify |
| `lrclib.net` | Título, artista, álbum y duración de la pista en reproducción | **Solo** si pulsas «Buscar en línea» en la capa de letra |
| CDNs de imágenes de Spotify (`i.scdn.co`) | La solicitud de la carátula (sin identificadores de Aurora) | Al mostrar carátulas de Spotify |

No se envía tu biblioteca local, tu historial de reproducción, tu ubicación ni ningún identificador publicitario. No hay SDKs de analítica ni de publicidad.

## Tu control

- **Desconectar Spotify** borra la sesión guardada en el dispositivo.
- **Desinstalar la app** elimina sus datos locales (ajustes, Hotlist, caché de letras y tokens) junto con sus claves criptográficas.
- En Android puedes revocar los permisos (música) en cualquier momento en Ajustes del sistema; Aurora mostrará su pantalla de acceso y no leerá nada.

## Responsables y cambios

Aurora Music es un proyecto open-source sin servicio en servidor: no existe una base de datos del proyecto con datos de usuario. Si esta nota cambia, se anunciará en el registro de cambios (`CHANGELOG.md`). Preguntas sobre privacidad: abre un *issue* en el repositorio.
