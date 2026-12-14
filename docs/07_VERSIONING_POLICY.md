# Política de versiones de AURORA MUSIC

Estado: **Diseñado**. Aplicar desde la primera beta pública.

---

## 1. Formato

```
X.Y.Z-beta.N
```

- `X` — versión mayor (cambios incompatibles)
- `Y` — versión menor (funcionalidad nueva)
- `Z` — parche (correcciones)
- `beta.N` — número correlativo de la beta dentro de esa versión

Ejemplos válidos (secuencia, **no son versiones publicadas hoy**):

```
0.1.0-beta.1
0.1.0-beta.2
0.1.0-beta.3
0.2.0-beta.1
1.0.0-beta.1
```

Reglas:
- La app arranca en `0.x` hasta que se declare estable.
- `N` **nunca** se reinicia dentro de una misma `X.Y.Z`.
- No se saltan números ni se reutilizan versiones retiradas.
- Si un release se retira, se marca como *withdrawn* en las notas; no se borra.

## 2. Etiqueta Git (tag)

- Formato: `v` + versión → `v0.1.0-beta.1`
- La etiqueta apunta al commit exacto del que se compiló el APK.
- Se crea **antes o junto con** el release.
- Nunca se mueve una etiqueta ya publicada (`-f` prohibido).

```powershell
git tag -a "v0.1.0-beta.1" -m "AURORA MUSIC 0.1.0-beta.1"
git push origin "v0.1.0-beta.1"
```

## 3. Número de compilación (build)

| Dato | Dónde vive | Regla |
|---|---|---|
| `versionName` | `build.gradle(.kts)` del repo privado | = versión sin `v` → `0.1.0-beta.1` |
| `versionCode` | `build.gradle(.kts)` del repo privado | Entero **creciente e irrepetible**: 1, 2, 3… |
| Compilación en el título del release | GitHub Releases | Se muestra como "(compilación N)" |

Nunca se publica un `versionCode` menor o repetido: Android exige incrementarlo para
actualizar sobre una instalación previa.

## 4. Correspondencia entre artefactos

| Artefacto | Debe coincidir con |
|---|---|
| Nombre del APK `aurora-music-0.1.0-beta.1.apk` | `versionName` |
| Etiqueta Git `v0.1.0-beta.1` | `versionName` |
| Título del Release | `versionName` + build |
| Entrada en `CHANGELOG.md` | `versionName` |
| Entrada en `website/js/releases.js` | `versionName` |
| SHA-256 en notas y en el sitio | Hash real del APK publicado |

## 5. Cambios por tipo (sección del changelog)

| Tipo | Sección | Ejemplo |
|---|---|---|
| Añadido | `### Añadido` | Nueva cola de reproducción |
| Corregido | `### Corregido` | Crásh al rotar la pantalla |
| Cambiado | `### Cambiado` | Nueva paleta de colores |
| Conocido | `### Problemas conocidos` | Falta de controles en Android 14 |
| Seguridad | `### Seguridad` | Corregida fuga de permisos |

> **Regla de contenido:** solo se documentan cambios **reales, verificados** en el APK
> publicado. Nada de funcionalidades imaginadas.

## 6. Estados de una versión

```
preparada → publicada (pre-release) → estable (opcional, 1.0.0) → archivada
                ↘ retirada (marcada en las notas, release en borrador/archivado)
```

## 7. Release vs. Prerelease

- **Beta = prerelease siempre.**
- Solo cuando la versión llegue a `X.Y.Z` sin sufijo beta se publica como release
  estable y se actualiza el "estado" del proyecto en `website/js/config.js`.

## 8. Flujo resumido

1. El equipo de desarrollo fija `versionName` y `versionCode`.
2. Se compila el APK (proceso fuera de este repositorio).
3. Se verifica con `scripts/verify-apk.ps1`.
4. Se crea la etiqueta `vX.Y.Z-beta.N`.
5. Se publica el release **pre-release** con APK + SHA-256 + notas.
6. Se actualiza `CHANGELOG.md` y `website/js/releases.js`.
7. Se avisa a los testers.
