# CHANGELOG — AURORA MUSIC

> Registro de cambios del proyecto. Sigue el formato simplificado de
> [Keep a Changelog](https://keepachangelog.com/) y el principio de
> [Semantic Versioning](https://semver.org/lang/es/).

---

## [0.1.0] — 2026-12-04

### FASE 0 — Auditoría, investigación y planificación ✅

#### Añadido
- Auditoría completa del sistema (SO, hardware, disco, RAM, GPU, hipervisor).
- Auditoría de herramientas: Git 2.55.0, Node 24.16.0, winget 1.29.380, OpenCode 1.15.7.
- Auditoría del Android SDK en `%LOCALAPPDATA%\Android\Sdk`.
- Verificación de conectividad con 14 dominios requeridos (todos HTTP 200).
- Investigación de versiones estables con verificación en Maven Google, Maven Central,
  `developer.android.com` y `kotlinlang.org`.
- Documentación de identidad visual (2 PNG verificados: dimensiones, tamaño, formato).

#### Investigación de versiones (verificada)

| Componente | Versión | Fuente |
|---|---|---|
| AGP | 9.5.3 (estable) / 8.13.2 (alternativa) | Maven Google |
| Gradle | 9.6.0 (mín. de AGP 9.5.3) / 9.9.3 (última) | services.gradle.org |
| Kotlin | 2.5.0 (2026-12-02) | kotlinlang.org |
| KSP | 2.3.15 | Maven Central |
| Compose BOM | 2026.12.00 | Maven Google |
| Hilt | 2.61 | Maven Central |
| Room | 2.8.5 | Maven Google |
| DataStore | 1.3.0 | Maven Google |
| Navigation Compose | 2.10.2 | Maven Google |
| Media3 | 1.11.1 | Maven Google |
| Glance | 1.2.0 | Maven Google |
| WorkManager | 2.12.0 | Maven Google |
| Coil | 2.7.0 | Maven Central |
| Lifecycle | 2.11.0 | Maven Google |
| Core-KTX | 1.19.1 | Maven Google |
| Coroutines | 1.11.0 | Maven Central |
| Retrofit | 2.12.0 | Maven Central |
| OkHttp | 5.5.1 | Maven Central |
| kotlinx-serialization | 1.13.0 | Maven Central |
| Android Studio | Rabbit 2 2026.2.2 Patch 3 | developer.android.com |
| JUnit 4 | 4.13.2 | Maven Central |
| JUnit Jupiter | 6.1.3 | Maven Central |
| Turbine | 1.2.1 | Maven Central |
| Espresso | 3.7.0 | Maven Google |

#### Documentación creada
- `docs/PROJECT_STATUS.md`
- `docs/ARCHITECTURE.md`
- `docs/TECHNICAL_DECISIONS.md`
- `docs/DEPENDENCIES.md`
- `docs/BUILD_INSTRUCTIONS.md`
- `docs/API_CONFIGURATION.md`
- `docs/CHATGPT_HANDOFF.md`
- `docs/KNOWN_ISSUES.md`
- `docs/CHANGELOG.md` (este archivo)

#### Identificados
- 12 problemas conocidos (KI-01 … KI-12) en `KNOWN_ISSUES.md`.
- 6 riesgos de diseño (R-01 … R-06).
- 5 bloqueadores (BL-01 … BL-05).
- 7 decisiones pendientes del usuario.

#### Cambiado
- *(nada — primera versión)*

#### Eliminado
- *(nada)*

---

## [0.1.1] — 2026-12-04

### Auditoría de actualización del entorno y limpieza de restos de Android Studio

#### Añadido
- `docs/ENVIRONMENT_AUDIT.md` — auditoría de actualización del entorno en Windows 11,
  ejecutada **únicamente con comandos de inspección**: sistema, herramientas
  instaladas/ausentes, rutas, variables de entorno, estado del Android SDK,
  espacio en disco y conectividad con repositorios Android y Maven (12/12 HTTP 200).
- `docs/STUDIO_REMNANTS_INSPECTION.md` — inspección profunda y exclusiva de los restos
  de Android Studio 2026.1.4, con clasificación de elementos a conservar y candidatos
  a eliminación, y espacio potencialmente recuperable.
- `docs/STUDIO_CLEANUP_REPORT.md` — informe final de la operación de limpieza.

#### Cambiado
- **Corregida la atribución errónea de 19.7 GB a los restos de Android Studio**
  en `docs/ENVIRONMENT_AUDIT.md`. El dato real de los restos es **239.27 MB**;
  los 19.7 GB correspondían a `AppData\Local\Google\Chrome`. Desglose corregido de
  `AppData\Local\Google`: Chrome 19 778.61 MB · DriveFS 5 507.43 MB ·
  AndroidStudio2026.1.4 238.51 MB · Nearby 49.49 MB — total 25 574.05 MB.
- `docs/ENVIRONMENT_AUDIT.md` sección 4 («Rutas detectadas»): referencia de archivos
  de `docs\` actualizada de 9 a 11.
- `docs/ENVIRONMENT_AUDIT.md` P-05: la afirmación que daba por comprobada la ausencia
  de conflictos durante una reinstalación se sustituyó por «Restos eliminados con
  respaldo verificado; compatibilidad con la reinstalación pendiente de comprobar.»
- `docs/ENVIRONMENT_AUDIT.md` P-05 y P-08: estado y solución actualizados para
  reflejar la eliminación efectiva de los restos.

#### Eliminado
- **Inspección y eliminación de los restos de Android Studio 2026.1.4**
  (fecha de ejecución 2026-12-04), tras validación previa de rutas:
  - `C:\Users\erick\AppData\Local\Google\AndroidStudio2026.1.4`
    → 1 036 archivos · 285 carpetas · 250 095 538 bytes (238.51 MB)
  - `C:\Users\erick\AppData\Roaming\Google\AndroidStudio2026.1.4`
    → 41 archivos · 6 carpetas · 800 199 bytes (0.76 MB)
  - **Total eliminado: 1 077 archivos · 250 895 737 bytes (239.27 MB)**
- **Respaldo previo de las dos carpetas** en
  `C:\Users\erick\Desktop\AURORA_ANDROID_STUDIO_BACKUP_20261204`
  (estructura `Local\` y `Roaming\`, con `robocopy /E /COPY:DAT`, sin omisiones ni
  errores; **conservado, no eliminado**).
- **Verificación de integridad SHA-256: 1 077/1 077 archivos idénticos,
  0 discrepancias, 0 errores de lectura.** La eliminación solo se ejecutó tras
  este resultado.

#### Corregido
- Atribución errónea de **19.7 GB** a los restos de Android Studio →
  **239.27 MB** (los 19.7 GB son de `AppData\Local\Google\Chrome`).
- Verificación de la suma del desglose de `AppData\Local\Google`:
  los componentes redondeados suman 25 574.04 MB frente al total medido
  25 574.05 MB; **diferencia de 0.01 MB atribuible al redondeo independiente de
  cada componente**. El total declarado procede de la suma directa de bytes,
  por lo que **no se modificó**.

#### Verificado
- Espacio recuperado por la eliminación: **251 305 984 bytes (239.66 MB)**.
- **Neto de la operación: +410 247 bytes (~0.39 MB)**, al estar el respaldo en el
  mismo disco `C:`. Coste esperado de conservar el respaldo.
- `AppData\Local\Google\DriveFS`: **idéntico byte a byte** (3 503 archivos ·
  5 507.43 MB), sin archivos modificados.
- Android SDK: **sin modificaciones** (`platforms\android-37.0`,
  `build-tools\36.0.0`, `platform-tools\adb.exe`, `emulator\emulator.exe`,
  `licenses` intactos; `cmdline-tools` sigue ausente).
- `AppData\Local\Google\Chrome`: modificado **por su propio proceso** (25 procesos
  activos desde las 22:39:55; +87 archivos / +17.43 MB). **Sin escrituras
  nuestras**, evidenciado por el uso exclusivo de `-LiteralPath` y la lista completa
  de operaciones de escritura.

#### Confirmaciones
- **No se instaló software**: sigue sin JDK, sin Android Studio y sin `cmdline-tools`.
- **No se configuró el entorno**: sin cambios en variables de entorno, registro,
  Android SDK, Chrome ni DriveFS.
- **No se ha registrado como completada ninguna instalación ni compilación.**
- **La FASE 1 sigue bloqueada por BL-01 (ausencia de JDK).**

---

## [0.2.0] — 2026-12-06

### FASE 3A — Creación del proyecto Android + fundamentos de identidad visual ✅

> FASE 2.1 (entorno/SDK) quedó completada el 2026-12-06 y su informe A–I fue
> entregado en su sesión correspondiente.

#### Añadido
- **[BUILD]** Proyecto Gradle completo en `C:\Users\erick\Desktop\Proyecto Aurora`:
  `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`,
  `local.properties` (sdk.dir verificado), `.gitignore`.
- **[BUILD]** Wrapper oficial Gradle **9.6.0** (extraído de
  `plugins\android\lib\android.jar` de Android Studio 2026.2.2; `gradlew`,
  `gradlew.bat`, `gradle-wrapper.jar`, `gradle-wrapper.properties` con
  `distributionSha256Sum` verificado contra dos fuentes oficiales).
- **[BUILD]** Version Catalog `gradle/libs.versions.toml` con el subconjunto
  mínimo real de FASE 3A (AGP 9.5.3, Kotlin 2.4.21, BOM 2026.09.00).
- **[APP]** Módulo único `:app`: `app/build.gradle.kts` (namespace/appId
  `com.auroramusic.app`, minSdk 30, compileSdk 37, targetSdk 36, JVM 17),
  `AndroidManifest.xml` **sin permisos**, `proguard-rules.pro`.
- **[APP]** `AuroraMusicApplication.kt` y `MainActivity.kt`
  (edge-to-edge + `AuroraTheme` + `DemoScreen`), sin Hilt ni navegación.
- **[DESIGN]** Paquete `com.auroramusic.app.designsystem` con:
  `Color.kt` (`AuroraPalette`, tokens completos), `Theme.kt`
  (esquemas **DARK / AMOLED / LIGHT**), `Type.kt` (15 estilos),
  `Spacing.kt` (escala 4 dp), `Shapes.kt`, `Dimensions.kt`.
- **[UI]** `ui/demo/DemoScreen.kt` + `DemoData.kt`: cabecera con wordmark,
  hero con forma de onda estática, 4 tarjetas de pista, panel «Reproduciendo
  ahora» con progreso, controles **inertes a propósito**, pie de datos
  ficticios y **3 `@Preview`** (una por tema).
- **[RES]** Recursos: `strings.xml`, `colors.xml`, `themes.xml`
  (`Theme.AuroraMusic`, sin AppCompat), icono **provisional**
  `ic_launcher_foreground.xml` (vector propio) + `mipmap-anydpi-v26`.
- **[DOCS]** `docs/VISUAL_IDENTITY.md` — paleta, temas, tipografía, espaciado,
  formas, dimensiones, componentes base y elementos provisionales.

#### Cambiado
- **[DOCS]** `BUILD_INSTRUCTIONS.md` → v2.0: estado **EJECUTABLE**
  (BL-01 resuelto con JDK Temurin 21; `cmdline-tools` no bloquea el build).
- **[DOCS]** `PROJECT_STATUS.md`: fase actual = FASE 3A completada; código
  escrito: «Proyecto Gradle + design system + pantalla demo».
- **[DOCS]** `DEPENDENCIES.md` §8 (nueva): versiones **realmente usadas** en
  FASE 3A y lista de lo no incluido.
- **[DOCS]** `ARCHITECTURE.md` §11 (nueva): estado real de la arquitectura,
  decisión A-1 ejecutada (monomódulo inicial) y diferencias vs. diseño objetivo.
- **[DOCS]** `TECHNICAL_DECISIONS.md` D-18 (nueva): ajustes ejecutados en
  FASE 3A (Kotlin 2.4.21, opt-outs AGP 9, sin Hilt/KSP/navegación, monomódulo,
  jvmTarget 17, catalog, sha256 del wrapper).
- **[DOCS]** `KNOWN_ISSUES.md` KI-04 → **verificado y resuelto en FASE 3A**.

#### Desviaciones documentadas (FASE 3A)
- **Kotlin 2.4.21** en lugar del 2.5.0 previsto en D-02: la tabla oficial
  `developer.android.com/build/kotlin-support` solo valida hasta la línea 2.4.
- **Compose BOM 2026.09.00** en lugar de 2026.12.00: la BOM 2026.12.00
  (Compose 1.13.1) exige `compileSdk >= 37.1` y solo existe la plataforma
  `android-37.0` (instalar componentes del SDK está restringido). Verificado
  en `aar-metadata.properties`: 1.13.1 → `minCompileSdk=37/minCompileMinorSdk=1`,
  1.12.1 → `37.0`.
- **`android.builtInKotlin=false` + `android.newDsl=false`** en
  `gradle.properties`: el plugin externo `kotlin-android` no es compatible con
  el *new DSL* de AGP 9 (error `ClassCastException … BaseExtension` reproducido
  y resuelto). Ambos opt-outs están sancionados por el AGP pero son **deprecados
  y se eliminarán en AGP 10**.

#### Corregido (errores reales de compilación, resueltos iterativamente)
- `ClassCastException … BaseExtension` al aplicar `kotlin-android` →
  añadido `android.newDsl=false`.
- `Host desconocido (dl.google.com)` al resolver `aapt2` → fallo DNS
  transitorio; verificado HTTP 200 y relanzado.
- `checkDebugAarMetadata`: 6 dependencias Compose 1.13.1 exigen
  `compileSdk 37.1` → BOM bajada a 2026.09.00.

#### Verificado
- Wrapper Gradle 9.6.0 descargado con `distributionSha256Sum` validado.
- SDK referenciado: `platforms\android-37.0`, `build-tools\36.0.0`.
- **`.\gradlew.bat :app:assembleDebug` → BUILD SUCCESSFUL en 2m 26s**
  (2026-12-06, 36 tareas). APK debug: `app-debug.apk` = **61 899 904 bytes
  (59,03 MB)** en `app\build\outputs\apk\debug\`.
- Sin dispositivos conectados (`adb devices` vacío): la instalación en
  dispositivo queda **fuera de FASE 3A** (sin system-images permitidos).

#### Eliminado
- *(nada)*

---

## [0.2.1] — 2026-12-06

### Auditoría post-FASE 3A y correcciones documentales ✅

> Auditoría de solo lectura del estado dejado por FASE 3A + aplicación de las
> correcciones documentales autorizadas. **No se tocó código, build scripts,
> versiones ni configuración.** Este archivo solo recibe esta entrada nueva:
> **las entradas anteriores no se modificaron ni reescribieron.**

#### Añadido
- **[DOCS]** `TECHNICAL_DECISIONS.md` → nueva subsección **D-18.1** con el
  rango oficial de compatibilidad KGP 2.4.20–2.4.21:
  **Gradle 7.6.3–9.7.0** (9.6.0 ✅ dentro) y **AGP 8.5.2–9.3.1**
  (**AGP 9.5.3 fuera del tope superior declarado**). Conclusión con la fórmula
  exacta: **«compila, pero la compatibilidad completa no está certificada»**.
  Añadida la nota histórica en **D-02**: la afirmación «compatible con
  AGP 9.5.x» de FASE 0 **no está respaldada** por la tabla oficial de Kotlin
  (2.5.0 → AGP 8.8.2–9.4.1). Textos históricos conservados íntegros.
- **[DOCS]** `DEPENDENCIES.md` → en §8 (versiones realmente usadas) se añade
  la misma aclaración de compatibilidad Kotlin–AGP y se diferencia explícitamente
  la versión **planificada en FASE 0 (Kotlin 2.5.0)** de la **implementada en
  FASE 3A (Kotlin 2.4.21)**; nota al pie del encabezado señalando que las §1–§7
  son el catálogo histórico sin cambios.
- **[DOCS]** `CHANGELOG.md` → esta entrada (única añadida).

#### Cambiado
- **[DOCS]** `PROJECT_STATUS.md`:
  - §3.3 marcada como **estado histórico de FASE 0** con nueva columna
    «Estado real (2026-12-06)»: **JDK ✅ Temurin 21.0.13.1 (FASE 1)**,
    **Android Studio ✅ 2026.2.2 Patch 3 (FASE 2.1)**, wrapper ✅, `cmdline-tools` sigue faltando.
  - §6 decisiones: 1/2/4/5 tachadas como ejecutadas; **Kotlin 2.4.21 registrado
    como versión real** (el plan proponía 2.5.0); nuevo punto 8: autorizar FASE 3B.
  - §7 próximos pasos: FASE 3A completada → **esperar autorización para FASE 3B**
    (el plan original de FASE 0 se conserva como histórico).
  - §8 registro de cambios del documento: fila nueva del 2026-12-06.
- **[DOCS]** `KNOWN_ISSUES.md`:
  - **KI-01 → ✅ resuelto en FASE 1** (Temurin 21.0.13.1; estado original conservado en cursiva).
  - **KI-02 → ✅ cerrado el 2026-12-04** (respaldo SHA-256, ver [0.1.1]; estado original conservado).
  - Sección A marcada como registro histórico; tabla resumen C actualizada (KI-01, KI-02).
- **[DOCS]** `BUILD_INSTRUCTIONS.md`:
  - §8 renombrada a «estado real (ya existe desde FASE 3A)»: **`gradle.properties`
    y `gradle/libs.versions.toml` ya existen**; se registra el contenido real con
    los **dos opt-outs actuales de AGP 9** (`android.builtInKotlin=false` y
    `android.newDsl=false`) y se explica que **su migración queda pendiente para
    una fase futura** (obsoletos en AGP 10).
  - §9 checklist actualizado (JDK/local.properties/catalogo/assembleDebug ✅).
- **[DOCS]** `ARCHITECTURE.md` → fila **A-1** marcada como **ejecutada en FASE 3A**
  (monomódulo inicial, referencia a §11.1 conservada; el diseño multimódulo de §2 sigue vigente).
- **[DOCS]** Unidad del tamaño medido del APK (3 documentos):
  `BUILD_INSTRUCTIONS.md` §2.1, `PROJECT_STATUS.md` §9.1 y esta entrada →
  **61 899 904 bytes = 59,03 MiB = 61,90 MB** (bytes sin modificar;
  la entrada [0.2.0] conserva su redacción original por preservar el historial).

#### Verificado
- Compatibilidad Kotlin–AGP matizada en `TECHNICAL_DECISIONS.md` (D-18/D-18.1)
  y `DEPENDENCIES.md` (§8) con las fuentes oficiales y fecha de consulta (2026-12-06).
- Ninguna afirmación de «compatibilidad completa» sin respaldo de la tabla oficial.
- Sin estimaciones de tamaño release/AAB en la documentación (solo la medición debug).
- Archivos modificados: exactamente los 7 autorizados; ningún archivo de código,
  Gradle, recursos ni configuración tocado.

#### Eliminado
- *(nada)*

---

## [0.3.0] — 2026-12-06

### FASE 3B — Navegación + DataStore + Hilt + KSP + pantalla Biblioteca ✅

> Fase autorizada por el usuario y ejecutada el mismo día. Se conservan sin
> cambios las entradas anteriores. Resultado: `assembleDebug` y
> `testDebugUnitTest` en verde; **sin prueba visual en ejecución** (sin
> dispositivo/emulador — BL-03).

#### Añadido
- **[BUILD]** `gradle/libs.versions.toml` → versiones `ksp=2.3.15`,
  `hilt=2.61`, `androidxHilt=1.4.0`, `navigationCompose=2.10.2`,
  `datastore=1.3.0`, `junit=4.13.2` + 8 entradas de librerías + plugins
  `ksp` y `hilt`. **Ninguna versión existente se modificó.**
- **[BUILD]** `build.gradle.kts` (raíz) → `alias(libs.plugins.ksp) apply false`
  y `alias(libs.plugins.hilt) apply false`.
- **[BUILD]** `app/build.gradle.kts` → plugins `ksp`/`hilt`; dependencias
  `lifecycle-runtime-compose`, `navigation-compose`, `datastore-preferences`,
  `hilt-android`, `androidx.hilt:hilt-navigation-compose`,
  `ksp(hilt-compiler)` y `testImplementation(junit)`. **Sin KAPT en ningún punto.**
- **[CÓDIGO]** `domain/theme/ThemeMode.kt` → enum puro DARK/AMOLED/LIGHT,
  `DEFAULT = DARK`, `storageValue` estable y `fromStorageValue` con degradación
  segura a DARK ante valores desconocidos o ausentes.
- **[CÓDIGO]** `data/theme/ThemePreferencesRepository.kt` → `themeMode: Flow`
  (lectura con `catch` → tema por defecto) y `setThemeMode: suspend`.
- **[CÓDIGO]** `di/ThemeDataStoreModule.kt` → **único módulo Hilt**: provee
  `DataStore<Preferences>` con instancia única (delegado `preferencesDataStore`
  a nivel de fichero, nombre `aurora_settings`).
- **[CÓDIGO]** `ui/AuroraAppViewModel.kt` → `@HiltViewModel` con
  `StateFlow<ThemeMode>` (inicial DARK) y `setThemeMode` (estado inmediato +
  persistencia en paralelo con `catch`).
- **[CÓDIGO]** `ui/ThemeModeUi.kt` → mapeo `ThemeMode → AuroraThemeVariant`.
- **[CÓDIGO]** `navigation/AuroraDestinations.kt` → rutas centralizadas
  (`home`, `library`, `START`), sin cadenas duplicadas en las pantallas.
- **[CÓDIGO]** `navigation/AuroraBottomBar.kt` → barra inferior discreta con
  indicador (píldora + etiqueta solo en el activo) y `navigationBarsPadding()`.
- **[CÓDIGO]** `navigation/AuroraApp.kt` → `NavHost` con **exactamente 2
  destinos** + `Scaffold` (`contentWindowInsets = 0`), navegación con
  `popUpTo(START)` + `saveState/restoreState` (back handling).
- **[CÓDIGO]** `ui/components/ThemeSelector.kt` → selector de tema **sin
  tercera pantalla** (icono `Palette` + menú con muestra de color y check).
- **[CÓDIGO]** `ui/components/TrackRow.kt` y `ui/components/SectionLabel.kt` →
  componentes **compartidos** por Inicio y Biblioteca (antes privados de
  `DemoScreen`, que se adaptó para usarlos).
- **[CÓDIGO]** `ui/library/LibraryScreen.kt` → cabecera + distintivo DEMO,
  búsqueda visual (filtro local sobre datos ficticios), secciones Canciones /
  Álbumes / Artistas / Playlists, estado vacío, pie de datos ficticios y
  3 previews (DARK/AMOLED/LIGHT).
- **[CÓDIGO]** `ui/demo/DemoData.kt` → datos de Biblioteca ficticios
  (`DemoAlbums`, `DemoArtists`, `DemoPlaylists`) + `filterDemoTracks`.
- **[RECURSOS]** `strings.xml` → cadenas de navegación, selector de tema y
  Biblioteca (+ `plurals library_count`).
- **[TESTS]** `ThemeModeTest` (6 pruebas) y `ThemePreferencesRepositoryTest`
  (4 pruebas, DataStore real sobre fichero temporal) → **10/10 en verde**.

#### Cambiado
- **[CÓDIGO]** `AuroraMusicApplication.kt` → anotado con `@HiltAndroidApp`
  (registración en el manifiesto ya existía desde FASE 3A).
- **[CÓDIGO]** `MainActivity.kt` → `@AndroidEntryPoint`, `by viewModels()`,
  `collectAsStateWithLifecycle()` y tema aplicado **en la raíz**
  (`AuroraTheme(themeMode.toAuroraThemeVariant())`), de modo que el cambio
  afecta de inmediato a los dos destinos sin reiniciar.
- **[CÓDIGO]** `ui/demo/DemoScreen.kt` → ahora es el destino **Inicio**:
  acepta `themeMode`/`onThemeModeChange`, muestra el `ThemeSelector` en la
  cabecera, usa los componentes compartidos y **retira** `navigationBarsPadding()`
  (lo aporta la barra inferior). Su contenido y datos ficticios se conservan.
- **[DOCS]** Los 8 documentos de `docs/` actualizados conservando el historial:
  `ARCHITECTURE.md` (§12 FASE 3B, A-3 resuelto), `DEPENDENCIES.md` (§9),
  `BUILD_INSTRUCTIONS.md` (§2.1/§2.4/§6/§9), `PROJECT_STATUS.md` (tablero,
  §6, §7, §8, nueva §10), `TECHNICAL_DECISIONS.md` (D-19 + D-19.1),
  `KNOWN_ISSUES.md` (KI-13, KI-14 + tabla C), `VISUAL_IDENTITY.md` (§8, §10–§12)
  y este `CHANGELOG.md` (esta entrada).

#### Verificado
- **Compatibilidad Paso B**: KSP 2.3.15 (`kotlinlang.org/docs/ksp-overview.html`,
  KGP 2.3.20–2.4.x / AGP ≥ 8.13 / Gradle ≥ 8.13 / JDK ≥ 17) y
  Hilt 2.61 + KSP (`dagger.dev/dev-guide/ksp`: «stable as of Dagger 2.60+ and
  KSP 2.3.9+») → **compatible, sin detenerse**; `navigation-compose 2.10.2`
  (`minCompileSdk=37`, `minAGP=9.1.0`) y `datastore-preferences 1.3.0`
  (`minCompileSdk=34`, `minAGP=8.1.1`) verificados en su `aar-metadata`.
- **KSP procesa Hilt**: generados `Hilt_MainActivity.java`,
  `*_GeneratedInjector.java`, `*_Factory.java`, `hilt_aggregated_deps/*` en
  `app/build/generated/ksp/debug/java/`.
- **Warnings nuevos**: ninguno (solo los preexistentes de AGP 9: opt-outs
  deprecados, variantes legacy, plugin `kotlin.android` deprecado).
- **Manifiesto**: `android:name=".AuroraMusicApplication"`, única Activity,
  **0 permisos**.
- **Limitación**: pruebas de DataStore en Windows (KI-14, causa raíz
  `Files.move(ATOMIC_MOVE)`); sin impacto en el dispositivo.

#### Eliminado
- Prueba desechable `DiagnosticWriteTest.kt` (creada solo para diagnosticar
  la causa raíz de KI-14 y borrada tras confirmarla).

#### Advertencia persistente (no oculta)
- **Kotlin 2.4.21 + AGP 9.5.3 compila, pero la compatibilidad completa no
  está certificada** (tope declarado: AGP 9.3.1). Ver `TECHNICAL_DECISIONS.md`
  D-18.1 y `DEPENDENCIES.md` §8/§9.

---

## [0.4.0] — 2026-12-06

### FASE 3C — Biblioteca musical real: MediaStore + permisos + repositorio ✅

> Fase autorizada por el usuario y ejecutada el mismo día. Se conservan sin
> cambios las entradas anteriores. Resultado: `assembleDebug` y
> `testDebugUnitTest` en verde (**46/46**); **sin prueba en dispositivo** (sin
> dispositivo/emulador — BL-03): la lectura real de archivos del teléfono
> **no está probada**.

#### Añadido
- **[BUILD]** `gradle/libs.versions.toml` → versión `coil = "2.7.0"` (nueva
  entrada; **ninguna versión existente modificada**) + librería `coil-compose`.
  Coil 2.7.0 ya estaba verificado en FASE 0 (decisión D-10).
- **[BUILD]** `app/build.gradle.kts` → `implementation(libs.coil.compose)`
  (carátulas locales). **Sin KAPT en ningún punto.**
- **[MANIFIESTO]** `READ_EXTERNAL_STORAGE` con `maxSdkVersion="32"`
  (API 30–32) y `READ_MEDIA_AUDIO` (API 33+). Sin `MANAGE_EXTERNAL_STORAGE`,
  sin escritura, sin imágenes/vídeo, sin notificaciones.
- **[CÓDIGO]** `domain/library/Track.kt` → modelo `Track` puro (id, title,
  artist, album, albumId, artistId, durationMs, trackNumber, dateAddedSeconds,
  contentUri, albumArtUri).
- **[CÓDIGO]** `domain/library/Album.kt` y `domain/library/Artist.kt` →
  modelos de agrupación derivados de las canciones reales.
- **[CÓDIGO]** `domain/library/LocalMusicRepository.kt` → interfaz
  (`hasReadPermission`, `requiredReadPermission`, `getTracks()` suspend,
  `observeLibraryChanges(): Flow<Unit>`).
- **[CÓDIGO]** `domain/library/LibraryCatalog.kt` → lógica pura: valores de
  presentación cuando faltan metadatos, agrupación de álbumes/artistas,
  búsqueda insensible a mayúsculas, ordenación estable y formato de duración.
- **[CÓDIGO]** `data/library/AudioRow.kt` + `data/library/AudioRowMapper.kt` →
  fila cruda de MediaStore y mapeo a `Track` (testeable en JVM, sin Android).
- **[CÓDIGO]** `data/library/MediaStoreAudioDataSource.kt` → única fuente que
  consulta MediaStore: proyección mínima, índices cacheados, cursor con
  `use`, URIs `content://`, filtro `IS_MUSIC != 0`, orden por título y
  `ContentObserver` en `callbackFlow` (registra/desregistra en `awaitClose`,
  con `conflate()`).
- **[CÓDIGO]** `data/library/LocalMusicRepositoryImpl.kt` → permiso por
  versión de Android, verificación **justo antes** de consultar, consulta en
  `Dispatchers.IO` (cancelable) y errores propagados (`SecurityException` /
  `IllegalStateException`).
- **[CÓDIGO]** `di/LibraryModule.kt` → **único** enlace `@Binds`
  (interfaz → impl). Sin módulos vacíos; **DataStore de temas sin duplicar**.
- **[CÓDIGO]** `ui/library/LibraryUiState.kt` → estados `Loading`,
  `PermissionRequired`, `PermissionDenied(permanently)`, `Empty`, `Success`,
  `Error`.
- **[CÓDIGO]** `ui/library/LibraryViewModel.kt` → `@HiltViewModel` con carga
  única (un `Job`, cancelación de duplicados), resultado de permisos,
  revalidación al reanudar, búsqueda en memoria y recarga por `ContentObserver`.
- **[CÓDIGO]** `ui/library/LibraryScreen.kt` → pantalla conectada al
  ViewModel con Activity Result API (`RequestPermission`), detección de
  denegación permanente + acceso a Ajustes, estados de permiso/carga/vacío/
  error/éxito, recuentos reales (Canciones/Álbumes/Artistas), Playlists
  marcada como **próximamente**, búsqueda real y 5 previews.
- **[RECURSOS]** `strings.xml` → cadenas de permisos, carga, vacío, error,
  ajustes y biblioteca local (reescritura de las cadenas que en FASE 3B
  declaraban «datos ficticios»).
- **[TESTS]** `LibraryCatalogTest` (23 pruebas) y `AudioRowMapperTest`
  (13 pruebas) → **46/46 en verde** en total.

#### Cambiado
- **[CÓDIGO]** `ui/components/TrackRow.kt` → parámetros opcionales `album` y
  `artworkUri`: carga la carátula con Coil (`AsyncImage`) sobre el gradiente
  del Design System, que sigue siendo el sustituto visual cuando no existe
  (o si la carga falla). Compatible con las llamadas de FASE 3B (parámetros
  con valor por defecto).
- **[DOCS]** Los 7 documentos de `docs/` actualizados conservando el
  historial: `ARCHITECTURE.md` (§13 FASE 3C), `DEPENDENCIES.md` (§10),
  `BUILD_INSTRUCTIONS.md` (§2.5/§6/§9), `PROJECT_STATUS.md` (tablero, nueva
  §11), `CHANGELOG.md` (esta entrada), `TECHNICAL_DECISIONS.md` (D-20) y
  `KNOWN_ISSUES.md` (KI-15…KI-17). `VISUAL_IDENTITY.md` sin cambios
  (la identidad visual no cambió).

#### Verificado
- **Permisos por versión** (documentación oficial
  `developer.android.com/training/data-storage/shared/media`): API 30–32 →
  `READ_EXTERNAL_STORAGE` + `maxSdkVersion="32"`; API 33+ → `READ_MEDIA_AUDIO`.
  Confirmado en el **manifiesto fusionado**.
- **Consultas fuera del hilo principal**: `getTracks()` es `suspend` con
  `withContext(Dispatchers.IO)`; las únicas referencias a
  `contentResolver.query`/`MediaStore.Audio` están en
  `data/library/MediaStoreAudioDataSource.kt`.
- **KSP procesa Hilt**: generados `LibraryViewModel_Factory.java`,
  `LibraryViewModel_HiltModules*.java`, `LocalMusicRepositoryImpl_Factory.java`,
  `MediaStoreAudioDataSource_Factory.java`, `_com_auroramusic_app_di_LibraryModule.java`.
- **Warnings nuevos**: ninguno (solo los preexistentes de AGP 9).
- **Regresiones**: navegación intacta (2 `composable`), tema de FASE 3B
  intacto (`ThemePreferencesRepository`, `ThemeDataStoreModule`,
  `aurora_settings`), 10 pruebas previas siguen en verde.
- **APK Debug**: `app-debug.apk` = 67 284 161 bytes = 64,17 MB.
  **No se generó APK Release ni AAB; no se instaló nada.**

#### Limitaciones declaradas
- **Sin dispositivo/emulador (BL-03)**: la lectura real de archivos del
  teléfono, la solicitud de permisos en pantalla y las carátulas **no están
  probadas en ejecución**. Solo Implementado + Compilado + Probado en unitario.
- Carátulas: `content://media/external/audio/albumart/{albumId}` es el punto
  de entrada estándar; no todos los archivos tienen carátula (fallback visual).
- Playlists: sección visual provisional, **no implementada**.
- No se implementó Media3, reproducción, Room, Spotify ni APIs externas.

#### Advertencia persistente (no oculta)
- **Kotlin 2.4.21 + AGP 9.5.3 compila, pero la compatibilidad completa no
  está certificada** (tope declarado: AGP 9.3.1). Ver `TECHNICAL_DECISIONS.md`
  D-18.1 y `DEPENDENCIES.md` §8/§9/§10.

---

## [0.5.0] — 2026-12-07

### FASE 4 — Motor de reproducción: Media3/ExoPlayer + MediaSessionService ✅

> Fase autorizada expresamente por el usuario y ejecutada el mismo día. Se
> conservan sin cambios las entradas anteriores. Resultado: **77/77** pruebas
> en verde, `assembleDebug` BUILD SUCCESSFUL y **validación física real** en el
> Xiaomi Redmi Note 9 Pro (Android 12 / MIUI V14). Cierre inicial **parcial**
> declarado con **recuento corregido el mismo 2026-12-07**: **19 apartados
> APROBADOS** (uno con matiz comportamental de `seekToPrevious()`), **0
> FALLIDOS** y **1 NO EJECUTADO** (Bluetooth A2DP, sin dispositivo conectado —
> KI-19). *Corrección de honestidad:* el resumen original decía «18
> apartados», pero la tabla del informe B lista 19 filas aprobadas. El
> apartado de Bluetooth se validó después el mismo día → **20/20** (ver
> «Actualización posterior» más abajo y `PROJECT_STATUS.md` §13).

#### Añadido
- **[BUILD]** `gradle/libs.versions.toml` → versión `media3 = "1.11.1"` (nueva
  entrada) + librerías `media3-exoplayer` y `media3-session` en el bloque
  `# --- Playback ---`. **Ninguna versión existente modificada.** 1.11.1 es la
  única **estable** en Maven Google (1.12.0 existe solo en alpha/beta/rc →
  excluido por regla de fase).
- **[BUILD]** `app/build.gradle.kts` → `implementation(libs.media3.exoplayer)`
  y `implementation(libs.media3.session)`. **Sin `media3-ui`** (la UI es propia
  sobre el Design System existente). **Sin KAPT.**
- **[MANIFIESTO]** `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK` y
  `WAKE_LOCK`; `<service android:name=".player.AuroraPlaybackService"
  foregroundServiceType="mediaPlayback">` con el intent-filter de Media3.
  **NO se agregó `POST_NOTIFICATIONS`** (exención de sesión multimedia
  documentada, D-22).
- **[CÓDIGO]** `player/PlaybackModels.kt` → 8 estados
  (`Idle/Loading/Ready/Playing/Paused/Buffering/Ended/Error`),
  `RepeatMode.next()` y `PlaybackUiState`.
- **[CÓDIGO]** `player/PlayerEngine.kt` → interfaz del motor + listener
  (sin dependencias de Android, testeable en JVM).
- **[CÓDIGO]** `player/PlaybackQueue.kt` → cola **en memoria** (clase pura):
  `setQueue()` con acotación, `updateCurrentIndex()`, `snapshot()`, `clear()`.
- **[CÓDIGO]** `player/PlayerManager.kt` → `@Singleton` con
  `StateFlow<PlaybackUiState>`; `runEngine()` convierte cualquier excepción
  del motor en estado `ERROR` → **errores sin crashes**.
- **[CÓDIGO]** `player/MediaControllerEngine.kt` → implementación vía
  `MediaController` (conexión diferida con `pendingCommands`, `mainExecutor`,
  mapeo `Player` → estado, ticker de posición cada 500 ms). **La UI nunca
  toca `ExoPlayer`.**
- **[CÓDIGO]** `player/AuroraPlaybackService.kt` → `MediaSessionService` con
  `ExoPlayer.Builder` (`handleAudioFocus = true`, `setHandleAudioBecomingNoisy`,
  `setWakeMode(WAKE_MODE_LOCAL)`, seek ±10 s) y `MediaSession.Builder` +
  `setSessionActivity(MainActivity)`.
- **[CÓDIGO]** `di/PlaybackModule.kt` → `@Binds PlayerEngine` + `@Singleton
  PlayerManager` (el servicio no usa Hilt).
- **[CÓDIGO]** `ui/player/PlayerViewModel.kt`, `ui/player/PlayerScreen.kt`
  (artwork, `Slider` con scrubbing, shuffle/anterior/play-pausa/siguiente/
  repeat, cola en `LazyColumn`) y `ui/player/NowPlayingBar.kt` (mini-barra).
- **[TESTS]** `FakePlayerEngine`, `PlaybackQueueTest` (8) y
  `PlayerManagerTest` (23) → **77/77 en verde**.

#### Cambiado
- **[CÓDIGO]** `navigation/AuroraApp.kt` → tercer destino `PLAYER` (fuera de
  la barra inferior) + `NowPlayingBar` visible en Inicio/Biblioteca y oculta
  dentro del Reproductor.
- **[CÓDIGO]** `navigation/AuroraDestinations.kt` → `PLAYER`.
- **[CÓDIGO]** `ui/components/TrackRow.kt` → `onClick` opcional;
  `LibraryScreen`/`LibraryViewModel` → `onTrackSelected` que arranca la cola
  con `playFromIndex`.
- **[RECURSOS]** `strings.xml` → cadenas de FASE 4 (estado del reproductor,
  cola, controles).
- **[DOCS]** Los 8 documentos de `docs/` actualizados conservando el
  historial: `ARCHITECTURE.md` (§14), `DEPENDENCIES.md` (§11),
  `BUILD_INSTRUCTIONS.md` (§2.4/§3.3), `PROJECT_STATUS.md` (tablero + nueva
  §12), `KNOWN_ISSUES.md` (KI-18, KI-19), `TECHNICAL_DECISIONS.md` (D-21,
  D-22), `CHANGELOG.md` (esta entrada) y `VISUAL_IDENTITY.md` (§14).

#### Verificado
- **Media3 1.11.1**: `group-index.xml`, POMs y `aar-metadata`
  (`minCompileSdk=36` ≤ `compileSdk 37`) descargados y leídos; APIs usadas
  comprobadas con `javap`/bytecode (`seekToPrevious`, `onTaskRemoved`,
  `WakeLockManagerInternal`).
- **Pruebas**: `.\gradlew.bat :app:testDebugUnitTest` → **77/77** (46 previas
  sin regresiones + 8 + 23).
- **Compilación**: `.\gradlew.bat :app:assembleDebug` → **BUILD SUCCESSFUL**,
  sin warnings nuevos. APK `app-debug.apk` = **75 820 901 bytes**.
- **Dispositivo físico** (Xiaomi `bab28ac9`, Android 12, MIUI V14, sin
  emuladores): servicio FGS en primer plano (`isForeground=true`,
  `foregroundId=1001`, `category=transport`); sesión activa con `queue size=40`
  y `audioAttrs usage=USAGE_MEDIA`; play/pausa (`state=3` ↔ `state=2`);
  play-from-index; seek (`0:36 de 0:36`, `165 627 → 203 304 ms`); shuffle
  (salto índice 4 → 0 con repeat OFF); repeat OFF/ALL/ONE incluido el
  comportamiento de **una sola pista** (fin → reinicio de la misma);
  anterior; navegación Inicio ↔ Biblioteca ↔ Reproductor con reproducción
  activa; **notificación multimedia** con carátula, controles y progreso;
  **pantalla bloqueada** con la notificación y reproducción persistente
  (`mWakefulness=Asleep`, `state=3`); Logcat **sin crashes** (buffer de crash
  vacío, sin `FATAL EXCEPTION`).
- **Permisos**: manifiesto fuente y fusionado con los 3 permisos y **sin**
  `POST_NOTIFICATIONS`; ningún diálogo de permiso de notificaciones.

#### Limitaciones declaradas (cierre parcial)
- **Bluetooth A2DP NO EJECUTADO en el primer cierre** (KI-19): `state: ON` pero
  `Disconnected` y `mActiveDevice: null` — sin dispositivo conectado; no se
  forzó ninguna conexión externa. **Resuelto el mismo día**, ver «Actualización
  posterior».
- **Escenarios no provocados en dispositivo**: desconexión de auriculares
  (`handleAudioBecomingNoisy`), pérdida/transitoria de foco de audio y
  `onTaskRemoved` → comportamiento por defecto de Media3, sin probar.
- **Cola en memoria**: sin persistencia (sin Room, por restricción de fase).
- **Taps sintéticos de ADB intermitentes en MIUI** (KI-18): artefacto de la
  automatización, verificado y repetido con `uiautomator`; no es un defecto
  de la app.
- **No se inició FASE 5** ni ninguna fase posterior; **no** se generaron
  Release/AAB/firma; **no** se creó `:core:player` ni ningún módulo nuevo.

#### Advertencia persistente (no oculta)
- **Kotlin 2.4.21 + AGP 9.5.3 compila, pero la compatibilidad completa no
  está certificada** (tope declarado: AGP 9.3.1). Ver `TECHNICAL_DECISIONS.md`
  D-18.1 y `DEPENDENCIES.md` §8/§9/§10/§11.

#### Actualización posterior (2026-12-07): Bluetooth A2DP validado → 20/20
- **[VALIDACIÓN]** Con el auricular **TG-227** (`65:E3:A5:B8:A1:D1`)
  conectado por el usuario, el apartado «Bluetooth (salida A2DP)» del informe B
  pasó de **NO EJECUTADO** a **APROBADO**: perfil A2DP `Connected` +
  `mActiveDevice`, `STREAM_MUSIC → Devices: bt_a2dp`, AudioFlinger con
  `AUDIO_DEVICE_OUT_BLUETOOTH_A2DP` en `Standby: no` durante la reproducción;
  play/pausa/reanudar, siguiente/anterior, notificación y pantalla bloqueada
  OK; **desconexión del adaptador → la reproducción se pausó sola** y al
  reconectar se restableció la ruta A2DP. App sin reinicio ni crashes.
- **[DOCS]** `PROJECT_STATUS.md` (nueva §13 + recuento corregido en el tablero
  y la §12), `KNOWN_ISSUES.md` (**KI-19 cerrada**, v1.4) y esta entrada.
  **Recuento final del informe B: 20/20 apartados aprobados** (1 de ellos con
  el matiz comportamental de `seekToPrevious()` ya registrado en la §12.3).
- **[NOTA]** Los dos `FATAL EXCEPTION` vistos en el buffer de crash durante la
  desconexión pertenecen al **proceso shell `svc`**, no a la app; verificado
  que `com.auroramusic.app` no registró ningún crash.

#### Actualización posterior (2026-12-08): Bloques A–F (cola, rendimiento, regresión)
- **[DOCS] (Bloque A)** Recuento documental corregido: `PROJECT_STATUS.md`
  tablero/§7/§12 (19 APROBADA / 0 FALLIDA / 1 NO EJECUTADA → **20/20** con el
  §13 del Bluetooth), `KNOWN_ISSUES.md` **KI-19 cerrada** (v1.4) y este
  addendum. Sin restos de «18 apartados».
- **[FEAT] (Bloque B)** Reproductor con **botón y vista de cola**:
  destino `QUEUE` + `QueueScreen.kt` (cabecera con conteo, lista con
  «Reproduciendo ahora», selección por fila), botón `QueueMusic` en
  `PlayerScreen`, mini-barra oculta en `PLAYER`/`QUEUE`, `TrackRow.isCurrent`
  y cadenas `player_queue_cd`/`queue_now_playing`/`now_playing_bar_cd`/
  plural `queue_count`. **Dos defectos reales detectados en dispositivo y
  corregidos**: (1) crash `Resources$NotFoundException` al abrir la Cola por
  usar `stringResource` con un recurso `plurals` → `pluralStringResource`;
  (2) contador sin formatear (`%1$d pistas`) → `count` pasado dos veces
  (patrón de `LibraryScreen`). Verificado en dispositivo: Cola → `BACK` →
  Reproductor → `BACK` → Biblioteca con reproducción continua (`state=3`) y
  **0 `FATAL EXCEPTION`**.
- **[PERF] (Bloque D)** Lag Inicio → Biblioteca diagnosticado con
  `dumpsys gfxinfo framestats` (duración = `FrameCompleted − IntendedVsync`):
  **causa raíz = `Column` + `verticalScroll` no-perezoso** componiendo las
  ~40 filas en el primer frame (Biblioteca **5/5 frames >300 ms**, 746–1299 ms
  vs Inicio **0/5**). Coil, JIT, `VerifyClass` y el nº de filas quedaron
  **descartados con evidencia**. Corrección: `LibraryScreen` → **`LazyColumn`**
  con `itemsIndexed(key = track.id)` y espaciado idéntico. **Resultado:
  Biblioteca 5/5 → 0/5 >300 ms (media ~938 → ~182 ms), Inicio sin regresión
  (0/5)**; diseño visual idéntico (capturas 46–50). Instrumentación
  eliminada tras validar.
- **[TEST] (Bloque E)** **86/86 pruebas JVM, 0 fallos** (9 nuevas
  `PlaybackModelsTest`), `assembleDebug` **BUILD SUCCESSFUL** sin warnings
  nuevos. APK final `app-debug.apk` = **76 518 719 bytes**, SHA-256
  `A34219027815B09504BB1CC54CD2ADC03B802B2D41F9453549387EDC856FECFC`
  (compilado sin instrumentación). Regresión física completa en el Xiaomi:
  búsqueda, Reproductor (título/artista/**álbum**/progreso/estados/controles),
  Cola («40 pistas»), navegación + `BACK`, reproducción continua y buffer de
  crash vacío.
- **[NOTA]** Durante la regresión se detectó y documentó que el IME
  permanece abierto tras tocar el campo de búsqueda y absorbe los taps de la
  mitad inferior (comportamiento estándar, fuera de alcance), y que los taps
  sintéticos de ADB/`uiautomator dump` siguen siendo intermitentes en MIUI
  (**KI-18**, viva): todos los pasos se repitieron con verificación.
  **No se inició FASE 5.**

---

## [Unreleased]

### Planeado — FASE 1 (plan original de FASE 0; parte ya ejecutado)
- Creación del esqueleto Gradle con `gradle/libs.versions.toml` → ✅ hecho en FASE 3A.
- Estructura de módulos (`:app`, `:core:*`, `:feature:*`) → parcial: monomódulo `:app`
  (decisión A-1 ejecutada, ver ARCHITECTURE §11).
- Verificación de KI-04 (`android.builtInKotlin`) → ✅ hecho en FASE 3A.
- Configuración de Hilt + KSP → ✅ hecho en FASE 3B.

### Planeado — FASE 3B → ✅ COMPLETADA el 2026-12-06 (ver [0.3.0])
- Segunda pantalla real + navegación (NavHost) → ✅ Inicio ↔ Biblioteca.
- Inyección de dependencias (Hilt + KSP) → ✅ con un único módulo.
- Selector de tema persistido (DataStore) → ✅ DARK/AMOLED/LIGHT, defecto DARK.
- Extracción a módulos `:core:*` / `:feature:*` → sigue pendiente.

### Planeado — FASE 3C → ✅ COMPLETADA el 2026-12-06 (ver [0.4.0])
- Biblioteca real con MediaStore + permisos por versión → ✅ implementado y compilado.
- Estados de permiso/carga/vacío/éxito/error → ✅.
- Búsqueda real y carátulas locales con fallback → ✅ (sin prueba en dispositivo).
- Actualización por `ContentObserver` → ✅ implementado.
- **Prueba en dispositivo** → ⬜ pendiente (BL-03).

### Planeado — FASE 4 → ✅ COMPLETADA el 2026-12-07 (ver [0.5.0])
- Motor de reproducción con Media3/ExoPlayer + `MediaSessionService` → ✅.
- Cola en memoria, shuffle, repeat OFF/ONE/ALL, 8 estados como `StateFlow` → ✅.
- Notificación multimedia, pantalla bloqueada y controles BT por Media3 → ✅
  notificación y candado probados en dispositivo; **BT sin probar (KI-19)**.
- UI mínima sobre el Design System existente, sin `media3-ui` → ✅.
- Prueba en dispositivo físico → ✅ (Xiaomi real, sin emuladores).

### Planeado — siguiente fase (requiere autorización)
- **FASE 5** (UI principal) u otra fase posterior. **No iniciar sin autorización.**
- Sin Room, Spotify ni build release firmado.

---

## Formato de entradas futuras

```markdown
## [X.Y.Z] — AAAA-MM-DD

### FASE N — Nombre de la fase
#### Añadido / Cambiado / Eliminado / Corregido / Seguridad
- [MÓDULO] descripción concreta del cambio
```

**Reglas**
1. Toda versión de dependencia que cambie se registra aquí.
2. Toda decisión técnica que revierta otra anterior se registra aquí.
3. Nunca se edita el pasado: se añaden entradas nuevas.
