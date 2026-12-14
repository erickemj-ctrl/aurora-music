# DEPENDENCIES — AURORA MUSIC

> Versión 1.0 · 2026-12-04 · FASE 0
> Versión 1.1 · 2026-12-06 · FASE 3B (§9: versiones realmente usadas en FASE 3B)
> Versión 1.2 · 2026-12-06 · FASE 3C (§10: versiones realmente usadas en FASE 3C)
> Todas las versiones verificadas el 2026-12-04 contra Maven Google / Maven Central.
> El archivo `gradle/libs.versions.toml` se generará en la **FASE 1** con estos valores.
>
> **Nota (2026-12-06, auditoría post-FASE 3A):** las §1–§7 describen el
> **catálogo planificado en FASE 0** y se conservan sin cambios (historial).
> Las versiones **realmente implementadas** están en la **§8** (FASE 3A) y en
> la **§9** (FASE 3B). p. ej. el plan usaba Kotlin 2.5.0; lo compilado es
> **Kotlin 2.4.21**.

---

## 1. Catálogo de versiones (`gradle/libs.versions.toml`)

### [versions]

```toml
[versions]
# --- Build ---
agp               = "9.5.3"
kotlin            = "2.5.0"
ksp               = "2.3.15"
hilt              = "2.61"
gradle-wrapper    = "9.6.0"        # solo informativo; lo fija gradle-wrapper.properties

# --- AndroidX core ---
androidxCoreKtx   = "1.19.1"
androidxLifecycle = "2.11.0"
androidxActivity  = "1.12.0"
androidxNavigation= "2.10.2"
androidxDatastore = "1.3.0"

# --- UI ---
composeBom        = "2026.12.00"
glance            = "1.2.0"

# --- Data / Disk ---
room              = "2.8.5"

# --- Playback ---
media3            = "1.11.1"

# --- Background ---
workManager       = "2.12.0"
coil              = "2.7.0"

# --- Async ---
coroutines        = "1.11.0"

# --- Network ---
retrofit          = "2.12.0"
okhttp            = "5.5.1"
kotlinxSerialization = "1.13.0"

# --- Testing ---
junit4            = "4.13.2"
junitJupiter      = "6.1.3"
turbine           = "1.2.1"
espresso          = "3.7.0"
androidxTestCore  = "POR_VERIFICAR"   # ← metadata no recuperada; verificar en FASE 10
```

---

## 2. Dependencias por módulo

### `gradle/libs.versions.toml` — [libraries]

| Alias | Coordenada | Versión |
|---|---|---|
| `androidx-core-ktx` | `androidx.core:core-ktx` | 1.19.1 |
| `androidx-lifecycle-runtime-compose` | `androidx.lifecycle:lifecycle-runtime-compose` | 2.11.0 |
| `androidx-lifecycle-viewmodel-compose` | `androidx.lifecycle:lifecycle-viewmodel-compose` | 2.11.0 |
| `androidx-activity-compose` | `androidx.activity:activity-compose` | 1.12.0 |
| `androidx-navigation-compose` | `androidx.navigation:navigation-compose` | 2.10.2 |
| `androidx-datastore-preferences` | `androidx.datastore:datastore-preferences` | 1.3.0 |
| `compose-bom` (platform) | `androidx.compose:compose-bom` | 2026.12.00 |
| `compose-ui` | `androidx.compose.ui:ui` | *(via BOM)* |
| `compose-ui-tooling-preview` | `androidx.compose.ui:ui-tooling-preview` | *(via BOM)* |
| `compose-material3` | `androidx.compose.material3:material3` | *(via BOM)* |
| `compose-material-icons` | `androidx.compose.material:material-icons-*` | *(via BOM)* |
| `glance-appwidget` | `androidx.glance:glance-appwidget` | 1.2.0 |
| `glance-material3` | `androidx.glance:glance-material3` | 1.2.0 |
| `room-runtime` | `androidx.room:room-runtime` | 2.8.5 |
| `room-ktx` | `androidx.room:room-ktx` | 2.8.5 |
| `room-compiler` (KSP) | `androidx.room:room-compiler` | 2.8.5 |
| `media3-exoplayer` | `androidx.media3:media3-exoplayer` | 1.11.1 |
| `media3-session` | `androidx.media3:media3-session` | 1.11.1 |
| `media3-ui` | `androidx.media3:media3-ui` | 1.11.1 |
| `media3-datasource` | `androidx.media3:media3-datasource` | 1.11.1 |
| `work-runtime-ktx` | `androidx.work:work-runtime-ktx` | 2.12.0 |
| `work-testing` | `androidx.work:work-testing` | 2.12.0 |
| `coil-compose` | `io.coil-kt:coil-compose` | 2.7.0 |
| `hilt-android` | `com.google.dagger:hilt-android` | 2.61 |
| `hilt-compiler` (KSP) | `com.google.dagger:hilt-compiler` | 2.61 |
| `hilt-navigation-compose` | `androidx.hilt:hilt-navigation-compose` | *(verificar en FASE 2)* |
| `kotlinx-coroutines-android` | `org.jetbrains.kotlinx:kotlinx-coroutines-android` | 1.11.0 |
| `kotlinx-coroutines-test` | `org.jetbrains.kotlinx:kotlinx-coroutines-test` | 1.11.0 |
| `kotlinx-serialization-json` | `org.jetbrains.kotlinx:kotlinx-serialization-json` | 1.13.0 |
| `retrofit` | `com.squareup.retrofit2:retrofit` | 2.12.0 |
| `retrofit-kotlinx-serialization` | `com.squareup.retrofit2:converter-kotlinx-serialization` | 2.12.0 |
| `okhttp` | `com.squareup.okhttp3:okhttp` | 5.5.1 |
| `okhttp-logging-interceptor` | `com.squareup.okhttp3:logging-interceptor` | 5.5.1 |
| `junit` | `junit:junit` | 4.13.2 |
| `junit-jupiter` | `org.junit.jupiter:junit-jupiter` | 6.1.3 |
| `turbine` | `app.cash.turbine:turbine` | 1.2.1 |
| `espresso-core` | `androidx.test.espresso:espresso-core` | 3.7.0 |
| `androidx-test-core` | `androidx.test:core` | **POR_VERIFICAR** |

---

## 3. Plugins (`[plugins]`)

| Alias | Plugin ID | Versión |
|---|---|---|
| `android-application` | `com.android.application` | 9.5.3 |
| `android-library` | `com.android.library` | 9.5.3 |
| `kotlin-android` | `org.jetbrains.kotlin.android` | 2.5.0 |
| `kotlin-serialization` | `org.jetbrains.kotlin.plugin.serialization` | 2.5.0 |
| `ksp` | `com.google.devtools.ksp` | 2.3.15 |
| `hilt` | `com.google.dagger.hilt.android` | 2.61 |

> ⚠️ **Verificación obligatoria en FASE 1**: con AGP 9.x puede ser necesario
> `android.builtInKotlin=false` en `gradle.properties` para usar el plugin
> `kotlin-android` externo. Ver `KNOWN_ISSUES.md` (KI-04).

---

## 4. Repositorios configurados (`settings.gradle.kts`)

```kotlin
pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
```

---

## 5. Catálogo por capa (resumen visual)

```
PRESENTACIÓN
  compose-bom 2026.12.00 · navigation 2.10.2 · lifecycle 2.11.0 · activity 1.12.0
  glance 1.2.0 · coil 2.7.0

DOMINIO
  kotlinx-coroutines 1.11.0 · (sin más dependencias)

DATOS
  room 2.8.5 · datastore 1.3.0 · retrofit 2.12.0 · okhttp 5.5.1
  kotlinx-serialization 1.13.0

REPRODUCCIÓN
  media3 1.11.1 (exoplayer, session, ui, datasource)

SEGUNDO PLANO
  workManager 2.12.0

DI
  hilt 2.61 + ksp 2.3.15

TEST
  junit4 4.13.2 · junit-jupiter 6.1.3 · turbine 1.2.1 · espresso 3.7.0 · coroutines-test 1.11.0
```

---

## 6. Dependencias explícitamente NO usadas (y por qué)

| Librería | Motivo de exclusión |
|---|---|
| Gson / Moshi | Se usa kotlinx-serialization (un solo mecanismo) |
| KAPT | Deprecado; se usa KSP |
| `com.android.support:*` | Obsoleto |
| `androidx.media:media` (legacy) | Sustituido por Media3 |
| Glide | Coil es más simple y nativo de Compose |
| Dagger (puro) | Se usa Hilt |
| Hilt-Compiler con KAPT | Se usa con KSP |

---

## 7. Actualización de dependencias (política)

1. Ninguna dependencia se actualiza sin registrar el cambio en `CHANGELOG.md`.
2. Primero se actualizan las de `core:`, luego `feature:*`.
3. Después de cada actualización: `gradlew test` + `gradlew lint`.
4. Las versiones RC/alpha/beta **no** se usan en ninguna fase.

---

## 8. Versiones REALMENTE usadas — FASE 3A (2026-12-06)

> Las secciones 1–7 describen el catálogo completo planificado en FASE 0.
> Esta sección registra lo que efectivamente se configuró y compiló en FASE 3A.

| Componente | Versión usada | Origen / nota |
|---|---|---|
| AGP | **9.5.3** | Maven Google — última estable (tabla oficial: Gradle mínimo 9.6.0, Build-Tools 36.0.0, JDK 17) |
| Gradle (wrapper) | **9.6.0** | `services.gradle.org` — SHA-256 validado contra la lista oficial del IDE |
| Kotlin (KGP + Compose Compiler) | **2.4.21** | Maven Central — **desviación documentada** de D-02 (plan FASE 0: **2.5.0**; implementado en FASE 3A: **2.4.21**). Ver D-18 y la aclaración de compatibilidad más abajo. |
| Compose BOM | **2026.09.00** | Maven Google — **desviación documentada**: la 2026.12.00 (Compose 1.13.1) exige `compileSdk >= 37.1` y solo hay plataforma `android-37.0` (instalación de componentes del SDK restringida). Verificado en el `aar-metadata.properties` de `ui-android`: 1.13.1 → `minCompileSdk=37/minCompileMinorSdk=1`; 1.12.1 → `37.0`. 2026.09.00 = Compose 1.12.1 + material3 1.4.0. |
| `androidx.core:core-ktx` | 1.19.1 | idéntico a FASE 0 |
| `androidx.lifecycle:lifecycle-runtime-ktx` | 2.11.0 | idéntico a FASE 0 |
| `androidx.activity:activity-compose` | 1.12.0 | idéntico a FASE 0 |
| `androidx.compose.ui:ui`, `ui-graphics`, `ui-tooling-preview` | vía BOM | — |
| `androidx.compose.material3:material3` | vía BOM | — |
| `androidx.compose.material:material-icons-extended` | vía BOM | **Nuevo justificado**: `SkipPrevious`, `SkipNext` y `MusicNote` no existen en `material-icons-core` y los usa la pantalla demo |
| `androidx.compose.ui:ui-tooling` (debug) | vía BOM | Previews de los 3 temas |

**Aclaración de compatibilidad Kotlin–AGP (auditoría post-FASE 3A, 2026-12-06):**

- Tabla oficial de **Android** (`developer.android.com/build/kotlin-support`):
  Kotlin 2.4 exige AGP **8.5.2+** (mínimo, sin tope) → AGP 9.5.3 **cumple** ese mínimo.
- Tabla oficial de **Kotlin** (`kotlinlang.org/docs/gradle-configure-project.html`,
  consultada el 2026-12-06): KGP **2.4.20–2.4.21** tiene como rango plenamente
  soportado **Gradle 7.6.3–9.7.0** (Gradle 9.6.0 ✅ dentro) y **AGP 8.5.2–9.3.1**
  → **AGP 9.5.3 queda fuera del tope superior declarado (9.3.1)**.
- Conclusión con las palabras exactas: la combinación **Kotlin 2.4.21 +
  AGP 9.5.3 compila, pero la compatibilidad completa no está certificada**.
  El build exitoso observado no equivale a certificación de compatibilidad.
- Dato verificado el mismo día: **ninguna fila** de la tabla de Kotlin cubre
  AGP 9.5.3 (ni 2.4.20–2.4.21, ni 2.5.0 → AGP máx. 9.4.1).
- **Versión planificada (FASE 0) vs. implementada (FASE 3A):** el catálogo
  histórico de la §1–§5 refleja el plan original con **Kotlin 2.5.0**; lo que
  realmente se compiló en FASE 3A es **Kotlin 2.4.21** (esta §8). El catálogo
  histórico **no se borra**: se conserva como registro del plan.

**NO incluidos en FASE 3A** (planificados en §1–5, entran cuando el código los use):
Hilt · KSP · Room · DataStore · Navigation Compose · Media3 · Glance ·
WorkManager · Coil · Retrofit · OkHttp · kotlinx-serialization ·
kotlinx-coroutines (explícito) · libs de testing.

> **Actualización FASE 3B (2026-12-06):** de esa lista, **ya están incluidos**
> Hilt, KSP, DataStore, Navigation Compose, `androidx.hilt:hilt-navigation-compose`,
> `lifecycle-runtime-compose` y `junit`. La lista anterior se conserva tal cual
> como registro del alcance de FASE 3A. Los que siguen **fuera** en FASE 3B:
> Room · Media3 · Glance · WorkManager · Coil · Retrofit · OkHttp ·
> kotlinx-serialization · kotlinx-coroutines (explícito) · Turbine · Espresso.
> Detalle en la §9.

**Configuración relevante:**
- `gradle.properties` → `android.builtInKotlin=false` (opt-out documentado, ver D-18 / KI-04).
- `kotlin { compilerOptions { jvmTarget = JVM_17 } }` + `compileOptions` 17 (sintaxis actual oficial).

---

## 9. Versiones REALMENTE usadas — FASE 3B (2026-12-06)

> Registra lo añadido y compilado en la **FASE 3B** (navegación + DataStore +
> Hilt + KSP + Biblioteca). Las §1–§8 se conservan sin cambios (historial).

### 9.1 Nuevas dependencias y plugins (resueltas en el build)

| Componente | Versión resuelta | Configuración | Uso real en código |
|---|---|---|---|
| Plugin `com.google.devtools.ksp` | **2.3.15** | `ksp` (app) + `apply false` (raíz) | Procesa Hilt. **No se usa KAPT en ningún punto.** |
| Plugin `com.google.dagger.hilt.android` | **2.61** | `hilt` (app) + `apply false` (raíz) | `@HiltAndroidApp`, `@AndroidEntryPoint`, `@HiltViewModel` |
| `com.google.dagger:hilt-android` | **2.61** | `implementation` | Runtime de Hilt |
| `com.google.dagger:hilt-compiler` | **2.61** | `ksp` | Generación de grafo (KSP) |
| `androidx.hilt:hilt-navigation-compose` | **1.4.0** | `implementation` | Integración ViewModel/Compose |
| `androidx.navigation:navigation-compose` | **2.10.2** | `implementation` | `NavHost` entre Inicio y Biblioteca |
| `androidx.datastore:datastore-preferences` | **1.3.0** | `implementation` | Preferencia de tema (Flow + `suspend`) |
| `androidx.lifecycle:lifecycle-runtime-compose` | **2.11.0** | `implementation` | `collectAsStateWithLifecycle()` |
| `junit:junit` | **4.13.2** | `testImplementation` | `ThemeModeTest` + `ThemePreferencesRepositoryTest` |

Verificación con `gradlew :app:dependencies` (2026-12-06):
`com.google.dagger:hilt-android:2.61` (y `2.59 → 2.61` en las transitivas),
`androidx.navigation:navigation-compose:2.10.2`,
`androidx.datastore:datastore-preferences:1.3.0`,
`androidx.hilt:hilt-navigation-compose:1.4.0`,
`androidx.lifecycle:lifecycle-runtime-compose:2.11.0`,
`junit:junit:4.13.2` (en `debugUnitTestRuntimeClasspath`).

### 9.2 Justificación de compatibilidad (Paso B de FASE 3B)

| Combinación | Fuente oficial | Veredicto |
|---|---|---|
| **KSP 2.3.15** con KGP 2.4.21 / AGP 9.5.3 / Gradle 9.6.0 / JDK 21 | `kotlinlang.org/docs/ksp-overview.html` (23-11-2026): soporta KGP **2.3.20–2.4.x**, AGP ≥ 8.13.0, Gradle ≥ 8.13, JDK ≥ 17 | ✅ compatible (release 2.3.15 del 2026-12-03 solo impone mínimos: Gradle 8.13+, KSP 2.3.9+/KGP 2.2.10+) |
| **Hilt 2.61 + KSP** | `dagger.dev/dev-guide/ksp`: *"Dagger's KSP support is stable as of Dagger 2.60+ and KSP 2.3.9+"* | ✅ estable (2.61 > 2.60 y 2.3.15 > 2.3.9) |
| **navigation-compose 2.10.2** | `aar-metadata.properties` de `navigation-compose-android`: `minCompileSdk=37`, `minAndroidGradlePluginVersion=9.1.0` | ✅ (compileSdk 37, AGP 9.5.3) |
| **datastore-preferences 1.3.0** | `aar-metadata.properties`: `minCompileSdk=34`, `minAGP=8.1.1` | ✅ |
| Plugins `com.google.devtools.ksp` / `com.google.dagger.hilt.android` | Gradle Plugin Portal | ✅ ambos publicados |

**Advertencia persistente (no oculta):** la combinación **Kotlin 2.4.21 +
AGP 9.5.3 compila, pero la compatibilidad completa no está certificada**
(tope declarado por la tabla de Kotlin: AGP 9.3.1). Esto es independiente de
KSP/Hilt y se mantiene abierto en `KNOWN_ISSUES.md`.

### 9.3 Comprobación de procesamiento (Paso I)

- `gradlew :app:assembleDebug` → **BUILD SUCCESSFUL**; tareas ejecutadas:
  `:app:kspDebugKotlin`, `:app:hiltCollectClassesDebug`,
  `:app:hiltAggregateDepsDebug`, `:app:hiltJavaCompileDebug`,
  `:app:transformDebugClassesWithAsm`.
- Código generado en `app/build/generated/ksp/debug/java/`:
  `Hilt_MainActivity.java`, `MainActivity_GeneratedInjector.java`,
  `AuroraMusicApplication_GeneratedInjector.java`,
  `ThemePreferencesRepository_Factory.java`, `AuroraAppViewModel_Factory.java`,
  `AuroraAppViewModel_HiltModules*.java`,
  `ThemeDataStoreModule_ProvideThemeDataStoreFactory.java`,
  `hilt_aggregated_deps/_com_auroramusic_app_*.java`.
- `gradlew :app:testDebugUnitTest` → **10/10 pruebas superadas** (6 de
  `ThemeModeTest`, 4 de `ThemePreferencesRepositoryTest`).

### 9.4 Dependencias NO añadidas en FASE 3B

Sin Media3 · Room · permisos · audio · Glance · WorkManager · Coil · red ·
Retrofit · OkHttp · kotlinx-serialization · kotlinx-coroutines-test ·
Turbine · Espresso. Ninguna dependencia se añadió sin uso en código
(regla de la fase). Tampoco se actualizó ninguna versión existente.

---

## 10. Versiones REALMENTE usadas — FASE 3C (2026-12-06)

> Registra lo añadido y compilado en la **FASE 3C** (biblioteca real:
> MediaStore + permisos + repositorio + carátulas). Las §1–§9 se conservan
> sin cambios (historial).

### 10.1 Nueva dependencia (resuelta en el build)

| Componente | Versión resuelta | Configuración | Uso real en código |
|---|---|---|---|
| `io.coil-kt:coil-compose` | **2.7.0** | `implementation` | Carga de carátulas locales (`content://` de MediaStore) en `TrackRow.kt` con `AsyncImage`; fallback al gradiente del Design System |

- **Nueva entrada** `coil = "2.7.0"` en `[versions]` y
  `coil-compose = { module = "io.coil-kt:coil-compose", version.ref = "coil" }`
  en `[libraries]`. **Ninguna versión existente se modificó.**
- Versión elegida en FASE 0 (decisión **D-10**, verificada en Maven Central);
  se reutiliza en lugar de introducir Coil 3.x (que no estaba verificada).
- Ninguna otra dependencia se añadió. **Sin KAPT** (0 usos de `kapt(...)`).

### 10.2 Dependencias de FASE 3B reutilizadas (sin cambios)

| Componente | Versión | Uso en FASE 3C |
|---|---|---|
| `com.google.dagger:hilt-android` / `hilt-compiler` (`ksp`) | 2.61 | `LibraryModule` (`@Binds`), `LibraryViewModel`, `MediaStoreAudioDataSource`, `LocalMusicRepositoryImpl` |
| `androidx.hilt:hilt-navigation-compose` | 1.4.0 | `hiltViewModel()` en `LibraryScreen` |
| `androidx.lifecycle:lifecycle-runtime-compose` | 2.11.0 | `collectAsStateWithLifecycle()` + `LifecycleResumeEffect` (revalidación del permiso al reanudar) |
| `androidx.activity:activity-compose` | (BOM/FASE 3A) | Activity Result API: `rememberLauncherForActivityResult` + `RequestPermission` |
| `androidx.datastore:datastore-preferences` | 1.3.0 | **Intacto**: la persistencia de temas de FASE 3B no se tocó |
| `junit:junit` | 4.13.2 | `LibraryCatalogTest` (23) + `AudioRowMapperTest` (13) |

### 10.3 Comprobación de procesamiento (Paso M)

- `gradlew --version` → Gradle **9.6.0**, JVM **21.0.13.1** (sin cambios).
- `gradlew :app:assembleDebug` → **BUILD SUCCESSFUL**; tareas
  `:app:kspDebugKotlin`, `:app:hiltCollectClassesDebug`,
  `:app:hiltAggregateDepsDebug`, `:app:hiltJavaCompileDebug`.
- Código nuevo generado en `app/build/generated/ksp/debug/java/`:
  `LibraryViewModel_Factory.java`, `LibraryViewModel_HiltModules*.java`,
  `LocalMusicRepositoryImpl_Factory.java`,
  `MediaStoreAudioDataSource_Factory.java`,
  `_com_auroramusic_app_di_LibraryModule.java`.
- `gradlew :app:testDebugUnitTest` → **46/46 pruebas superadas**
  (13 `AudioRowMapperTest` + 23 `LibraryCatalogTest` + 10 de FASE 3B).
- APK Debug: `app-debug.apk` = **67 284 161 bytes = 64,17 MB**.
  **No se generó APK Release ni AAB.**

### 10.4 Dependencias NO añadidas en FASE 3C

Sin Media3 · ExoPlayer · Room · Glance · WorkManager · coroutines-test ·
Turbine · Robolectric · Espresso · Retrofit · OkHttp · kotlinx-serialization ·
Spotify SDK. **No se añadieron dependencias de prueba de instrumentación** ni
se modificó ninguna versión existente del Version Catalog. Coil 3.x se descartó
por no estar verificada (ver `KNOWN_ISSUES.md` R-03).

---

## 11. Versiones REALMENTE usadas — FASE 4 (2026-12-07)

> Registra lo añadido y compilado en la **FASE 4** (motor de reproducción
> Media3/ExoPlayer + `MediaSessionService`). Las §1–§10 se conservan sin
> cambios (historial).

### 11.1 Nuevas dependencias (resueltas en el build)

| Componente | Versión resuelta | Configuración | Uso real en código |
|---|---|---|---|
| `androidx.media3:media3-exoplayer` | **1.11.1** | `implementation` | `ExoPlayer.Builder` en `AuroraPlaybackService` (audio focus, wake lock, becoming noisy, seek ±10 s) |
| `androidx.media3:media3-session` | **1.11.1** | `implementation` | `MediaSessionService`, `MediaSession`, `MediaController` (notificación, candado, BT) |

- **Nueva entrada** `media3 = "1.11.1"` en `[versions]` y
  `media3-exoplayer` / `media3-session` (con `version.ref = "media3"`) en
  `[libraries]`, en el bloque `# --- Playback ---`. **Ninguna versión existente
  se modificó.**
- **Sin `media3-ui`**: la interfaz del reproductor es propia sobre el Design
  System existente (regla de fase: sin rediseñar la identidad visual).
- **Sin KAPT** (0 usos de `kapt(...)`); KSP sigue procesando Hilt
  (`PlaybackModule`, `PlayerManager`).

### 11.2 Selección de la versión (verificada, no asumida)

| Comprobación | Resultado |
|---|---|
| Versión estable más reciente en Maven Google | ✅ `group-index.xml`: **1.11.1** es la última estable; existe un `1.12.0` **solo alpha/beta/rc** → excluido por regla de fase (nada pre-lanzamiento) |
| `pom.xml` de ambos artefactos | ✅ descargados y leídos en FASE 4 |
| `aar-metadata.properties` | ✅ `minCompileSdk=36` ≤ nuestro `compileSdk 37` · `minAndroidGradlePluginVersion` ≤ 9.5.3 |
| APIs usadas (`javap` sobre el `.aar`) | ✅ `MediaSessionService`, `BasePlayer.seekToNext/seekToPrevious`, `WakeLockManagerInternal` verificadas en bytecode (semántica documentada en D-21/D-22) |

### 11.3 Comprobación de procesamiento

- `gradlew :app:testDebugUnitTest` → **77/77 pruebas superadas**
  (46 de FASE 3A–3C + 8 `PlaybackQueueTest` + 23 `PlayerManagerTest`).
- `gradlew :app:assembleDebug` → **BUILD SUCCESSFUL**; sin warnings nuevos
  (solo los preexistentes de AGP 9 y el aviso de `hiltViewModel` deprecado).
- APK Debug: `app-debug.apk` = **75 820 901 bytes**. **No se generó APK
  Release ni AAB.**

### 11.4 Dependencias NO añadidas en FASE 4

Sin `media3-ui` · `media3-common` explícito (transitiva) · Room · Glance ·
WorkManager · coroutines-test · Turbine · Robolectric · Espresso · Spotify
SDK · MusicBrainz/Cover Art Archive · Retrofit · OkHttp. Ninguna versión
existente del Version Catalog se actualizó; **no se creó el módulo
`:core:player`**.
