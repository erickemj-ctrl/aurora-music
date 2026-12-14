# Fase 4 — Sistema de distribución beta (GitHub Releases)

Estado: **Diseñado / Configurado** · No se ha publicado ningún release.
Prohibido publicar APK o versiones de prueba como si fueran oficiales.

---

## 1. Flujo completo de una publicación

```
1. Recibir APK compilado  (del equipo de desarrollo, fuera de este repositorio)
        ↓
2. Verificar integridad   → scripts/verify-apk.ps1 (SHA-256 + nombre + versión)
        ↓
3. Registrar versión      → docs/07_VERSIONING_POLICY.md (X.Y.Z-beta.N + build)
        ↓
4. Preparar notas         → templates/RELEASE_NOTES_TEMPLATE.md
        ↓
5. Crear etiqueta Git      → vX.Y.Z-beta.N
        ↓
6. Publicar Release        → adjuntar APK + SHA-256 en las notas
        ↓
7. Actualizar sitio       → website/js/releases.js + CHANGELOG.md
        ↓
8. Mantener historial     → releases anteriores intactos + CHANGELOG.md
```

## 2. Recibir y verificar el APK

```powershell
# 1. Calcular hash
.\scripts\verify-apk.ps1 -ApkPath "C:\ruta\aurora-music-0.1.0-beta.1.apk"

# Salida esperada:
#   Nombre      : aurora-music-0.1.0-beta.1.apk
#   Tamaño      : 24,3 MB
#   SHA-256     : <64 caracteres hex>
#   Verificación: comparar con el hash facilitado por quien compiló
```

Comprobaciones obligatorias antes de publicar:
- [ ] El nombre del archivo sigue `aurora-music-<versión>.apk`.
- [ ] La versión interna de la app (Ajustes → Acerca de / `versionName`) coincide con el tag.
- [ ] El APK se instala y arranca en al menos un dispositivo físico.
- [ ] SHA-256 calculado y guardado en `CHANGELOG.md` y en las notas del release.
- [ ] El archivo **no** contiene datos de prueba, cuentas ni credenciales.

## 3. Publicar el release (cuando exista un APK real autorizado)

### Opción A — Interfaz web

1. Repo → **Releases → Draft a new release**.
2. **Choose a tag**: `v0.1.0-beta.1` (etiqueta nueva).
3. **Release title**: `AURORA MUSIC 0.1.0-beta.1 (compilación 1)`.
4. Marcar **Set as a pre-release** (todas las betas son pre-release).
5. Pegar las notas desde `templates/RELEASE_NOTES_TEMPLATE.md`.
6. **Attach binaries**: subir el APK.
7. **Publish release**.

### Opción B — GitHub CLI

```powershell
gh release create "v0.1.0-beta.1" `
  ".\aurora-music-0.1.0-beta.1.apk" `
  --prerelease `
  --title "AURORA MUSIC 0.1.0-beta.1 (compilación 1)" `
  --notes-file ".\templates\RELEASE_NOTES_FILLED.md"
```

> **Nunca** automatizar esta publicación con Actions hasta que exista un proceso de
> compilación aprobado y reproducible (Fase 7).

## 4. Después de publicar

1. Añadir la entrada en `CHANGELOG.md` (sección `[0.1.0-beta.1]`).
2. Rellenar `website/js/releases.js` con los datos **reales** del release
   (versión, fecha, build, tamaño, SHA-256, requisitos, enlace, notas).
3. Commit + push → GitHub Actions publica el sitio actualizado.
4. Avisar a los testers con `templates/BETA_ANNOUNCEMENT_TEMPLATE.md`
   (Discussions o canal acordado).
5. Comprobar que el enlace de descarga funciona en móvil y escritorio.

## 5. Mantenimiento del historial

- Nunca borrar releases antiguos: son el historial público de versiones.
- Las notas de cada release son inmutables; los errores se corrigen en la siguiente beta.
- `CHANGELOG.md` es la fuente de verdad y debe coincidir con la lista de Releases.
- El sitio lee `website/js/releases.js`; si un dato cambia en GitHub, se replica ahí.

## 6. Estructura de un release

| Campo | Ejemplo real (cuando exista) | Regla |
|---|---|---|
| Etiqueta Git | `v0.1.0-beta.1` | Siempre con prefijo `v`, sin `SNAPSHOT` |
| Título | `AURORA MUSIC 0.1.0-beta.1 (compilación 1)` | Nombre + versión + build |
| Pre-release | Sí | Todas las betas |
| Asset | `aurora-music-0.1.0-beta.1.apk` | Un APK por release |
| SHA-256 | (hash real) | Obligatorio en las notas |
| Novedades | texto | Desde la plantilla |
| Problemas conocidos | texto | Obligatorio en beta |

## 7. Checklist de publicación (copiar en cada release)

```markdown
## Checklist de publicación — AURORA MUSIC
- [ ] APK recibido de una fuente autorizada
- [ ] SHA-256 calculado y coincidente
- [ ] Versión interna == tag
- [ ] Instalación y arranque probados en dispositivo
- [ ] Notas de versión completadas (novedades + corregidos + conocidos)
- [ ] Etiqueta Git creada
- [ ] Release marcado como pre-release
- [ ] APK adjuntado
- [ ] CHANGELOG.md actualizado
- [ ] website/js/releases.js actualizado
- [ ] Aviso enviado a testers
```

## 8. Acciones pendientes de autorización

- Publicar el primer release real → **Pendiente de autorización**
- Automatizar publicación con Actions → **No automatizado a propósito**
- Publicar APK de prueba/demo como si fueran versiones → **Prohibido**
