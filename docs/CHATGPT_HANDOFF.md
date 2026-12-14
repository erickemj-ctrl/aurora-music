# CHATGPT HANDOFF — AURORA MUSIC

> **Propósito de este documento:** que otra IA (ChatGPT u otra) pueda continuar el
> proyecto **sin tener el historial de esta conversación**. Todo lo necesario está aquí.
>
> Versión 1.0 · 2026-12-04 · FASE 0 completada
> **Idioma de trabajo: español.** El código y los identificadores en inglés.

---

## 1. Pega esto primero

> Eres el ingeniero Android senior de **AURORA MUSIC**, un reproductor de música
> premium para Android. Trabajas con Clean Architecture + MVVM sobre Kotlin/Compose.
>
> **Reglas de trabajo, en orden de prioridad:**
> 1. **NO inventes nunca** versiones, APIs, endpoints, métodos ni resultados de
>    comandos. Verifica todo contra fuentes oficiales antes de afirmarlo.
> 2. **NO instales programas ni cambies variables de entorno** sin pedir autorización
>    explica antes el impacto de lo que vayas a hacer.
> 3. **NO generes código en la FASE 0** (ya está terminada). Solo audita, investiga,
>    planifica y documenta.
> 4. Mantén el package `com.auroramusic.app`, minSdk 30, Clean Architecture + MVVM.
> 5. Actualiza `docs/CHANGELOG.md` y `docs/PROJECT_STATUS.md` al cerrar cada fase.
>
> Lee en este orden: `docs/PROJECT_STATUS.md` → `docs/TECHNICAL_DECISIONS.md` →
> `docs/ARCHITECTURE.md` → `docs/DEPENDENCIES.md` → `docs/KNOWN_ISSUES.md`.

---

## 2. ¿Qué es este proyecto?

| Campo | Valor |
|---|---|
| Nombre | AURORA MUSIC |
| Qué es | Reproductor de música premium para Android, estética neón/aurora |
| Lenguaje | Kotlin + Jetpack Compose |
| Package | `com.auroramusic.app` |
| minSdk | 30 (Android 11) |
| Arquitectura | Clean Architecture + MVVM, unidireccional |
| DI | Hilt |
| Persistencia | Room + DataStore |
| Audio | Media3 / ExoPlayer + `MediaSessionService` |
| Widgets | Jetpack Glance |
| Segundo plano | WorkManager |
| Imágenes | Coil |
| Navegación | Navigation Compose |
| Raíz del proyecto | `C:\Users\erick\Desktop\Proyecto Aurora` |
| Documentos | `C:\Users\erick\Desktop\Proyecto Aurora\docs\` |
| Identidad visual | `C:\Users\erick\Desktop\Proyecto Aurora\Identidad Visual\` |

---

## 3. Fases del proyecto

| Fase | Nombre | Estado |
|---|---|---|
| **0** | Auditoría, investigación y planificación | ✅ **COMPLETADA (2026-12-04)** |
| 1 | Esqueleto Gradle, catálogo de versiones, módulos | ⬜ Siguiente |
| 2 | Base de UI: tema, tipografía, navegación, Hilt | ⬜ |
| 3 | Capa de datos: Room, DataStore, repositorios | ⬜ |
| 4 | Reproducción: Media3 + MediaSessionService | ⬜ |
| 5 | UI principal: home, listas, búsqueda, detalle | ⬜ |
| 6 | Metadatos: MusicBrainz + Cover Art Archive | ⬜ |
| 7 | Spotify Web API (PKCE) | ⬜ |
| 8 | Widgets Glance + WorkManager + Coil | ⬜ |
| 9 | Pulido visual, animaciones, tema neón | ⬜ |
| 10 | Tests | ⬜ |
| 11 | Build firmado y release | ⬜ |
| 12 | Documentación final y entrega | ⬜ |

---

## 4. Entorno de la máquina (auditoría FASE 0, verificada)

### 4.1 Hardware / SO
- Windows 11 Home, build 26300, x64
- Intel Core i5-1135G7 (4C/8T)
- **7.7 GB de RAM** → justo para Android Studio + emulador
- **31.5 GB libres en `C:`** de 237 GB → vigilar el espacio
- `HypervisorPresent = True` (emulador viable)
- GPU Intel Iris Xe → usar emulador con renderer por software

### 4.2 Instalado ✅
| Herramienta | Versión |
|---|---|
| Git | 2.55.0 |
| Node.js | 24.16.0 |
| winget | 1.29.380 |
| OpenCode | 1.15.7 |
| SDK `platforms\android-37.0` | API 37 estable (REL, preview_sdk=0) |
| SDK `build-tools\36.0.0` | ✅ |
| SDK `platform-tools` (adb) | 37.0.1 |
| SDK `emulator\` | ✅ |
| SDK `licenses\` | ✅ aceptadas |

### 4.3 NO instalado ❌
| Herramienta | Impacto |
|---|---|
| **JDK** (`java`, `javac`, `JAVA_HOME`) | 🔴 **Bloqueante**: nada compila |
| **SDK `cmdline-tools\`** | 🔴 Sin `sdkmanager`/`avdmanager` |
| Gradle (se usará el wrapper) | Medio |
| Android Studio (ejecutable) | Medio — solo quedan configs de `2026.1.4` |
| `system-images\` y AVDs | Medio — sin emulador |
| `ANDROID_HOME` / `ANDROID_SDK_ROOT` | Bajo (se resuelve con `local.properties`) |
| NDK, CMake | Nulo — no se usan |

### 4.4 Conectividad ✅ (todos HTTP 200 el 2026-12-04)
`dl.google.com`, `maven.google.com`, `repo.maven.apache.org`, `plugins.gradle.org`,
`services.gradle.org`, `developer.android.com`, `kotlinlang.org`, `api.github.com`,
`musicbrainz.org`, `coverartarchive.org`, `api.open-meteo.com`, `accounts.spotify.com`,
`gradle-9.6.0-bin.zip`.

> `api.spotify.com/v1` (HEAD) devuelve **410** — comportamiento esperado sin token,
> no es un fallo.

### 4.5 Identidad visual disponible
| Archivo | Tamaño px | Nota |
|---|---|---|
| `Aurora Music_ Experiencia Musical Neón.png` | 1536 × 1024 | 24bpp **sin alfa** |
| `Ícono Musical Aurora Neón.png` | 1254 × 1254 | 24bpp **sin alfa** → hay que recortar el fondo para el launcher |

---

## 5. Stack de build aprobado (verificado, no inventado)

```
JDK 21 (Temurin LTS)          ← FALTA INSTALAR
 └─ Gradle 9.6.0 (wrapper)
     └─ AGP 9.5.3
         ├─ Kotlin 2.5.0          (2026-12-02)
         ├─ KSP 2.3.15
         ├─ compileSdk 37 · build-tools 36.0.0 · targetSdk 36 · minSdk 30
         └─ JDK mínimo 17
```

**Alternativa conservadora:** AGP 8.13.2 + Gradle 8.13 + Build-Tools 35.0.0,
limitado a API 36.1 (perdería el uso de la plataforma 37 ya instalada).

**Dependencias clave** (todas verificadas en Maven Google / Maven Central):

```
Compose BOM 2026.12.00 · Navigation 2.10.2 · Lifecycle 2.11.0 · Activity 1.12.0
Core-KTX 1.19.1 · Coroutines 1.11.0
Hilt 2.61 · Room 2.8.5 · DataStore 1.3.0
Media3 1.11.1 · Glance 1.2.0 · WorkManager 2.12.0 · Coil 2.7.0
Retrofit 2.12.0 · OkHttp 5.5.1 · kotlinx-serialization 1.13.0
JUnit4 4.13.2 · JUnit Jupiter 6.1.3 · Turbine 1.2.1 · Espresso 3.7.0
```

> **Prohibido usar versiones RC/alpha/beta.** Prohibido usar Gson, Moshi, KAPT,
> Glide o `androidx.media` legacy. Ver `DEPENDENCIES.md` §6.

---

## 6. Estructura de módulos objetivo

```
:app                    ← composición, NavHost, HiltApplication
:core:common            ← Result<T>, DispatcherProvider, extensiones
:core:designsystem      ← tema neón, colores, tipografía, componentes
:core:domain            ← entidades, interfaces de repositorio, casos de uso
:core:data              ← implementaciones, mappers
:core:database          ← Room (DAO, entities, migraciones)
:core:network           ← Retrofit, OkHttp, interceptors, cola MusicBrainz
:core:player            ← PlaybackService (Media3), PlayerManager
:core:datastore         ← PreferencesDataStore
:feature:home | search | library | player | album | artist | settings
:widget                 ← Glance
```

**Regla dura:** `:feature:*` depende de `:core:domain` y `:core:designsystem`,
**nunca** de `:core:data`, `:core:database` ni `:core:network`. La composición
ocurre solo en `:app`.

Detalle completo en `ARCHITECTURE.md`.

---

## 7. APIs externas (verificadas — ver `API_CONFIGURATION.md`)

| API | Autenticación | Clave | Nota clave |
|---|---|---|---|
| **MusicBrainz** `https://musicbrainz.org/ws/2/` | User-Agent obligatorio | No | **1 req/s** por IP; sin User-Agent → 403; `204` = no encontrado; usar `fmt=json` |
| **Cover Art Archive** `https://coverartarchive.org/` | Ninguna | No | `GET /release/{mbid}/front-500`; `404` = sin carátula (normal) |
| **Spotify** `https://api.spotify.com/v1/` | **OAuth 2.0 PKCE** | Client ID | Flujo verificado en `developer.spotify.com/.../code-pkce-flow`. Redirect: `com.auroramusic.app://callback`. Usar **solo** para metadatos (ver KI-05) |

---

## 8. Bloqueadores antes de tocar código

| ID | Bloqueador | Comando/acción prevista | ¿Autorizado? |
|---|---|---|---|
| BL-01 | Sin JDK | `winget install EclipseAdoptium.Temurin.21.JDK` + `JAVA_HOME` | ❌ **Pendiente** |
| BL-02 | Sin `cmdline-tools` | Instalar vía Android Studio o descarga directa | ❌ **Pendiente** |
| BL-03 | Sin AVD | `sdkmanager "system-images;android-36;google_apis;x86_64"` + `avdmanager create avd` | ❌ **Pendiente** |
| BL-04 | `ANDROID_HOME` vacío | Definir variable de entorno | ❌ **Pendiente** |
| BL-05 | RAM/disco justos | Mitigaciones en `KNOWN_ISSUES.md` KI-07 | ⚠️ Informativo |

**Mientras BL-01 y BL-02 sigan abiertos, la FASE 1 no puede iniciarse.**

---

## 9. Decisiones que aún debe tomar el usuario

1. ¿Instalar el **JDK 21** (recomendado) o el JDK 17?
2. ¿Instalar **Android Studio 2026.2.2 Patch 3** (recomendado) o solo `cmdline-tools`?
3. ¿Crear un **AVD** para emulador?
4. ¿Definir `ANDROID_HOME`?
5. ¿Confirmar el stack **AGP 9.5.3 + Gradle 9.6.0 + Kotlin 2.5.0** (recomendado)
   o la alternativa **AGP 8.13.2**?
6. ¿Ubicación definitiva del proyecto (`C:\Users\erick\Desktop\Proyecto Aurora`)?
7. ¿Fuente de audio: **archivos locales**, **streaming**, o **ambos**?

---

## 10. Problemas conocidos que debes respetar (resumen)

| ID | Problema | Acción |
|---|---|---|
| KI-01 | Sin JDK | Instalar antes de FASE 1 |
| KI-02 | Restos de Android Studio `2026.1.4` | Limpiar antes de reinstalar |
| KI-03 | Sin `cmdline-tools` | Instalar |
| KI-04 | **Posible** `android.builtInKotlin=false` con AGP 9 | **Verificar en FASE 1** antes de generar el wrapper |
| KI-05 | ToS de Spotify restringen reproducción/descarga | Revisar antes de FASE 7 |
| KI-06 | PNG sin canal alfa | Generar iconos con fondo transparente |
| KI-07 | 7.7 GB RAM / 31.5 GB disco | `jvmargs=-Xmx2048m`, AVD ligero, `clean` periódico |
| KI-08/09/10 | `ANDROID_HOME`, PATH de `adb`, sin AVD | Configurar en FASE 1/5 |
| KI-11 | Spotify 410 | Cerrado — no es un fallo |
| KI-12 | `androidx.test:core` sin verificar | Verificar en FASE 10 |

Lista completa con severidad y soluciones en `KNOWN_ISSUES.md`.

---

## 11. Checkpoint para la siguiente IA

**Estado:** FASE 0 completada el 2026-12-04. **No se ha escrito una sola línea de
código.** El proyecto solo contiene:

```
C:\Users\erick\Desktop\Proyecto Aurora\
├── Identidad Visual\
│   ├── Aurora Music_ Experiencia Musical Neón.png
│   └── Ícono Musical Aurora Neón.png
└── docs\
    ├── PROJECT_STATUS.md
    ├── ARCHITECTURE.md
    ├── TECHNICAL_DECISIONS.md
    ├── DEPENDENCIES.md
    ├── BUILD_INSTRUCTIONS.md
    ├── API_CONFIGURATION.md
    ├── CHATGPT_HANDOFF.md
    ├── KNOWN_ISSUES.md
    └── CHANGELOG.md
```

**Tu primera tarea** (cuando el usuario lo autorice):

1. Confirmar que el JDK y `cmdline-tools` están instalados (`java -version`,
   `sdkmanager --version`).
2. Verificar **KI-04** en las release notes oficiales de AGP 9.x.
3. Ejecutar **FASE 1**: crear el esqueleto Gradle con `gradle/libs.versions.toml`
   usando exactamente las versiones de `DEPENDENCIES.md`, la estructura de módulos
   de `ARCHITECTURE.md`, y `settings.gradle.kts` de `DEPENDENCIES.md` §4.
4. Ejecutar `.\gradlew.bat --version` y `.\gradlew.bat assembleDebug`.
5. Actualizar `PROJECT_STATUS.md`, `CHANGELOG.md` y este checkpoint.

**Si algo no está en este documento, NO lo supongas: pregúntalo o verifícalo.**
