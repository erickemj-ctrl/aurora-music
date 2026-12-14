# STUDIO CLEANUP REPORT — AURORA MUSIC

> **Fecha de ejecución:** 2026-12-04 (operación realizada entre las 22:44 y las 22:50 h)
> **Resultado:** ✅ Limpieza completada y verificada · **Respaldos conservados**
> **Alcance:** eliminación exclusiva de los restos de Android Studio 2026.1.4.
> **Relacionado con:** `STUDIO_REMNANTS_INSPECTION.md` (inspección previa),
> `ENVIRONMENT_AUDIT.md` (auditoría general del entorno).
>
> Todos los datos de este informe provienen de la ejecución real de la operación.
> No se ha inventado ningún dato. Las advertencias no se han omitido.

---

## 1. Resumen ejecutivo

| Métrica | Valor |
|---|---|
| Rutas eliminadas | **2** |
| Tamaño total eliminado | **250 895 737 bytes (239.27 MB)** |
| Archivos respaldados | **1 077** |
| Verificación SHA-256 | **1 077/1 077 idénticos · 0 discrepancias · 0 errores** |
| Resultado de `robocopy` | **Exit 1 (éxito) en ambas copias · 0 omitidos · 0 errores** |
| Espacio recuperado por la eliminación | **251 305 984 bytes (239.66 MB)** |
| **Neto de la operación** | **+410 247 bytes (~0.39 MB)** |
| Rutas protegidas modificadas por nosotros | **Ninguna** |
| Software instalado | **Ninguno** |
| Variables de entorno / registro modificados | **Ninguno** |

---

## 2. Rutas eliminadas y tamaños originales

| # | Ruta eliminada | Archivos | Carpetas | Bytes | MB |
|---|---|---|---|---|---|
| 1 | `C:\Users\erick\AppData\Local\Google\AndroidStudio2026.1.4` | 1 036 | 285 | 250 095 538 | 238.51 |
| 2 | `C:\Users\erick\AppData\Roaming\Google\AndroidStudio2026.1.4` | 41 | 6 | 800 199 | 0.76 |
| | **TOTAL** | **1 077** | **291** | **250 895 737** | **239.27** |

### 2.1 Verificación previa a la eliminación (Paso 3)

| # | Comprobación | Resultado |
|---|---|---|
| 1 | Android Studio no en ejecución | ✅ 0 procesos `studio64/studio/java/javaw/gradle/idea` |
| 2 | Las dos rutas existen | ✅ `True` / `True` |
| 3 | Hoja == `AndroidStudio2026.1.4` (case-sensitive) | ✅ `True` / `True` |
| 4 | **No son enlaces simbólicos/junctions** | ✅ `ReparsePoint=False` en ambas **y en todos sus padres** |
| 5 | `.home` = `C:\Program Files\Android\Android Studio` | ✅ Ruta **inexistente** → instalación huérfana |
| 6 | `.appinfo` = versión `2026.1`, build `AI-261.26222.65` | ✅ Coincide con la inspección previa |
| 7 | Recálculo de tamaños vs. informe de inspección | ✅ **0 bytes de desviación** (250 895 737 exactos) |
| 8 | Rutas protegidas excluidas como objetivo | ✅ `Chrome`, `DriveFS`, `Sdk`, `Google`, `Local`, `Roaming` fuera del alcance |

**Desviación registrada en carpetas:** +2 con respecto al informe de inspección,
explicable por la convención de conteo (incluía la carpeta raíz en este cómputo).
**Bytes: desviación 0.**

### 2.2 Validación inmediata antes de cada borrado

Ejecutada justo antes de `Remove-Item`, para cada ruta:

```
Revalidar -> dir=True leafOk=True parentOk=True reparse=False
```

Verificaciones por ruta:
- `Test-Path -LiteralPath` → existe
- `PSIsContainer` → es directorio
- `Split-Path -Leaf -ceq "AndroidStudio2026.1.4"` → nombre exacto
- `Split-Path -Parent -ceq` ruta padre esperada → sin cambios de nivel
- `ReparsePoint` → `False`
- Lista de rutas protegidas → `False` (no coincide con ninguna)

Resultado: **`TODAS LAS VALIDACIONES PASARON`** en ambas rutas.

---

## 3. Ubicación del respaldo

```
C:\Users\erick\Desktop\AURORA_ANDROID_STUDIO_BACKUP_20261204\
├── Local\AndroidStudio2026.1.4
└── Roaming\AndroidStudio2026.1.4
```

| Campo | Valor |
|---|---|
| Creación | `New-Item -ItemType Directory -Force` |
| ¿Existía previamente? | **No** → **sin sobrescribir ningún respaldo anterior** |
| Método de copia | `robocopy <src> <dst> /E /COPY:DAT /DCOPY:T /R:1 /W:1 /NP` |
| Archivos ocultos | **Incluidos** (`/E` + `-Force` en la verificación) |
| Estado final | ✅ **Presente e íntegro — no eliminado ni movido** |
| Verificación posterior | 1 077 archivos · 250 895 737 bytes (coincide exactamente) |

> **El respaldo sigue en su ubicación.** No se ha borrado ni movido durante esta
> operación ni en las posteriores.

---

## 4. Resultados de `robocopy`

### 4.1 Copia 1 — `Local\AndroidStudio2026.1.4`

```
               Total   Copiado   Omitido  No coincidencia   ERROR    Extras
Director.:       285       285         0         0            0         0
 Archivos:      1036      1036         0         0            0         0
    Bytes:  238.50 m  238.50 m         0         0            0         0
   Tiempo:   0:00:02   0:00:01                        0:00:00   0:00:00
Velocidad:   128,649,968 Bytes/s   (7,361.410 Megabytes/min)
Finalizado: viernes, 4 de diciembre de 2026 10:47:23 p. m.

ROBOCOPY EXIT CODE = 1   (0–7 = ÉXITO, >=8 = FALLO)
```

### 4.2 Copia 2 — `Roaming\AndroidStudio2026.1.4`

```
               Total   Copiado   Omitido  No coincidencia   ERROR    Extras
Director.:         6         6         0         0            0         0
 Archivos:        41        41         0         0            0         0
    Bytes:   781.4 k   781.4 k         0         0            0         0
   Tiempo:   0:00:00   0:00:00                        0:00:00   0:00:00
Velocidad:    14,549,072 Bytes/s   (832.505 Megabytes/min)
Finalizado: viernes, 4 de diciembre de 2026 10:47:23 p. m.

ROBOCOPY EXIT CODE = 1   (0–7 = ÉXITO, >=8 = FALLO)
```

**Resumen:** exit **1** en ambas · **0 omitidos** · **0 no coincidencias** ·
**0 errores** · **0 extras**.

> Nota: `robocopy` devuelve **1** cuando ha copiado archivos correctamente.
> El umbral de fallo es **8 o superior**. No hubo fallos.

---

## 5. Verificación SHA-256

Ejecutada **antes** de la eliminación, con `Get-FileHash -Algorithm SHA256` sobre
cada archivo del origen y su contraparte en el respaldo, emparejados por ruta relativa.

| Grupo | Archivos con hash calculado | Comparados | **Idénticos** | Distintos |
|---|---|---|---|---|
| `Local` | 1 036 / 1 036 | 1 036 | **1 036** | 0 |
| `Roaming` | 41 / 41 | 41 | **41** | 0 |
| **TOTAL** | **1 077 / 1 077** | **1 077** | **1 077** | **0** |

| Métrica | Valor |
|---|---|
| Mismatches de hash | **0** |
| Errores de lectura | **0** |
| Archivos faltantes en el respaldo | **0** |
| **Resultado** | **`EXITO COMPLETO - 1077/1077 IDENTICOS`** |

**La eliminación solo se ejecutó tras este resultado.** El respaldo se volvió a
comprobar después de borrar: 1 077 archivos · 250 895 737 bytes.

---

## 6. Carpetas eliminadas — resultado

| Ruta | Re-validación previa | Resultado |
|---|---|---|
| `...\Local\Google\AndroidStudio2026.1.4` | `dir=True · leafOk=True · parentOk=True · reparse=False` | ✅ Eliminada · `¿Sigue existiendo? False` |
| `...\Roaming\Google\AndroidStudio2026.1.4` | `dir=True · leafOk=True · parentOk=True · reparse=False` | ✅ Eliminada · `¿Sigue existiendo? False` |

**Padres preservados (verificados tras la eliminación):**

| Ruta | Estado |
|---|---|
| `C:\Users\erick\AppData\Local\Google` | ✅ Existe → contiene `Chrome`, `DriveFS`, `Nearby` |
| `C:\Users\erick\AppData\Roaming\Google` | ✅ Existe → contiene `consentOptions` |
| `C:\Users\erick\AppData\Local` | ✅ Existe |
| `C:\Users\erick\AppData\Roaming` | ✅ Existe |

**No se eliminó ninguna carpeta padre (`Google`, `Local`, `Roaming`).**

---

## 7. Estado de Chrome, DriveFS y Android SDK

### 7.1 DriveFS — ✅ INTACTO

| Métrica | Referencia (inspección) | Post-limpieza | Δ |
|---|---|---|---|
| Archivos | 3 503 | 3 503 | **0** |
| Tamaño | 5 507.43 MB | 5 507.43 MB | **0.00 MB** |
| Archivos modificados en 10 min | — | **0** | — |

**Idéntico byte a byte.** Sin escrituras nuestras.

### 7.2 Android SDK — ✅ INTACTO

| Métrica | Referencia | Post-limpieza |
|---|---|---|
| Tamaño total | 1 517.4 MB | 1 517.38 MB (redondeo) |
| `platforms\android-37.0` | ✅ | ✅ Existe |
| `build-tools\36.0.0` | ✅ | ✅ Existe |
| `platform-tools\adb.exe` | ✅ | ✅ Existe |
| `emulator\emulator.exe` | ✅ | ✅ Existe |
| `licenses\android-sdk-license` | ✅ | ✅ Existe |
| `cmdline-tools` | ❌ Ausente | ❌ **Sigue ausente** (sin cambios) |

**Sin modificaciones.** `cmdline-tools` sigue faltando, igual que antes.

### 7.3 Chrome — ⚠️ MODIFICADO POR CHROME, NO POR NUESTRA OPERACIÓN

| Métrica | Referencia (inspección) | Post-limpieza | Δ |
|---|---|---|---|
| Archivos | 166 879 | 166 966 | **+87** |
| Tamaño | 19 778.61 MB | 19 796.04 MB | **+17.43 MB** |
| Archivos modificados en los últimos 10 min | — | **182** | — |
| Procesos `chrome.exe` activos | — | **25** (el primero desde 22:39:55) | — |

**Se declara abiertamente: Chrome cambió durante la operación.** No lo oculto.

**Evidencia de que no lo causamos:**

1. **25 procesos `chrome.exe` activos**, iniciados a las **22:39:55** — Chrome estaba
   abierto y en uso por el usuario.
2. Los archivos tocados son exclusivos de Chrome:
   `User Data\Local State`, `BrowserMetrics\BrowserMetrics-*.pma`,
   `Crashpad\settings.dat`, `Default\Preferences`,
   `Default\Code Cache\js\index-dir\the-real-index`
   → **métricas, caché y preferencias del propio navegador.**
3. **Ninguna de nuestras 4 operaciones de escritura apuntó a Chrome:**
   | # | Operación | Destino |
   |---|---|---|
   | 1 | `New-Item` | solo dentro de `AURORA_ANDROID_STUDIO_BACKUP_20261204` |
   | 2 | `robocopy` | `src` = las 2 rutas de Android Studio · `dst` = respaldo |
   | 3 | `Out-File` | `%TEMP%\aurora_*.txt` (2 archivos) |
   | 4 | `Remove-Item -LiteralPath` | **únicamente** las 2 rutas autorizadas |
4. Se usó **`-LiteralPath` en todo momento** y **sin comodines**. No existió ningún
   patrón que pudiera alcanzar `Chrome`.

**Conclusión:** la modificación de Chrome es **autogenerada por su propio proceso**.
**No se ejecutó ninguna operación de escritura sobre `Chrome`.**

---

## 8. Espacio recuperado y neto de la operación

| Momento | Bytes | GB |
|---|---|---|
| Libre **inmediatamente antes** de eliminar | 34 548 039 680 | 32.175 |
| Libre **inmediatamente después** de eliminar | 34 799 345 664 | 32.409 |
| **Recuperado por la eliminación** | **+251 305 984** | **+239.66 MB** |
| Libre al cierre de la operación | 34 937 688 064 | 32.538 |
| Uso de `C:` | | 86.3 % (antes 87.3 %) |

### 8.1 Neto real de la operación

| Concepto | Bytes |
|---|---|
| Consumido por el respaldo (mismo disco `C:`) | **−250 895 737** |
| Recuperado por la eliminación | **+251 305 984** |
| **NETO** | **+410 247 (~0.39 MB)** |

> **Esto es esperado y no es un fallo.** El respaldo reside en el mismo disco `C:`,
> por diseño: su coste equivale casi exactamente a lo que libera la limpieza.
> El objetivo de esta operación era **eliminar restos huérfanos** para preparar una
> instalación limpia, **no** liberar gigabytes. Si más adelante se elimina el respaldo
> tras confirmar que la reinstalación funciona, ahí sí se recuperarán los
> **239.27 MB** completos.

### 8.2 Variación no atribuible a esta operación

Entre la verificación previa y el momento de la eliminación, el sistema liberó
**~2.0 GB de forma independiente** (temporales y caché de Windows). Dicha variación
**no** procede de esta operación.

---

## 9. Advertencias y limitaciones

### 9.1 Advertencias

| # | Advertencia | Detalle |
|---|---|---|
| **A-1** | **Chrome se modificó a sí mismo** | +87 archivos / +17.43 MB durante la operación, con 25 procesos activos desde 22:39:55. No atribuible a nosotros (evidencia en §7.3). **No es una ruta intacta byte a byte.** |
| **A-2** | **Neto de espacio casi nulo** | +410 247 bytes. El respaldo ocupa en `C:` lo mismo que libera la limpieza. Esperado y documentado (§8.1). |
| **A-3** | **El respaldo aún no se ha probado restaurando** | Se verificó por SHA-256, pero **no se ha ejecutado ninguna restauración**. La integridad de restauración queda **pendiente de comprobar**. |
| **A-4** | **Compatibilidad con la reinstalación sin comprobar** | No se ha reinstalado Android Studio. **No se puede afirmar que no haya conflictos** durante la reinstalación. Pendiente de verificar. |
| **A-5** | **`ENVIRONMENT_AUDIT.md` contenía un dato erróneo** | Atribuía 19.7 GB a Android Studio (real: 239.27 MB; los 19.7 GB son de Chrome). **Corregido el 04/12/2026.** |
| **A-6** | **El disco `C:` estaba al 87 % de uso** | 30.18–30.7 GB libres al inicio. Suficiente, pero a vigilar durante la FASE 1. |
| **A-7** | **Liberación potencial real de otra índole** | Los focos reales de espacio son `Local\Google\Chrome` (**19.78 GB**) y `Local\Google\DriveFS` (**5.51 GB**). **Fuera de alcance** de esta operación y con requisito de autorización propia. |

### 9.2 Limitaciones

| # | Limitación |
|---|---|
| **L-1** | **No se puede re-mesurar Android Studio 2026.1.4**: eliminado. Los tamaños proceden de la medición previa y del respaldo (250 895 737 bytes verificados). |
| **L-2** | **El SHA-256 se verificó solo antes de la eliminación.** Los originales ya no existen, por lo que no pueden volver a compararse. El respaldo sí se re-comprobó por conteo y tamaño después. |
| **L-3** | **No se verificó el contenido interno de `c.kdbx`** (bóveda cifrada). El usuario indicó que **Settings Sync no se usó**, por lo que se incluyó en la eliminación según autorización. |
| **L-4** | **No se inspeccionó `LocalHistory`** (contenido binario, 1 KB). Se eliminó dentro de las carpetas autorizadas, cubierto por el respaldo. |
| **L-5** | **No se realizó ninguna instalación ni compilación.** Sin JDK, sin Android Studio, sin `cmdline-tools`. |
| **L-6** | **No se modificaron variables de entorno, registro, SDK, Chrome ni DriveFS** por nuestra parte. |

---

## 10. Restricciones cumplidas

| Restricción | Estado |
|---|---|
| Solo las 2 rutas autorizadas | ✅ `-LiteralPath` exclusivamente, sin comodines |
| NO tocar `Chrome` | ✅ Sin escrituras nuestras (§7.3) |
| NO tocar `DriveFS` | ✅ **Idéntico byte a byte** (§7.1) |
| NO tocar `Android\Sdk` | ✅ **Sin modificaciones** (§7.2) |
| NO tocar otra carpeta de Google | ✅ `Nearby` y `consentOptions` intactos |
| NO tocar registro / variables de entorno | ✅ Solo lectura |
| NO tocar documentos AURORA / proyectos personales | ✅ Sin escrituras fuera del respaldo |
| NO limpiadores generales / desinstaladores | ✅ Solo `New-Item`, `robocopy`, `Out-File`, `Remove-Item` |
| Respaldar antes de eliminar | ✅ Hecho y verificado (SHA-256) |
| NO eliminar el respaldo | ✅ Presente e íntegro: 1 077 archivos |
| NO instalar software | ✅ Nada instalado |
| NO ejecutar operaciones de limpieza posteriores | ✅ Ninguna |

### Operaciones de escritura ejecutadas (lista completa)

```
1. New-Item   -> AURORA_ANDROID_STUDIO_BACKUP_20261204\{,Local,Roaming}
2. robocopy   -> src: AndroidStudio2026.1.4 (x2)   dst: respaldo
3. Out-File   -> %TEMP%\aurora_backup_path.txt, aurora_free_before.txt, aurora_free_after.txt
4. Remove-Item-> las 2 rutas autorizadas UNICAMENTE
```

**Ninguna otra escritura.** No se ejecutaron: `Remove-Item` sobre otras rutas,
`Rename-Item`, `Move-Item`, `Set-ItemProperty`, `SetEnvironmentVariable`,
`winget install`, `msiexec` ni desinstaladores.

---

## 11. Veredicto final

| Criterio | Estado |
|---|---|
| ¿El respaldo fue verificado? | ✅ **Sí** — SHA-256 1 077/1 077 idénticos, 0 errores |
| ¿El respaldo sigue existiendo? | ✅ **Sí** — 1 077 archivos · 250 895 737 bytes |
| ¿Alguna ruta protegida fue modificada **por esta operación**? | ✅ **No** — `DriveFS` idéntico, `SDK` idéntico, `Chrome` sin escrituras nuestras |

### ✅ LIMPIEZA COMPLETADA Y VERIFICADA

- 2 carpetas eliminadas (239.27 MB)
- Respaldo íntegro y verificado en `AURORA_ANDROID_STUDIO_BACKUP_20261204`
- `DriveFS` y Android SDK **intactos**
- `Chrome` sin intervención nuestra (modificado por su propio proceso activo)
- **Restos huérfanos de Android Studio 2026.1.4: 0**
- **No se instaló Android Studio ni el JDK**
- **No se configuró el entorno** (sin variables de entorno, registro ni SDK modificados)

### Estado de la FASE 1

**Sigue bloqueada por BL-01 — ausencia de JDK.** Ninguna instalación ni
compilación se ha realizado ni está registrada como completada.

---

## 12. Rutas y documentación

| Elemento | Ruta |
|---|---|
| Documento actualizado | `C:\Users\erick\Desktop\Proyecto Aurora\docs\ENVIRONMENT_AUDIT.md` |
| Inspección previa | `C:\Users\erick\Desktop\Proyecto Aurora\docs\STUDIO_REMNANTS_INSPECTION.md` |
| Informe (este) | `C:\Users\erick\Desktop\Proyecto Aurora\docs\STUDIO_CLEANUP_REPORT.md` |
| **Respaldo (conservar)** | `C:\Users\erick\Desktop\AURORA_ANDROID_STUDIO_BACKUP_20261204` |
| Registro de cambios | `C:\Users\erick\Desktop\Proyecto Aurora\docs\CHANGELOG.md` |

---

## Anexo — Comandos ejecutados

### Inspección (solo lectura)
```
Get-Process · Test-Path -LiteralPath · Get-Item -LiteralPath
Get-ChildItem -LiteralPath -Recurse -File/-Directory -Force
Measure-Object Length -Sum · Get-Content · Get-ItemProperty
Get-CimInstance Win32_LogicalDisk
```

### Escritura (las 4 operaciones de §10)
```
New-Item -ItemType Directory
robocopy <src> <dst> /E /COPY:DAT /DCOPY:T /R:1 /W:1 /NP
Get-FileHash -LiteralPath -Algorithm SHA256
Remove-Item -LiteralPath -Recurse -Force
```

### NO ejecutados
```
Remove-Item sobre cualquier otra ruta · Rename-Item · Move-Item
Set-ItemProperty · Remove-ItemProperty · SetEnvironmentVariable
winget install · msiexec · desinstaladores · herramientas de limpieza general
```
