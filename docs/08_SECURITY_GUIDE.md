# Guía de seguridad de la infraestructura AURORA MUSIC

Estado: **Diseñado / Configurado**. Revisar antes de publicar cualquier cosa.

---

## 1. Principios

1. **Nada sensible en el repositorio.** Ni claves, ni contraseñas, ni tokens, ni APK de
   pruebas con datos.
2. **Mínimo privilegio.** Solo el equipo imprescindible tiene permisos de escritura.
3. **Trazabilidad.** Todo lo público se revisa antes del push.
4. **Separación.** Código fuente privado; web y docs públicas.

## 2. Claves de firma Android

- El archivo `.jks` / `.keystore` **nunca** se sube a Git (ya está en `.gitignore`).
- Idealmente se guarda **fuera del repositorio**: gestor de contraseñas o unidad cifrada.
- La contraseña de la clave no se escribe en ningún archivo versionado
  (`keystore.properties` está excluido de Git).
- Si alguna clave llega a exponerse: se considera comprometida → se rota (genera una
  clave nueva) y se publica instrucción a los testers de reinstalar la beta.
- `scripts/scan-secrets.ps1` comprueba antes de publicar que no haya patrones peligrosos.

## 3. Credenciales y tokens

| Riesgo | Control |
|---|---|
| Token de GitHub en el repo | `.gitignore` + `scan-secrets.ps1` + Secret scanning/ Push protection si está disponible |
| Credenciales en workflows | Usar `secrets.*` de GitHub Actions, nunca literales |
| Acceso de testers | Permisos `read`/`triage` como mucho; nunca `maintain`/`admin` |
| Cuentas compartidas | Prohibido: cada colaborador con su cuenta y 2FA activado |
| Exposición accidental | Rotar inmediatamente y revisar el historial de commits |

**Activar 2FA en la cuenta de GitHub es obligatorio para quien administre el repo.**

## 4. Verificación de integridad de los APK

Cada release publica su **SHA-256**. Procedimiento para el tester:

```powershell
# Windows (PowerShell 7+ / Windows 10+)
Get-FileHash .\aurora-music-0.1.0-beta.1.apk -Algorithm SHA256
```

```bash
# Linux / macOS
sha256sum aurora-music-0.1.0-beta.1.apk
```

```bash
# Android (Termux)
sha256sum ~/storage/downloads/aurora-music-0.1.0-beta.1.apk
```

Si el hash no coincide con el publicado → **no instalar** y reportar el incidente
(Issue con etiqueta `critical`).

El hash se publica en tres sitios que deben coincidir:
1. Notas del Release en GitHub.
2. `CHANGELOG.md`.
3. Sección Descargas de la web (`website/js/releases.js`).

## 5. Riesgos de distribuir APK fuera de Google Play

| Riesgo | Explicación | Mitigación |
|---|---|---|
| Instalar apps de fuentes desconocidas | Android muestra la advertencia estándar | Instrucciones claras en la guía de instalación |
| APK alterado | Alguien podría redistribuir un APK modificado | SHA-256 publicado + enlaces solo al Releases oficial |
| Firma no verificada por Google | No hay revisión de Play Protect | Compilar de forma limpia y reproducible; testers conocen el origen |
| Datos personales en app de prueba | La beta puede ser inestable | Aviso en condiciones: no usar como reproductor único |
| Malware / app dañina | Riesgo genérico de la distribución externa | Código privado, APKs de fuente conocida, hash verificable |
| Revocación de la clave | Si la clave se filtra, todas las apps firmadas quedan en riesgo | Proteger la clave (§2) |

Recomendación: **limitar la beta a personas conocidas** y mantener los Releases como
único origen oficial de descarga.

## 6. Seguridad del sitio web

- Solo HTML/CSS/JS estático: sin backend, sin base de datos, sin formularios propios.
- Sin analíticas de terceros ni cookies → sin política de cookies necesaria (si se
  añaden, revisar).
- HTTPS forzado en GitHub Pages.
- Sin recogida de datos de usuarios en el sitio.

## 7. Contenido público: qué revisar antes de subir

- [ ] No hay rutas locales (`C:\Users\...`) en el código del sitio.
- [ ] No hay nombres internos de equipos, clientes o proyectos.
- [ ] No hay credenciales, IPs privadas ni tokens.
- [ ] La documentación no describe vulnerabilidades sin corregir.
- [ ] Las capturas no muestran datos personales.
- [ ] El `README` no enlaza al repositorio privado del código.

## 8. Divulgación responsable

Crear `SECURITY.md` en la raíz del repositorio público (plantilla incluida en
`templates/SECURITY_POLICY.md`) indicando:

- Cómo reportar una vulnerabilidad (correo privado o GitHub Security Advisories).
- Que no se publicarán detalles hasta tener corrección.
- Tiempo de respuesta objetivo: 7 días laborables.

## 9. Auditoría rápida (checklist)

```powershell
.\scripts\scan-secrets.ps1     # busca tokens, claves y credenciales
.\scripts\validate-site.ps1    # comprueba enlaces y estructura
```

Revisión manual final: `docs/10_PROJECT_INFRASTRUCTURE_REPORT.md` → Control de calidad.
