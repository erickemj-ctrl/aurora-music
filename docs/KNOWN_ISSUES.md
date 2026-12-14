# KNOWN ISSUES — AURORA MUSIC

> Versión 1.1 · 2026-12-06 · FASE 0 + incorporaciones FASE 3B (KI-13, KI-14)
> Versión 1.2 · 2026-12-06 · FASE 3C (KI-15, KI-16, KI-17)
> Versión 1.3 · 2026-12-07 · FASE 4 (KI-18, KI-19; KI-15 parcialmente verificado)
> Versión 1.4 · 2026-12-07 · FASE 4 — **KI-19 cerrada** (Bluetooth A2DP validado con dispositivo conectado)
> Versión 1.5 · 2026-12-08 · Bloques A–F — sin KI nuevas; **KI-18 reconfirmada** (taps perdidos + `uiautomator dump` fallidos durante la regresión); KI-19 permanece cerrada
> Registro de problemas conocidos detectados durante la auditoría del entorno
> y de los riesgos identificados en el diseño.

---

## Sección A — Problemas del entorno (detectados el 2026-12-04)

> **Nota (2026-12-06):** títulos y descripciones conservados como registro
> histórico de FASE 0; el campo **Estado** de cada KI refleja el estado real
> actual (KI-01 resuelto en FASE 1, KI-02 cerrado el 2026-12-04).

### KI-01 · 🔴 CRÍTICO — No hay JDK instalado

| Campo | Valor |
|---|---|
| **Severidad** | Crítica |
| **Detectado** | `java`, `javac` ausentes del PATH; `JAVA_HOME` vacío; sin JDK en `%ProgramFiles%`, `%ProgramFiles(x86)%`, `C:\Program Files\Java`, `%USERPROFILE%\.jdks`, ni en el registro |
| **Impacto** | **Nada compila.** Bloquea las fases 1 a 12. |
| **Solución** | `winget install EclipseAdoptium.Temurin.21.JDK` + definir `JAVA_HOME` |
| **Autorización requerida** | Sí |
| **Estado** | ✅ **RESUELTO en FASE 1 (2026-12-04/05)** — Temurin **21.0.13.1** instalado con `JAVA_HOME` en Machine (BL-01 cerrado); verificado por auditoría post-FASE 3A el 2026-12-06 (`java -version`, `where.exe java`, `gradlew --version` → Launcher/Daemon JVM 21.0.13.1). *Estado original (FASE 0): ⬜ Abierto (BL-01).* |

---

### KI-02 · 🟠 ALTA — Restos de Android Studio 2026.1.4 sin ejecutable

| Campo | Valor |
|---|---|
| **Severidad** | Alta |
| **Detectado** | Carpetas presentes: `%LOCALAPPDATA%\Google\AndroidStudio2026.1.4` y `%APPDATA%\Google\AndroidStudio2026.1.4`. Ejecutable no encontrado en ninguna ruta. Sin entradas de registro de desinstalación. |
| **Impacto** | Instalación previa incompleta o desinstalación parcial. Puede causar conflictos de configuración al reinstalar. |
| **Solución** | Antes de instalar Android Studio 2026.2.2, eliminar (o renombrar) esas dos carpetas para arrancar con configuración limpia. |
| **Autorización requerida** | Sí (borrar datos de configuración) |
| **Estado** | ✅ **CERRADO el 2026-12-04** — inspección, respaldo en `AURORA_ANDROID_STUDIO_BACKUP_20261204` y eliminación verificada con SHA-256 (1 077/1 077 archivos; ver `CHANGELOG.md` [0.1.1]). *Estado original (FASE 0): ⬜ Abierto.* |

---

### KI-03 · 🟠 ALTA — `cmdline-tools` ausente del SDK

| Campo | Valor |
|---|---|
| **Severidad** | Alta |
| **Detectado** | `C:\Users\erick\AppData\Local\Android\Sdk\cmdline-tools\` no existe |
| **Impacto** | Sin `sdkmanager` ni `avdmanager`: no se pueden instalar plataformas, system-images ni crear AVDs. Bloquea parcialmente la FASE 1 y del todo la FASE 5. |
| **Solución** | Instalar vía Android Studio (SDK Manager) o descarga directa de `dl.google.com` |
| **Autorización requerida** | Sí |
| **Estado** | ⬜ Abierto (BL-02) |

---

### KI-04 · 🟡 MEDIA — Posible conflicto de Kotlin integrado en AGP 9.x

| Campo | Valor |
|---|---|
| **Severidad** | Media |
| **Origen** | Riesgo identificado durante la investigación (no confirmado empíricamente) |
| **Impacto** | Si AGP 9.5.3 trae el plugin de Kotlin integrado por defecto, el bloque `plugins { id("org.jetbrains.kotlin.android") }` podría fallar o duplicarse. |
| **Solución** (verificada en FASE 3A) | `android.builtInKotlin=false` **y** `android.newDsl=false` en `gradle.properties`. Ambos opt-outs están sancionados por el propio AGP 9; sin ellos el plugin externo `kotlin-android` falla con `ClassCastException … BaseExtension` (error reproducido y resuelto el 2026-12-06). |
| **Verificación** | ✅ Release notes de AGP 9.0 leídas y build ejecutado (FASE 3A, 2026-12-06). |
| **Estado** | ✅ **Verificado y resuelto en FASE 3A** — los dos opt-outs están deprecados y se eliminarán en AGP 10: al actualizar AGP deberá migrarse a built-in Kotlin. |

---

### KI-05 · 🟡 MEDIA — Restricciones de los Terms of Service de Spotify

| Campo | Valor |
|---|---|
| **Severidad** | Media (riesgo legal/ToS, no técnico) |
| **Origen** | Investigación FASE 0 |
| **Impacto** | Los ToS de Spotify limitan cómo puede usarse su API: en particular, restringen el almacenamiento de contenido de audio para reproducción fuera de las aplicaciones de reproducción autorizadas. AURORA no debe ofrecer descarga ni reproducción de audio proveniente de Spotify. |
| **Solución** | Usar la API de Spotify **solo** para metadatos, búsqueda y catálogo. La reproducción real debe venir de archivos locales del dispositivo o de otra fuente autorizada. |
| **Verificación** | Revisar `https://developer.spotify.com/policy` antes de la FASE 7 |
| **Estado** | ⬜ Abierto |

---

### KI-06 · 🟡 MEDIA — Imágenes de identidad visual sin canal alfa

| Campo | Valor |
|---|---|
| **Severidad** | Media |
| **Detectado** | Ambos PNG son 24bpp **sin transparencia**: `Aurora Music_ Experiencia Musical Neón.png` (1536×1024) e `Ícono Musical Aurora Neón.png` (1254×1254) |
| **Impacto** | Un icono de launcher sin alfa mostrará un rectángulo de fondo sólido en los launchers con forma redonda/cuadrada con esquinas. |
| **Solución** | Generar variantes con fondo transparente (recorte del logo) en varios tamaños: 48/72/96/144/192 dp para `mipmap-*`. |
| **Herramienta** | GIMP, Photoshop o generación programática. |
| **Estado** | ⬜ Abierto |

---

### KI-07 · 🟡 MEDIA — Recursos limitados de la máquina

| Campo | Valor |
|---|---|
| **Severidad** | Media |
| **Detectado** | 7.7 GB de RAM · 31.5 GB libres en `C:` · GPU Intel Iris Xe |
| **Impacto** | Android Studio + emulador simultáneamente puede agotar RAM. Los builds grandes pueden quedarse sin disco. El emulador irá lento. |
| **Solución** | `org.gradle.jvmargs=-Xmx2048m`, `org.gradle.parallel=true`, `org.gradle.caching=true`, AVD con resolución reducida y `-gpu swiftshader_indirect`, `gradlew clean` entre fases, cerrar el emulador cuando no se use. |
| **Estado** | ⚠️ Mitigable — no bloquea |

---

### KI-08 · 🟢 BAJA — Variables de entorno Android vacías

| Campo | Valor |
|---|---|
| **Severidad** | Baja |
| **Detectado** | `ANDROID_HOME` y `ANDROID_SDK_ROOT` sin definir |
| **Impacto** | Gradle puede no localizar el SDK automáticamente. |
| **Solución** | Definir `ANDROID_HOME` + crear `local.properties` con `sdk.dir` (este último es suficiente para Gradle). |
| **Estado** | ⬜ Abierto (BL-04) |

---

### KI-09 · 🟢 BAJA — `adb` disponible pero fuera del PATH

| Campo | Valor |
|---|---|
| **Severidad** | Baja |
| **Detectado** | `platform-tools\adb.exe` (v37.0.1) existe, pero `adb` no responde desde cualquier terminal |
| **Impacto** | Incomodidad al depurar desde la línea de comandos. |
| **Solución** | Añadir `%LOCALAPPDATA%\Android\Sdk\platform-tools` al PATH |
| **Estado** | ⬜ Abierto |

---

### KI-10 · 🟢 BAJA — Sin AVDs creadas

| Campo | Valor |
|---|---|
| **Severidad** | Baja |
| **Detectado** | `system-images\` no existe; lista de AVDs vacía |
| **Impacto** | No hay dónde probar hasta que se cree una (FASE 5). |
| **Solución** | Tras instalar `cmdline-tools`: `sdkmanager "system-images;android-36;google_apis;x86_64"` + `avdmanager create avd` |
| **Estado** | ⬜ Abierto (BL-03) |

---

### KI-11 · 🟢 BAJA — `api.spotify.com/v1` responde 410

| Campo | Valor |
|---|---|
| **Severidad** | Baja — **no es un fallo** |
| **Detectado** | `HEAD https://api.spotify.com/v1` → HTTP 410 |
| **Interpretación** | Comportamiento esperado: la raíz del endpoint no existe como recurso y no hay token de autorización. **No indica un problema de conectividad.** |
| **Estado** | ✅ Cerrado — sin acción |

---

### KI-12 · 🟢 BAJA — `androidx.test:core` sin versión verificada

| Campo | Valor |
|---|---|
| **Severidad** | Baja |
| **Detectado** | La consulta de metadata de `androidx.test:core` falló durante la auditoría |
| **Impacto** | No se puede fijar versión en `DEPENDENCIES.md` |
| **Solución** | Consultar `https://dl.google.com/dl/android/maven2/androidx/test/core/core/maven-metadata.xml` durante la FASE 10 |
| **Estado** | ⬜ Abierto |

---

### KI-13 · 🟡 MEDIA — Si falla la escritura del tema, no se persiste *(FASE 3B, 2026-12-06)*

| Campo | Valor |
|---|---|
| **Severidad** | Media |
| **Detectado** | Diseño de `AuroraAppViewModel.setThemeMode`: el estado cambia **inmediatamente** en pantalla y en paralelo se lanza `themePreferences.setThemeMode(mode)` dentro de un `try/catch`. |
| **Impacto** | Si DataStore no puede escribir (almacén lleno, corrupción, E/S), el tema elegido **sigue vigente en memoria durante esa sesión** pero no sobrevive al reinicio (vuelve al último guardado o a DARK). |
| **Solución** | Mantener el `catch` (un fallo de persistencia nunca debe romper la interfaz). Mejoras futuras: reintento con backoff, aviso al usuario o `DataStore` con corrección de errores — **no implementadas en FASE 3B**. |
| **Verificación** | Solo se pudo probar el camino de éxito (pruebas unitarias 10/10); el fallo de escritura **no está probado en ejecución**. |
| **Estado** | ⬜ Abierto — limitación aceptada y documentada |

---

### KI-14 · 🟢 BAJA — Pruebas de DataStore limitadas en Windows *(FASE 3B, 2026-12-06)*

| Campo | Valor |
|---|---|
| **Severidad** | Baja (solo afecta a las pruebas JVM en este equipo) |
| **Detectado** | Empíricamente: en Windows, DataStore escribe con `Files.move(..., ATOMIC_MOVE)`, que **no reemplaza un destino ya existente** en la JVM de Windows → la 2ª escritura sobre el mismo fichero lanza `Unable to rename … This likely means that there are multiple instances of DataStore for this file`. |
| **Impacto** | **Ninguno en el dispositivo real** (Linux/ext4 usa `rename()`, que sí sustituye el archivo). Solo obliga a diseñar las pruebas con **un fichero temporal por escritura** (`ThemePreferencesRepositoryTest`). |
| **Solución** | Adoptada en las pruebas: una escritura por fichero; «reabrir» = nuevo alcance sobre el mismo archivo. Documentado en `TECHNICAL_DECISIONS.md` D-19.1 y `BUILD_INSTRUCTIONS.md` §6. |
| **Verificación** | ✅ Causa raíz confirmada con una prueba diagnóstica (borrado temporal → 2ª escritura correcta) el 2026-12-06; la prueba desechable se eliminó después. |
| **Estado** | ⚠️ Conocido — no requiere acción en el código de producción |

---

### KI-15 · 🟡 MEDIA — La lectura real de MediaStore no está probada en dispositivo *(FASE 3C, 2026-12-06)*

| Campo | Valor |
|---|---|
| **Severidad** | Media (limitación de validación) |
| **Detectado** | No hay dispositivo ni emulador conectado (`adb devices` vacío, sin system-images) — BL-03. |
| **Impacto** | `MediaStoreAudioDataSource`, la concesión/denegación de permisos en pantalla, las carátulas con Coil, la reacción al cambio de permiso y el `ContentObserver` están **implementados y compilados pero NO probados en ejecución**. Podrían existir diferencias entre fabricantes (columnas ausentes, volumen externo no primario, `albumart/{id}` no resoluble). |
| **Solución** | Prueba en dispositivo real cuando BL-03 se levante: concesión, denegación, denegación permanente, biblioteca vacía, biblioteca con música, búsqueda, carátulas y cambio de contenido multimedia. **No se afirma prueba visual ni de lectura hasta entonces.** |
| **Verificación actual** | ✅ 46/46 pruebas unitarias (lógica pura y mapeo); `assembleDebug` en verde; manifiesto fusionado con los dos permisos correctos. ⛔ Sin prueba en dispositivo. |
| **Estado** | ⬜ Abierto — pendiente de dispositivo (BL-03) |
| **Actualización (FASE 4, 2026-12-07)** | 🟡 **Parcialmente verificado en dispositivo real** (Xiaomi `bab28ac9`, Android 12): la biblioteca cargó **40 pistas reales** con recuentos, búsqueda, carátulas visibles y **reproducción efectiva** de las URIs `content://` (metadata correcta en `dumpsys media_session` y en la notificación). Siguen **sin provocar** en ejecución: concesión/denegación/denegación permanente del permiso en pantalla, biblioteca vacía y reacción del `ContentObserver` a cambios externos. |

---

### KI-16 · 🟢 BAJA — Carátulas: no todos los archivos tienen carátula local *(FASE 3C, 2026-12-06)*

| Campo | Valor |
|---|---|
| **Severidad** | Baja |
| **Detectado** | MediaStore no garantiza carátula: `content://media/external/audio/albumart/{albumId}` puede no resolver para álbumes sin imagen, archivos sin `ALBUM_ID` o álbumes recién indexados. `MediaStore.Audio.Albums.ALBUM_ART` está **obsoleto desde API 29** (documentación oficial: usar `loadThumbnail`, API 29+, que exige el id de fila del álbum). |
| **Impacto** | La fila puede mostrar el **sustituto visual** (gradiente + icono del Design System) en lugar de una imagen. No es un error: es el comportamiento previsto. |
| **Solución** | `TrackRow` dibuja primero el gradiente y encima `AsyncImage`; si la URI es `null` o la carga falla, se ve el sustituto. **Sin descargas de red** (regla de la fase). Futuro: `ContentResolver.loadThumbnail()` (API 29+) cuando haya fila/álbum resoluble. |
| **Verificación** | ✅ Compilado y con fallback cubierto por diseño. ⛔ No probado en dispositivo (KI-15). |
| **Estado** | ⬜ Abierto — limitación aceptada y documentada |

---

### KI-17 · 🟢 BAJA — Playlists: sección visual sin implementar *(FASE 3C, 2026-12-06)*

| Campo | Valor |
|---|---|
| **Severidad** | Baja |
| **Detectado** | La Biblioteca muestra cuatro categorías; Playlists no tiene implementación real en FASE 3C (no hay `MediaStore.Audio.Playlists` ni Room). |
| **Impacto** | La tarjeta muestra **«Próximamente»** en lugar de un recuento. **No se simulan listas de reproducción reales** ni se mezclan datos ficticios con los resultados reales. |
| **Solución** | Dejar la tarjeta como marcador visual (ya marcada) y abordar playlists en una fase posterior con autorización. |
| **Verificación** | ✅ Compilado; la tarjeta no es clicable y el texto «Próximamente» procede de `strings.xml`. |
| **Estado** | ⬜ Abierto — fuera del alcance de FASE 3C |

---

### KI-18 · 🟢 BAJA — Los taps sintéticos de ADB se pierden en MIUI *(FASE 4, 2026-12-07)*

| Campo | Valor |
|---|---|
| **Severidad** | Baja (solo afecta a la automatización de pruebas; **no es un defecto de la app**) |
| **Detectado** | Durante la validación física de FASE 4, `input tap` sobre el Xiaomi (MIUI V14.0.3.0) falló de forma intermitente (~30–50 % de los intentos): el comando termina con éxito pero la UI no reacciona. También se detectó un error propio de validación: reutilizar coordenadas de una pantalla estando en otra. |
| **Impacto** | Los flujos de validación pueden reportar falsos negativos si se asume que un tap funcionó. **Ninguno en uso normal de la app** (los toques reales de un dedo no se ven afectados). |
| **Solución** | Adoptada en la validación: **reintentar con verificación** usando `uiautomator dump` (leer `text`/`content-desc` del nodo esperado) antes de dar un paso por bueno, y **comprobar la pantalla activa** antes de reutilizar coordenadas. Documentado en `BUILD_INSTRUCTIONS.md` §3.3. |
| **Verificación** | ✅ Reproducido y confirmado en FASE 4 (varios taps perdidos detectados y repetidos; ningún fallo reproducible de la UI se derivó de ello). **Reconfirmado el 2026-12-08** durante la regresión de los Bloques B–E: además de taps perdidos, se observaron `uiautomator dump` que devuelven error en vez de XML (lo que parecía un «botón no encontrado» inexistente); solución: **reintentar el dump hasta obtener XML válido** y luego reintentar el tap. |
| **Estado** | ⚠️ Conocido — limitación de la herramienta, sin acción en el código |

---

### KI-19 · ✅ CERRADA — Salida Bluetooth (A2DP) validada en dispositivo *(FASE 4, 2026-12-07; cerrada el mismo día)*

| Campo | Valor |
|---|---|
| **Severidad** | Media (limitación de validación) — **resuelta** |
| **Detectado** | `dumpsys bluetooth_manager` durante la primera validación de FASE 4: `state: ON`, **pero A2DP `Disconnected` y `mActiveDevice: null`**; había dispositivos emparejados pero **ninguno conectado**. |
| **Impacto (entonces)** | Los controles de Bluetooth (siguiente/anterior/play-pausa desde el dispositivo externo) estaban **implementados por Media3 y compilados, pero NO probados en ejecución**. |
| **Solución** | Conectar un dispositivo A2DP y repetir la prueba. **Ejecutado el mismo 2026-12-07** con el auricular **TG-227** (`65:E3:A5:B8:A1:D1`) conectado, sin tocar MIUI, ajustes ni emparejamientos. |
| **Verificación** | ✅ **APROBADA** con evidencia: perfil A2DP `Connected` + `mActiveDevice` correcto; `STREAM_MUSIC → Devices: bt_a2dp`; AudioFlinger con `AUDIO_DEVICE_OUT_BLUETOOTH_A2DP` en `Standby: no` mientras reproducía; play/pausa/reanudar, siguiente/anterior, notificación y pantalla bloqueada OK; **desconexión del adaptador → la reproducción se pausó sola** (audio becoming noisy) y al reconectar el TG-227 se restableció la ruta A2DP. App sin crashes durante toda la prueba. Detalle en `PROJECT_STATUS.md` §13. |
| **Estado** | ✅ **Cerrada** — apartado **APROBADO** (el informe B queda en **20/20**) |

---

## Sección B — Riesgos de diseño

### R-01 · Kotlin 2.5.0 es un release de 2 días

Publicado el 2026-12-02. Puede contener defectos recientes.
**Mitigación**: si aparecen problemas, retroceder a Kotlin 2.4.21 (línea soportada
hasta diciembre de 2027) sin afectar al resto del stack.

### R-02 · AGP 9.5.3 es una rama mayor reciente

Los cambios de AGP 8 → 9 incluyen la migración de Kotlin integrado y cambios en el
DSL. **Mitigación**: verificar KI-04 antes de generar el proyecto; documentar
cualquier desviación en `CHANGELOG.md`.

### R-03 · Coil 2.7.0 vs Coil 3.6.3

Se eligió Coil 2 por madurez. Coil 3 es la rama activa y eventualmente dejará de
recibir parches la 2.x. **Mitigación**: encapsular el cargador de imágenes en una
interfaz propia para poder migrar sin tocar la UI.

### R-04 · Retrofit 2.12.0 vs 3.0.0

Se eligió 2.12.0 por estabilidad. **Mitigación**: usar solo la API `@GET/@POST` +
`suspend` + converter, que es común a ambas versiones.

### R-05 · Sin emulador funcional hasta la FASE 5

No se puede validar visualmente nada hasta que exista un AVD.
**Mitigación**: adelantar la creación del AVD a la FASE 1 si el usuario lo autoriza.

### R-06 · Metadatos dependientes de un tercero (MusicBrainz)

Si MusicBrainz cambia su API o banea la IP, la app perderá enriquecimiento de datos.
**Mitigación**: caché permanente en Room; la app debe funcionar sin red.

---

## Sección C — Resumen

| ID | Problema | Severidad | Estado |
|---|---|---|---|
| KI-01 | Sin JDK | 🔴 Crítica | ✅ Resuelto en FASE 1 (Temurin 21.0.13.1) |
| KI-02 | Restos de Android Studio | 🟠 Alta | ✅ Cerrado el 2026-12-04 |
| KI-03 | Sin `cmdline-tools` | 🟠 Alta | ⬜ Abierto |
| KI-04 | Kotlin integrado en AGP 9 | 🟡 Media | ✅ Verificado y resuelto en FASE 3A |
| KI-05 | ToS de Spotify | 🟡 Media | ⬜ Revisar en FASE 7 |
| KI-06 | PNG sin alfa | 🟡 Media | ⬜ Abierto |
| KI-07 | RAM/disco justos | 🟡 Media | ⚠️ Mitigable |
| KI-08 | `ANDROID_HOME` vacío | 🟢 Baja | ⬜ Abierto |
| KI-09 | `adb` fuera de PATH | 🟢 Baja | ⬜ Abierto |
| KI-10 | Sin AVD | 🟢 Baja | ⬜ Abierto |
| KI-11 | Spotify 410 | 🟢 Baja | ✅ Cerrado |
| KI-12 | `androidx.test:core` sin verificar | 🟢 Baja | ⬜ Abierto |
| KI-13 | Escritura del tema fallida no persiste (FASE 3B) | 🟡 Media | ⬜ Abierto — limitación aceptada |
| KI-14 | Pruebas de DataStore limitadas en Windows (FASE 3B) | 🟢 Baja | ⚠️ Conocido — sin impacto en dispositivo |
| KI-15 | Lectura real de MediaStore sin probar en dispositivo (FASE 3C) | 🟡 Media | 🟡 Parcialmente verificado en FASE 4 (2026-12-07): biblioteca, búsqueda, carátulas y reproducción reales en el Xiaomi (40 pistas). Persisten la concesión/denegación de permisos en pantalla y el `ContentObserver` sin provocar |
| KI-16 | Carátulas: no todos los archivos tienen imagen local (FASE 3C) | 🟢 Baja | ⬜ Abierto — fallback visual previsto (observado en uso real) |
| KI-17 | Playlists: sección visual sin implementar (FASE 3C) | 🟢 Baja | ⬜ Abierto — fuera de alcance |
| KI-18 | Taps sintéticos de ADB intermitentes en MIUI (FASE 4) | 🟢 Baja | ⚠️ Conocido — limitación de la herramienta, no de la app |
| KI-19 | Salida Bluetooth (A2DP) sin validar (FASE 4) | 🟡 Media | ✅ **Cerrada** (2026-12-07): A2DP validado con TG-227 conectado → informe B **20/20** (ver `PROJECT_STATUS.md` §13) |
