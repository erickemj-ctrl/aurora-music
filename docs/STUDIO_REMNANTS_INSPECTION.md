# STUDIO REMNANTS INSPECTION — Restos de Android Studio 2026.1.4

> **Fecha de inspección:** 2026-12-04
> **Alcance:** SOLO INSPECCIÓN de lectura. No se eliminó, renombró ni movió ningún
> archivo. Único archivo creado: este informe, por petición explícita del usuario.
> **Distinción con otros documentos:**
> - `ENVIRONMENT_AUDIT.md` → auditoría general del entorno (todas las herramientas).
> - **`STUDIO_REMNANTS_INSPECTION.md` (este)** → inspección profunda y exclusiva de
>   los restos de Android Studio, con vistas a una limpieza.
>
> **Método:** tamaños calculados con recorrido recursivo real de archivos
> (`Measure-Object Length -Sum`). Nada se declaró seguro de eliminar sin evidencia
> explícita; los elementos sin evidencia se listan aparte en la sección 5.3.

---

## ⚠️ Corrección de un dato anterior

En `docs/ENVIRONMENT_AUDIT.md` (problema **P-05**) se atribuyeron **19.7 GB a
Android Studio**. **Ese dato era incorrecto.** El desglose real de
`AppData\Local\Google`, obtenido en esta inspección, es:

| Carpeta dentro de `AppData\Local\Google` | Archivos | MB |
|---|---|---|
| **Chrome** | 166 879 | **19 778.61** |
| **DriveFS** (Google Drive) | 3 503 | **5 507.43** |
| **AndroidStudio2026.1.4** | 1 036 | **238.51** |
| Nearby | 354 | 49.49 |
| **TOTAL `Local\Google`** | | **25 574.05 (24.98 GB)** |

**Android Studio representa solo el 0.93 % de esa carpeta.** Los 19.7 GB son de
**Chrome** y otros 5.5 GB de **Google Drive FS**.

> Pendiente de autorización: corregir P-05 en `ENVIRONMENT_AUDIT.md`.

---

## 1. Rutas y tamaño total

| Ruta | Archivos | Carpetas | **Tamaño real** | Estado |
|---|---|---|---|---|
| `C:\Users\erick\AppData\Local\Google\AndroidStudio2026.1.4` | 1 036 | 284 | **238.51 MB** (250 095 538 B) | ✅ Inspeccionada |
| `C:\Users\erick\AppData\Roaming\Google\AndroidStudio2026.1.4` | 41 | 5 | **0.76 MB** (800 199 B) | ✅ Inspeccionada |
| | | | **TOTAL: 239.27 MB** | |

**Actividad detectada**
- Primera escritura: `23/09/2026 17:39:33`
- Última escritura: `23/09/2026 19:21:51`
- → **Una sola sesión de 1 h 42 min, con ~2.5 meses de inactividad.**

### 1.1 Verificación de que es una instalación huérfana

| Comprobación | Evidencia | Resultado |
|---|---|---|
| Ruta de instalación original | `Local\.home` = `C:\Program Files\Android\Android Studio` | ❌ **NO EXISTE** (desinstalada) |
| Ejecutable | Búsqueda recursiva `studio64.exe` (prof. 4) | ❌ No encontrado |
| Registro de desinstalación | Claves `Uninstall\*` (HKLM, WOW6432, HKCU) | ❌ Sin coincidencias |
| Otras versiones de Android Studio | `Local\Google`, `Roaming\Google` | ❌ Solo `2026.1.4` |
| Restos de JetBrains/IntelliJ | `AppData\Local\JetBrains`, `AppData\Roaming\JetBrains`, `.AndroidStudio*` | ❌ Ninguno |
| Build de la IDE | `Local\.appinfo` → `app.build=AI-261.26222.65` · `app.version=2026.1` | ✅ Confirmado |
| Versiones coexistentes | `Roaming\Google\` contiene solo `AndroidStudio2026.1.4` y `consentOptions` | ✅ Sin duplicados |

**Conclusión:** instalación previa desinstalada dejando 239.27 MB de residuos.

---

## 2. Subcarpetas — `Local` (238.51 MB)

| Subcarpeta | Tipo | Archivos | MB | Clasificación |
|---|---|---|---|---|
| `caches` | DIR | 33 | **191.91** | 🗑️ Caché |
| `index` | DIR | 902 | **36.10** | 🗑️ Índice |
| `log` | DIR | 42 | **3.17** | 🗑️ Logs |
| `plugins` | DIR | 4 | **2.99** | 🗑️ Caché de marketplace |
| `gmaven.index` | DIR | 2 | **2.61** | 🗑️ Índice Maven |
| `splash` | DIR | 1 | **0.98** | 🗑️ Caché de pantalla inicial |
| `icon-cache-v1.db` | FILE | 1 | **0.58** | 🗑️ Caché de iconos |
| `editor` | DIR | 33 | **0.13** | 🗑️ Estado transitorio |
| `tmp` | DIR | 4 | **0.02** | 🗑️ Temporal |
| `projects` | DIR | 3 | **0.01** | 🗑️ Caché de proyecto huérfano |
| `frameworks` | DIR | 4 | 0.00 | 🗑️ Caché de modelo |
| `global-model-cache` | DIR | 1 | 0.00 | 🗑️ Caché de modelo |
| `compile-server` | DIR | 1 | 0.00 | 🗑️ Caché de compilación |
| `extResources` | DIR | 0 | 0.00 | 🗑️ Vacía |
| `LocalHistory` | DIR | 2 | 0.001 | ⚠️ Historial local (ver 5.3) |
| `.appinfo` | FILE | 1 | ~0 | ✅ **Conservar** (evidencia) |
| `.home` | FILE | 1 | ~0 | ✅ **Conservar** (evidencia) |
| `.pid` | FILE | 1 | ~0 | 🗑️ PID 20100, proceso inexistente |
| **Suma** | | **1 036** | **238.51** | |

### 2.1 Desglose de `caches` (191.91 MB)

| Elemento | MB | Qué es |
|---|---|---|
| `content.dat` | 64.00 | Almacén VFS persistente (contenido de archivos) |
| `records.dat` | 64.00 | Almacén VFS persistente (registros) |
| `gemini\` (24 archivos) | 34.91 | Caché del asistente IA de Google |
| `attributes.dat` | 16.00 | Atributos VFS |
| `names.dat` | 8.00 | Nombres VFS |
| `extended-attributes\` | 4.00 | Atributos extendidos |
| `content.dat.hashToId` | 1.00 | Índice hash→id |
| `clangd_modules`, `huge-gists`, `stateless_clangd_modules`, `project_resources`, `indexingStamp.dat`, `attributes_enums.dat` | 0.00 | Índices auxiliares |
| **Suma** | **191.91** | |

### 2.2 Desglose de `index` (36.10 MB, 902 archivos)

| Elemento | MB |
|---|---|
| `fastAttributes\Stubs.index.version.fast` | 4.00 |
| `fastAttributes\IdIndex.index.version.fast` | 4.00 |
| `fastAttributes\stubIndex.cumulativeBinaryBuilder.fast` | 4.00 |
| `fastAttributes\indexing.flag` | 4.00 |
| `filetypes\filetypes.index.mmap` | 4.00 |
| `fast_index_stamps\attributes` | 4.00 |
| `fastAttributes\TodoIndex.index.version.fast` | 4.00 |
| `fastAttributes\fileIncludes.index.version.fast` | 4.00 |
| `idindex\IdIndex.storage_i` | 0.28 |
| `trigram.index\Trigram.Index.storage_i` | 0.28 |
| Resto (902 archivos) | ~3.5 |

---

## 3. Subcarpetas — `Roaming` (0.76 MB)

| Elemento | Tipo | Archivos | MB | Clasificación |
|---|---|---|---|---|
| `app-internal-state.db` | FILE | 1 | 0.50 | 🗑️ Estado interno de la IDE |
| `updatedBrokenPlugins.db` | FILE | 1 | 0.22 | 🗑️ Registro de plugins rotos |
| `options\` | DIR | 32 | 0.03 | ✅ **CONSERVAR — configuración** |
| `workspace\` | DIR | 1 | 0.01 | 🗑️ Estado de ventanas |
| `bundled_plugins.txt` | FILE | 1 | ~0 | ℹ️ Informativo (74 plugins) |
| `early-access-registry.txt` | FILE | 1 | ~0 | 🗑️ Transitorio |
| `c.kdbx` | FILE | 1 | ~0 | ⚠️ **Bóveda de credenciales** |
| `c.pwd` | FILE | 1 | 1 331 B | ⚠️ Clave de la bóveda |
| `tasks\` | DIR | 2 | ~0 | 🗑️ Contextos del proyecto huérfano |
| `grazie\` | DIR | 0 | 0.00 | Vacía |
| `ssl\` | DIR | 0 | 0.00 | Vacía |
| **Suma** | | **41** | **0.76** | |

---

## 4. Elementos que conviene **conservar**

| Elemento | Tamaño | Evidencia de por qué conservarlo |
|---|---|---|
| `Roaming\options\android.sdk.path.xml` | 170 B | Contiene `androidSdkAbsolutePath = C:\Users\erick\AppData\Local\Android\Sdk` → confirma la ruta del SDK |
| `Roaming\options\jdk.table.xml` | 1.17 KB | **Hallazgo forense:** declara únicamente `Android API 37.0, extension level 22 Platform` (tipo `Android SDK`). **No existe ninguna entrada de JDK/Java** → confirma que **nunca se configuró un JDK**. Corrobora el bloqueador BL-01 de `ENVIRONMENT_AUDIT.md` |
| `Roaming\options\recentProjects.xml` | 1.13 KB | Último proyecto: `$USER_HOME$/Desktop/spice-things-up` |
| `Roaming\options\trusted-paths.xml` | 230 B | `C:\Users\erick\Desktop\spice-things-up` = `true` |
| `Roaming\c.kdbx` + `c.pwd` | ~1.5 KB | Bóveda cifrada de Settings Sync. **Puede contener credenciales guardadas** → tratar con cuidado |
| `Roaming\options\*.xml` (32 archivos) | 30 KB | Preferencias de UI y red (listado en 4.1) |
| `Local\.home` | ~0 | Evidencia de la ruta de instalación desinstalada |
| `Local\.appinfo` | ~0 | Evidencia de versión: `AI-261.26222.65` · `java.version=25.0.3` · `os.version=11.0` · `app.eap=false` |
| `Local\log\idea.log` | 134 KB | Único registro diagnóstico de la sesión del 23/09/2026 |

**Total a conservar: ≈ 0.77 MB (0.32 % del total)**

### 4.1 Inventario de `Roaming\options\` (32 archivos, reutilizables)

| Archivo | KB | Uso en una instalación nueva |
|---|---|---|
| `features.usage.statistics.xml` | 12.00 | Telemetría — desechable |
| `debugger.xml` | 3.94 | Preferencias del depurador ✅ |
| `other.xml` | 2.29 | Ajustes misceláneos ✅ |
| `window.layouts.xml` | 1.97 | Diseño de ventanas ✅ |
| `jdk.table.xml` | 1.17 | Tabla de JDKs ✅ (evidencia) |
| `recentProjects.xml` | 1.13 | Proyectos recientes ✅ |
| `actionSummary.xml` | 0.65 | Acciones ✅ |
| `window.state.xml` | 0.56 | Estado de ventana ✅ |
| `updates.xml` | 0.30 | Canal de actualizaciones ✅ |
| `find.xml` | 0.26 | Búsqueda ✅ |
| `filetypes.xml` | 0.26 | Asociaciones de tipos ✅ |
| `trusted-paths.xml` | 0.23 | Rutas de confianza ✅ |
| `ide.general.xml` | 0.22 | Ajustes generales ✅ |
| `androidStudioFirstRun.xml` | 0.20 | Primer arranque ✅ |
| `android.sdk.path.xml` | 0.17 | **Ruta del SDK** ✅ |
| `terminal-font.xml` | 0.16 | Fuente de terminal ✅ |
| `settingsSync.xml` | 0.15 | Settings Sync ✅ |
| `aiPluginSettings.xml` | 0.15 | Plugin IA ✅ |
| `diff.xml` | 0.14 | Diferencias ✅ |
| `colors.scheme.xml` | 0.13 | **Esquema de colores** ✅ |
| `k2-feedback.xml` | 0.13 | Feedback K2 — desechable |
| `ide.general.local.xml` | 0.13 | Ajustes locales ✅ |
| `proxy.settings.xml` | 0.13 | **Proxy** ✅ |
| `usage.statistics.xml` | 0.12 | Telemetría — desechable |
| `experimentalUI.xml` | 0.12 | UI experimental ✅ |
| `editor-font.xml` | 0.11 | **Fuente del editor** ✅ |
| `console-font.xml` | 0.11 | **Fuente de consola** ✅ |
| `DontShowAgainFeedbackService.xml` | 0.10 | Diálogos descartados ✅ |
| `CommonFeedbackSurveyService.xml` | 0.10 | Encuestas ✅ |
| `textmate.xml` | 0.10 | TextMate ✅ |
| `log-categories.xml` | 0.09 | Categorías de log ✅ |
| `gitlab.xml` | 0.09 | GitLab ✅ |

### 4.2 Reutilización en una instalación nueva — veredicto

| ¿Se puede reutilizar? | Elementos | Nota |
|---|---|---|
| **Sí, con valor** | `android.sdk.path.xml`, `jdk.table.xml` | Confirman ruta del SDK y ausencia de JDK. Un instalador nuevo redetecta el SDK igual, pero sirven como respaldo documental |
| **Sí, conveniente** | `colors.scheme.xml`, `editor-font.xml`, `terminal-font.xml`, `console-font.xml`, `proxy.settings.xml`, `updates.xml`, `debugger.xml`, `diff.xml`, `find.xml`, `filetypes.xml` | Evita reconfigurar apariencia y red |
| **Sí, informativo** | `recentProjects.xml`, `trusted-paths.xml` | Referencian un proyecto **ya inexistente** (ver 5.2) |
| **Sí, sensible** | `c.kdbx`, `c.pwd` | Bóveda cifrada — decidir antes de borrar |
| **No aporta nada** | `caches`, `index`, `log`, `plugins`, `gmaven.index`, `splash`, `icon-cache-v1.db`, `editor`, `tmp`, `projects`, `frameworks`, `global-model-cache`, `compile-server`, `extResources`, `.pid`, `app-internal-state.db`, `updatedBrokenPlugins.db`, `workspace`, `tasks` | Todo se regenera |

> **Conclusión:** no hay datos de usuario irreemplazables. Lo único con valor
> práctico son **0.77 MB** de configuración y credenciales.

---

## 5. Elementos candidatos a eliminación (con evidencia)

### 5.1 Evidencia de regeneración automática

| Elemento | MB | Evidencia de que se regenera |
|---|---|---|
| `caches\content.dat`, `records.dat`, `attributes.dat`, `names.dat` | 152.00 | Almacenes VFS de IntelliJ. La presencia de `indexingStamp.dat` y `content.dat.hashToId` demuestra que es caché **derivada** de fuentes externas, no datos de usuario |
| `caches\gemini\` | 34.91 | Caché del asistente IA; se repuebla bajo demanda |
| `caches\extended-attributes\` + `content.dat.hashToId` | 5.00 | Derivados de los `.dat` anteriores |
| `index\` (902 archivos) | 36.10 | Contiene `indexing.flag`, `fastAttributes\*.fast`, `fast_index_stamps\attributes` → **marcadores explícitos de reconstrucción**. Se reindexa al abrir |
| `log\` (42 archivos) | 3.17 | `idea.log` (134 KB) + 41 `open-telemetry-meters.*.json` con **fechas rotativas** en el nombre → logs rotados, sin valor operacional |
| `plugins\brokenPlugins.json` + `.etag` | 2.97 | Los archivos `.etag` son **validadores HTTP ETag** → prueba de que es caché de red re-descargable |
| `plugins\jbPluginsXMLIds.json` + `.etag` | 0.02 | Ídem |
| `gmaven.index\v0.1\classes-v0.1.json` | 2.61 | Índice de clases Maven de Google; se regenera al sincronizar Gradle. Su `.properties` acompaña marcándolo como índice con versión |
| `splash\26fyky2xmwizlhma7sw.v2.ij` | 0.98 | Imagen de pantalla inicial; extensión `.ij` = recurso interno de JetBrains |
| `icon-cache-v1.db` | 0.58 | Caché de iconos con sufijo de versión `v1` → se reconstruye |
| `editor\` (33 archivos `graved-*`) | 0.13 | Estado transitorio del editor: plegado, resaltado, semáforos |
| `tmp\` (`pluginsFeatures.json`, `studio.exb`, `studio.exc`) | 0.02 | Temporales (extensión `.exb/.exc` = volcados de estado) |
| `projects\spice-things-up.da40ba27\` | 0.01 | Caché de modelo de proyecto. **Huérfana** (ver 5.2) |
| `frameworks\`, `global-model-cache\`, `compile-server\`, `extResources\` | 0.004 | Caché del modelo de compilación |
| `.pid` | ~0 | Apunta al PID 20100, proceso **inexistente** |
| `Roaming\app-internal-state.db` | 0.50 | Estado interno de la IDE, regenerado en arranque |
| `Roaming\updatedBrokenPlugins.db` | 0.22 | Registro de plugins rotos |
| `Roaming\workspace\` | 0.01 | Estado de ventanas |
| `Roaming\tasks\` (2 archivos) | ~0 | Contextos y tareas del proyecto huérfano |
| `Roaming\early-access-registry.txt` | ~0 | Marcador de arranque |
| `Roaming\grazie\`, `Roaming\ssl\` | 0.00 | **Vacías** (0 archivos) |
| **Total candidato con evidencia** | **≈ 238.49** | |

### 5.2 Proyecto referenciado — **ya no existe**

```
recentProjects.xml  → $USER_HOME$/Desktop/spice-things-up
trusted-paths.xml   → C:\Users\erick\Desktop\spice-things-up
```

| Comprobación | Resultado |
|---|---|
| `Test-Path C:\Users\erick\Desktop\spice-things-up` | ❌ **NO EXISTE** |
| `Test-Path C:\Users\erick\spice-things-up` | ❌ **NO EXISTE** |
| Búsqueda recursiva `*spice-things-up*`, `*spice_things_up*`, `*SpiceThingsUp*` en Desktop/Documents/Downloads/perfil (prof. 3) | ❌ Sin coincidencias |
| Carpetas `.idea` en el perfil (prof. 4) | ❌ Ninguna |
| Proyectos Gradle/IntelliJ en Desktop/Documentos | Solo `.iml` ajenos dentro de `node_modules` de otros proyectos (WhatsApp server, iconv-lite) — **ninguno de AURORA** |

**Conclusión:** no hay código fuente de usuario dentro de estas carpetas.
**Eliminarlas no pierde ningún proyecto.**

### 5.3 Elementos con evidencia **insuficiente** para declararlos seguros

| Elemento | MB | Por qué **no** lo declaro seguro de eliminar |
|---|---|---|
| `Local\LocalHistory\changes.storageData` + `changes.storageRecordIndex` | 0.001 | Es el historial local de cambios de archivos. Contenido **binario no inspeccionado**. Podría contener ediciones previas. **No afirmo que sea seguro** sin analizarlo. Irrelevante por tamaño (1 KB) |
| `Roaming\c.kdbx` + `c.pwd` | ~0.0015 | Bóveda **cifrada** de Settings Sync. **No inspeccionable** y puede contener credenciales del usuario. **No declaro seguro eliminarla** sin confirmar que Settings Sync no se usó |
| `Roaming\options\*.xml` | 0.03 | Es configuración de usuario. Candidata a **respaldo**, no a borrado, si se quiere reutilizar |
| `Roaming\bundled_plugins.txt` | ~0 | Informativo (lista de 74 plugins). Irrelevante, pero es la única lista de plugins instalados |

---

## 6. Espacio potencialmente recuperable

| Escenario | MB | % |
|---|---|---|
| **A. Eliminar solo los 27 elementos de la sección 5.1** (con evidencia de regeneración) | **238.49** | 99.67 % |
| B. Eliminar las dos carpetas completas | 239.27 | 100 % |
| **C. Respaldar 0.77 MB (sección 4) y luego eliminar ambas carpetas** | **238.50** | 99.67 % |
| D. No eliminar nada | 0 | 0 % |

### 6.1 Contexto real de espacio en disco

| Pregunta | Respuesta |
|---|---|
| ¿Se pueden liberar 19.7 GB con esta limpieza? | ❌ **NO** — Android Studio solo ocupa **0.24 GB** |
| Disponibilidad actual en `C:` | **30.7 GB libres** de 237.1 GB (87.1 % usado) |
| ¿Dónde están realmente los GB? | `Local\Google\Chrome` = **19.78 GB** · `Local\Google\DriveFS` = **5.51 GB** → **25.3 GB en total** |

> **Conclusión honesta:** esta limpieza deja el sistema **conceptualmente limpio**
> (sin restos huérfanos de una IDE desinstalada), pero **apenas libera espacio**
> — 0.24 GB de los 30.7 GB que faltan. Si el objetivo es liberar GB reales, el
> blanco real es **Chrome (19.78 GB)** y **DriveFS (5.51 GB)**, ambos fuera del
> alcance de esta inspección y con requisito de autorización propia.

---

## 7. Recomendación de limpieza segura

**No se ha ejecutado nada.** Proceso propuesto, en orden:

### Paso 1 — Respaldo (0.77 MB, obligatorio antes de cualquier borrado)
Copia de:
```
Roaming\Google\AndroidStudio2026.1.4\options\        (32 XML)
Roaming\Google\AndroidStudio2026.1.4\c.kdbx
Roaming\Google\AndroidStudio2026.1.4\c.pwd
Local\Google\AndroidStudio2026.1.4\.home
Local\Google\AndroidStudio2026.1.4\.appinfo
Local\Google\AndroidStudio2026.1.4\log\idea.log
```

### Paso 2 — Eliminar los elementos con evidencia de regeneración (5.1)
```
Local\...\caches        Local\...\editor       Roaming\...\workspace
Local\...\index         Local\...\tmp          Roaming\...\tasks
Local\...\log           Local\...\projects     Roaming\app-internal-state.db
Local\...\plugins       Local\...\frameworks   Roaming\updatedBrokenPlugins.db
Local\...\gmaven.index  Local\...\global-model-cache
Local\...\splash        Local\...\compile-server
Local\...\icon-cache-v1.db   Local\...\extResources
Local\...\.pid          Local\...\LocalHistory (ver 5.3)
```
→ **≈ 238.49 MB**

### Paso 3 — Decisiones del usuario

| Pregunta | Opción A | Opción B |
|---|---|---|
| ¿Se usó **Settings Sync** de JetBrains? | **Sí** → conservar `c.kdbx` + `c.pwd` | **No** → se pueden eliminar |
| ¿Conservar preferencias de UI para la reinstalación? | **Sí** → conservar `Roaming\options\` | **No** → eliminar todo `Roaming` tras respaldar |
| ¿Analizar `LocalHistory`? | Conservar (1 KB, sin coste) | Eliminar tras respaldar |

### Paso 4 — Si el objetivo es liberar espacio real (requisito aparte)
Analizar con autorización propia:
- `AppData\Local\Google\Chrome` → **19.78 GB**
- `AppData\Local\Google\DriveFS` → **5.51 GB**

### 7.1 Valoración de riesgo: **BAJO**

| Factor | Evidencia |
|---|---|
| ¿Hay código fuente de usuario? | **No** — verificado en 5.2 |
| ¿Hay credenciales visibles? | Solo `c.kdbx` cifrada (excluida del borrado propuesto) |
| ¿Es todo caché derivada? | **Sí** — marcadores `indexing.flag`, `.etag` de red, sufijos de versión, fechas rotativas |
| ¿Está la IDE activa? | **No** — `.home` apunta a una ruta inexistente, sin `studio64.exe`, sin procesos |
| ¿Se pierde configuración? | **No**, si se respaldan los 0.77 MB del Paso 1 |
| Tamaño en juego | 0.24 GB de 237.1 GB |

---

## 8. Estado de las restricciones

| Restricción | Estado |
|---|---|
| NO eliminar archivos | ✅ Respetado |
| NO renombrar carpetas | ✅ Respetado |
| NO mover archivos | ✅ Respetado |
| NO ejecutar desinstaladores | ✅ Respetado |
| NO modificar el registro | ✅ Respetado (solo lectura de claves `Uninstall\*`) |
| NO instalar programas | ✅ Respetado |
| NO tocar `AppData\Local\Android\Sdk` | ✅ Respetado (sin escrituras) |
| NO borrar configuraciones sin autorización | ✅ Respetado |

### Comandos ejecutados (todos de lectura)
```
Get-ChildItem (recursivo, Force) · Measure-Object Length -Sum
Get-Content (lectura de XML y .txt)
Test-Path · Get-Item · Get-ItemProperty
```

### Comandos NO ejecutados
```
Remove-Item · del · Rename-Item · Move-Item
Set-ItemProperty · SetEnvironmentVariable · Remove-ItemProperty
winget install · desinstaladores · msiexec
```

---

## 9. Pendientes de autorización

Ninguna acción destructiva se ha realizado. En espera de decidir:

1. **¿Ejecuto el Paso 1 (respaldo de 0.77 MB)?** → requiere crear archivos.
2. **¿Ejecuto el Paso 2 (eliminación de 238.49 MB de caché)?** → requiere borrar.
3. **¿Se conserva `c.kdbx` + `c.pwd`?** → depende de si se usó Settings Sync.
4. **¿Corrijo `docs/ENVIRONMENT_AUDIT.md` P-05?** → 19.7 GB → 0.24 GB, atribuidos a Chrome.
5. ✅ **Informe creado** — este archivo (`STUDIO_REMNANTS_INSPECTION.md`).
6. **¿Analizo Chrome (19.78 GB) y DriveFS (5.51 GB)** si se quiere liberar espacio real?

---

## Resumen ejecutivo

| Métrica | Valor |
|---|---|
| Tamaño total de restos | **239.27 MB** |
| Recuperable con evidencia | **238.49 MB (99.67 %)** |
| A conservar (config + evidencia) | **0.77 MB (0.32 %)** |
| Código fuente en riesgo | **Ninguno** |
| Proyectos referenciados que ya existen | **0 de 1** |
| Riesgo de la limpieza | **BAJO** |
| Espacio que se creía liberable (P-05) | ~~19.7 GB~~ → **0.24 GB** |
| GB reales disponibles para otra cosa | Chrome 19.78 GB + DriveFS 5.51 GB |
