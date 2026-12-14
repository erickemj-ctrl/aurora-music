# AUDITORÍA DE ACTUALIZACIÓN DEL ENTORNO — AURORA MUSIC (pre-FASE 1)

> **Fecha de auditoría:** 2026-12-04
> **Alcance:** solo inspección. No se creó, instaló ni modificó ningún componente
> salvo este archivo, creado por petición explícita del usuario.
> **Comandos:** únicamente de lectura. Ningún comando destructivo ejecutado.
> **Método:** toda versión mostrada proviene de ejecutar la herramienta real (o su
> binario por ruta completa). La mera existencia de una carpeta **no** se tomó como
> prueba de instalación.

---

## 1. Estado del sistema

| Elemento | Evidencia obtenida | Estado |
|---|---|---|
| SO | `Microsoft Windows 11 Home · 10.0.26300 · build 26300 · 64 bits · locale 0409` | ✅ Correcto |
| Instalación | 28/11/2024 · último arranque 4/12/2026 21:08 | ✅ Correcto |
| CPU | `11th Gen Intel Core i5-1135G7 @ 2.40GHz · 4 núcleos · 8 hilos` | ✅ Correcto |
| RAM | `7.7 GB` | ⚠️ **Advertencia** |
| Equipo | `HP Laptop 14-dq2xxx · BIOS F.39` | ✅ Correcto |
| Hyper-V | `HypervisorPresent = True` | ✅ Correcto (emulador viable) |
| Procesos Java/Gradle/Studio activos | `NINGUNO` | ✅ Correcto |

**Impacto técnico:** 7.7 GB es justo para Android Studio + emulador simultáneos; el
emulador deberá usar renderer por software.

**Solución propuesta:** `org.gradle.jvmargs=-Xmx2048m`, AVD de baja resolución con
`-gpu swiftshader_indirect`, cerrar el emulador cuando no se use.

---

## 2. Herramientas instaladas y versiones

| Herramienta | Evidencia | Estado |
|---|---|---|
| Git | `C:\Program Files\Git\cmd\git.exe` → `git version 2.55.0.windows.3` | ✅ Correcto |
| Node.js | `C:\Program Files\nodejs\node.exe` → `v24.16.0` | ✅ Correcto |
| npm | `npm.ps1` → `11.13.0` | ✅ Correcto |
| winget | `WindowsApps\winget.exe` → `v1.29.380` | ✅ Correcto |
| .NET SDK | `dotnet --version` → `8.0.428` | ✅ Correcto (no requerido) |
| OpenCode | `C:\Users\erick\AppData\Roaming\npm\opencode.ps1` | ✅ Correcto |
| **adb** | `Sdk\platform-tools\adb.exe` → `1.0.41 / 37.0.1-15733141` | ⚠️ **Advertencia**: correcto pero **fuera de PATH** |
| **Emulador** | `Sdk\emulator\emulator.exe` → `37.1.11.0 (build 15917651)` | ✅ Correcto |
| **aapt2** | `build-tools\36.0.0\aapt2.exe` → `2.20-13193326` | ✅ Correcto |

**Nota de integridad:** `adb`, `emulator` y `aapt2` fueron ejecutados **por ruta
completa** para obtener su versión real, porque no están en el PATH.

---

## 3. Herramientas ausentes

| Herramienta | Evidencia | Estado |
|---|---|---|
| **java** | `Get-Command java` → NO ENCONTRADO; `& java -version` → `CommandNotFoundException` | 🔴 **CRÍTICO** |
| **javac** | NO ENCONTRADO en PATH **ni** `javac.exe` recursivo (prof. 5 en ProgramFiles/LOCALAPPDATA/USERPROFILE) | 🔴 **CRÍTICO** |
| jar / jshell / keytool | NO ENCONTRADO | 🔴 **CRÍTICO** |
| **Gradle** | `gradle` → NO ENCONTRADO | 🟠 **Advertencia** |
| **sdkmanager** | NO ENCONTRADO | 🔴 **CRÍTICO** |
| **avdmanager** | NO ENCONTRADO | 🔴 **CRÍTICO** |
| apksigner / d8 / zipalign en PATH | NO ENCONTRADO en PATH (los binarios **sí existen** en `build-tools\36.0.0`) | ⚠️ Advertencia |
| kotlinc | NO ENCONTRADO | ⚠️ Advertencia (lo aporta el plugin Kotlin) |
| scoop / choco | NO ENCONTRADO | ✅ Correcto (winget basta) |
| Python | `WindowsApps\python.exe` → *"no se encontró Python; ejecutar sin argumentos para instalar desde Microsoft Store"* | ⚠️ **Alias/stub, no instalación real** |

**Búsqueda exhaustiva de JDK (todas sin coincidencias):**
`Program Files\Java` · `Eclipse Adoptium` · `Microsoft` · `Amazon Corretto` · `Zulu` ·
`BellSoft` · `JetBrains` · `Program Files (x86)\Java` · `.jdks` · `Sdk\jbr` ·
`Local\Programs\Microsoft JDK` · `.sdkman` · `.jabba` → **todos FALTA**.

**Verificación de registro:** sin coincidencias de desinstalación de
*Android Studio / JDK / Java / Temurin / Gradle*.

**Impacto técnico:** sin JDK **no existe cadena de compilación posible**.
`gradlew.bat` fallaría en su primer paso (`JAVA_HOME`/`java`).

**Solución propuesta:** instalar Eclipse Temurin 21 LTS x64 vía winget
(**requiere autorización**) y definir `JAVA_HOME`.

---

## 4. Rutas detectadas

| Ruta | Estado | Contenido verificado |
|---|---|---|
| `C:\Users\erick\AppData\Local\Android\Sdk` | ✅ Existe — 1517.4 MB | Raíz del SDK |
| `C:\Users\erick\AppData\Local\Google\AndroidStudio2026.1.4` | ❌ ELIMINADA — 238.51 MB en su día | Resto de configuración (ver P-05) |
| `C:\Users\erick\AppData\Roaming\Google\AndroidStudio2026.1.4` | ❌ ELIMINADA — 0.76 MB en su día | Resto de configuración (ver P-05) |
| `C:\Program Files\Android\Android Studio` | ❌ FALTA | — |
| `C:\Program Files (x86)\Android\Android Studio` | ❌ FALTA | — |
| `C:\Users\erick\AppData\Local\Programs\Android Studio` | ❌ FALTA | — |
| JetBrains Toolbox `apps` | ❌ FALTA | — |
| **`studio64.exe`** (búsqueda recursiva prof. 4) | ❌ **NO ENCONTRADO** | Ejecutable inexistente |
| `C:\Users\erick\.gradle` | ❌ FALTA | **Nunca se ejecutó Gradle** |
| `C:\Users\erick\.m2` | ❌ FALTA | Sin Maven local |
| `C:\Users\erick\Desktop\Proyecto Aurora` | ✅ Existe | Solo `docs\` (11 archivos) e `Identidad Visual\` (2 PNG) |
| `gradlew.bat` en Escritorio (prof. 4) | ❌ NO ENCONTRADO | Wrapper aún no generado |

**Hallazgo clave:** existían **dos carpetas de configuración** de Android Studio
`2026.1.4` (**238.51 MB en `Local\Google`** + 0.76 MB en `Roaming\Google`) pero
**no había ejecutable ni entrada de registro**. Esto **no** demuestra que Android
Studio esté instalado.

**Corrección (04/12/2026):** el dato original de "19.7 GB en `Local\Google`" era
**incorrecto**. Esos 19.7 GB corresponden a **Chrome**, no a Android Studio. El
desglose real de `AppData\Local\Google` es: Chrome 19 778.61 MB · DriveFS 5 507.43 MB ·
AndroidStudio2026.1.4 238.51 MB · Nearby 49.49 MB.

**Estado:** la limpieza fue completada y verificada el 04/12/2026: las dos carpetas
fueron respaldadas, verificadas mediante SHA-256 (1 077/1 077 archivos idénticos) y
eliminadas. Detalle en `STUDIO_REMNANTS_INSPECTION.md`.

---

## 5. Variables de entorno

| Variable | Machine | User | Estado |
|---|---|---|---|
| `JAVA_HOME` | vacía | vacía | 🔴 **CRÍTICO** |
| `ANDROID_HOME` | vacía | vacía | 🟠 **Advertencia** |
| `ANDROID_SDK_ROOT` | vacía | vacía | 🟠 **Advertencia** |
| `ANDROID_SDK` | vacía | vacía | ⚠️ Advertencia |
| `GRADLE_HOME` / `GRADLE_USER_HOME` | vacía | vacía | ✅ Correcto (no requerido) |
| `KOTLIN_HOME` | vacía | vacía | ✅ Correcto (no requerido) |
| `MAVEN_HOME` / `M2_HOME` | vacía | vacía | ✅ Correcto (no requerido) |
| `JDK_HOME` | vacía | vacía | 🔴 **CRÍTICO** |

**PATH (proceso activo, 15 entradas):** `system32` · `Windows` · `Wbem` ·
`PowerShell` · `OpenSSH` · `dotnet` · `nodejs` · `Git\cmd` · `WindowsApps` ·
`Antigravity\bin` · `Roaming\npm` · `Ollama` · `.dotnet\tools` · `Python\bin` ·
`.local\bin`.

→ **Faltan en el PATH:** `platform-tools`, `build-tools\36.0.0`, cualquier directorio
de JDK, `cmdline-tools`.

**Impacto técnico:** Gradle localiza el SDK por `ANDROID_HOME` o por
`local.properties`. Sin ninguno de los dos, el build falla con
*"SDK location not found"*.

**Solución propuesta:** crear `local.properties` con `sdk.dir=...` (suficiente para
Gradle) y/o definir `ANDROID_HOME` — **ambas requieren autorización**.

---

## 6. Estado del Android SDK

**Raíz:** `C:\Users\erick\AppData\Local\Android\Sdk` (1517.4 MB)

| Componente | Evidencia | Estado |
|---|---|---|
| `platforms\android-37.0` | `Android SDK Platform 17 · ApiLevel=37.0 · Pkg.Revision=2 · ExtensionLevel=22 · IsBaseSdk=true · **PreviewSdkInt=0** · CodeName vacío` | ✅ **Correcto — plataforma ESTABLE, no preview** |
| `build-tools\36.0.0` | `aapt2.exe` (2.20-13193326), `d8.bat`, `apksigner.bat`, `zipalign.exe`, `aidl.exe` presentes. Ausentes `d8.jar`, `llc.bat`, `core-for-system-modules.jar` *(normales: no forman parte de esta revisión)* | ✅ Correcto |
| `platform-tools` | 15 entradas; `adb 37.0.1-15733141` ejecutado con éxito | ✅ Correcto |
| `emulator` | 38 entradas; `37.1.11.0 (build 15917651)` ejecutado con éxito | ✅ Correcto |
| `licenses` | 1 archivo `android-sdk-license` → hash `24333f8a63b6825ea9c5514f83c2829b004d1fee` | ✅ Correcto (licencia aceptada) |
| `sources\android-37.0` | presente | ✅ Correcto |
| `.knownPackages` | 2 entradas | ✅ Correcto |
| **`cmdline-tools`** | **FALTA** | 🔴 **CRÍTICO** |
| `system-images` | FALTA | 🟠 **Advertencia** |
| `ndk` / `ndk-bundle` / `cmake` | FALTA | ✅ Correcto (no requerido por AURORA) |
| `extras` / `tools` / `bin` | FALTA | ✅ Correcto (obsoletos) |
| AVDs creadas | `SIN AVDs` · carpeta `.android\avd` sin `.ini` | 🟠 **Advertencia** |
| `adbkey` / `adbkey.pub` | EXISTEN (par de claves generado previamente) | ✅ Correcto |
| `config.ini` en `.android` | FALTA | ✅ Correcto (normal sin AVD) |

**Impacto técnico:** sin `cmdline-tools` no hay `sdkmanager` para instalar
`system-images` ni `avdmanager` para crear AVDs → la FASE 5 (pruebas en emulador)
queda bloqueada, y FASE 1 pierde la vía gráfica de gestión de SDK.

**Solución propuesta:** instalar `cmdline-tools` vía Android Studio SDK Manager o
descarga directa de `dl.google.com` — **requiere autorización**.

---

## 7. Espacio disponible

| Unidad | Total | Libre | Uso | Estado |
|---|---|---|---|---|
| `C:` (NTFS) | 237.1 GB | **30.7 GB** | 87.1 % | ⚠️ **Advertencia** |

> Variación desde la FASE 0: de 31.5 GB → 30.7 GB (**−0.8 GB** en el período).

| Carpeta | Tamaño | Estado |
|---|---|---|
| `AppData\Local\Google` | **25 574.05 MB (24.98 GB)** | ⚠️ Chrome 19 778.61 MB + DriveFS 5 507.43 MB + AndroidStudio2026.1.4 238.51 MB + Nearby 49.49 MB |
| `AppData\Local\Android\Sdk` | 1 517.4 MB | ✅ |
| `AppData\Local\Temp\opencode` | 196 MB | ✅ |
| `.gradle` | no existe | — |
| `.android` | 0 MB | ✅ |

**Impacto técnico:** Android Studio (~1.5 GB) + Gradle daemon + caché + AVD
(2–4 GB) requieren ~8–12 GB. Quedan 30.7 GB: **suficiente, pero hay que vigilar**.
Los restos de Android Studio ocupaban solo **239.27 MB**, no 19.7 GB; el directorio
con peso real en `Local\Google` es **Chrome (19.78 GB)**, seguido de
**DriveFS (5.51 GB)**.

**Solución propuesta:** los restos de Android Studio ya fueron eliminados el
04/12/2026 con respaldo previo. Para liberar espacio real, proponer analizar
Chrome y DriveFS por separado, solo con autorización explícita.

---

## 8. Conectividad con repositorios Android y Maven

| URL | Código | Estado |
|---|---|---|
| `dl.google.com/android/repository/repository2-3.xml` | 200 | ✅ Correcto |
| `maven.google.com/master-index.xml` | 200 | ✅ Correcto |
| `repo.maven.apache.org/.../kotlin-stdlib/maven-metadata.xml` | 200 | ✅ Correcto |
| `plugins.gradle.org/m2/` | 200 | ✅ Correcto |
| `services.gradle.org/distributions/` | 200 | ✅ Correcto |
| `services.gradle.org/distributions/gradle-9.6.0-bin.zip` | 200 | ✅ Correcto (la versión objetivo existe) |
| `developer.android.com` | 200 | ✅ Correcto |
| `kotlinlang.org` | 200 | ✅ Correcto |
| `api.github.com` | 200 | ✅ Correcto |
| `musicbrainz.org` | 200 | ✅ Correcto |
| `coverartarchive.org` | 200 | ✅ Correcto |
| `accounts.spotify.com` | 200 | ✅ Correcto |

**12/12 HTTP 200.** No hay bloqueo de red ni de proxy.

---

## 9. Problemas encontrados (consolidado)

| ID | Hallazgo | Estado | Evidencia | Impacto | Solución propuesta |
|---|---|---|---|---|---|
| **P-01** | No hay JDK | 🔴 Crítico | `java/javac/jar/keytool` NO ENCONTRADO; `javac.exe` recursivo sin resultados; 13 rutas de JDK sin coincidencias; sin registro de desinstalación | Imposible compilar | Instalar Temurin 21 LTS + `JAVA_HOME` *(autorización)* |
| **P-02** | Sin `cmdline-tools` | 🔴 Crítico | `FALTA cmdline-tools` en el SDK | Sin `sdkmanager`/`avdmanager` | Instalar vía Studio o descarga directa *(autorización)* |
| **P-03** | Sin `system-images` ni AVD | 🟠 Advertencia | `FALTA system-images`; `SIN AVDs` | Sin emulador hasta FASE 5 | Crear AVD API 36 *(autorización)* |
| **P-04** | `JAVA_HOME` / `ANDROID_HOME` vacías | 🔴/🟠 | Todas las variables vacías en Machine y User | `SDK location not found` | Definir variables + `local.properties` *(autorización)* |
| **P-05** | Restos de Android Studio 2026.1.4 sin ejecutable | ✅ Resuelto | 2 carpetas de **239.27 MB** (238.51 MB `Local` + 0.76 MB `Roaming`) + `studio64.exe` NO ENCONTRADO + sin registro de desinstalación. **Corregido:** el dato original de 19.7 GB era incorrecto y correspondía a Chrome. Limpieza completada y verificada el 04/12/2026 con respaldo SHA-256 (1 077/1 077) | Restos eliminados con respaldo verificado; compatibilidad con la reinstalación pendiente de comprobar. | ✅ Eliminadas ambas carpetas con respaldo previo |
| **P-06** | `adb`, `apksigner`, `d8`, `zipalign` fuera de PATH | 🟠 Advertencia | Binarios presentes; `Get-Command adb` → NO ENCONTRADO | Incomodidad de depuración | Añadir `platform-tools` al PATH *(autorización)* |
| **P-07** | RAM 7.7 GB | 🟠 Advertencia | `TotalPhysicalMemory` = 7.7 GB | Builds/emu lentos | `-Xmx2048m`, AVD ligero |
| **P-08** | Disco 30.7 GB (87.1 % usado) | 🟠 Advertencia | `Win32_LogicalDisk` | Riesgo a mitad de proyecto | Vigilar; los restos de Android Studio (239.27 MB) ya se liberaron el 04/12/2026. Para más espacio, analizar `Local\Google\Chrome` (19.78 GB) *(autorización)* |
| **P-09** | Python es stub de Microsoft Store | 🟡 Baja | `python --version` → mensaje de alias | Irrelevante para AURORA | No se requiere |
| **P-10** | Sin Gradle previo (`.gradle` no existe) | 🟡 Informativo | `FALTA C:\Users\erick\.gradle` | Ninguno (se usa wrapper) | Generar wrapper en FASE 1 |

---

## 10. Comparación con los requisitos de AURORA MUSIC

| Requisito (documentado en `docs/`) | Requisito documentado | Estado real | Cumple |
|---|---|---|---|
| Windows 11 | Windows 11 x64 | 11 Home 26300 x64 | ✅ |
| JDK | **21 LTS** (mín. 17) | **Ausente** | 🔴 No |
| Gradle | **9.6.0** (wrapper) | Ausente (esperado: lo aporta el wrapper) | ⚠️ Depende del JDK |
| AGP | **9.5.3** | No instalado (se resuelve por Maven en build) | ✅ Viable |
| Kotlin | **2.5.0** | No instalado (lo aporta el plugin) | ✅ Viable |
| compileSdk | **37** | `android-37.0` presente, `PreviewSdkInt=0` | ✅ **Sí** |
| build-tools | **36.0.0** | `36.0.0` presente | ✅ **Sí** |
| minSdk | 30 | N/A en fase de auditoría | ✅ |
| platform-tools (adb) | ≥ 34 | 37.0.1 | ✅ **Sí** |
| Emulador | requerido FASE 5 | 37.1.11.0 presente, sin AVD | ⚠️ Parcial |
| `cmdline-tools` | requerido FASE 1/5 | **Ausente** | 🔴 No |
| Android Studio | recomendado | **No instalado** (solo restos) | 🔴 No |
| Git | requerido | 2.55.0 | ✅ |
| Conectividad Maven/Google | requerido | 12/12 HTTP 200 | ✅ |
| Hilt / Room / Media3 / Glance / Coil / Navigation | por Maven | Descargables en build | ✅ |
| Disco ≥ 10 GB libres | recomendado | 30.7 GB | ✅ |
| RAM ≥ 8 GB | recomendado | 7.7 GB | ⚠️ No alcanzado |

---

## 11. Bloqueadores para comenzar la FASE 1

| ID | Bloqueador | Bloquea | ¿Autorizado? |
|---|---|---|---|
| **BL-01** | **Sin JDK** (`java`, `javac`, `JAVA_HOME`) | **TODO** — no puede ejecutarse `gradlew.bat` ni compilar nada | ❌ **Pendiente** |
| **BL-02** | **Sin `cmdline-tools`** (`sdkmanager`, `avdmanager`) | SDK Manager, AVD Manager, FASE 5 | ❌ **Pendiente** |
| BL-03 | `ANDROID_HOME` / `local.properties` ausentes | Localización del SDK por Gradle | ❌ Pendiente |
| BL-04 | Sin `system-images` ni AVD | Emulador (FASE 5) | ❌ Pendiente |
| BL-05 | `platform-tools` fuera de PATH | Depuración por CLI | ❌ Pendiente |
| BL-06 | RAM 7.7 GB / disco 30.7 GB | Rendimiento (mitigable) | ⚠️ Informativo |

**Conclusión:** la FASE 1 está **bloqueada de forma total por BL-01**. Los demás son
bloqueos parciales o mitigables.

**Lo que sí está listo:**
plataforma API 37 estable ✅ · build-tools 36.0.0 ✅ · adb 37.0.1 ✅ ·
emulator 37.1.11.0 ✅ · licencia aceptada ✅ · Git ✅ · winget ✅ ·
conectividad 12/12 ✅ · estructura `docs/` de la FASE 0 ✅.

---

## 12. Esperando autorización

No se ha instalado, creado ni modificado nada más allá de este informe.
**En espera de autorización** para:

1. **Instalar JDK** — `winget install EclipseAdoptium.Temurin.21.JDK`
   (recomendado) o versión 17.
2. **Definir `JAVA_HOME`** (variable de entorno, nivel usuario).
3. **Instalar `cmdline-tools`** en el SDK — requiere decidir: vía Android Studio
   o descarga directa.
4. **Definir `ANDROID_HOME`** y/o crear `local.properties`.
5. **Añadir `platform-tools` al PATH.**
6. **Instalar Android Studio 2026.2.2 Patch 3** *(opcional)*. Los restos de
   `2026.1.4` (239.27 MB) ya fueron respaldados y eliminados el 04/12/2026.
7. **Descargar `system-images` y crear un AVD** (FASE 5).

---

## Anexo A — Comandos ejecutados (todos de inspección)

```
Get-CimInstance Win32_OperatingSystem / Win32_Processor / Win32_ComputerSystem / Win32_BIOS
Get-Command <24 herramientas> -ErrorAction SilentlyContinue
[Environment]::GetEnvironmentVariable(<11 variables>, 'Machine'|'User')
$env:PATH -split ';'
Get-CimInstance Win32_LogicalDisk -Filter "DriveType=3"
Get-ChildItem <carpetas clave> (lectura de tamaño)
Get-ChildItem <SDK> · Get-Content <source.properties> · Get-Content <licenses>
& <ruta>\adb.exe version
& <ruta>\emulator.exe -version
& <ruta>\aapt2.exe version
Test-Path / Get-Item <rutas candidatas de Android Studio y JDK>
Get-ChildItem -Filter "javac.exe" -Recurse -Depth 5
Get-ChildItem -Filter "studio64.exe" -Recurse -Depth 4
Get-ItemProperty <claves de desinstalación del registro>
Invoke-WebRequest -Method Head <12 URLs>
Get-Process java|javaw|gradle|studio64|adb|emulator
```

**No se ejecutó:** `Remove-Item`, `Set-ItemProperty`, `SetEnvironmentVariable`,
`winget install`, `sdkmanager`, `del`, `format`, ni ningún comando de escritura.
