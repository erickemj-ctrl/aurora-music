# BUILD INSTRUCTIONS — AURORA MUSIC

> Versión 2.1 · 2026-12-06 · FASE 3B
> Versión 2.2 · 2026-12-06 · FASE 3C (registros de build/pruebas, permisos, troubleshooting)
> Instrucciones de compilación para **Windows 11**.
> ✅ **Estado actual: EJECUTABLE** (FASE 3A, FASE 3B y FASE 3C). JDK Temurin 21 instalado con
> `JAVA_HOME` en Machine (BL-01 resuelto), Android Studio 2026.2.2 instalado y
> wrapper Gradle 9.6.0 incluido en el repositorio.
> `cmdline-tools` sigue ausente (BL-02) pero **no es necesario** para compilar
> con el wrapper; solo se necesita para `sdkmanager`/`avdmanager` por CLI.
> Desde FASE 3B el build procesa anotaciones con **KSP** (Hilt); **no hay KAPT**.
> Desde FASE 3C la Biblioteca lee MediaStore y solicita permisos **en tiempo de uso**
> (`READ_MEDIA_AUDIO` en API 33+; `READ_EXTERNAL_STORAGE` con `maxSdkVersion="32"` en API 30–32).

---

## 1. Requisitos previos (instalación pendiente de autorización)

| # | Requisito | Versión | Estado | Comando de instalación (winget) |
|---|---|---|---|---|
| 1 | **JDK** | Temurin **21.0.13.1** x64 | ✅ INSTALADO (FASE 1) | — (`winget install EclipseAdoptium.Temurin.21.JDK`) |
| 2 | **Android cmdline-tools** | última | ❌ FALTA (no bloquea el build) | Vía Android Studio o descarga directa |
| 3 | **Android Studio** | 2026.2.2.11 (Rabbit 2 Patch 3) | ✅ INSTALADO (FASE 2) | — (`winget install Google.AndroidStudio`) |
| 4 | Git | 2.55.0 | ✅ | — |
| 5 | Plataforma Android | API 37 (`android-37.0`) | ✅ | — |
| 6 | Build-Tools | 36.0.0 | ✅ | — |
| 7 | Platform-Tools (adb) | 37.0.1 | ✅ | — |

### 1.1 Variables de entorno requeridas

```powershell
# Tras instalar el JDK (ajustar la ruta a la real):
[Environment]::SetEnvironmentVariable("JAVA_HOME", "C:\Program Files\Eclipse Adoptium\jdk-21.0.x.x-hotspot", "User")

# Tras instalar cmdline-tools:
[Environment]::SetEnvironmentVariable("ANDROID_HOME", "$env:LOCALAPPDATA\Android\Sdk", "User")

# Añadir al PATH:
[Environment]::SetEnvironmentVariable("Path", "$env:Path;C:\Program Files\Eclipse Adoptium\jdk-21.0.x.x-hotspot\bin;%LOCALAPPDATA%\Android\Sdk\platform-tools", "User")
```

> ⚠️ Estos comandos **modifican variables de entorno**. Requieren autorización explícita
> del usuario y deben ejecutarse solo después de instalar los binarios.

### 1.2 Layout del SDK esperado

```
C:\Users\erick\AppData\Local\Android\Sdk\
├── build-tools\36.0.0      ✅
├── emulator\               ✅
├── licenses\               ✅
├── platform-tools\          ✅
├── platforms\android-37.0\ ✅
├── cmdline-tools\           ❌ FALTA  ← requisito
└── system-images\           ❌ FALTA  ← necesario para emulador
```

---

## 2. Compilación

### 2.1 Primera vez (sin Android Studio)

```powershell
cd "C:\Users\erick\Desktop\Proyecto Aurora\Aurora Music Project"

# 1. Verificar la versión del wrapper (descarga Gradle 9.6.0 la primera vez)
.\gradlew.bat --version

# 2. Build de depuración
.\gradlew.bat assembleDebug

# 3. Instalar en un dispositivo/emulador conectado (requiere dispositivo)
.\gradlew.bat installDebug
```

> **Registro real de FASE 3A (2026-12-06):** `.\gradlew.bat :app:assembleDebug`
> → **BUILD SUCCESSFUL en 2m 26s** (36 tareas; primera ejecución incluyó la
> descarga de Gradle 9.6.0). Salida:
> `app\build\outputs\apk\debug\app-debug.apk` = **61 899 904 bytes = 59,03 MiB = 61,90 MB** (medido).
> `installDebug` **no ejecutado**: no hay dispositivo/emulador conectado.

> **Registro real de FASE 3B (2026-12-06):**
> - `.\gradlew.bat :app:assembleDebug` (build de referencia, previo al código) →
>   **BUILD SUCCESSFUL en 1s** (36 tareas up-to-date).
> - Tras añadir Hilt/KSP/navegación → **BUILD SUCCESSFUL en 3m 39s** (39 tareas),
>   con `:app:kspDebugKotlin`, `hiltCollectClassesDebug`,
>   `hiltAggregateDepsDebug`, `hiltJavaCompileDebug` y
>   `transformDebugClassesWithAsm` ejecutándose (KSP procesa Hilt).
> - APK regenerado: `app-debug.apk` = **66 073 774 bytes = 63,01 MiB = 66,07 MB**.
> - `installDebug` sigue **no ejecutado**: sin dispositivo/emulador (BL-03).

> **Registro real de FASE 3C (2026-12-06):**
> - Build de línea base (Paso A) → `:app:assembleDebug` **BUILD SUCCESSFUL**
>   (tareas up-to-date) y `:app:testDebugUnitTest` **BUILD SUCCESSFUL (10/10)**.
> - Tras añadir MediaStore/permisos/Coil/ViewModel → `:app:assembleDebug` →
>   **BUILD SUCCESSFUL** con `:app:kspDebugKotlin`, `hiltCollectClassesDebug`,
>   `hiltAggregateDepsDebug`, `hiltJavaCompileDebug`.
> - Build final de verificación tras `:app:clean` → **BUILD SUCCESSFUL**;
>   APK regenerado: `app-debug.apk` = **67 284 161 bytes = 64,17 MB**.
> - **Sin warnings nuevos** (solo los preexistentes de AGP 9: opt-outs
>   deprecados, variantes legacy, `kotlin.android` deprecado,
>   `Unable to strip …so`).
> - `installDebug` sigue **no ejecutado**: sin dispositivo/emulador (BL-03).
>   **No se generó APK Release ni AAB.**

> **Registro real de FASE 4 (2026-12-07):**
> - `:app:testDebugUnitTest` → **BUILD SUCCESSFUL (77/77)**.
> - `:app:assembleDebug` → **BUILD SUCCESSFUL**; sin warnings nuevos (solo los
>   preexistentes de AGP 9 y el aviso de `hiltViewModel` deprecado).
> - APK: `app-debug.apk` = **75 820 901 bytes**; **instalado en el dispositivo
>   físico** con `adb install -r` (BL-03 se mantiene para el **emulador**: sigue
>   sin AVD/system-images, pero ya hay dispositivo físico real para validar).
> - **No se generó APK Release ni AAB; no se firmó nada.**

### 2.2 Build estándar

```powershell
# APK de depuración
.\gradlew.bat assembleDebug

# APK de release (requiere firma — ver sección 4)
.\gradlew.bat assembleRelease

# App Bundle para Play Store
.\gradlew.bat bundleRelease
```

### 2.3 Limpieza

```powershell
.\gradlew.bat clean
.\gradlew.bat --stop          # detiene el Gradle daemon
Remove-Item -Recurse -Force .\build, .\app\build   # opcional, libera disco
```

> ⚠️ En esta máquina hay solo **31.5 GB libres**. Ejecutar `clean` entre fases
> grandes ayuda a no agotar el disco.

### 2.4 Tests

```powershell
.\gradlew.bat test                     # unit tests de todos los módulos
.\gradlew.bat testDebugUnitTest        # solo debug unit
.\gradlew.bat connectedDebugAndroidTest  # instrumentados (requiere dispositivo/emulador)
.\gradlew.bat lint
```

> **Registro real FASE 3B (2026-12-06):** `.\gradlew.bat :app:testDebugUnitTest`
> → **BUILD SUCCESSFUL, 10/10 pruebas superadas** (0 fallos, 0 errores):
> `ThemeModeTest` (6) y `ThemePreferencesRepositoryTest` (4, DataStore real
> sobre fichero temporal en `%TEMP%`).
> `connectedDebugAndroidTest` y `lint` **no ejecutados** (sin dispositivo / no
> requeridos en la fase).

> **Registro real FASE 3C (2026-12-06):** `.\gradlew.bat :app:testDebugUnitTest`
> → **BUILD SUCCESSFUL, 46/46 pruebas superadas** (0 fallos, 0 errores):
> `LibraryCatalogTest` (23, lógica pura de agrupación/búsqueda/orden/duración),
> `AudioRowMapperTest` (13, mapeo completo e incompleto de metadatos),
> `ThemeModeTest` (6) y `ThemePreferencesRepositoryTest` (4) — las 10 de
> FASE 3B siguen en verde (sin regresiones).
> **No se añadieron dependencias de prueba** (sin Robolectric ni
> instrumentación): MediaStore real **no puede probarse en este entorno**
> (sin dispositivo/emulador — BL-03).

> **Registro real FASE 4 (2026-12-07):** `.\gradlew.bat :app:testDebugUnitTest`
> → **BUILD SUCCESSFUL, 77/77 pruebas superadas** (0 fallos, 0 errores):
> `PlaybackQueueTest` (8, cola en memoria: set/update/snapshot/clear/shuffle),
> `PlayerManagerTest` (23, con `FakePlayerEngine`: 8 estados, play/pausa,
> play-from-index, siguiente/anterior, shuffle, repeat, errores sin crash) y
> las 46 previas (sin regresiones). `.\gradlew.bat :app:assembleDebug` →
> **BUILD SUCCESSFUL** (`app-debug.apk` 75 820 901 bytes). El motor Media3 se
> probó además **en dispositivo físico** (ver §3.3), ya que su comportamiento
> real (notificación, candado, BT) no es testeable en JVM.

---

## 3. Ejecución

### 3.1 Emulador (requiere AVD, pendiente de creación)

```powershell
# Crear AVD (una sola vez) — requiere cmdline-tools + system-images
sdkmanager --list
sdkmanager "system-images;android-36;google_apis;x86_64"
avdmanager create avd -n Aurora_API36 -k "system-images;android-36;google_apis;x86_64" -d pixel_6

# Lanzar
emulator -avd Aurora_API36 -gpu swiftshader_indirect
```

> Con 7.7 GB de RAM, usar `-gpu swiftshader_indirect` (software) y evitar el
> acelerado por hardware si el host se queda sin memoria.

### 3.2 Dispositivo físico

1. Activar **Depuración USB** en el dispositivo.
2. `adb devices` → debe aparecer autorizado.
3. `.\gradlew.bat installDebug`

### 3.3 Validación en dispositivo físico (FASE 4, 2026-12-07)

> Ejecutada sobre el **Xiaomi Redmi Note 9 Pro** real (`bab28ac9`, Android 12 /
> API 31, MIUI V14.0.3.0). Sin emuladores.

```powershell
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"   # NO está en el PATH (KI-09)

# Instalar el APK de la fase
& $adb -s bab28ac9 install -r "app\build\outputs\apk\debug\app-debug.apk"

# Comprobar el servicio en primer plano
& $adb -s bab28ac9 shell "dumpsys activity services com.auroramusic.app"

# Comprobar la sesión multimedia (estado, cola, metadata)
& $adb -s bab28ac9 shell "dumpsys media_session"

# Notificación / pantalla bloqueada
& $adb -s bab28ac9 shell "dumpsys notification"          # o captura de pantalla
cmd /c "$adb -s bab28ac9 exec-out screencap -p > captura.png"   # SIN redirigir dentro de adb

# Estado de la app sin FATAL
& $adb -s bab28ac9 logcat -d -b crash
& $adb -s bab28ac9 logcat -d | Select-String 'FATAL EXCEPTION'

# Bluetooth (salida A2DP)
& $adb -s bab28ac9 shell "dumpsys bluetooth_manager"
```

> **Aviso práctico (MIUI):** los `input tap` sintéticos de ADB se pierden de
> forma intermitente (~30–50 %). Verificar siempre el resultado con
> `uiautomator dump` (leyendo `text`/`content-desc`) y **reintentar** hasta
> confirmar el cambio; no asumir que un tap funcionó. Además, comprobar en qué
> pantalla se está antes de reutilizar coordenadas de otra pantalla.

---

## 4. Firma de release

```powershell
# 1. Generar keystore (UNA sola vez; guardar la contraseña en un lugar seguro)
keytool -genkey -v -keystore aurora-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias aurora

# 2. Crear signing.properties (NUNCA commitear)
#    storeFile=aurora-release.jks
#    storePassword=***
#    keyAlias=aurora
#    keyPassword=***

# 3. Build firmado
.\gradlew.bat assembleRelease
```

> `keystore/` y `*.jks` deben estar en `.gitignore` desde la FASE 1.

---

## 5. Comandos útiles de depuración

```powershell
adb devices
adb shell pm list packages | findstr aurora
adb logcat -s AuroraMusic
adb shell am start -n com.auroramusic.app/.MainActivity
adb shell dumpsys media_session | findstr aurora
```

---

## 6. Solución de problemas

| Sintoma | Causa probable | Solución |
|---|---|---|
| `'java' no se reconoce` | Sin JDK o `JAVA_HOME` mal | Instalar Temurin 21 y definir `JAVA_HOME` |
| `SDK location not found` | Sin `local.properties` ni `ANDROID_HOME` | Crear `local.properties` con `sdk.dir=C\:\\Users\\erick\\AppData\\Local\\Android\\Sdk` |
| `Failed to find target with hash string 'android-37'` | Falta la plataforma | `sdkmanager "platforms;android-37"` |
| `Failed to install the following Android SDK packages` | Licencias | `sdkmanager --licenses` |
| `Could not resolve com.android.tools.build:gradle` | Sin red o repositorio mal configurado | Comprobar conectividad a `maven.google.com` (verificada ✅) |
| `Minimum supported Gradle version is 9.6.0` | Wrapper antiguo | `.\gradlew.bat wrapper --gradle-version 9.6.0` |
| `OutOfMemoryError` | RAM justa (7.7 GB) | Aumentar `org.gradle.jvmargs=-Xmx2g` en `gradle.properties` y cerrar procesos |
| `KSP requested with unknown Kotlin version` | KSP/KGP desalineados | Alinear la versión de KSP con la de Kotlin usada (FASE 3B: **KSP 2.3.15** con Kotlin 2.4.21) |
| `Multiple DataStores active for this file` / fallo al renombrar `*.preferences_pb` | Dos instancias del mismo DataStore (o tests que reabren el mismo fichero en Windows) | Crear el DataStore **una sola vez** (delegado `preferencesDataStore` a nivel de fichero, como `di/ThemeDataStoreModule.kt`); en pruebas JVM, un fichero temporal por escritura (en Windows `Files.move(ATOMIC_MOVE)` no reemplaza un destino existente) |
| `Hilt_MainActivity` / `*_GeneratedInjector` no encontrados | Falta el plugin `hilt` o `ksp` en `app/build.gradle.kts` | Verificar `alias(libs.plugins.ksp)`, `alias(libs.plugins.hilt)` y `ksp(libs.hilt.compiler)` |
| `SecurityException: Permiso de lectura de audio no concedido` | Consulta a MediaStore sin permiso | Solicitar el permiso con Activity Result API **antes** de consultar; `LocalMusicRepositoryImpl` verifica justo antes de cada consulta (FASE 3C) |
| Biblioteca vacía en un dispositivo con música | Permiso concedido pero `IS_MUSIC = 0` (tonos/alarmas) o MediaStore sin indexar | Comprobar que los archivos son música real; añadir música y esperar al indexado (o forzarlo desde Ajustes) |
| Carátula no aparece (se ve el gradiente) | No existe carátula para el álbum o `albumart/{id}` no la resuelve | **Comportamiento esperado**: el Design System muestra el sustituto visual (FASE 3C, sin descargas de red) |
| Coil no carga `content://` | Permiso revocado o URI de otro volumen | Revalidar el permiso al reanudar la pantalla (`LifecycleResumeEffect` → `onScreenResumed`) |
| Emulador muy lento | GPU integrada | `-gpu swiftshader_indirect`, reducir resolución de AVD |
| `adb` no encontrado | No está en PATH | Añadir `%LOCALAPPDATA%\Android\Sdk\platform-tools` al PATH |

---

## 7. `local.properties` (ejemplo, no versionar)

```properties
sdk.dir=C\:\\Users\\erick\\AppData\\Local\\Android\\Sdk
```

---

## 8. `gradle.properties` — estado real (ya existe desde FASE 3A)

> **Actualizado el 2026-12-06 (auditoría post-FASE 3A).** Este archivo
> **ya existe** en la raíz del proyecto (creado en FASE 3A), igual que
> `gradle/libs.versions.toml` (sección 9). Contenido real actual:

```properties
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
org.gradle.parallel=true
org.gradle.caching=true
org.gradle.configuration-cache=true
android.useAndroidX=true
android.nonTransitiveRClass=true
kotlin.code.style=official
# Opt-out 1 — KI-04 resuelto en FASE 3A (obligatorio para usar kotlin-android externo)
android.builtInKotlin=false
# Opt-out 2 — KI-04 resuelto en FASE 3A (sin él: ClassCastException … BaseExtension)
android.newDsl=false
```

**Deuda técnica de los dos opt-outs de AGP 9 (migración PENDIENTE):**

| Opt-out | Estado | Migración futura |
|---|---|---|
| `android.builtInKotlin=false` | Presente y **deprecado** (warning en cada build; «removed in version 10.0») | Al actualizar a AGP 10: eliminar y migrar a **built-in Kotlin** (guía oficial `kotl.in/gradle/agp-built-in-kotlin`) |
| `android.newDsl=false` | Presente y **deprecado** (warning en cada build; «removed in version 10.0») | Al actualizar a AGP 10: eliminar y adoptar el *new DSL* de AGP 9+ |

Ninguno de los dos debe quitarse antes de esa migración: sin ellos el plugin
externo `kotlin-android` falla con `ClassCastException … BaseExtension`
(error reproducido y resuelto el 2026-12-06). **La migración queda pendiente
para una fase futura con autorización** (ver `TECHNICAL_DECISIONS.md` D-18 y
`KNOWN_ISSUES.md` KI-04).

---

## 9. Checklist antes del primer build

- [x] JDK 21 instalado y `java -version` responde *(FASE 1)*
- [x] `JAVA_HOME` definido *(Machine: Temurin 21.0.13.1)*
- [ ] `cmdline-tools` presente en el SDK *(sigue faltando — BL-02; no bloquea el build)*
- [ ] `ANDROID_HOME` definido *(no bloquea: se usa `local.properties`)*
- [x] `local.properties` creado con `sdk.dir` *(FASE 3A)*
- [x] Plataforma `android-37.0` y build-tools `36.0.0` presentes (ya ✅)
- [x] Conectividad a `maven.google.com` y `repo.maven.apache.org` (ya ✅)
- [x] `gradle/libs.versions.toml` generado *(FASE 3A, no FASE 1)*
- [ ] Al menos 10 GB libres en `C:` (actual: 31.5 GB ✅, pero vigilar)
- [x] `assembleDebug` ejecutado con éxito *(FASE 3A: BUILD SUCCESSFUL)*
- [x] Plugins `ksp` y `hilt` aplicados en `app/build.gradle.kts` *(FASE 3B)*
- [x] `ksp(libs.hilt.compiler)` presente; **sin KAPT** *(FASE 3B)*
- [x] `@HiltAndroidApp` en la Application + `android:name` en el manifiesto *(FASE 3B)*
- [x] `:app:testDebugUnitTest` en verde *(FASE 3B: 10/10)*
- [x] `READ_EXTERNAL_STORAGE` con `maxSdkVersion="32"` + `READ_MEDIA_AUDIO` en el manifiesto *(FASE 3C)*
- [x] Consultas a MediaStore fuera del hilo principal (`Dispatchers.IO`) *(FASE 3C)*
- [x] `coil-compose` añadido y **usado** en `TrackRow` *(FASE 3C; sin dependencias sin uso)*
- [x] `:app:testDebugUnitTest` en verde *(FASE 3C: 46/46)*
- [ ] Prueba en dispositivo/emulador *(pendiente — BL-03; no se afirma prueba visual)*
- [x] `media3-exoplayer` + `media3-session` (estables) añadidos y **usados** *(FASE 4: 1.11.1; sin `media3-ui`)*
- [x] `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_MEDIA_PLAYBACK` + `foregroundServiceType="mediaPlayback"` *(FASE 4)*
- [x] `MediaSessionService` implementado; la UI habla solo por `MediaController`/`PlayerManager` *(FASE 4)*
- [x] `:app:testDebugUnitTest` en verde *(FASE 4: 77/77)*
- [x] **Prueba en dispositivo físico real** *(FASE 4: Xiaomi `bab28ac9`, Android 12 — servicio, sesión, play/pausa, seek, cola, shuffle, repeat, notificación y bloqueo; **Bluetooth sin probar** — KI-19)*
