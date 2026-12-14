# Usar tu cuenta de Spotify Premium en Aurora (BYO — Bring Your Own app)

Aurora es gratuita y de código abierto. Spotify solo permite que cada app
(en nivel Personal, antes «modo desarrollo») autorice a **5 usuarios**. Por
eso Aurora trae un Client ID incluido que solo funciona para las cuentas de
su lista; para usar **tu** cuenta Premium necesitas registrar tu propia app
de Spotify (gratis, unos 5 minutos) y pegar su Client ID en Aurora. Nunca
necesitarás un `client_secret`: Aurora usa PKCE, pensado para apps públicas.

Necesitas: cuenta de Spotify **Premium** (la reproducción —también por App
Remote— no suena en cuentas gratuitas) y unos minutos en el navegador.

## Paso a paso

1. Entra en <https://developer.spotify.com/dashboard> e inicia sesión.
2. **Create app** (nombre/descripción cualesquiera). Guarda el **Client ID**
   que muestra (32 caracteres hexadecimales).
3. En los ajustes de tu app, añade como **Redirect URI** exactamente:
   `aurora-music://auth-callback`
4. En **User Management**, añade tu correo de Spotify (y el de cada persona
   que vaya a usar Aurora con esta app; máximo 5 en el nivel Personal).
5. En la misma pantalla de ajustes, sección **Android**, registra:
   - Package name: `com.auroramusic.app`
   - SHA-1 fingerprint de la build que vayas a instalar:
     - APK de depuración publicada en este repo (clave debug):
       `92:C6:1D:DA:6A:04:63:27:1C:44:17:7C:07:AC:B5:97:A9:66:CD:BD`
     - APK release firmada de la beta (clave release del proyecto):
       `9A:C8:20:2D:88:B4:F7:89:F6:FE:4B:31:7D:FA:BD:31:12:E2:42:76`
       Ojo: si instalas la release, registra **esta** huella en tu app de
       Spotify; la de depuración es solo para builds debug compiladas.
     - Si compilas tú la app, la huella de **tu** clave (debug o release):
       ```bash
       keytool -list -v -keystore ~/.android/debug.keystore \
         -alias androiddebugkey -storepass android -keypass android
       ```
6. En Aurora: **Ajustes → Spotify → Client ID de Spotify (el tuyo)** → pega
   tu Client ID → **Guardar**. Si tenías sesión con otro Client ID, Aurora la
   cierra (los tokens no valen entre apps distintas).
7. Pulsa **Conectar con Spotify**, inicia sesión en el navegador y acepta
   los permisos. Aurora vuelve sola y muestra «Conectado».

Listo: tu biblioteca, búsqueda, Hotlist de Spotify y reproducción por
App Remote funcionan con tu cuenta, sin depender de la app del proyecto.

## Problemas frecuentes

- **«Tu cuenta de Spotify no está registrada en esta app…»** en Aurora →
  falta tu correo en *User Management* de tu app (paso 4). Añádelo y
  reconecta (Desconectar → Conectar).
- **«No se pudo conectar con Spotify. Reconecta tu cuenta…»** al reproducir →
  casi siempre la huella/pacote del paso 5 no coincide con la APK instalada
  en ese teléfono (App Remote verifica la identidad Android). Revisa que
  registraste la SHA-1 de *esa* build (debug vs release difieren).
- **La playlist sale pero no se puede abrir su contenido** («Esta playlist
  no es tuya…») → limitación del nivel Personal: solo se puede leer el
  contenido de playlists/álbumes propios o guardados por ti.
- **No suena nada con cuenta gratuita** → esperado: la reproducción exige
  Premium (la app también muestra el aviso de Premium).
- **Cambiaste el Client ID y Spotify no reconoce la sesión** → normal: los
  tokens pertenecen a la app anterior. Desconecta y vuelve a conectar.

## Notas para mantenedores

- El Client ID incluido por defecto solo sirve para las cuentas de la lista
  del dashboard del proyecto. No compartas ningún `client_secret` (Aurora no
  lo usa ni lo necesita; PKCE hace innecesario cualquier secreto en la APK).
- Scopes que solicita Aurora: `playlist-read-private`,
  `playlist-read-collaborative`, `user-library-read`,
  `user-read-playback-state`, `user-modify-playback-state`,
  `user-follow-read`, `app-remote-control`.
- Si algún día se publica una build release firmada, su SHA-1 pública debe
  añadirse aquí para que cada usuario la registre en su app.
