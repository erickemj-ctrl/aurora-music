# PROJECT STATUS — AURORA MUSIC

> **Fase actual: FASE 3B (Navegación + DataStore + Hilt + KSP + Biblioteca) — COMPLETADA**
> Última actualización: 2026-12-06
> Documento vivo: se actualiza al cierre de cada fase.
> Nota: el tablero de la §2 conserva la numeración original (0–12) de FASE 0; el
> protocolo vigente renumeró las fases (1 = entorno JDK, 2 = SDK, 3A = proyecto…).
> Los resultados de FASE 3A están en la §9; los de FASE 3B en la §10.

---

## 1. Resumen del proyecto

| Campo | Valor |
|---|---|
| Nombre | AURORA MUSIC |
| Tipo | Reproductor de música premium para Android |
| Lenguaje | Kotlin + Jetpack Compose |
| Package | `com.auroramusic.app` |
| Mínimo SDK | API 30 (Android 11) |
| Target/Compile SDK | 37 (ver `TECHNICAL_DECISIONS.md`, decisión D-05) |
| Arquitectura | Clean Architecture + MVVM |
| Ubicación | `C:\Users\erick\Desktop\Proyecto Aurora` |
| Identidad visual | `C:\Users\erick\Desktop\Proyecto Aurora\Identidad Visual` |
| Código escrito hasta ahora | **Proyecto Gradle + design system + pantalla demo** (FASE 3A) + **navegación, tema persistido, Hilt/KSP y Biblioteca** (FASE 3B, 2026-12-06) + **biblioteca musical real con MediaStore, permisos y carátulas** (FASE 3C, 2026-12-06) + **motor de reproducción Media3/ExoPlayer + MediaSessionService** (FASE 4, 2026-12-07) |

---

## 2. Tablero de fases

> **Renumeración (protocolo vigente):** FASE 1 = entorno JDK · FASE 2 = SDK/IDE ·
> **FASE 2.1 = entorno/SDK (✅ completada 2026-12-06)** ·
> **FASE 3A = proyecto + identidad visual (✅ completada 2026-12-06)** ·
> **FASE 3B = navegación + tema persistido + Hilt/KSP + Biblioteca (✅ completada 2026-12-06)** ·
> **FASE 3C = biblioteca musical real (MediaStore + permisos + repositorio) (✅ completada 2026-12-06)** ·
> **FASE 4 = motor de reproducción Media3/ExoPlayer + MediaSessionService (✅ completada 2026-12-07)**.
> La numeración original 0–12 de FASE 0 se conserva a continuación.

| Fase | Nombre | Estado | Bloqueada por |
|---|---|---|---|
| **0** | Auditoría del entorno, investigación y planificación | **✅ COMPLETADA** | — |
| **2.1** | Entorno y SDK (JDK 21, Android Studio 2026.2.2, SDK API 37) | **✅ COMPLETADA** (2026-12-06) | — |
| **3A** | Creación del proyecto + fundamentos de identidad visual | **✅ COMPLETADA** (2026-12-06) | — |
| **3B** | Navegación + DataStore + Hilt + KSP + Biblioteca | **✅ COMPLETADA** (2026-12-06) | — |
| **3C** | Biblioteca musical real: MediaStore + permisos + repositorio | **✅ COMPLETADA** (2026-12-06) *(sin prueba en dispositivo — BL-03)* | — |
| 3 | Capa de datos (Room, DataStore, repositorios) | ⬜ PENDIENTE | FASE 3C ✅ (DataStore y repositorios ya existen; falta Room) |
| **4** | Reproducción (Media3/ExoPlayer + MediaSessionService) | **✅ COMPLETADA** (2026-12-07) *(validada en dispositivo físico; salida Bluetooth A2DP validada el mismo día con dispositivo conectado — KI-19 cerrado, ver §13; **2026-12-08**: añadido el botón/vista de cola del Bloque B y la corrección de rendimiento de Biblioteca del Bloque D — ver §14)* | — (autorizada expresamente aunque la fila 3 siga pendiente) |
| 5 | UI principal (home, listas, búsqueda, detalle de álbum/artistas) | ⬜ PENDIENTE | FASE 4 ✅ (listo para autorizar; **no iniciado**) |
| 6 | Integración de metadatos (MusicBrainz + Cover Art Archive) | ⬜ PENDIENTE | FASE 3 |
| 7 | Integración de streaming (Spotify Web API, PKCE) | ⬜ PENDIENTE | FASE 3 |
| 8 | Widgets (Glance) + WorkManager + Coil | ⬜ PENDIENTE | FASE 5 |
| 9 | Pulido visual, animaciones, modo oscuro/neón | ⬜ PENDIENTE | FASE 5 |
| 10 | Tests (unit, instrumented, UI) | ⬜ PENDIENTE | FASE 6–7 |
| 11 | Build firmado, release y empaquetado | ⬜ PENDIENTE | FASE 10 |
| 12 | Documentación final, handoff y entrega | ⬜ PENDIENTE | FASE 11 |

---

## 3. Estado del entorno (auditoría FASE 0)

### 3.1 Sistema operativo y hardware

| Elemento | Valor detectado | ¿Apto? |
|---|---|---|
| SO | Windows 11 Home, build 26300, x64 | ✅ |
| CPU | Intel Core i5-1135G7 (4 núcleos / 8 hilos) | ✅ (justo) |
| RAM | 7.7 GB total | ⚠️ Justa para Android Studio + emulador |
| Disco `C:` | 31.5 GB libres de 237 GB | ⚠️ Justo (Android SDK + AVD ≈ 15–25 GB) |
| Pagefile | 10 977 MB | ✅ |
| Hipervisor | `HypervisorPresent = True` | ✅ (HAXM/WHPX disponible para emulador) |
| GPU | Intel Iris Xe (integrada) | ⚠️ Emulador viable con software renderer |

### 3.2 Herramientas detectadas

| Herramienta | Versión / estado | Ruta |
|---|---|---|
| Git | 2.55.0 ✅ | PATH |
| Node.js | 24.16.0 ✅ | PATH |
| winget | 1.29.380 ✅ | PATH |
| OpenCode | 1.15.7 ✅ | `%APPDATA%\npm\opencode.ps1` |

### 3.3 Herramientas FALTANTES (bloqueantes para FASE 2+)

> ⚠️ **Estado HISTÓRICO de la auditoría FASE 0 (2026-12-04), conservado sin
> cambios.** El estado real actual se indica en la columna «Estado real
> (2026-12-06)» y en §5/§9.

| Herramienta | Estado (FASE 0) | Impacto | **Estado real (2026-12-06)** |
|---|---|---|---|
| **Java JDK** | ❌ No instalado (`java`, `javac` ausentes; `JAVA_HOME` vacío) | **BLOQUEANTE**: nada compila sin JDK | ✅ **Instalado** — Temurin 21.0.13.1, `JAVA_HOME` en Machine (FASE 1; BL-01 resuelto) |
| **Android cmdline-tools** | ❌ No existe `cmdline-tools\` en el SDK | **BLOQUEANTE**: sin `sdkmanager`/`avdmanager` | ❌ Sigue faltando (BL-02) — **no bloquea** el build con wrapper |
| Gradle | ❌ No instalado (se usará Gradle Wrapper) | Medio (lo resuelve el wrapper) | ✅ Wrapper 9.6.0 incluido y verificado (FASE 3A) |
| `adb` en PATH | ⚠️ Existe en el SDK pero no está en PATH | Medio | ⚠️ Sin cambios |
| Android Studio | ❌ Ejecutable no encontrado | Medio (opcional si se usa CLI) | ✅ **Instalado** — 2026.2.2 Patch 3 (FASE 2.1) |
| Sistema de imágenes AVD | ❌ Sin `system-images\`, AVDs vacías | Medio (necesario para emulador) | ❌ Sin cambios (BL-03) |
| NDK / CMake | ❌ No instalados | Bajo (no los usaremos) | ❌ Sin cambios (no requeridos) |
| scoop / choco | ❌ No instalados | Nulo (winget basta) | ❌ Sin cambios |

### 3.4 Android SDK (`C:\Users\erick\AppData\Local\Android\Sdk`)

| Componente | Estado |
|---|---|
| `platforms\android-37.0` (API 37, Android 17, REL estable) | ✅ Instalado |
| `build-tools\36.0.0` | ✅ Instalado |
| `platform-tools` (adb 37.0.1) | ✅ Instalado |
| `emulator\` | ✅ Instalado |
| `licenses\` | ✅ Aceptadas |
| `cmdline-tools\` | ❌ **FALTANTE** |
| `ndk\`, `cmake\` | ❌ Faltantes (no requeridos) |
| `system-images\` | ❌ Faltante (necesario para AVD) |
| AVD creadas | ❌ Ninguna |

Variables de entorno: `ANDROID_HOME` y `ANDROID_SDK_ROOT` **vacías**.

### 3.5 Restos de instalación previa de Android Studio

Se detectaron carpetas de configuración de **Android Studio 2026.1.4** en:
- `%LOCALAPPDATA%\Google\AndroidStudio2026.1.4`
- `%APPDATA%\Google\AndroidStudio2026.1.4`

El ejecutable **no existe** y no hay entradas de registro de desinstalación.
→ Instalación previa incompleta o desinstalada a medias. Ver `KNOWN_ISSUES.md` (KI-02).

### 3.6 Identidad visual verificada

| Archivo | Dimensiones | Tamaño | Formato |
|---|---|---|---|
| `Aurora Music_ Experiencia Musical Neón.png` | 1536 × 1024 | 1 955.4 KB | PNG 24bpp, **sin canal alfa** |
| `Ícono Musical Aurora Neón.png` | 1254 × 1254 | 1 869.3 KB | PNG 24bpp, **sin canal alfa** |

⚠️ Ninguna imagen tiene transparencia. Para el icono de launcher hará falta
recortar el fondo (ver `KNOWN_ISSUES.md`, KI-06).

---

## 4. Conectividad verificada (HTTP 200)

| Dominio | Estado | Uso previsto |
|---|---|---|
| `dl.google.com` | ✅ 200 | Descargas del SDK |
| `maven.google.com` | ✅ 200 | Repositorio Google (AndroidX, AGP) |
| `repo.maven.apache.org` | ✅ 200 | Maven Central |
| `plugins.gradle.org` | ✅ 200 | Plugins de Gradle |
| `services.gradle.org` | ✅ 200 | Gradle distributions |
| `developer.android.com` | ✅ 200 | Documentación oficial |
| `kotlinlang.org` | ✅ 200 | Documentación de Kotlin |
| `api.github.com` | ✅ 200 | Releases |
| `musicbrainz.org` | ✅ 200 | API de metadatos |
| `coverartarchive.org` | ✅ 200 | Carátulas |
| `api.open-meteo.com` | ✅ 200 | Verificado como referencia |
| `accounts.spotify.com` | ✅ 200 | OAuth PKCE |
| `gradle-9.6.0-bin.zip` | ✅ 200 | Distribución Gradle |
| `api.spotify.com/v1` (HEAD) | ⚠️ 410 | **Esperado**: responde 410 sin token de autorización. No es un fallo. |

---

## 5. Bloqueadores abiertos

| ID | Bloqueador | Fase que bloquea | Solución prevista | Estado (2026-12-06) |
|---|---|---|---|---|
| **BL-01** | Sin JDK instalado | FASE 1 en adelante | Instalar Temurin 21 (winget) | ✅ **RESUELTO** — Temurin 21.0.13.1 con `JAVA_HOME` en Machine (FASE 1) |
| **BL-02** | Sin `cmdline-tools` en el SDK | FASE 1 (SDK Manager) | Instalar vía Android Studio o descarga directa — *requiere autorización* | 🟡 **ABIERTO — no bloquea**: el build con wrapper funciona sin `cmdline-tools` (verificado en FASE 3A) |
| **BL-03** | Sin `system-images` ni AVD | FASE 5 (pruebas en emulador) | Crear AVD API 36/37 — *requiere autorización* | 🟡 **ABIERTO para el emulador** — pero desde FASE 4 hay **dispositivo físico real** conectado (`bab28ac9`), donde sí se instala y valida la APK (2026-12-07) |
| **BL-04** | Variables de entorno vacías | FASE 1 | Definir `ANDROID_HOME` — *requiere autorización* | 🟡 ABIERTO — el proyecto usa `local.properties` (`sdk.dir`); no bloquea el build |
| BL-05 | RAM 7.7 GB / disco 31.5 GB | FASE 1 en adelante | Usar Gradle daemon + builds por módulo; liberar espacio | 🟡 Vigilado — `-Xmx2048m` + daemon; builds funcionando |

> **Ningún bloqueador afecta a la FASE 0** (completada), ni a la compilación de
> FASE 3A, **FASE 3B**, FASE 3C ni **FASE 4** (todas completadas con
> `assembleDebug`). BL-03 sigue limitando las pruebas **en emulador**; la
> validación en **dispositivo físico** ya es posible y se realizó en FASE 4.

---

## 6. Decisiones pendientes del usuario

> **Estado (2026-12-07, cierre FASE 4):** las decisiones 1–5 ya se ejecutaron
> en FASE 1–3A (se conservan como histórico), la **8 se ejecutó en FASE 3B**,
> la **9 se ejecutó en FASE 3C** y la **10 se ejecutó en FASE 4**; quedan
> abiertas la 6 (ubicación usada de facto), la 7 (fuente de audio) y la 3
> (AVD/emulador).

1. ~~**Autorizar instalación del JDK**~~ → ✅ ejecutado: Temurin 21.0.13.1 (FASE 1).
2. ~~**Autorizar instalación de Android Studio**~~ → ✅ ejecutado: 2026.2.2 Patch 3 (FASE 2.1); `cmdline-tools` sigue pendiente (BL-02).
3. **Autorizar creación de un AVD** para emulador. *(sigue abierto — BL-03)*
4. ~~**Definir `ANDROID_HOME`**~~ → no bloquea: el proyecto usa `local.properties` (`sdk.dir`); sigue vacío en el entorno.
5. ~~**Confirmar el stack de build**~~ → ✅ ejecutado: AGP 9.5.3 + Gradle 9.6.0 + **Kotlin 2.4.21** (versión REAL implementada en FASE 3A; el plan FASE 0 proponía 2.5.0 — ver D-18.1 y DEPENDENCIES §8).
6. **Confirmar ubicación definitiva** del proyecto (`C:\Users\erick\Desktop\Proyecto Aurora`) — *de facto usada desde FASE 3A; confirmación formal pendiente*.
7. **Elegir fuente de audio**: archivos locales del dispositivo, streaming, o ambos.
8. ~~**Autorizar el inicio de FASE 3B** (navegación, tema persistido, Hilt/KSP)~~ → ✅ **autorizada y ejecutada el 2026-12-06** (FASE 3B completada, ver §10).
9. ~~**Autorizar el inicio de FASE 3C** (biblioteca real: MediaStore + permisos + repositorio)~~ → ✅ **autorizada y ejecutada el 2026-12-06** (FASE 3C completada, ver §11).
10. ~~**Autorizar el inicio de FASE 4** (motor de reproducción Media3/ExoPlayer + MediaSessionService)~~ → ✅ **autorizada y ejecutada el 2026-12-07** (FASE 4 completada con validación física, ver §12).

---

## 7. Próximos pasos (inmediatos)

> **Actualizado el 2026-12-06 (auditoría post-FASE 3A).** Los pasos originales
> de FASE 0 (instalar JDK → iniciar FASE 1) **ya se ejecutaron** y se
> conservan más abajo como histórico.

**Ahora mismo:**
1. FASE 3A está **completada** (proyecto creado, `assembleDebug` exitoso, informe A–J entregado).
2. Auditoría post-FASE 3A realizada y correcciones documentales aplicadas (2026-12-06).
3. **FASE 3B completada** (2026-12-06): navegación Inicio↔Biblioteca, tema persistido con DataStore, Hilt + KSP, selector de tema y pantalla Biblioteca. Informe de 17 apartados entregado.
4. **FASE 3C completada** (2026-12-06): biblioteca musical real con MediaStore, permisos por versión, repositorio, ViewModel con estados, búsqueda real y carátulas. Informe de 22 apartados entregado.
5. **FASE 4 completada** (2026-12-07, autorizada expresamente): motor de reproducción Media3 1.11.1 + `MediaSessionService`, cola en memoria, 8 estados, UI mínima sobre el Design System existente. 77/77 pruebas, `assembleDebug` OK y **validación física en el Xiaomi**. **Recuento corregido (2026-12-07): 19 apartados aprobados** (uno con matiz comportamental de `seekToPrevious()`), **0 fallidos**, **1 no ejecutado** (Bluetooth, sin dispositivo conectado en ese momento). El resumen del informe B decía «18 aprobados»: era erróneo — la propia tabla lista 19 filas aprobadas. Informe B (20 apartados) entregado.
6. **Bloques A–F de la tarea autorizada completados** (2026-12-08): recuento documental corregido (A), reproductor con botón/vista de cola (B), Bluetooth A2DP validado → **20/20** (C), lag Inicio→Biblioteca diagnosticado y corregido con `LazyColumn` (D), regresión JVM + APK + pruebas físicas (E) y documentación (F). Ver **§14**. 86/86 pruebas; informes A–D + resumen entregados.
7. **Detenerse y esperar instrucciones del usuario.** No iniciar FASE 5, ni Spotify/Room/módulos, ni build release firmado, sin autorización expresa.

**Histórico — plan original de FASE 0:**
1. Presentar este informe al usuario y obtener las decisiones de la sección 6.
2. Tras autorización: instalar JDK → `cmdline-tools` → definir `ANDROID_HOME`. *(JDK ✅, `cmdline-tools` pendiente)*
3. Iniciar **FASE 1**: esqueleto Gradle con catálogo de versiones (`gradle/libs.versions.toml`) y estructura de módulos. *(hecho en FASE 3A, monomódulo)*
4. Actualizar este documento al cierre de FASE 1. *(hecho)*

---

## 8. Registro de cambios de este documento

| Fecha | Fase | Cambio |
|---|---|---|
| 2026-12-04 | 0 | Versión inicial. Auditoría completa del entorno. |
| 2026-12-06 | 3A | Renumeración del protocolo; fase actual = FASE 3A; BL-01 resuelto; código escrito; tablero actualizado. |
| 2026-12-06 | 3A (auditoría) | §3.3 marcada como histórico con estado real añadido (JDK/Android Studio ✅); §6/§7 actualizadas (Kotlin 2.4.21 real, FASE 3A completada, FASE 3B espera autorización); tamaño del APK corregido a MiB/MB. |
| 2026-12-06 | 3B | Fase actual = FASE 3B completada; tablero §2 (3B ✅); §6 decisión 8 ejecutada; §7 y §8 actualizadas; nueva §10 con los resultados de FASE 3B. |
| 2026-12-06 | 3C | Fase actual = FASE 3C completada; tablero §2 (3C ✅); §6 decisión 9 ejecutada; §7 y §8 actualizadas; nueva §11 con los resultados de FASE 3C. |
| 2026-12-07 | 4 | Fase actual = FASE 4 completada; tablero §2 (4 ✅, 5 pendiente); nueva §12 con los resultados de FASE 4 (implementación, compilación y validación física separadas). |
| 2026-12-07 | 4 (docs) | Recuento corregido (tablero, §12: 19/0/1), nueva §13 (Bluetooth A2DP → 20/20), KI-19 cerrada, addendum en CHANGELOG [0.5.0]. |
| 2026-12-08 | 4 (bloques B–F) | Tablero y §7 actualizados; nueva §14 (cola de reproducción, corrección de rendimiento de Biblioteca con métricas antes/después, regresión 86/86 y APK final). |

---

## 9. Resultados de FASE 3A (2026-12-06)

### 9.1 Validación técnica

| Comprobación | Resultado |
|---|---|
| `.\gradlew.bat :app:assembleDebug` | ✅ **BUILD SUCCESSFUL** (2m 26s, 36 tareas) |
| APK debug generado | ✅ `app\build\outputs\apk\debug\app-debug.apk` — **61 899 904 bytes = 59,03 MiB = 61,90 MB** (medido) |
| Wrapper Gradle | ✅ 9.6.0, `distributionSha256Sum` validado |
| Compilación Kotlin | ✅ Kotlin 2.4.21 + Compose Compiler (built-in Kotlin OFF) |
| Permisos en el manifiesto | ✅ **Ninguno** |
| Instalación en dispositivo | ⛔ No ejecutable: `adb devices` vacío, sin system-images (BL-03) |
| Capturas de pantalla de la app | ⛔ No ejecutables sin dispositivo (solo `@Preview` en código) |

### 9.2 Lo que quedó construido

- Proyecto Gradle completo (monomódulo `:app`) con wrapper incluido.
- Design system completo (`designsystem/`): color, tema ×3, tipografía,
  espaciado, formas, dimensiones.
- Pantalla demo `DemoScreen` con 3 previews (DARK/AMOLED/LIGHT) y datos
  marcados como ficticios.
- Icono de app **provisional** (vector propio, sin recursos de terceros).

### 9.3 Errores reales encontrados y corregidos

1. `ClassCastException … BaseExtension` (kotlin-android vs. new DSL de AGP 9)
   → `android.newDsl=false`.
2. `Host desconocido (dl.google.com)` → fallo DNS transitorio; reejecutado.
3. `checkDebugAarMetadata` (Compose 1.13.1 exige `compileSdk 37.1`) →
   BOM bajada a **2026.09.00** (Compose 1.12.1).

### 9.4 Siguiente paso

**FASE 3B** (navegación, tema persistido, Hilt/KSP, segunda pantalla) —
**pendiente de autorización del usuario.** *(Historial: la autorización llegó
y la fase se ejecutó el mismo día — ver §10.)*

---

## 10. Resultados de FASE 3B (2026-12-06)

> Navegación + DataStore + Hilt + KSP + pantalla Biblioteca.
> Informe de 17 apartados entregado al usuario al cierre de la fase.

### 10.1 Validación técnica

| Comprobación | Resultado |
|---|---|
| `.\gradlew.bat --version` | ✅ Gradle 9.6.0 · JVM 21.0.13.1 (Temurin) |
| `.\gradlew.bat :app:assembleDebug` | ✅ **BUILD SUCCESSFUL** (build de referencia previo: 1 s / 36 tareas up-to-date; build completo tras el código: 3 m 39 s / 39 tareas) |
| `.\gradlew.bat :app:testDebugUnitTest` | ✅ **BUILD SUCCESSFUL — 10/10 pruebas superadas** (6 `ThemeModeTest` + 4 `ThemePreferencesRepositoryTest`) |
| KSP procesa Hilt | ✅ `:app:kspDebugKotlin` ejecuta y genera `Hilt_MainActivity`, `*_GeneratedInjector`, `*_Factory`, `hilt_aggregated_deps/*` en `app/build/generated/ksp/debug/java/` |
| Tareas Hilt | ✅ `hiltCollectClassesDebug`, `hiltAggregateDepsDebug`, `hiltJavaCompileDebug`, `transformDebugClassesWithAsm` |
| KAPT | ✅ **No usado en ningún punto** (solo comentarios que lo prohíben) |
| Manifiesto | ✅ `<application android:name=".AuroraMusicApplication">` + única `MainActivity`; **0 permisos** |
| Destinos registrados | ✅ exactamente **2** `composable(...)`: `home` (DemoScreen) y `library` (LibraryScreen) |
| Tema desde DataStore | ✅ `ThemePreferencesRepository` (Flow + suspend) → `AuroraAppViewModel` → `collectAsStateWithLifecycle()` en `MainActivity`; primer arranque = DARK |
| Warnings nuevos | ✅ **Ninguno**: se mantienen solo los preexistentes (opt-outs `builtInKotlin`/`newDsl` deprecados, variantes legacy `applicationVariants/testVariants/unitTestVariants`, plugin `kotlin.android` deprecado) |
| APK debug | ✅ `app-debug.apk` — **66 073 774 bytes = 63,01 MiB = 66,07 MB** (regenerado el 2026-12-06 12:17) |
| Instalación / prueba visual en ejecución | ⛔ **No probado**: sin dispositivo ni emulador (`adb devices` vacío, sin system-images — BL-03). **No se afirma prueba visual.** |

### 10.2 Lo que quedó construido

- **Navegación**: `navigation/AuroraDestinations.kt` (rutas centralizadas),
  `AuroraBottomBar.kt` (barra inferior discreta con indicador),
  `AuroraApp.kt` (`NavHost` + `Scaffold`, back handling).
- **Tema persistente**: `domain/theme/ThemeMode.kt` (DARK/AMOLED/LIGHT,
  defecto DARK, degradación segura), `data/theme/ThemePreferencesRepository.kt`,
  `di/ThemeDataStoreModule.kt` (instancia única), `ui/AuroraAppViewModel.kt`,
  `ui/ThemeModeUi.kt` (mapeo a `AuroraThemeVariant`).
- **Hilt + KSP**: `@HiltAndroidApp`, `@AndroidEntryPoint`, `@HiltViewModel`,
  `@Inject` de constructor; un único módulo (`ThemeDataStoreModule`).
- **UI**: `ui/components/ThemeSelector.kt` (selector sin tercera pantalla),
  `ui/components/TrackRow.kt` y `SectionLabel.kt` (compartidos),
  `ui/library/LibraryScreen.kt` (encabezado, búsqueda visual, secciones
  Canciones/Álbumes/Artistas/Playlists, estado vacío, 3 previews),
  `DemoScreen` adaptada como destino **Inicio** (conservada).
- **Pruebas**: `ThemeModeTest` (6) y `ThemePreferencesRepositoryTest` (4, con
  DataStore real sobre fichero temporal).
- **Cadenas**: `strings.xml` ampliado con navegación, temas y Biblioteca.

### 10.3 Limitaciones declaradas

1. **Sin prueba visual en ejecución** (BL-03): todo lo referido a apariencia
   en dispositivo es **no probado**; solo hay `@Preview` en código.
2. **Escritura del tema**: si `setThemeMode` fallara, el tema elegido sigue
   vigente en memoria pero no persiste (documentado en `KNOWN_ISSUES.md`).
3. **Entorno de pruebas Windows**: DataStore usa `Files.move(ATOMIC_MOVE)`,
   que no reemplaza un destino existente en la JVM de Windows; las pruebas
   hacen una escritura por fichero. En el dispositivo real (Linux) no aplica.
4. **Biblioteca es demostración**: datos ficticios, sin permisos, sin
   MediaStore, sin Room; la búsqueda filtra en memoria.
5. Se conservan las advertencias persistentes: Kotlin 2.4.21 + AGP 9.5.3
   **compila pero la compatibilidad completa no está certificada**; BL-02
   (`cmdline-tools`); BL-04 (variables de entorno).

---

## 11. Resultados de FASE 3C (2026-12-06)

> Biblioteca musical real: MediaStore + permisos + repositorio + carátulas.
> Informe de 22 apartados entregado al usuario al cierre de la fase.
> **Estado: ✅ COMPLETADA** (implementado, compilado y probado en unitario;
> **sin prueba en dispositivo**).

### 11.1 Validación técnica

| Comprobación | Resultado |
|---|---|
| `.\gradlew.bat --version` | ✅ Gradle 9.6.0 · JVM 21.0.13.1 (Temurin) |
| `.\gradlew.bat :app:assembleDebug` | ✅ **BUILD SUCCESSFUL** (build de referencia previo up-to-date; build final tras `:app:clean` también en verde) |
| `.\gradlew.bat :app:testDebugUnitTest` | ✅ **BUILD SUCCESSFUL — 46/46 pruebas superadas** (23 `LibraryCatalogTest` + 13 `AudioRowMapperTest` + 6 `ThemeModeTest` + 4 `ThemePreferencesRepositoryTest`) |
| Permisos (manifiesto fuente y **fusionado**) | ✅ `READ_EXTERNAL_STORAGE` con `android:maxSdkVersion="32"` (API 30–32) + `READ_MEDIA_AUDIO` (API 33+). Sin `MANAGE_EXTERNAL_STORAGE`, sin escritura, sin imágenes/vídeo, sin notificaciones |
| Solicitud de permiso | ✅ Activity Result API (`ActivityResultContracts.RequestPermission`) **solo** al pulsar el botón de Biblioteca; sin bucles; denegación permanente → acceso a Ajustes |
| Consultas fuera del hilo principal | ✅ `getTracks()` es `suspend` + `withContext(Dispatchers.IO)`; las únicas referencias a `contentResolver.query`/`MediaStore.Audio` están en `data/library/MediaStoreAudioDataSource.kt` |
| KSP procesa Hilt | ✅ generados `LibraryViewModel_Factory`, `LibraryViewModel_HiltModules*`, `LocalMusicRepositoryImpl_Factory`, `MediaStoreAudioDataSource_Factory`, `_com_auroramusic_app_di_LibraryModule` |
| KAPT | ✅ **0 usos** de `kapt(...)` en el proyecto |
| Módulos Hilt | ✅ 2 en total: `ThemeDataStoreModule` (FASE 3B, intacto) y `LibraryModule` (un solo `@Binds`); sin módulos vacíos; **DataStore no duplicado** |
| Destinos de navegación | ✅ exactamente **2** `composable(...)`: `home` y `library` (sin regresiones) |
| Tema de FASE 3B | ✅ intacto: `ThemePreferencesRepository`, `ThemeDataStoreModule`, `aurora_settings`; las 10 pruebas previas siguen en verde |
| Datos ficticios | ✅ **no mezclados**: `LibraryScreen` solo usa datos reales; `DemoTracks`/`filterDemoTracks` quedan **exclusivamente** en los `@Preview` (etiquetados con `library_preview_note`) |
| Dependencias sin uso | ✅ ninguna: `coil-compose` se usa en `TrackRow`; no se añadieron otras |
| Warnings nuevos | ✅ **Ninguno**: solo los preexistentes de AGP 9 (opt-outs deprecados, variantes legacy, `kotlin.android` deprecado, `Unable to strip …so`) |
| APK debug | ✅ `app-debug.apk` — **67 284 161 bytes = 64,17 MB** (único build generado) |
| APK Release / AAB | ⛔ **No generados** (no requeridos) |
| Instalación / prueba en dispositivo | ⛔ **No probado**: sin dispositivo ni emulador (`adb devices` vacío, sin system-images — BL-03). **No se afirma prueba de lectura real del teléfono.** |

### 11.2 Lo que quedó construido

- **Dominio puro**: `domain/library/Track.kt`, `Album.kt`, `Artist.kt`,
  `LocalMusicRepository.kt` (interfaz) y `LibraryCatalog.kt` (normalización,
  agrupaciones, búsqueda, ordenación, formato de duración).
- **Datos**: `data/library/AudioRow.kt` + `AudioRowMapper.kt` (mapeo testeable
  en JVM), `MediaStoreAudioDataSource.kt` (consulta + `ContentObserver`) y
  `LocalMusicRepositoryImpl.kt` (permisos + `Dispatchers.IO` + errores).
- **DI**: `di/LibraryModule.kt` (`@Binds` interfaz → implementación).
- **UI**: `ui/library/LibraryUiState.kt` (estados sellados),
  `LibraryViewModel.kt` (carga, permisos, búsqueda, recarga) y
  `LibraryScreen.kt` (todos los estados + 5 previews).
- **Componentes**: `TrackRow` ampliado con `album` y `artworkUri` (Coil con
  fallback al gradiente del Design System).
- **Manifiesto**: los dos permisos de audio con `maxSdkVersion` correcto.
- **Pruebas**: `LibraryCatalogTest` (23) y `AudioRowMapperTest` (13).

### 11.3 Limitaciones declaradas

1. **Sin prueba en dispositivo (BL-03)**: la lectura real de archivos, la
   solicitud de permisos en pantalla, la reacción al cambio de permiso, las
   carátulas y el `ContentObserver` están **implementados y compilados pero
   no probados en ejecución**.
2. **Carátulas**: se usa `content://media/external/audio/albumart/{albumId}`;
   no todos los archivos tienen carátula (fallback visual). Documentado en
   `KNOWN_ISSUES.md`.
3. **Playlists**: sección visual provisional, marcada «Próximamente»; no se
   simulan listas reales.
4. **Sin Room, Media3, reproducción, Spotify ni APIs externas** (restricciones
   de cierre respetadas).
5. Se conservan las advertencias persistentes: Kotlin 2.4.21 + AGP 9.5.3
   **compila pero la compatibilidad completa no está certificada**; BL-02
   (`cmdline-tools`); BL-04 (variables de entorno).

---

## 12. Resultados de FASE 4 (2026-12-07)

> Motor de reproducción: Media3/ExoPlayer + `MediaSessionService`.
> **Diferenciación explícita:** en esta fase se separa lo *implementado*, lo
> *compilado* y lo *físicamente validado*. Informe de 20 apartados entregado
> al usuario al cierre de la fase.
> **Estado: ✅ COMPLETADA con validación física** — **recuento corregido el
> 2026-12-07**: la tabla de la §12.3 tiene **19 apartados APROBADOS** (uno con
> matiz comportamental: «anterior» según la semántica de `seekToPrevious()`),
> **0 FALLIDOS** y **1 NO EJECUTADO** (Bluetooth A2DP, sin dispositivo
> conectado en ese momento). El resumen entregado en el informe B decía
> «18 aprobados» y **no coincidía con su propia tabla**: se corrige aquí.
> La validación posterior de Bluetooth (2026-12-07, ver §13) eleva el
> recuento a **20/20**.

### 12.1 Validación técnica (implementación + compilación)

| Comprobación | Resultado |
|---|---|
| `.\gradlew.bat :app:testDebugUnitTest` | ✅ **BUILD SUCCESSFUL — 77/77 pruebas superadas** (46 de FASE 3C + 8 `PlaybackQueueTest` + 23 `PlayerManagerTest`) |
| `.\gradlew.bat :app:assembleDebug` | ✅ **BUILD SUCCESSFUL** — `app-debug.apk` **75 820 901 bytes** |
| Versión de Media3 | ✅ `media3 = "1.11.1"` en `gradle/libs.versions.toml` + `media3-exoplayer`/`media3-session` en `app/build.gradle.kts` (única estable; 1.12.0 solo alpha/beta/rc) |
| Manifiesto (fuente y fusionado) | ✅ `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `WAKE_LOCK`; `<service>` con `foregroundServiceType="mediaPlayback"` e intent-filter de Media3. **Sin `POST_NOTIFICATIONS`** (exención documentada) |
| KAPT | ✅ **0 usos**; KSP sigue procesando Hilt (módulo nuevo `PlaybackModule`) |
| Destinos de navegación | ✅ 3 `composable(...)`: `home`, `library`, `player` (nuevo destino `PLAYER` fuera de la barra inferior) |
| UI ↔ ExoPlayer | ✅ ninguna UI referencia `ExoPlayer`: todo pasa por `PlayerManager`/`PlayerEngine` |
| Warnings nuevos | ✅ **Ninguno** (solo los preexistentes de AGP 9 y el aviso de `hiltViewModel` deprecado de FASE 3B) |
| APK Release / AAB / firma | ⛔ **No generados** (no requeridos; restricción de cierre) |
| Módulos nuevos | ✅ **Ninguno**: solo `:app` (no se creó `:core:player`) |

### 12.2 Lo que quedó construido

- **Motor** (`app/src/main/java/com/auroramusic/app/player/`):
  `PlaybackModels.kt` (8 estados + `RepeatMode.next()` + `PlaybackUiState`),
  `PlayerEngine.kt` (interfaz + listener), `PlaybackQueue.kt` (cola pura),
  `PlayerManager.kt` (`@Singleton`, `StateFlow`, `runEngine` que convierte
  excepciones en `ERROR`), `MediaControllerEngine.kt` (conexión diferida con
  `pendingCommands`, `mainExecutor`, mapeo `Player` → `PlaybackState`, ticker
  de posición cada 500 ms) y `AuroraPlaybackService.kt` (`MediaSessionService`).
- **DI**: `di/PlaybackModule.kt` (`@Binds` + `@Singleton`).
- **UI**: `ui/player/PlayerViewModel.kt`, `PlayerScreen.kt` (artwork, estado,
  `Slider` con scrubbing, shuffle/anterior/play-pausa/siguiente/repeat, cola)
  y `NowPlayingBar.kt` (mini-barra).
- **Integración**: `AuroraApp.kt` (tercer destino + mini-barra oculta dentro
  del reproductor), `AuroraDestinations.PLAYER`, `TrackRow` con `onClick`
  opcional, `LibraryContent`/`LibrarySuccessContent` con `onTrackSelected`,
  `LibraryViewModel` con `PlayerManager`, `strings.xml` de FASE 4.
- **Pruebas**: `FakePlayerEngine`, `PlaybackQueueTest` (8),
  `PlayerManagerTest` (23).

### 12.3 Validación física (Xiaomi Redmi Note 9 Pro · 2026-12-07)

> Dispositivo real `bab28ac9`, Android 12 (API 31), MIUI V14.0.3.0. Sin
> emuladores. Evidencias: `dumpsys`, capturas PNG y árbol de accesibilidad.

| Criterio | Resultado | Evidencia |
|---|---|---|
| Servicio en primer plano | ✅ | `ServiceRecord .player.AuroraPlaybackService`, `isForeground=true`, `foregroundId=1001`, `category=transport`, 3 acciones |
| Sesión multimedia real | ✅ | `dumpsys media_session`: `active=true`, `queue size=40`, `audioAttrs usage=USAGE_MEDIA content=CONTENT_TYPE_MUSIC`, metadata real de MediaStore |
| Play / pausa | ✅ | `state=3 speed=1.0` ↔ `state=2 speed=0.0` (y de vuelta), con capturas |
| Siguiente | ✅ | Cambio de pista y de `active item id` (1 → 2) |
| Anterior | ✅ | Pausado en `position=534` → pista 19 → **18** (`Eddy Herrera…`), `position=0` |
| Seek (scrubbing) | ✅ | `0:36 de 0:36`; `165 627 → 203 304 ms`; extremo izquierdo `157 637 → 534 ms` |
| Cola + play-from-index | ✅ | Tercera fila de la cola → `active item id=2`, `position=0` |
| Shuffle | ✅ | Icono resaltado + salto **índice 4 → 0** (no secuencial) con repeat OFF |
| Repeat Off / All / One | ✅ | 3 capturas de estado + **comportamiento**: con ONE, fin de pista → `203 304 → 8 021 ms` **misma pista** (`item id=18`) |
| Notificación multimedia | ✅ | Bandeja: «Aurora Music», carátula, anterior/pausa/siguiente, progreso `00:13 / 03:33` |
| Pantalla bloqueada | ✅ | Captura del candado con la notificación + árbol de accesibilidad («Pausar», «Saltar al elemento anterior/siguiente») + `state=3` con `mWakefulness=Asleep` |
| Navegación durante reproducción | ✅ | Reproductor → Biblioteca verificado con `uiautomator` (`PLAYER` → `CONT_BIBLIOTECA`), `state=3` y mini-barra visible |
| Logcat / errores | ✅ | Buffer de crash **vacío**, sin `FATAL`/`AndroidRuntime`; sin avisos de `WakeLockManager` |
| Bluetooth (salida A2DP) | ⛔ **NO EJECUTADA** *(en este cierre)* | `dumpsys bluetooth_manager`: `state: ON` pero **A2DP `Disconnected`, `mActiveDevice: null`** → sin dispositivo conectado durante la validación (KI-19). **Posteriormente APROBADA** el mismo día con dispositivo conectado → ver §13 |

### 12.4 Limitaciones declaradas

1. **Bluetooth sin probar en el primer cierre** (apartado no ejecutado): había
   dos dispositivos emparejados pero **ninguno conectado**; no se forzó ninguna
   conexión externa. Documentado en `KNOWN_ISSUES.md` (KI-19). **Resuelto el
   mismo 2026-12-07**: con el auricular TG-227 conectado, el apartado quedó
   **APROBADO** (ver §13) y KI-19 se cerró.
2. **Taps sintéticos de ADB intermitentes en MIUI**: en varios intentos el
   `input tap` se perdió (se detectó y repitió verificando con `uiautomator`).
   Es un artefacto de la herramienta de automatización, **no un defecto de la
   app**; ningún fallo reproducible de la UI se derivó de ello.
3. **Cola en memoria**: se reconstruye desde la biblioteca al reiniciar la
   app; no hay persistencia (sin Room, por restricción de fase).
4. **Escenarios no ejercitados**: desconexión de auriculares
   (`handleAudioBecomingNoisy`), pérdida/transitoria de foco de audio y
   retirada de la app desde el reciente (`onTaskRemoved`) se dejaron en su
   comportamiento por defecto de Media3 **sin provocarlos en dispositivo**.
5. Se conservan las advertencias persistentes: Kotlin 2.4.21 + AGP 9.5.3
   **compila pero la compatibilidad completa no está certificada** (D-18.1);
   BL-02; BL-04.
6. **No se inició FASE 5** ni ninguna fase posterior, y no se generaron
   Release/AAB/firma.

## 13. Validación Bluetooth A2DP (2026-12-07) — cierre de KI-19

> Ejecutada el mismo día, con el auricular **TG-227** (`65:E3:A5:B8:A1:D1`)
> conectado. Completa el apartado que quedó NO EJECUTADO en la §12.3.
> **Resultado: ✅ APROBADO (20/20 apartados del informe B).**

| Comprobación | Evidencia |
|---|---|
| Adaptador y perfil | `settings get global bluetooth_on` → `1`; `dumpsys bluetooth_manager`: `state: ON`, **A2DP `mActiveDevice: 65:E3:A5:B8:A1:D1`**, `A2dpStateMachine state=Connected`, códec **SBC 44 100 Hz / 16 bit / estéreo** |
| Ruta de salida de audio | `dumpsys audio`: `mBluetoothName=TG-227`, `Connected devices: [DeviceInfo: type:0x80 (bt_a2dp) name:TG-227]`; `STREAM_MUSIC → Devices: bt_a2dp` (vol. 11/15) |
| Audio saliendo por A2DP | `dumpsys media.audio_flinger`: hilo MIXER `Standby: no` con `Output devices: 0x80 (AUDIO_DEVICE_OUT_BLUETOOTH_A2DP)`; parche `CFG_EVENT_CREATE_AUDIO_PATCH → 0x80` activo mientras reproducía |
| Play / pausa / reanudar | `state=3 speed=1.0` ↔ `state=2 speed=0.0` y de vuelta; `mIsPlaying` del A2DP sigue el estado de la sesión |
| Siguiente / anterior | Mini-barra y controles del Reproductor: `active item id 29 → 30 → 31` y vuelta a `30`, con cambio de metadata real |
| Notificación multimedia | Presente (`category=transport`, 3 acciones, `groupKey=media3_group_key`), captura 40 |
| Pantalla bloqueada | `isKeyguardShowing=true`, `state=3` reproduciendo y `A2dpStateMachine state=Connected` + `mIsPlaying: true` con la ruta aún en A2DP, captura 42 |
| Desconexión (audio becoming noisy) | `svc bluetooth disable` → `bluetooth_on=0`, **la reproducción se pausó sola** (`state=3 → 2`, `speed=1.0 → 0.0`) y la ruta cayó al altavoz del teléfono. Restaurado al instante con `svc bluetooth enable` |
| Reconexión | `bluetooth_on=1`; el TG-227 se reconectó solo (`A2dpStateMachine state=Connected`, `mActiveDevice` correcto); al reanudar, `STREAM_MUSIC → Devices: bt_a2dp` y AudioFlinger volvió a `0x80` (captura 44) |
| Estabilidad | **La app no crashó**: PID 28756 sin reinicio durante toda la prueba; buffer de crash **sin ninguna entrada de `com.auroramusic.app`** |

> **Nota honesta sobre el buffer de crash:** al ejecutar `svc bluetooth
> disable/enable` aparecieron dos `FATAL EXCEPTION` pertenecientes al **proceso
> shell `com.android.commands.svc.BluetoothCommand`** (no de la app), un efecto
> secundario conocido del propio comando de shell en MIUI; el proceso de AURORA
> no se reinició ni registró errores.

> **Límite de alcance:** la desconexión se provocó apagando el **adaptador
> Bluetooth del propio teléfono** por ADB (autorizado por el usuario); no se
> tocó MIUI, ajustes, emparejamientos ni el emparejamiento del TG-227.

## 14. Bloques A–F de la tarea autorizada (2026-12-08)

> Ejecutados sobre el estado real previo (FASE 4 + §13). Sin dependencias
> nuevas, sin módulos nuevos, sin Room/Spotify/FASE 5 y con el Design System
> actual. **Resultado global: FASE 4 = 20/20 apartados, 86/86 pruebas,
> `assembleDebug` BUILD SUCCESSFUL y validación física completa en el Xiaomi.**

### 14.1 Bloque A — corrección documental del recuento

- Recuento corregido en `PROJECT_STATUS.md` (tablero, §7, §12, §12.3, §12.4) a
  **19 APROBADA / 0 FALLIDA / 1 NO EJECUTADA**; tras el §13 (Bluetooth) el
  recuento final es **20/20**.
- `KNOWN_ISSUES.md`: **KI-19 cerrada**, cabecera v1.4. `CHANGELOG.md`
  [0.5.0] con el addendum del Bluetooth. Sin restos de «18 apartados».

### 14.2 Bloque B — reproductor con botón y vista de cola

- **Implementación**: destino `AuroraDestinations.QUEUE = "queue"` (4.º
  composable, fuera de la barra inferior); `ui/player/QueueScreen.kt` nuevo
  (cabecera con conteo, lista con carátula/título/álbum/duración, indicador
  «Reproduciendo ahora», selección por fila → `playFromIndex`); `PlayerScreen`
  con botón `QueueMusic` (content-desc `Ver cola de reproducción`) en la
  cabecera; mini-barra oculta dentro de `PLAYER` y `QUEUE`; `TrackRow` acepta
  `isCurrent`; cadenas nuevas `player_queue_cd`, `queue_now_playing`,
  `now_playing_bar_cd` y plural `queue_count`.
- **Dos defectos reales encontrados en la validación física y corregidos**:
  1. **Crash al abrir la Cola**: `Resources$NotFoundException` en
     `QueueScreen.kt:115` por usar `stringResource(R.plurals.…)` → sustituido
     por `pluralStringResource` (patrón ya usado en `LibraryScreen`).
  2. **Contador sin formatear** (`%1$d pistas`): `pluralStringResource` exige
     pasar `count` dos veces (forma + argumento) → corregido; ahora muestra
     «40 pistas».
- **Validación física (APK final, sin crashes)**: Biblioteca → fila →
  mini-barra → **Reproductor** (título, artista, **álbum**, «Reproduciendo»,
  progreso + tiempos, play/pausa, anterior, siguiente, shuffle, repeat,
  botón de cola) → **Cola** («40 pistas», lista real, fila actual
  resaltada) → `BACK` → Reproductor → `BACK` → Biblioteca, con
  **`state=3` durante toda la navegación** (reproducción continua) y buffer
  de crash **vacío** (0 `FATAL EXCEPTION`).

### 14.3 Bloque D — lag Inicio → Biblioteca: diagnóstico y corrección

- **Diagnóstico con evidencia** (código + medición `dumpsys gfxinfo
  framestats`, duración = `FrameCompleted − IntendedVsync`, 5 ciclos por
  pantalla, `logcat -c` + `reset` antes de cada tap):
  - **Causa raíz demostrada**: `LibraryScreen` usaba `Column` +
    `verticalScroll` **no-perezoso**, componiendo las ~40 filas en el primer
    frame. Comparativa en el mismo proceso: **Biblioteca 5/5 frames >300 ms
    (746–1299 ms) vs Inicio 0/5 (41–235 ms)**.
  - **Descartados con evidencia**: Coil/imágenes (sonda `SHOW_ARTWORK=false`:
    frames largos persisten: 1100/748/510 ms), JIT de ART (contentions de
    lock = 0,4 ms), `VerifyClass` (solo en arranque frío), nº de filas por sí
    solo (sonda `take(10)` no elimina el frame largo).
- **Corrección**: `LibraryScreen` pasa de `Column+verticalScroll` a
  **`LazyColumn`** con `itemsIndexed(key = track.id)`; espaciado idéntico
  replicado con paddings por item; cabecera/búsqueda/categorías en un único
  item fijo; `LibrarySearchEmptyState` y `LibraryFooter` como items propios.
- **Resultado (misma métrica, mismo protocolo)**:
  | Pantalla | Antes (Column) | Después (LazyColumn) | >300 ms |
  |---|---|---|---|
  | Biblioteca | 1299.5 / 965.3 / 910.7 / 766.7 / 746.7 ms (media ~938 ms) | 35.3 / 228.1 / 221.9 / 228.2 / 195.4 ms (media ~182 ms) | **5/5 → 0/5** |
  | Inicio (regresión) | 235.1 / 218.9 / 122.3 / 40.7 / 93.8 ms | 31.5 / 29.5 / 20.8 / 55.7 / 192.1 ms | 0/5 → 0/5 |
- **Sin regresión visual**: capturas 46–50 (scroll y top) confirman el
  mismo diseño. **Instrumentación eliminada** tras la validación (grep
  `AURORA_PERF|PRUEBA DE RENDIMIENTO|take\(10\)` → sin resultados).

### 14.4 Bloque E — regresión JVM + APK + pruebas físicas

| Comprobación | Resultado |
|---|---|
| `gradlew testDebugUnitTest` | ✅ **86/86 pruebas, 0 fallos** (46 + 8 + 23 + **9 nuevas `PlaybackModelsTest`**) |
| `gradlew assembleDebug` | ✅ **BUILD SUCCESSFUL**, sin warnings nuevos (solo los preexistentes de `hiltViewModel`) |
| APK final | ✅ `app/build/outputs/apk/debug/app-debug.apk` = **76 518 719 bytes**, SHA-256 `A34219027815B09504BB1CC54CD2ADC03B802B2D41F9453549387EDC856FECFC` (compilado **sin** instrumentación) |
| Búsqueda en Biblioteca | ✅ Filtra `jurassic` → 3 coincidencias; «Limpiar búsqueda» restaura 40 pistas |
| Reproductor completo | ✅ Título, artista, **álbum**, «Reproduciendo», `0:12 / 2:18`, «Posición 0:12 de 2:18», 6 controles + botón de cola (captura 72) |
| Cola | ✅ «40 pistas», lista real, fila actual resaltada con «Reproduciendo ahora» (captura 73) |
| Navegación y `BACK` | ✅ Cola → Reproductor → Biblioteca con un `BACK` por paso (pila `home > library > player > queue` verificada) |
| Reproducción continua | ✅ `state=3` con posición avanzando (5528 → 41784 ms) durante toda la navegación |
| Estabilidad | ✅ Buffer de crash **sin** `FATAL EXCEPTION` de `com.auroramusic.app` |

### 14.5 Limitaciones declaradas (bloques B–F)

1. **Estado `ERROR` del Reproductor no provocado en dispositivo**: el camino
   de error (`runEngine` → `ERROR`) está cubierto por pruebas JVM
   (`PlayerManagerTest`) pero no se forzó una falla de reproducción real.
   `Loading`/`Buffering` tampoco se observaron en pantalla (la reproducción
   local arranca casi instantánea); sí está cubierto por los 8 estados en
   `PlaybackModels`.
2. **Aparición del teclado (IME)**: al tocar el campo de búsqueda el IME
   permanece abierto y absorbe los taps de la mitad inferior; se cerró con
   `keyevent 4` durante las pruebas. Comportamiento estándar de Android, no
   se modificó (fuera de alcance).
3. **Taps sintéticos de ADB intermitentes en MIUI (KI-18)**: se volvieron a
   observar taps perdidos y `uiautomator dump` fallidos; todos los pasos se
   repitieron con verificación antes de declarar un resultado.
4. **Escenarios ya declarados en §12.4** (foco de audio, `onTaskRemoved`,
   desconexión de auriculares) siguen sin provocarse.
5. **No se inició FASE 5** ni ninguna fase posterior; sin Release/AAB/firma.
