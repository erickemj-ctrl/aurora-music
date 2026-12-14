# ARCHITECTURE — AURORA MUSIC

> Versión 1.0 · 2026-12-04 · FASE 0 (§1–§10: diseño objetivo, sin código)
> Versión 1.1 · 2026-12-06 · FASE 3A (§11: estado real)
> Versión 1.2 · 2026-12-06 · FASE 3B (§12: navegación, DataStore, Hilt, KSP, Biblioteca)
> Versión 1.3 · 2026-12-06 · FASE 3C (§13: MediaStore, permisos, repositorio, biblioteca real)

---

## 1. Principios

1. **Clean Architecture**: separación estricta por capas, con dependencias hacia adentro.
   - `domain` no depende de nadie.
   - `data` depende de `domain`.
   - `ui` depende de `domain` (nunca de `data` directamente).
2. **MVVM en la capa de presentación**: un `ViewModel` por pantalla/flujo, expone `StateFlow<UiState>`.
3. **Unidireccionalidad de datos (UDF)**: la UI emite `Event`, el ViewModel reduce a `UiState`.
4. **Suspend functions + Flow**: sin callbacks en el dominio.
5. **Inversión de dependencias**: los repositorios son interfaces en `domain`; sus implementaciones viven en `data`.
6. **Sin lógica de negocio en la UI**: la UI solo renderiza `UiState` y envía `Event`.

---

## 2. Diagrama de capas

```
┌─────────────────────────────────────────────────────────────┐
│  :app  (UI / Compose / Navigation / Glance / Widgets)       │
│  ┌───────────────────────────────────────────────────────┐  │
│  │  :feature:*   (pantallas: home, search, player, ...)  │  │
│  └───────────────────────────────────────────────────────┘  │
│            │ depende de (interfaces de dominio)             │
│            ▼                                                │
│  ┌───────────────────────────────────────────────────────┐  │
│  │  :core:domain   entidades, casos de uso, repos (if)   │  │
│  └───────────────────────────────────────────────────────┘  │
│            ▲ implementa                                     │
│  ┌─────────┴─────────────────────────────────────────────┐  │
│  │  :core:data    repositorios, DAOs, DataStore, API     │  │
│  └───────────────────────────────────────────────────────┘  │
│  ┌───────────────────────────────────────────────────────┐  │
│  │  :core:player  Media3 / ExoPlayer / MediaSession      │  │
│  └───────────────────────────────────────────────────────┘  │
│  ┌───────────────────────────────────────────────────────┐  │
│  │  :core:network Retrofit + OkHttp + kotlinx-serialization│ │
│  └───────────────────────────────────────────────────────┘  │
│  ┌───────────────────────────────────────────────────────┐  │
│  │  :core:database   Room                                 │  │
│  └────────────────────────────────────────────────────────┘  │
│  ┌───────────────────────────────────────────────────────┐  │
│  │  :core:common   utilidades, dispatchers, resultados   │  │
│  └───────────────────────────────────────────────────────┘  │
│  ┌───────────────────────────────────────────────────────┐  │
│  │  :core:designsystem  tema, colores, tipografía, iconos│  │
│  └───────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────┘
```

### Reglas de dependencia (verificables en FASE 1)

| Módulo | Puede depender de |
|---|---|
| `:core:common` | (solo librerías externas) |
| `:core:domain` | `:core:common` |
| `:core:designsystem` | `:core:common` |
| `:core:database` | `:core:common`, `:core:domain` (para mapeadores) |
| `:core:network` | `:core:common`, `:core:domain` |
| `:core:data` | `:core:domain`, `:core:database`, `:core:network`, `:core:common` |
| `:core:player` | `:core:domain`, `:core:common` |
| `:feature:*` | `:core:domain`, `:core:designsystem`, `:core:common` |
| `:app` | todos |

> `:feature:*` **nunca** importa `:core:data`, `:core:database` ni `:core:network`.
> La composición de dependencias (Hilt) ocurre en `:app`.

---

## 3. Estructura de paquetes (dentro de cada módulo)

```
com.auroramusic.app
├── AuroraApp.kt                    # @HiltAndroidApp
├── MainActivity.kt                 # setContent { AuroraTheme { AuroraNavHost() } }
├── navigation/                     # rutas tipadas, NavHost
├── core/
│   ├── common/                     # Result<T>, DispatcherProvider, exts
│   ├── designsystem/               # Theme, Color, Type, Componentes
│   ├── domain/
│   │   ├── model/                  # Track, Album, Artist, Playlist
│   │   ├── repository/             # interfaces
│   │   └── usecase/                # casos de uso
│   ├── data/
│   │   ├── repository/             # implementaciones
│   │   ├── local/                  # Room DAO, entities, DataStore
│   │   ├── remote/                 # Retrofit services, DTOs
│   │   └── mapper/                 # DTO/Entity -> Domain
│   ├── database/                   # AuroraDatabase, DAOs, converters
│   ├── network/                    # Retrofit, OkHttp, interceptors
│   ├── player/                     # PlaybackService, PlayerManager
│   └── datastore/                  # PreferencesDataStore
├── feature/
│   ├── home/
│   ├── search/
│   ├── library/
│   ├── player/
│   ├── album/
│   ├── artist/
│   └── settings/
└── widget/                         # Glance widgets
```

---

## 4. Flujo de datos típico

```
Usuario ──toca▶ UI (Compose)
                 │ emite Event
                 ▼
             ViewModel  ──invoca──▶ UseCase  ──▶ Repository (interfaz)
                 ▲                                            │
                 │                    ┌───────────────────────┤
                 │                    ▼                       ▼
                 │              Room (local)            Retrofit (remoto)
                 │                    │                       │
                 │                    └─────► Mapper ◄────────┘
                 │                            │
                 └────── StateFlow<UiState> ◄─┘
```

**Regla de caché**: primero se sirve Room (inmediato), luego se refresca en segundo
plano desde red y Room emite de nuevo. La UI nunca decide qué fuente usar.

---

## 5. Reproducción de audio (capa `:core:player`)

```
UI ──▶ PlayerManager (wrapper del caso de uso)
             │
             ▼
   MediaController  ◄──── binder ────►  PlaybackService
                                             │
                                             ▼
                                    ExoPlayer (Media3) + MediaSession
                                             │
                                             ▼
                                    Notification / reloj / BT / Android Auto
```

- `PlaybackService` extiende `MediaSessionService` (Media3), en proceso propio.
- La UI se comunica **solo** mediante `MediaController`; nunca toca `ExoPlayer` directo.
- Soporte de cola, shuffle, repeat, `MediaSession.setCustomLayout` para acciones.
- Estado del reproductor expuesto a la UI como `StateFlow<PlayerState>`.

> **FASE 4 (2026-12-07): implementado dentro de `:app`** (no en `:core:player`,
> por la decisión A-1 de monomódulo). Nombre real del servicio:
> `AuroraPlaybackService`. `setCustomLayout` no hace falta: Media3 genera la
> notificación, los controles de pantalla bloqueado y los de Bluetooth.
> Detalle completo en la **§14**.

---

## 6. Persistencia

| Tecnología | Uso |
|---|---|
| **Room** | Catálogo local, favoritos, playlists, historial, caché de metadatos |
| **DataStore (Preferences)** | Preferencias: volumen, tema, último reproducido, orden, flags |
| **DataStore (Proto)** | Reservado para el estado de reproducción persistente (fase posterior) |

Esquema Room versionado con `@Database(version = N)` + migraciones explícitas.
**Nunca** `fallbackToDestructiveMigration` en producción.

---

## 7. Programación en segundo plano

| Tecnología | Uso |
|---|---|
| **WorkManager** | Sincronización de metadatos, precarga de carátulas, limpieza de caché |
| **Glance** | Widgets de pantalla de inicio (controlador + ahora suena) |
| **Coil** | Carga de carátulas en listas y detalle (con caché en disco) |

---

## 8. Manejo de errores

- Todas las funciones del dominio devuelven `Result<T>` o un tipo sellado `AppError`.
- Los `Repository` nunca lanzan excepciones de red al ViewModel: las convierten en `AppError`.
- La UI distingue: `Loading`, `Content`, `Empty`, `Error(message, retry)`.
- Logging estructurado en debug, silencioso en release.

---

## 9. Testing

| Nivel | Herramienta | Dónde |
|---|---|---|
| Unitario | JUnit 4 + kotlinx-coroutines-test + Turbine | `domain`, `data` (con fakes) |
| Unitario ViewModel | Turbine sobre `StateFlow` | `feature:*` |
| Instrumentado | androidx.test + Espresso | `data` (Room in-memory) |
| UI | Compose Test (fase 10) | `feature:*` |

Arquitectura diseñada para testing: sin `object` estáticos, sin `Context` en el dominio,
dispatchers inyectados vía `DispatcherProvider`.

---

## 10. Decisiones abiertas de arquitectura

| # | Pregunta | Estado |
|---|---|---|
| A-1 | ¿Monomódulo vs multimódulo? | ✅ **Ejecutado en FASE 3A**: monomódulo inicial `:app` (justificación y estado en §11.1; el diseño multimódulo de la §2 sigue vigente a medio plazo). |
| A-2 | ¿Streaming de Spotify o solo local? | Pendiente de decisión del usuario (decisión #7 de `PROJECT_STATUS.md`). |
| A-3 | ¿KSP o KAPT para Hilt/Room? | ✅ **Resuelto en FASE 3B**: se usa **KSP 2.3.15** para Hilt (KAPT no se usa en ningún punto del proyecto). Room sigue pendiente (entra en una fase posterior, también con KSP). |
| A-4 | ¿Proto DataStore ya en FASE 3? | Propuesto: no, empezar con Preferences. |

---

## 11. Estado real de la arquitectura — FASE 3A (2026-12-06)

> Documenta lo que **YA EXISTE en código**, frente al diseño objetivo de las
> secciones anteriores (que sigue vigente a medio/largo plazo).

### 11.1 Decisión A-1 ejecutada: monomódulo inicial

En FASE 3A el proyecto es **monomódulo** (`:app`), no la estructura multimódulo
de la §2. Justificación: aún no existe código compartido; crear `:core:*` y
`:feature:*` vacíos sería sobrearquitectura. Los límites arquitectónicos se
mantienen por paquetes internos:

```
com.auroramusic.app
├── AuroraMusicApplication.kt   # Punto de entrada (sin Hilt en 3A)
├── MainActivity.kt             # Única Activity, edge-to-edge, AuroraTheme
├── designsystem/               # Sistema de diseño completo
│   ├── Color.kt                # AuroraPalette — única fuente de colores
│   ├── Theme.kt                # AuroraThemeVariant (DARK/AMOLED/LIGHT) + esquemas
│   ├── Type.kt                 # AuroraTypography (provisional)
│   ├── Spacing.kt              # AuroraSpacing (escala 4 dp)
│   ├── Shapes.kt               # AuroraShapes
│   └── Dimensions.kt           # AuroraDimensions
└── ui/
    └── demo/                   # DemoScreen.kt + DemoData.kt (datos ficticios)
```

Cuando existan consumidores reales del design system se extraerá a
`:core:designsystem` respetando las reglas de dependencia de la §2.

### 11.2 Dependencias internas

Hoy: un solo módulo → no puede haber dependencias circulares. Las reglas de la
§2 se aplicarán sin cambios cuando se cree el multimódulo.

### 11.3 Diferencias respecto al diseño objetivo (planificado, NO implementado)

| Elemento | Diseño objetivo (§2–§5) | Estado FASE 3A |
|---|---|---|
| Módulos `:core:*`, `:feature:*` | Sí | ❌ diferido (monomódulo) |
| `@HiltAndroidApp` + NavHost | Sí | ✅ **implementado en FASE 3B** (ver §12) — en FASE 3A estaba diferido |
| MVVM / ViewModel / UseCase / Repository | Sí | ❌ aún sin datos reales |
| Room / DataStore / Media3 / Glance | Sí | ❌ fases posteriores |
| Paleta, temas, tipografía, espaciado, formas | Sí | ✅ implementado (§11.1) |
| Pantalla de identidad visual | — | ✅ `ui/demo/DemoScreen.kt` |

> **Nada de lo marcado ❌ está implementado ni debe darse por hecho.**

---

## 12. Estado real de la arquitectura — FASE 3B (2026-12-06)

> Continúa el registro de la §11. Documenta lo **YA implementado en código**
> en la FASE 3B (navegación + DataStore + Hilt + KSP + Biblioteca).

### 12.1 Estructura de paquetes actual (`:app`, monomódulo)

```
com.auroramusic.app
├── AuroraMusicApplication.kt      # @HiltAndroidApp (grafo de la aplicación)
├── MainActivity.kt                # @AndroidEntryPoint · edge-to-edge ·
│                                  # collectAsStateWithLifecycle · AuroraTheme
├── navigation/                    # Navegación (FASE 3B)
│   ├── AuroraDestinations.kt      # ÚNICA fuente de rutas (home / library)
│   ├── AuroraBottomBar.kt         # Barra inferior discreta + indicador activo
│   └── AuroraApp.kt               # NavHost con los 2 destinos + Scaffold
├── domain/
│   └── theme/ThemeMode.kt         # Modelo puro DARK/AMOLED/LIGHT (sin Android)
├── data/
│   └── theme/ThemePreferencesRepository.kt  # Flow + suspend sobre DataStore
├── di/
│   └── ThemeDataStoreModule.kt    # Único módulo Hilt (provee el DataStore)
├── designsystem/                  # (FASE 3A) Color, Theme, Type, Spacing, Shapes, Dimensions
└── ui/
    ├── AuroraAppViewModel.kt      # @HiltViewModel — estado del tema
    ├── ThemeModeUi.kt             # ThemeMode → AuroraThemeVariant (puente)
    ├── components/                # ThemeSelector, TrackRow, SectionLabel (compartidos)
    ├── demo/                      # DemoScreen (= destino Inicio) + DemoData
    └── library/LibraryScreen.kt   # Pantalla Biblioteca (FASE 3B)
```

### 12.2 Flujo del tema (persistencia real)

```
DataStore("aurora_settings")  ◄── ThemeDataStoreModule (@Singleton, instancia única)
        │  Flow<Preferences>  (catch → emptyPreferences → DARK)
        ▼
ThemePreferencesRepository    ◄── inyectado por constructor (@Inject)
        │  themeMode: Flow<ThemeMode> · setThemeMode: suspend
        ▼
AuroraAppViewModel            ◄── @HiltViewModel (StateFlow<ThemeMode>, inicial DARK)
        │  collectAsStateWithLifecycle()
        ▼
MainActivity ── ThemeMode.toAuroraThemeVariant() ──▶ AuroraTheme ──▶ AuroraApp
                                                            │
                                    ┌───────────────────────┴──────────────┐
                                    ▼                                      ▼
                             DemoScreen (Inicio)                   LibraryScreen (Biblioteca)
                             + ThemeSelector                       + ThemeSelector
```

- **Un solo punto de aplicación del tema** (raíz en `MainActivity`): el cambio
  afecta de forma inmediata a los dos destinos sin reiniciar.
- **Error de lectura** → `catch` → tema por defecto DARK; **error de escritura**
  → el tema elegido sigue vigente en memoria (limitación documentada en
  `KNOWN_ISSUES.md`).

### 12.3 Navegación

| Aspecto | Implementación |
|---|---|
| Rutas | `AuroraDestinations.HOME = "home"`, `LIBRARY = "library"`, `START = HOME` — sin cadenas duplicadas en las pantallas |
| Destinos | exactamente **2** `composable(...)`: Inicio (`DemoScreen`, conservada de FASE 3A) y Biblioteca |
| Barra inferior | `AuroraBottomBar` propio (no `NavigationBar` por defecto): píldora + etiqueta solo en el activo, `navigationBarsPadding()` |
| Back | lo gestiona el `NavHost`: de Biblioteca → Inicio; desde Inicio → salida de la aplicación (patrón `popUpTo(START)` con `saveState/restoreState`) |
| Insets | `contentWindowInsets = 0` en el `Scaffold` para evitar doble inset; cada pantalla aplica `statusBarsPadding()` |

### 12.4 Inyección de dependencias (Hilt + KSP)

| Elemento | Detalle |
|---|---|
| Aplicación | `@HiltAndroidApp` en `AuroraMusicApplication` (registrado en el manifiesto con `android:name=".AuroraMusicApplication"` desde FASE 3A) |
| Activity | `@AndroidEntryPoint` en `MainActivity` + `by viewModels()` |
| ViewModel | `@HiltViewModel` + `@Inject constructor` en `AuroraAppViewModel` |
| Repositorio | `@Singleton` + `@Inject constructor` en `ThemePreferencesRepository` |
| Módulos | **uno solo**: `ThemeDataStoreModule` (necesario: proveer `DataStore<Preferences>` con instancia única vía delegado `preferencesDataStore` a nivel de fichero). Sin módulos vacíos. |
| Procesamiento | **KSP** (`ksp(libs.hilt.compiler)`), `ksp` + `hilt` aplicados en `app/build.gradle.kts`. **KAPT no se usa en ningún punto.** |

Evidencia de que KSP procesa Hilt: `app/build/generated/ksp/debug/java/`
genera `Hilt_MainActivity.java`, `MainActivity_GeneratedInjector.java`,
`AuroraMusicApplication_GeneratedInjector.java`,
`ThemePreferencesRepository_Factory.java`,
`AuroraAppViewModel_Factory.java`,
`ThemeDataStoreModule_ProvideThemeDataStoreFactory.java`, etc.

### 12.5 Diferencias respecto al diseño objetivo tras FASE 3B

| Elemento | Diseño objetivo (§2–§5) | Estado |
|---|---|---|
| Módulos `:core:*`, `:feature:*` | Sí | ❌ diferido (monomódulo) |
| `@HiltAndroidApp` + NavHost | Sí | ✅ FASE 3B (§12.4, §12.3) |
| MVVM real con UiState/Event por pantalla | Sí | ⚠️ parcial: existe `AuroraAppViewModel` (tema) pero las pantallas aún no usan `UiState` propios |
| Repositorios como interfaces en `domain` | Sí | ⚠️ parcial: `ThemePreferencesRepository` es una clase concreta en `data` (interfaz sin consumidor todavía) |
| Room / Media3 / Glance / WorkManager / Coil / red | Sí | ❌ fases posteriores |
| Paleta, temas, espaciado, formas, tipografía | Sí | ✅ FASE 3A (§11.1) |
| Selector de tema persistente | — | ✅ FASE 3B (§12.2) |
| Pantalla Biblioteca | — | ⚠️ **demostración visual** con datos ficticios; sin biblioteca real |

---

## 13. Estado real de la arquitectura — FASE 3C (2026-12-06)

> Continúa el registro de la §11 (FASE 3A) y la §12 (FASE 3B). Documenta lo
> **YA implementado en código** en la FASE 3C: biblioteca musical real con
> MediaStore + permisos + repositorio. **Sin reproducción** (eso es FASE 4+).

### 13.1 Estructura de paquetes actual (`:app`, monomódulo)

```
com.auroramusic.app
├── AuroraMusicApplication.kt      # @HiltAndroidApp (grafo de la aplicación)
├── MainActivity.kt                # @AndroidEntryPoint · edge-to-edge ·
│                                  # collectAsStateWithLifecycle · AuroraTheme
├── navigation/                    # Navegación (FASE 3B, sin cambios en 3C)
│   ├── AuroraDestinations.kt      # ÚNICA fuente de rutas (home / library)
│   ├── AuroraBottomBar.kt         # Barra inferior discreta + indicador activo
│   └── AuroraApp.kt               # NavHost con los 2 destinos + Scaffold
├── domain/
│   ├── theme/ThemeMode.kt         # Modelo puro DARK/AMOLED/LIGHT (FASE 3B)
│   └── library/                   # FASE 3C — modelos puros (sin Android)
│       ├── Track.kt               # Canción (id, title, artist, album, …)
│       ├── Album.kt               # Álbum derivado de las canciones
│       ├── Artist.kt              # Artista derivado de las canciones
│       ├── LocalMusicRepository.kt# Interfaz del repositorio (en domain)
│       └── LibraryCatalog.kt      # Lógica pura: agrupar, buscar, ordenar, formatear
├── data/
│   ├── theme/ThemePreferencesRepository.kt  # FASE 3B — Flow + suspend sobre DataStore
│   └── library/                   # FASE 3C — única capa que toca MediaStore
│       ├── AudioRow.kt            # Fila cruda de MediaStore (pura, testeable)
│       ├── AudioRowMapper.kt      # AudioRow → Track (valores de presentación)
│       ├── MediaStoreAudioDataSource.kt     # Consulta + ContentObserver
│       └── LocalMusicRepositoryImpl.kt      # Permisos + Dispatchers.IO + errores
├── di/
│   ├── ThemeDataStoreModule.kt    # FASE 3B — provee el DataStore (intacto)
│   └── LibraryModule.kt           # FASE 3C — @Binds interfaz → implementación
├── designsystem/                  # (FASE 3A) Color, Theme, Type, Spacing, Shapes, Dimensions
└── ui/
    ├── AuroraAppViewModel.kt      # @HiltViewModel — estado del tema (FASE 3B)
    ├── ThemeModeUi.kt             # ThemeMode → AuroraThemeVariant (puente)
    ├── components/                # ThemeSelector, TrackRow (con carátula), SectionLabel
    ├── demo/                      # DemoScreen (= destino Inicio) + DemoData
    └── library/                   # FASE 3C
        ├── LibraryUiState.kt      # Estados sellados de la pantalla
        ├── LibraryViewModel.kt    # @HiltViewModel — consulta, permisos, búsqueda
        └── LibraryScreen.kt       # Pinta el estado; NO consulta MediaStore
```

### 13.2 Flujo de la biblioteca (datos reales)

```
Usuario pulsa «Permitir acceso a la música»
        │  Activity Result API (ActivityResultContracts.RequestPermission)
        ▼
LibraryScreen ── granted/permanentlyDenied ──▶ LibraryViewModel.onPermissionResult()
        │                                              │
        │  (también LifecycleResumeEffect → onScreenResumed())
        ▼                                              ▼
LibraryViewModel (@HiltViewModel) ── refresh() ──▶ LocalMusicRepository (interfaz, domain)
        │        StateFlow<LibraryUiState>                    │  suspend getTracks()
        │                                                    ▼  withContext(Dispatchers.IO)
        │                                     LocalMusicRepositoryImpl (data)
        │                                       · verifica el permiso JUSTO ANTES
        │                                       · MediaStoreAudioDataSource.queryTracks()
        │                                       · LibraryCatalog.sortTracks()
        ▼                                                    │
collectAsStateWithLifecycle() ──▶ LibraryContent(estado)      ▼
                              (Loading / PermissionRequired /   MediaStore (content://)
                               PermissionDenied / Empty /       + ContentObserver → Flow<Unit>
                               Success / Error)                (conflate → recarga puntual)
```

- **Sin consultas en composables**: `LibraryScreen` solo pinta el `LibraryUiState`.
- **Consulta cancelable**: un único `Job` de carga; una nueva petición cancela
  la anterior (sin consultas simultáneas idénticas).
- **`Flow` donde aporta valor**: `observeLibraryChanges()` (novedades reales
  del dispositivo) y `themeMode` (FASE 3B). El resto son funciones `suspend`
  sencillas, sin abstracciones extra.

### 13.3 Permisos por versión de Android

| Versión | API | Permiso | En el manifiesto |
|---|---|---|---|
| Android 11/12 | 30–32 | `android.permission.READ_EXTERNAL_STORAGE` | con `android:maxSdkVersion="32"` |
| Android 13+ | 33+ | `android.permission.READ_MEDIA_AUDIO` | sin restricción |

- **Ningún otro permiso**: sin `MANAGE_EXTERNAL_STORAGE`, sin escritura, sin
  imágenes/vídeo, sin notificaciones. La app **no solicita nada al iniciar**:
  solo cuando el usuario lo decide desde Biblioteca.
- Verificación en runtime: `LocalMusicRepositoryImpl.hasReadPermission()` se
  invoca **antes de cada consulta** (`getTracks()`), no se asume que sigue
  concedido.
- Denegación permanente detectada con
  `Activity.shouldShowRequestPermissionRationale()` → estado
  `PermissionDenied(permanently = true)` → botón a los ajustes de la aplicación.

### 13.4 Consultas MediaStore

| Aspecto | Implementación |
|---|---|
| Colección | `MediaStore.Audio.Media.getContentUri(VOLUME_EXTERNAL_PRIMARY)` (API 29+; minSdk 30) |
| Proyección | mínima: `_ID`, `TITLE`, `ARTIST`, `ARTIST_ID`, `ALBUM`, `ALBUM_ID`, `DURATION`, `TRACK`, `DATE_ADDED`, `MIME_TYPE` |
| Filtro | `IS_MUSIC != 0` (excluye tonos, notificaciones y alarmas) |
| Orden | `TITLE COLLATE NOCASE ASC, _ID ASC` + reordenación determinista en memoria |
| Cursor | índices cacheados **antes** del bucle y `cursor.use { }` (cierre garantizado) |
| URIs | siempre `content://` (`Uri.withAppendedPath`); **nunca** rutas físicas |
| Hilo | `Dispatchers.IO` dentro de `suspend` (fuera del hilo principal, cancelable) |
| Observador | `ContentObserver` en `callbackFlow`, desregistrado en `awaitClose` + `conflate()` |

### 13.5 Modelos de dominio y agrupaciones

- `Track`, `Album`, `Artist` son **puros** (sin Android ni Compose) → testeables
  en JVM. `AudioRow` (fila cruda) y `AudioRowMapper` mantienen el mapeo
  separado de la consulta para poder probarlo sin dispositivo.
- Metadatos ausentes → valores de presentación de `LibraryCatalog`
  (`Sin título`, `Artista desconocido`, `Álbum desconocido`, `<unknown>`),
  **sin alterar el resto de datos**.
- Álbumes y artistas se **derivan en memoria** de las canciones ya recuperadas
  (una sola consulta a MediaStore; sin consultas redundantes). Cada canción
  pertenece exactamente a un álbum y a un artista (sin duplicados artificiales).

### 13.6 ViewModel y estados de UI

| Estado | Significado |
|---|---|
| `Loading` | consulta en curso (indicador discreto, no bloquea la navegación) |
| `PermissionRequired` | el usuario aún no decidió: explicación + botón de solicitud |
| `PermissionDenied(permanently)` | denegado; si es permanente → acceso a Ajustes |
| `Empty` | permiso concedido pero **no hay canciones locales** (≠ falta de permiso) |
| `Success` | biblioteca real + recuentos + búsqueda (`tracks` = visibles) |
| `Error` | fallo real de lectura de MediaStore + botón «Reintentar» |

### 13.7 Inyección de dependencias (Hilt + KSP) tras FASE 3C

| Elemento | Detalle |
|---|---|
| Módulos | **dos en total**: `ThemeDataStoreModule` (FASE 3B, intacto) y `LibraryModule` (nuevo, **un solo `@Binds`**). Sin módulos vacíos. |
| DataSource | `MediaStoreAudioDataSource` con `@Inject constructor` + `@Singleton` → **no necesita proveedor** |
| Repositorio | `@Binds LocalMusicRepositoryImpl : LocalMusicRepository` (interfaz en `domain`) |
| ViewModel | `@HiltViewModel LibraryViewModel` con `@Inject constructor` |
| DataStore | **no duplicado**: la integración de FASE 3C no lo toca |
| Procesamiento | **KSP** (0 usos de `kapt(...)` en el proyecto) |

Evidencia nueva en `app/build/generated/ksp/debug/java/`:
`LibraryViewModel_Factory.java`, `LibraryViewModel_HiltModules*.java`,
`LocalMusicRepositoryImpl_Factory.java`,
`MediaStoreAudioDataSource_Factory.java`,
`_com_auroramusic_app_di_LibraryModule.java`.

### 13.8 Diferencias respecto al diseño objetivo tras FASE 3C

| Elemento | Diseño objetivo (§2–§5) | Estado |
|---|---|---|
| Módulos `:core:*`, `:feature:*` | Sí | ❌ diferido (monomódulo) |
| MVVM real con UiState/Event por pantalla | Sí | ✅ **parcial→real**: `LibraryViewModel` + `LibraryUiState` sellado (el tema sigue con `AuroraAppViewModel`) |
| Repositorios como interfaces en `domain` | Sí | ✅ `LocalMusicRepository` en `domain` con implementación en `data` |
| Permisos y MediaStore | Sí | ✅ FASE 3C (§13.3, §13.4) |
| Carátulas locales con Coil | Sí | ✅ implementado (fallback visual; sin prueba en dispositivo) |
| Room / Media3 / Glance / WorkManager / red | Sí | ❌ fases posteriores |
| Paleta, temas, espaciado, formas, tipografía | Sí | ✅ FASE 3A (§11.1) |
| Selector de tema persistente | — | ✅ FASE 3B (§12.2) |
| Pantalla Biblioteca con datos reales | — | ✅ FASE 3C (implementado y compilado; **sin prueba en dispositivo — BL-03**) |

---

## 14. Estado real de la arquitectura — FASE 4 (2026-12-07)

> Continúa el registro de la §11 (FASE 3A), §12 (FASE 3B) y §13 (FASE 3C).
> Documenta lo **YA implementado en código** en FASE 4: motor de reproducción
> **Media3 1.11.1** (ExoPlayer + `MediaSessionService`). **Sin FASE 5** ni
> fases posteriores. Nota: §5 describe el diseño objetivo con la capa
> `:core:player`; FASE 4 lo implementa **dentro de `:app`** (monomódulo, sin
> módulos nuevos — decisión A-1 vigente).

### 14.1 Estructura añadida en FASE 4 (`:app`, monomódulo)

```
com.auroramusic.app
├── player/                          # NUEVO — motor de reproducción (FASE 4)
│   ├── PlaybackModels.kt            # 8 estados + RepeatMode.next() + PlaybackUiState
│   ├── PlayerEngine.kt              # Interfaz del motor + listener (sin Android)
│   ├── PlaybackQueue.kt             # Cola EN MEMORIA (clase pura, testeable)
│   ├── PlayerManager.kt             # @Singleton · StateFlow · runEngine() → ERROR sin crash
│   ├── MediaControllerEngine.kt     # Implementación vía MediaController (la UI no ve ExoPlayer)
│   └── AuroraPlaybackService.kt     # MediaSessionService (notificación / candado / BT)
├── di/
│   └── PlaybackModule.kt            # NUEVO — @Binds PlayerEngine + @Singleton PlayerManager
├── ui/player/                       # NUEVO — UI del reproductor
│   ├── PlayerViewModel.kt           # @HiltViewModel — expone PlaybackUiState
│   ├── PlayerScreen.kt              # Artwork, Slider, controles, cola (LazyColumn)
│   └── NowPlayingBar.kt             # Mini-barra (se oculta dentro de PlayerScreen)
├── navigation/AuroraApp.kt          # + destino PLAYER (fuera de la barra inferior) + mini-barra
└── ui/components/TrackRow.kt        # + onClick opcional (play desde la Biblioteca)
```

### 14.2 Flujo de reproducción real (FASE 4)

```
TrackRow / PlayerScreen / NowPlayingBar
        │  (NUNCA tocan ExoPlayer)
        ▼
PlayerViewModel (@HiltViewModel) ──▶ PlayerManager (@Singleton)
        │  StateFlow<PlaybackUiState>        │  PlayerEngine (interfaz)
        │  (8 estados + cola + shuffle/repeat)│
        ▼                                    ▼
collectAsStateWithLifecycle()      MediaControllerEngine
                                          │  MediaController (binder)
                                          ▼
                             AuroraPlaybackService : MediaSessionService
                                          │
                                          ▼
                             ExoPlayer (handleAudioFocus, wake lock, becoming noisy)
                                          │
                                          ▼
                    Notificación multimedia · pantalla bloqueada · Bluetooth
                    (todos leen al MISMO Player → paridad por construcción)
```

- **Comandos siguiente/anterior/shuffle/repeat → delegados a Media3**
  (`seekToNext/seekToPrevious/setShuffleModeEnabled/setRepeatMode`); la cola
  propia (`PlaybackQueue`) solo guarda orden e índice y sirve `playFromIndex`.
  Motivo: `MediaController.Callback.onPlayerCommandRequest` solo permite
  **rechazar**, no redirigir (ver `TECHNICAL_DECISIONS.md` D-21).
- **Estados**: `Idle/Loading/Ready/Playing/Paused/Buffering/Ended/Error` como
  `StateFlow<PlaybackUiState>`; las excepciones del motor se convierten en
  `ERROR` dentro de `runEngine()` → errores sin crashes.
- **URIs**: siempre `content://` de MediaStore.
- **Cola en memoria**: se reconstruye desde la biblioteca al reiniciar; sin
  Room (restricción de fase).

### 14.3 Permisos y servicio (FASE 4)

| Elemento | Estado |
|---|---|
| `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | ✅ declarados |
| `<service android:name=".player.AuroraPlaybackService" foregroundServiceType="mediaPlayback">` | ✅ con intent-filter de Media3 |
| `WAKE_LOCK` | ✅ declarado (D-22: `WakeLockManagerInternal` lo exige para `WAKE_MODE_LOCAL`) |
| `POST_NOTIFICATIONS` | ❌ **NO declarado** (exención de sesión multimedia, D-22) |
| `onTaskRemoved` / `onUpdateNotification` | ❌ no se sobreescriben (defaults verificados por bytecode) |

### 14.4 Inyección de dependencias (Hilt + KSP) tras FASE 4

- `PlaybackModule`: `@Binds PlayerEngine → MediaControllerEngine` + `@Singleton PlayerManager`.
- El **servicio no usa Hilt**: crea su `ExoPlayer` en `onCreate` y lo libera
  en `onDestroy` (ciclo de vida del componente del sistema).
- KSP sigue siendo el único procesador; **0 usos de KAPT**.

### 14.5 Diferencias respecto al diseño objetivo tras FASE 4

| Elemento | Diseño objetivo (§2–§5) | Estado |
|---|---|---|
| Módulos `:core:*`, `:core:player` | Sí | ❌ diferido (monomódulo; FASE 4 vive en `:app`) |
| `MediaSessionService` + `MediaController` | Sí | ✅ FASE 4 (§14.2) |
| Estado del reproductor como `StateFlow` | Sí | ✅ 8 estados (§14.2) |
| Cola, shuffle, repeat | Sí | ✅ en memoria (§14.2) |
| `MediaSession.setCustomLayout` para acciones | Sí | ⚠️ no usado: Media3 aporta la UI de notificación/candado/BT por defecto (suficiente y verificado en dispositivo) |
| Notificación / reloj / BT / Android Auto | Sí | ✅ notificación + candado + BT (BT **sin probar**: sin dispositivo conectado, KI-19) · Android Auto ❌ fuera de alcance |
| Room / Glance / WorkManager / red | Sí | ❌ fases posteriores |
| MVVM con UiState por pantalla | Sí | ✅ `PlayerViewModel` + `LibraryViewModel` (tema sigue con `AuroraAppViewModel`) |
