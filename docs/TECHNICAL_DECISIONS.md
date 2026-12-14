# TECHNICAL DECISIONS — AURORA MUSIC

> Versión 1.0 · 2026-12-04 · FASE 0
> Versión 1.1 · 2026-12-06 · FASE 3B (D-19: KSP, Hilt, Navigation, DataStore)
> Versión 1.2 · 2026-12-06 · FASE 3C (D-20: permisos, MediaStore, Coil, estados)
> Todas las versiones de este documento fueron verificadas contra fuentes oficiales
> (Maven Google, Maven Central, developer.android.com, kotlinlang.org) el 2026-12-04.
> **No hay versiones inventadas.** Cualquier dato no verificado está marcado explícitamente.

---

## D-01 — Lenguaje y UI

| | |
|---|---|
| **Decisión** | Kotlin + Jetpack Compose |
| **Estado** | Fijo por especificación del proyecto |
| **Detalles** | `package com.auroramusic.app`, minSdk 30, Clean Architecture + MVVM |

---

## D-02 — Versión de Kotlin

| | |
|---|---|
| **Decisión** | **Kotlin 2.5.0** |
| **Fecha de release** | 2026-12-02 (fuente: kotlinlang.org/docs/whatsnew25.html) |
| **Alternativa** | Kotlin 2.4.21 — línea soportada hasta diciembre de 2027 (más conservadora) |
| **Verificado** | ✅ Página oficial "What's new in Kotlin 2.5.0", release del 2026-12-02 |

**Justificación**: última versión estable; compatible con AGP 9.5.x y con KSP 2.3.15
(requisito de KSP: KGP ≥ 2.2.10).

> **Nota histórica (2026-12-06, auditoría post-FASE 3A):** la afirmación
> «compatible con AGP 9.5.x» **no está respaldada por la tabla oficial de
> compatibilidad de Kotlin** (`kotlinlang.org/docs/gradle-configure-project.html`,
> consultada el 2026-12-06), que declara para KGP 2.5.0 el rango AGP
> **8.8.2–9.4.1** (AGP 9.5.3 queda fuera). Debe leerse como **hipótesis de
> FASE 0**, no como compatibilidad certificada. El texto original se conserva
> sin modificar (nunca se edita el pasado).

**Riesgo**: es un release de hace 2 días. Si aparecen incidencias, retroceder a 2.4.21
(sin pérdida de compatibilidad con el resto del stack).

---

## D-03 — Android Gradle Plugin

| Opción | Versión | Gradle mínimo | Build-Tools | JDK | API máxima soportada |
|---|---|---|---|---|---|
| **A (recomendada)** | **AGP 9.5.3** | 9.6.0 | 36.0.0 | 17 | 37 |
| B (alternativa) | AGP 8.13.2 | 8.13 | 35.0.0 | 17 | 36.1 |

**Decisión propuesta: AGP 9.5.3** ✅ *pendiente de confirmación del usuario*

**Justificación**:
- Es la última versión estable de la rama 9.x.
- Única opción que permite `compileSdk 37` (la plataforma `android-37.0` ya está
  instalada en el SDK de esta máquina, así que no habrá que descargar nada más).
- Requiere Build-Tools 36.0.0 → **ya instalado** ✅.
- La rama 8.x queda limitada a API 36.1, lo que obligaría a recompilar con otra
  plataforma o a mantener dos niveles de SDK.

**Verificado**:
- AGP 9.5.3 / Gradle 9.6.0 / Build-Tools 36.0.0 / JDK 17 / API 37 → metadata oficial `dl.google.com`.
- AGP 8.13.2 compatibilidad → `developer.android.com/build/releases/agp-8-13-0-release-notes`
  (Gradle 8.13, Build-Tools 35.0.0, JDK 17, API máxima 36.1).

⚠️ **Riesgo AGP 9.x**: no verificado todavía si hay que declarar
`android.builtInKotlin = false` en `gradle.properties` para usar el Kotlin Gradle
Plugin externo. **Marcar como verificación obligatoria en FASE 1.**

---

## D-04 — Gradle

| | |
|---|---|
| **Decisión** | **Gradle 9.6.0** vía Gradle Wrapper |
| **Alternativa disponible** | Gradle 9.9.3 (última estable descargable en `services.gradle.org`) |
| **Verificado** | ✅ `https://services.gradle.org/distributions/gradle-9.6.0-bin.zip` → HTTP 200 |

**Justificación**: 9.6.0 es la versión mínima que AGP 9.5.3 declara como compatible
("Minimum version: 9.6.0"). Usarla elimina una variable de riesgo; el wrapper permite
subir a 9.9.3 más adelante sin tocar el sistema.

---

## D-05 — SDK

| Parámetro | Valor | Razón |
|---|---|---|
| `minSdk` | **30** | Fijado por especificación (Android 11+) |
| `compileSdk` | **37** | Máximo que soporta AGP 9.5.3; plataforma ya instalada |
| `targetSdk` | **36** | Más conservador: evita imponer cambios de comportamiento de Android 17. Subirlo a 37 en FASE 11 si se requiere para Play Store. |

**Verificado** ✅: `platforms\android-37.0` presente, `version=REL`, `preview_sdk=0` (plataforma estable).

---

## D-06 — Línea de build completa (cadena mínima)

```
JDK 21 (Temurin LTS)
  └─ Gradle 9.6.0 (wrapper)
       └─ AGP 9.5.3
            ├─ Kotlin 2.5.0
            ├─ KSP 2.3.15
            ├─ compileSdk 37 / build-tools 36.0.0
            └─ JDK mínimo 17 (se usa 21)
```

**Verificación cruzada**:
- KSP 2.3.15 exige: Gradle ≥ 8.13 ✅, KGP ≥ 2.2.10 ✅ (2.5.0), AGP ≥ 8.12 ✅ (9.5.3).
- AGP 9.5.3 exige: Gradle ≥ 9.6.0 ✅, JDK ≥ 17 ✅ (21).
- Kotlin 2.5.0 soporta hasta JDK 28 (fuente: What's new in Kotlin 2.5.0 → Kotlin/JVM).

**¿Por qué JDK 21 y no 17?** JDK 21 es LTS, está dentro del rango soportado por
AGP 9.5.3 (≥17) y es lo que Android Studio distribuye. JDK 17 también es válido si
el usuario lo prefiere.

---

## D-07 — Inyección de dependencias

| | |
|---|---|
| **Decisión** | **Hilt 2.61** |
| **Verificado** | ✅ metadata Maven Central: `2.59.2, 2.60, 2.60.1, 2.61` |
| **KSP sobre KAPT** | Sí. KAPT está en mantenimiento; Hilt y Room soportan KSP. |

---

## D-08 — Persistencia

| | |
|---|---|
| **Room** | **2.8.5** (verificado en metadata Google Maven) |
| **DataStore** | **1.3.0** |
| **Nota** | Room 2.8.x requiere KSP (o KAPT). Migraciones explícitas, sin destrucción en release. |

---

## D-09 — Reproducción de audio

| | |
|---|---|
| **Decisión** | **Media3 / ExoPlayer 1.11.1** |
| **Verificado** | ✅ estables recientes de `androidx.media3`: `1.10.0, 1.10.1, 1.11.0, 1.11.1`; `1.12.0-rc01` es RC, descartada |
| **Componentes** | `media3-exoplayer`, `media3-session`, `media3-ui`, `media3-datasource` |
| **Servicio** | `MediaSessionService` (no `MediaBrowserServiceCompat` de la librería `media` antigua) |

---

## D-10 — Widgets y segundo plano

| | |
|---|---|
| **Glance** | **1.2.0** — verificado. Documentación oficial confirmada: framework sobre el runtime de Compose para app widgets, en desarrollo activo. |
| **WorkManager** | **2.12.0** |
| **Coil** | **Coil 2.7.0** (rama `coil`) o **Coil 3.6.3** (rama `coil3`). **Decisión: Coil 2.7.0** por madurez y compatibilidad Compose; Coil 3 es la rama futura. *Pendiente de confirmar.* |

---

## D-11 — Navegación

| | |
|---|---|
| **Decisión** | **Navigation Compose 2.10.2** (verificado en metadata Google Maven) |
| **Patrón** | Rutas tipadas como `sealed interface`/`@Serializable` + `NavHost` único en `:app` |

---

## D-12 — Red

| Librería | Versión elegida | Alternativa | Verificado |
|---|---|---|---|
| Retrofit | **2.12.0** | 3.0.0 (nueva API, posibles cambios) | ✅ `2.10.0, 2.11.0, 2.12.0, 3.0.0` |
| OkHttp | **5.5.1** | — | ✅ `5.3.2, 5.4.0, 5.5.0, 5.5.1` |
| kotlinx-serialization-json | **1.13.0** | — | ✅ `1.10.0 … 1.13.0` |

**Decisión sobre Retrofit 3.0.0**: se elige **2.12.0**. Retrofit 3.0.0 acaba de
publicarse y cambia API; 2.12.0 es la rama estable consolidada. Se puede migrar en
FASE 12 sin riesgo.

> ⚠️ Retrofit se configura con **kotlinx-serialization**, no con Gson/Moshi, para
> mantener un único mecanismo de serialización.

---

## D-13 — UI común y utilidades

| Librería | Versión | Verificado |
|---|---|---|
| AndroidX Core-KTX | **1.19.1** | ✅ estables: `1.17.0, 1.18.0, 1.19.0, 1.19.1` (`1.20.0-rc01` es RC) |
| Lifecycle (runtime/viewmodel/compose) | **2.11.0** | ✅ |
| Activity Compose | **1.12.0** | ✅ (alineado con la familia 1.12 de AndroidX) |
| Coroutines | **1.11.0** | ✅ |
| Compose BOM | **2026.12.00** | ✅ |

---

## D-14 — Testing

| Librería | Versión | Verificado |
|---|---|---|
| JUnit 4 (instrumentado/Android) | **4.13.2** | ✅ última estable |
| JUnit Jupiter (JVM) | **6.1.3** | ✅ `6.1.0, 6.1.1, 6.1.2, 6.1.3` (`6.2.0-M1` es milestone) |
| Turbine | **1.2.1** | ✅ |
| Espresso Core | **3.7.0** | ✅ `3.5.1, 3.6.0, 3.6.1, 3.7.0` |

⚠️ `androidx.test:core` → metadata no recuperada. **Verificar en FASE 10** antes de fijar versión.

---

## D-15 — Android Studio

| | |
|---|---|
| **Versión estable actual** | Android Studio **Rabbit 2 — 2026.2.2 Patch 3** |
| **Verificado** | ✅ `developer.android.com/studio/releases` (canal stable) |
| **En winget** | `2026.2.2.11` (verificado durante la auditoría) |
| **Alternativa** | Instalar **solo** `cmdline-tools` + JDK por CLI, sin IDE |

**Decisión**: *pendiente del usuario* (decisión #2 de `PROJECT_STATUS.md`).

**Recomendación de esta auditoría**: instalar Android Studio, porque aporta el SDK
Manager gráfico, el AVD Manager y un emulador preconfigurado — algo que con 7.7 GB
de RAM conviene tener bien montado desde el principio. Si el usuario prefiere CLI,
hará falta además descargar `cmdline-tools` a mano.

---

## D-16 — Integraciones externas

| Servicio | Uso | Verificación |
|---|---|---|
| **MusicBrainz API** | Metadatos de artistas/álbumes/canciones | ✅ `musicbrainz.org` → 200. Rate limiting documentado oficialmente (1 req/s por IP). |
| **Cover Art Archive** | Carátulas de álbumes | ✅ `coverartarchive.org` → 200 |
| **Spotify Web API** | Búsqueda y streaming de metadatos | ✅ `accounts.spotify.com` → 200. Flujo **Authorization Code con PKCE** (tutorial oficial verificado). `api.spotify.com/v1` devuelve 410 sin token — comportamiento esperado. |
| **Open-Meteo** | Referencia de API pública sin clave | ✅ 200 (usado solo como referencia, no forma parte del alcance) |

---

## D-17 — Fuente de audio

| Opción | Estado |
|---|---|
| a) Archivos locales del dispositivo (MediaStore) | *Pendiente de decisión* |
| b) Streaming vía Spotify (limitado por ToS de Spotify: no permite descargar) | *Pendiente de decisión* |
| c) Ambos | *Pendiente de decisión* |

> ⚠️ **Advertencia legal/ToS**: la API de Spotify prohíbe almacenar para reproducir
> contenido de audio fuera de las apps de reproducción autorizadas. Esto debe revisarse
> antes de la FASE 7. Documentado en `KNOWN_ISSUES.md` (KI-05).

---

## Resumen de versiones (una línea)

```
JDK 21 · Gradle 9.6.0 · AGP 9.5.3 · Kotlin 2.5.0 · KSP 2.3.15
compileSdk 37 · minSdk 30 · targetSdk 36 · build-tools 36.0.0
Compose BOM 2026.12.00 · Navigation 2.10.2 · Lifecycle 2.11.0 · Activity 1.12.0 · Core-KTX 1.19.1
Hilt 2.61 · Room 2.8.5 · DataStore 1.3.0
Media3 1.11.1 · Glance 1.2.0 · WorkManager 2.12.0 · Coil 2.7.0
Retrofit 2.12.0 · OkHttp 5.5.1 · kotlinx-serialization 1.13.0 · Coroutines 1.11.0
JUnit4 4.13.2 · JUnit Jupiter 6.1.3 · Turbine 1.2.1 · Espresso 3.7.0
```

---

## Fuentes consultadas (2026-12-04)

| Fuente | URL |
|---|---|
| Kotlin 2.5.0 what's new | `https://kotlinlang.org/docs/whatsnew25.html` |
| AGP release notes 8.13 | `https://developer.android.com/build/releases/agp-8-13-0-release-notes` |
| AGP releases (general) | `https://developer.android.com/build/releases/past-releases` |
| Android Studio releases | `https://developer.android.com/studio/releases` |
| Glance (documentación) | `https://developer.android.com/develop/ui/compose/glance` |
| Spotify PKCE | `https://developer.spotify.com/documentation/web-api/tutorials/code-pkce-flow` |
| MusicBrainz rate limiting | `https://musicbrainz.org/doc/MusicBrainz_API/Rate_Limiting` |
| Maven Google (metadata) | `https://dl.google.com/dl/android/maven2/...` |
| Maven Central (metadata) | `https://repo.maven.apache.org/maven2/...` |

---

## D-18 — Ajustes ejecutados en FASE 3A (2026-12-06)

> Se añade como entrada nueva (no se retro-modifica el pasado).

| Tema | Decisión ejecutada en FASE 3A | Motivo / fuente |
|---|---|---|
| **Kotlin** | **2.4.21** (en lugar del 2.5.0 primario de D-02) | La tabla oficial `developer.android.com/build/kotlin-support` solo valida hasta la línea **2.4** (Kotlin 2.4 → AGP 8.5.2+). Para 2.5.0 no hay fila oficial de compatibilidad → opción conservadora. D-02 ya preveía 2.4.21 como alternativa conservadora. 2.5.0 queda como actualización futura cuando Android publique su validación. **Aclaración de compatibilidad (auditoría 2026-12-06): ver el desglose completo más abajo.** |
| **built-in Kotlin (KI-04)** | **`android.builtInKotlin=false` confirmado necesario** y añadido a `gradle.properties` | AGP 9.0+ habilita built-in Kotlin por defecto y obliga a migrar u optar; se opta out para usar `kotlin-android` 2.4.21 con versión explícita. Fuente: `developer.android.com/build/releases/agp-9-0-0-release-notes` (leído en FASE 3A). |
| **KSP / Hilt** | **NO se incorporan en FASE 3A** | No existe nada que inyectar ni anotaciones que procesar (sin repositorios/ViewModels reales). Se añadirán en la fase con DI real. |
| **Navegación** | **NO se incorpora en FASE 3A** | Una sola pantalla; NavHost se añade con la segunda pantalla real. |
| **Estructura de módulos** | **Monomódulo `:app`** (resuelve A-1 de forma provisional) | Sin código compartido aún: crear `:core:*`/`:feature:*` vacíos sería sobrearquitectura. El design system vive en `com.auroramusic.app.designsystem` y se extraerá a `:core:designsystem` cuando existan consumidores reales. |
| **jvmTarget / sourceCompatibility** | **17** | Rango soportado por AGP 9.5.3 (mínimo 17); el JDK real sigue siendo Temurin 21. |
| **Version Catalog** | `gradle/libs.versions.toml` creado con el **subconjunto FASE 3A** | Previsto en FASE 0; se ampliará por fases sin tocar las versiones ya fijadas. |
| **`distributionSha256Sum`** | Añadido al wrapper | SHA-256 oficial de `services.gradle.org` **idéntico** a `gradle-sha256-list.txt` empaquetada en Android Studio (verificado en FASE 3A). |

**Cadena final verificada y compilada en FASE 3A:**

```
JDK 21 (Temurin 21.0.13.1)
  └─ Gradle 9.6.0 (wrapper, SHA-256 validado)
       └─ AGP 9.5.3
            ├─ Kotlin 2.4.21 + Compose Compiler 2.4.21 (built-in Kotlin: OFF)
            ├─ Compose BOM 2026.09.00 (Compose 1.12.1 + material3 1.4.0)
            └─ compileSdk 37 / minSdk 30 / targetSdk 36 / build-tools 36.0.0
```

**Desviación adicional registrada en FASE 3A:** la BOM `2026.12.00` (Compose
1.13.1) no puede usarse porque su `aar-metadata` exige
`minCompileSdk=37/minCompileMinorSdk=1` y en el equipo solo está la plataforma
`android-37.0` (instalar componentes del SDK está restringido). Se bajó a
`2026.09.00` (Compose 1.12.1, `minCompileSdk=37.0`), la última compatible.
Instalar la plataforma `android-37.1` requeriría autorización.

### D-18.1 — Compatibilidad oficial Kotlin 2.4.21 ↔ AGP 9.5.3 (auditoría 2026-12-06)

> Matiz añadido por la auditoría post-FASE 3A. No modifica las decisiones
> históricas; completa lo que D-18 afirma sobre la tabla de compatibilidad.

| Relación | Rango oficial declarado | Valor del proyecto | ¿Dentro del rango? |
|---|---|---|---|
| **KGP 2.4.20–2.4.21 ↔ Gradle** | **7.6.3 – 9.7.0** (`kotlinlang.org/docs/gradle-configure-project.html`) | 9.6.0 | ✅ Sí |
| **KGP 2.4.20–2.4.21 ↔ AGP** | **8.5.2 – 9.3.1** (misma tabla) | **9.5.3** | ❌ **No: 9.5.3 excede el tope superior declarado (9.3.1)** |
| Kotlin 2.4 ↔ AGP (tabla Android `build/kotlin-support`) | AGP mínimo **8.5.2+** (sin tope declarado) | 9.5.3 | ✅ Cumple el mínimo |

**Conclusión oficial, con las palabras exactas requeridas:** la combinación
**Kotlin 2.4.21 + AGP 9.5.3 compila, pero la compatibilidad completa no está
certificada** por la documentación oficial (el rango plenamente soportado de
KGP 2.4.20–2.4.21 para AGP termina en **9.3.1**; el build exitoso observado en
este proyecto **no** equivale a certificación de compatibilidad).

**Dato adicional verificado (2026-12-06):** a fecha de consulta **ninguna fila
de la tabla de Kotlin cubre AGP 9.5.3** — ni 2.4.20–2.4.21 (tope 9.3.1) ni
2.5.0 (AGP 8.8.2–9.4.1). La tabla probablemente no se ha actualizado tras el
lanzamiento de AGP 9.5.x; esto no elimina el matiz anterior.

**Fuentes consultadas el 2026-12-06:**
`developer.android.com/build/releases/gradle-plugin` (tabla AGP↔Gradle) ·
`developer.android.com/build/kotlin-support` (tabla Kotlin↔AGP mínimo) ·
`kotlinlang.org/docs/gradle-configure-project.html` (rangos KGP↔Gradle/AGP mín.–máx.) ·
`kotlinlang.org/docs/gradle.html` (índice de compatibilidad) ·
`developer.android.com/build/releases/agp-9-0-0-release-notes` (built-in Kotlin) ·
`kotlinlang.org/docs/gradle-compiler-options.html` (DSL `kotlin.compilerOptions`) ·
metadata Maven Google/Maven Central (AGP, Kotlin, Compose BOM, AndroidX) ·
`services.gradle.org` (Gradle 9.6.0 + SHA-256).

---

## D-19 — Ajustes ejecutados en FASE 3B (2026-12-06)

> Se añade como entrada nueva (no se retro-modifica el pasado). Continúa D-18.

| Tema | Decisión ejecutada en FASE 3B | Motivo / fuente |
|---|---|---|
| **Procesamiento de anotaciones** | **KSP 2.3.15** (`com.google.devtools.ksp`), **sin KAPT en ningún punto** | `kotlinlang.org/docs/ksp-overview.html` (23-11-2026): soporta KGP **2.3.20–2.4.x**, AGP ≥ 8.13.0, Gradle ≥ 8.13, JDK ≥ 17 → cubre nuestro stack (KGP 2.4.21 / AGP 9.5.3 / Gradle 9.6.0 / JDK 21). Release **2.3.15 (2026-12-03)**. |
| **DI** | **Hilt 2.61** con `ksp` | `dagger.dev/dev-guide/ksp`: *«Dagger's KSP support is stable as of Dagger 2.60+ and KSP 2.3.9+»* → 2.61 > 2.60 y 2.3.15 > 2.3.9. Plugins verificados en Gradle Plugin Portal. |
| **Alcance de Hilt** | `@HiltAndroidApp` (Application) + `@AndroidEntryPoint` (Activity) + `@HiltViewModel`/`@Inject` (ViewModel y repositorio) + **un único módulo** `ThemeDataStoreModule` | Solo hay una responsabilidad real que proveer (el `DataStore<Preferences>` con instancia única). Sin módulos vacíos ni proveedores sin uso. |
| **Navegación** | **Navigation Compose 2.10.2** con **rutas centralizadas** en `AuroraDestinations` | `aar-metadata` de `navigation-compose-android`: `minCompileSdk=37`, `minAndroidGradlePluginVersion=9.1.0` ✅. Rutas como constantes → sin cadenas duplicadas. |
| **Persistencia del tema** | **Preferences DataStore 1.3.0** (`datastore-preferences`), fichero `aurora_settings` | `aar-metadata`: `minCompileSdk=34`, `minAGP=8.1.1` ✅. Preferences basta para una preferencia simple; Proto queda reservado (D-08, A-4). |
| **Modelo del tema** | `ThemeMode` (DARK/AMOLED/LIGHT) como **enum de dominio puro** con `storageValue` estable y `DEFAULT = DARK` | Sin dependencias Android/Compose → testeable en JVM. Valor de persistencia inmutable para no romper preferencias guardadas. |
| **Reacción al cambio** | `Flow` + `collectAsStateWithLifecycle()` aplicando el tema **en la raíz** (`MainActivity`), sin reiniciar | Requisito de la fase: el cambio es inmediato en Inicio y Biblioteca. |
| **Manejo de errores** | `catch` en la lectura → `emptyPreferences()` → tema por defecto DARK; error de escritura → tema vigente en memoria | Un fallo de persistencia nunca impide arrancar. |
| **Recogida del estado** | `collectAsStateWithLifecycle()` (no `collectAsState`) | `androidx.lifecycle:lifecycle-runtime-compose:2.11.0` — respeta el ciclo de vida. |
| **Barra inferior** | Componente propio `AuroraBottomBar` (no `NavigationBar` por defecto) | Diseño discreto/premium con píldora + etiqueta solo en el activo, según la identidad visual. |
| **Pruebas** | `junit:4.13.2` con **DataStore real sobre fichero temporal** (`PreferenceDataStoreFactory`) y `runBlocking` | Sin `kotlinx-coroutines-test` (no se añade dependencia sin uso). Ver límite de Windows en D-19.1. |
| **NO añadido** | Media3 · Room · permisos · audio · red · Glance · WorkManager · Coil | Fuera del alcance de FASE 3B. |

**Cadena verificada y compilada en FASE 3B (misma que D-18, ampliada):**

```
JDK 21 (Temurin 21.0.13.1)
  └─ Gradle 9.6.0 (wrapper)
       └─ AGP 9.5.3
            ├─ Kotlin 2.4.21 + Compose Compiler (built-in Kotlin: OFF)
            ├─ KSP 2.3.15 ── procesa ──▶ Hilt 2.61 (hilt-android + hilt-compiler)
            ├─ Compose BOM 2026.09.00
            ├─ Navigation Compose 2.10.2 · DataStore Preferences 1.3.0
            ├─ lifecycle-runtime-compose 2.11.0 · androidx.hilt 1.4.0
            └─ compileSdk 37 / minSdk 30 / targetSdk 36 / build-tools 36.0.0
```

**Advertencia persistente que NO se oculta:** la combinación **Kotlin 2.4.21 +
AGP 9.5.3 compila, pero la compatibilidad completa no está certificada**
(ver D-18.1). FASE 3B no cambia esa situación: KSP/Hilt/Navigation/DataStore
son compatibles con el stack (D-19), pero el matiz de Kotlin↔AGP sigue abierto.

### D-19.1 — Límite de Windows en las pruebas de DataStore (2026-12-06)

Verificado empíricamente con una prueba diagnóstica: en **Windows**, DataStore
escribe con `Files.move(..., ATOMIC_MOVE)` (`FileMoves.android.kt`), que **no
reemplaza un destino ya existente** en la JVM de Windows → la 2ª escritura
sobre el mismo fichero falla con `Unable to rename … This likely means that
there are multiple instances of DataStore for this file`.

- **Impacto en el proyecto:** **ninguno** en el dispositivo (Linux/ext4 usa
  `rename()`, que sí sustituye). Solo afecta a las pruebas JVM en Windows.
- **Solución adoptada:** una escritura por fichero temporal en
  `ThemePreferencesRepositoryTest` (reabrir = alcance nuevo sobre el mismo
  fichero). Documentado también en `BUILD_INSTRUCTIONS.md` §6.
- No se modifica DataStore ni se añade código defensivo en producción.

**Fuentes consultadas el 2026-12-06 (FASE 3B):**
`kotlinlang.org/docs/ksp-overview.html` ·
`dagger.dev/dev-guide/ksp` · `dagger.dev/dev-guide/versions` ·
`github.com/google/ksp/releases` · `github.com/google/dagger/releases` ·
Gradle Plugin Portal (`com.google.devtools.ksp`, `com.google.dagger.hilt.android`) ·
`aar-metadata.properties` de `navigation-compose-android-2.10.2.aar` y
`datastore-preferences-android-1.3.0.aar` (dl.google.com/dl/android/maven2) ·
POM de `dagger-2.61` (Maven Central) ·
`gradlew :app:dependencies` (resolución real en el build).

---

## D-20 — Ajustes ejecutados en FASE 3C (2026-12-06)

> Se añade como entrada nueva (no se retro-modifica el pasado). Continúa D-19.

| Tema | Decisión ejecutada en FASE 3C | Motivo / fuente |
|---|---|---|
| **Permisos de lectura** | `READ_EXTERNAL_STORAGE` con `android:maxSdkVersion="32"` (API 30–32) **+** `READ_MEDIA_AUDIO` (API 33+). **Nada más**: sin `MANAGE_EXTERNAL_STORAGE`, sin escritura, sin imágenes/vídeo, sin notificaciones | `developer.android.com/training/data-storage/shared/media` y `developer.android.com/reference/android/provider/MediaStore.Audio.Media`. Con `minSdk 30`/`targetSdk 36` ambos permisos son necesarios y suficientes |
| **Momento de la solicitud** | **Nunca al iniciar**: solo desde Biblioteca, con Activity Result API (`ActivityResultContracts.RequestPermission`) cuando el usuario pulsa el botón | Regla de la fase + UX: explicación previa (`library_permission_body`), sin bucles de solicitud y sin bloquear Inicio ni la navegación |
| **Verificación en runtime** | `LocalMusicRepositoryImpl.hasReadPermission()` se invoca **justo antes de cada consulta** y de nuevo al reanudar la pantalla (`LifecycleResumeEffect`) | El permiso puede revocarse en cualquier momento; la API no lo garantiza |
| **Denegación permanente** | `Activity.shouldShowRequestPermissionRationale()` en el callback → `PermissionDenied(permanently = true)` → botón a los ajustes de la aplicación | Detecta «no volver a preguntar» sin APIs obsoletas (`Intent.ACTION_APPLICATION_DETAILS_SETTINGS`) |
| **Fuente de datos** | **MediaStore** (`MediaStore.Audio.Media.getContentUri(VOLUME_EXTERNAL_PRIMARY)`) con proyección mínima y filtro `IS_MUSIC != 0` | Consulta oficial, solo contenido accesible con los permisos concedidos; excluye tonos/notificaciones/alarmas; URIs `content://` en lugar de rutas físicas |
| **Modelos de dominio** | `Track`, `Album`, `Artist` **puros** (sin Android) + `AudioRow`/`AudioRowMapper` para el mapeo | Testeables en JVM sin Robolectric ni dispositivo. `Album`/`Artist` se **derivan en memoria** de las canciones → una sola consulta, sin redundancia |
| **Cuándo usar `Flow`** | `Flow` solo donde aporta valor real: `observeLibraryChanges()` (ContentObserver) y `themeMode` (FASE 3B). El resto, funciones `suspend` | «No introducir abstracciones innecesarias»: no hay caso de uso para un `Flow` en `getTracks()` |
| **Hilo y cancelación** | `suspend fun getTracks()` + `withContext(Dispatchers.IO)`; cursor con `use`; índices cacheados antes del bucle; un único `Job` de carga en el ViewModel | Consultas fuera del hilo principal, sin fugas de cursores y sin consultas simultáneas idénticas |
| **Actualización de la biblioteca** | `ContentObserver` dentro de `callbackFlow` con `awaitClose { unregister }` + `conflate()`; el ViewModel decide cuándo recargar | Detecta altas/bajas sin recargas continuas, sin WorkManager y sin servicio en segundo plano; el observador se cancela al dejar de recolectar (sin fugas) |
| **Carátulas** | `coil-compose 2.7.0` cargando `content://media/external/audio/albumart/{albumId}` con **fallback al gradiente del Design System** | Coil 2.7.0 ya verificada en FASE 0 (D-10) y usada en `TrackRow`; no se descarga nada de red. `MediaStore.Audio.Albums.ALBUM_ART` está obsoleto desde API 29; el punto de entrada `albumart/{id}` es el estándar de las apps de música. Si no hay carátula, se ve el sustituto visual |
| **Estados de UI** | `LibraryUiState` **sellado**: `Loading`, `PermissionRequired`, `PermissionDenied(permanently)`, `Empty`, `Success`, `Error` | Un único estado por frame → combinaciones imposibles eliminadas; `Empty` (sin archivos) separado de `PermissionDenied` (sin permiso) |
| **ViewModel** | `@HiltViewModel LibraryViewModel` con `@Inject constructor(LocalMusicRepository)`; sin consultas en composables | MVVM + Hilt ya establecidos en FASE 3B; la pantalla solo pinta el estado |
| **DI** | **Un solo módulo nuevo** `LibraryModule` con `@Binds` (interfaz → impl); `MediaStoreAudioDataSource` con `@Inject constructor` (sin proveedor) | Sin módulos vacíos; **no se duplica** `ThemeDataStoreModule` ni se toca el DataStore de FASE 3B |
| **Pruebas** | `LibraryCatalogTest` (23) + `AudioRowMapperTest` (13) sobre lógica pura. **Sin Robolectric ni instrumentación** | «No añadir Robolectric/instrumentación sin verificar compatibilidad»; MediaStore real **no es testeable aquí** (sin dispositivo — BL-03) y se declara explícitamente |
| **NO añadido** | Media3 · ExoPlayer · reproducción · cola · MediaSession · Room · Spotify · APIs externas · descarga de carátulas · WorkManager | Restricciones de cierre de FASE 3C |

**Cadena compilada en FASE 3C (sin cambios respecto a D-19, más Coil):**

```
JDK 21 (Temurin 21.0.13.1)
  └─ Gradle 9.6.0 (wrapper)
       └─ AGP 9.5.3
            ├─ Kotlin 2.4.21 + Compose Compiler (built-in Kotlin: OFF)
            ├─ KSP 2.3.15 ── procesa ──▶ Hilt 2.61 (hilt-android + hilt-compiler)
            ├─ Compose BOM 2026.09.00
            ├─ Navigation Compose 2.10.2 · DataStore Preferences 1.3.0
            ├─ lifecycle-runtime-compose 2.11.0 · androidx.hilt 1.4.0
            ├─ coil-compose 2.7.0 (carátulas locales, NUEVO en FASE 3C)
            └─ compileSdk 37 / minSdk 30 / targetSdk 36 / build-tools 36.0.0
```

**Advertencia persistente que NO se oculta:** la combinación **Kotlin 2.4.21 +
AGP 9.5.3 compila, pero la compatibilidad completa no está certificada**
(ver D-18.1). FASE 3C no cambia esa situación.

**Fuentes consultadas el 2026-12-06 (FASE 3C):**
`developer.android.com/training/data-storage/shared/media` ·
`developer.android.com/reference/android/provider/MediaStore.Audio.Media` ·
`developer.android.com/reference/android/provider/MediaStore.Audio.Albums` ·
`developer.android.com/reference/android/app/Activity#shouldShowRequestPermissionRationale(java.lang.String)`
· POM/AAR de `io.coil-kt:coil-compose:2.7.0` (Maven Central, verificado en FASE 0)
· `gradlew :app:dependencies` (resolución real en el build).

---

## D-21 — Motor de reproducción ejecutado en FASE 4 (2026-12-07)

> Se añade como entrada nueva (no se retro-modifica el pasado). Continúa D-20.

| Tema | Decisión ejecutada en FASE 4 | Motivo / fuente |
|---|---|---|
| **Versión de Media3** | `androidx.media3:media3-exoplayer:1.11.1` y `androidx.media3:media3-session:1.11.1` (`media3 = "1.11.1"` en el catálogo) | Única versión **estable** en Maven Google (`group-index.xml` consultado en FASE 4). Existe un 1.12.0 pero **solo alpha/beta/rc** → excluido por regla de fase (nada pre-lanzamiento). `aar-metadata` de ambos artefactos: `minCompileSdk=36` ≤ nuestro `compileSdk 37` ✓ |
| **Arquitectura del servicio** | `AuroraPlaybackService : MediaSessionService` con `ExoPlayer.Builder` (`handleAudioFocus = true`, `setHandleAudioBecomingNoisy(true)`, `setWakeMode(WAKE_MODE_LOCAL)`, seek ±10 s) y `MediaSession.Builder(...).setSessionActivity(...)` → `MainActivity` | `MediaSessionService` aporta **notificación multimedia, controles de pantalla bloqueado y botones de Bluetooth sin código propio**. **NO** se sobreescriben `onUpdateNotification` ni `onTaskRemoved`: su semántica por defecto fue verificada por bytecode en FASE 4 |
| **UI ↔ reproductor** | La UI **nunca** toca `ExoPlayer`: `PlayerViewModel → PlayerManager (@Singleton) → PlayerEngine (interfaz) → MediaControllerEngine → MediaController → MediaSession → ExoPlayer` | Requisito de fase + Clean Architecture: el motor es intercambiable y se prueba en JVM con `FakePlayerEngine` (sin Robolectric ni dispositivo) |
| **Navegación siguiente/anterior/shuffle/repeat** | **Delegada a Media3** mediante `MediaController.seekToNext() / seekToPrevious() / setShuffleModeEnabled() / setRepeatMode()`; la cola propia **no** intercepta comandos | `MediaController.Callback.onPlayerCommandRequest` **solo permite rechazar** un comando, no redirigirlo → cualquier interceptación sería inútil. Además garantiza **paridad por construcción** entre notificación, Bluetooth y UI (todos leen al mismo `Player`) |
| **Cola en memoria** | `PlaybackQueue` (clase pura, sin Android): `setQueue()` con acotación, `updateCurrentIndex()`, `snapshot()`, `clear()`; guarda orden e índice y permite `playFromIndex` | Requisito de fase: cola con play, play-from-index, siguiente/anterior, shuffle y repeat. **En memoria** (sin Room, sin persistencia): se reconstruye desde la biblioteca |
| **Estados** | 8 estados `Idle/Loading/Ready/Playing/Paused/Buffering/Ended/Error` publicados como `StateFlow<PlaybackUiState>` desde `PlayerManager` | MVVM: un único estado observable por frame. Las excepciones del motor se convierten en `ERROR` dentro de `runEngine` → **errores sin crashes** |
| **URIs de audio** | Siempre `content://` de MediaStore (`MediaItem.fromUri`), nunca rutas físicas de archivo | Coherente con FASE 3C y con el sandbox de almacenamiento |
| **UI del reproductor** | `PlayerScreen` + `NowPlayingBar` sobre el **Design System existente** (artwork 196 dp, `Slider` con scrubbing, controles, cola en `LazyColumn`); **sin `media3-ui`** | «Sin rediseñar la identidad visual y sin controles falsos»: cada control opera sobre el `Player` real |
| **Inyección de dependencias** | `PlaybackModule` (`@Binds` interfaz → implementación, `@Singleton`) + `@Singleton PlayerManager`; el **servicio no usa Hilt** (crea su `ExoPlayer` en `onCreate` y lo libera en `onDestroy`) | El servicio es un componente del sistema con ciclo de vida propio; Hilt inyecta el lado de la UI |
| **Validación** | 77/77 pruebas JVM (`testDebugUnitTest`) · `assembleDebug` BUILD SUCCESSFUL · APK de 75 820 901 bytes instalado y validado en físico | Evidencias en `PROJECT_STATUS.md` §12 |
| **NO añadido** | `media3-ui`, Room, Spotify, MusicBrainz/Cover Art Archive, WorkManager, widgets, módulo `:core:player`, Release/AAB, firma | Restricciones de cierre de FASE 4 (solo módulo `:app`) |

**Cadena compilada en FASE 4 (D-20 + media3):**

```
JDK 21 (Temurin 21.0.13.1)
  └─ Gradle 9.6.0 (wrapper)
       └─ AGP 9.5.3
            ├─ Kotlin 2.4.21 + Compose Compiler (built-in Kotlin: OFF)
            ├─ KSP 2.3.15 ── procesa ──▶ Hilt 2.61 (hilt-android + hilt-compiler)
            ├─ Compose BOM 2026.09.00
            ├─ Navigation Compose 2.10.2 · DataStore Preferences 1.3.0
            ├─ lifecycle-runtime-compose 2.11.0 · androidx.hilt 1.4.0
            ├─ coil-compose 2.7.0 (carátulas locales)
            ├─ media3-exoplayer 1.11.1 + media3-session 1.11.1 (NUEVO en FASE 4)
            └─ compileSdk 37 / minSdk 30 / targetSdk 36 / build-tools 36.0.0
```

**Advertencia persistente que NO se oculta:** la combinación **Kotlin 2.4.21 +
AGP 9.5.3 compila, pero la compatibilidad completa no está certificada**
(ver D-18.1). FASE 4 no cambia esa situación.

**Fuentes consultadas el 2026-12-07 (FASE 4):**
`group-index.xml` de Maven Google (versiones Media3) · POM y `aar-metadata` de
`media3-exoplayer`/`media3-session` 1.11.1 · `javap -c` de `BasePlayer`,
`MediaSessionService` y `WakeLockManagerInternal` (semántica de
`seekToPrevious`, `onTaskRemoved` y wake lock) ·
`developer.android.com/reference/androidx/media3/common/Player` (regla
oficial de `seekToPrevious`) ·
`developer.android.com/develop/ui/views/notifications/notification-permissions`
(exención de notificaciones de sesión multimedia) ·
`gradlew :app:dependencies` (resolución real en el build).

---

## D-22 — Permisos de FASE 4: WAKE_LOCK declarado, POST_NOTIFICATIONS no (2026-12-07)

> Se añade como entrada nueva (no se retro-modifica el pasado). Continúa D-21.

| Permiso / punto | Decisión ejecutada en FASE 4 | Motivo / fuente |
|---|---|---|
| `FOREGROUND_SERVICE` | **Declarado** | Obligatorio para cualquier servicio en primer plano desde API 28 |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | **Declarado** + `foregroundServiceType="mediaPlayback"` en el `<service>` | Obligatorio con `targetSdk 36` (tipo de FGS desde API 34): sin él, el sistema lanza `MissingForegroundServiceTypeException` al iniciar el servicio |
| `WAKE_LOCK` | **Se declara** (permiso normal: se concede al instalar, sin diálogo) | Verificado **por bytecode** en FASE 4: `WakeLockManagerInternal` de Media3 comprueba `checkSelfPermission(WAKE_LOCK)` y, si falta, **omite el wake lock con un aviso en log** (no crashea) → `setWakeMode(WAKE_MODE_LOCAL)` quedaría sin soporte de CPU. **Confirmado en dispositivo**: reproducción `state=3` con `mWakefulness=Asleep` (pantalla apagada) |
| `POST_NOTIFICATIONS` | **NO se agrega** | Investigado en FASE 4: las notificaciones de sesión multimedia están **exentas** de pedir el permiso (`notification-permissions#media-exceptions`) y un servicio en primer plano tampoco lo necesita para arrancar. **Confirmado en dispositivo**: la notificación aparece en la bandeja y en la pantalla bloqueada **sin ningún diálogo de permiso** |
| `onTaskRemoved` / `onUpdateNotification` | **NO se sobreescriben** | Bytecode de `MediaSessionService` 1.11.1: por defecto mantiene la reproducción en curso y detiene el servicio si no hay nada reproduciéndose; `MediaNotificationManager` inicia el FGS con `ContextCompat.startForegroundService` (notificación automática) |
| `setSessionActivity` | **Configurado** → `MainActivity` (con `PendingIntent.FLAG_UPDATE_CURRENT or FLAG_IMMUTABLE`) | Tocar la notificación / la pantalla bloqueada abre la app |
