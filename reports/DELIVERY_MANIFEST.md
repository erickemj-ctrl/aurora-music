# Manifiesto de entrega — AURORA_MUSIC_GITHUB_INFRASTRUCTURE

Fecha de entrega: 2026-12-08
Paquete: `AURORA_MUSIC_GITHUB_INFRASTRUCTURE/` (+ ZIP y hash SHA-256)

Leyenda de estados: **Generado** (el archivo existe) · **Configurado** (listo para
aplicarse en GitHub) · **Diseñado** (proceso documentado, pendiente de ejecutar) ·
**Pendiente de autorización** (no se ejecuta sin aprobación).

## 1. Raíz (6 archivos subibles + 4 documentos internos que quedan FUERA de la carpeta)

| Archivo | Estado | Notas |
|---|---|---|
| `README.md` | Generado | Presentación, estructura y reglas |
| `INSTRUCCIONES.md` | Generado | **Documento autocontenido** (interno — está **fuera** de la carpeta de subida) |
| `CHECKLIST_ENTREGA_APK.md` | Generado | Qué entregar con la APK y los temas (interno, fuera de la carpeta) |
| `COPIA_CHAT_COMPLETA.md` | Generado | Registro de la sesión de trabajo (interno, fuera de la carpeta) |
| `PROMPT_PARA_NUEVA_SESION.md` | Generado | Bloque para pegar en otra sesión/PC (interno, fuera de la carpeta) |
| `LICENSE` | Generado | Licencia propietaria (evaluar con el propietario) |
| `CONTRIBUTING.md` | Generado | Normas de contribución y reporte |
| `CHANGELOG.md` | Generado | Vacío a propósito: sin versiones inventadas |
| `SECURITY.md` | Generado | Política de divulgación responsable |
| `.gitignore` | Generado | Bloquea APK, claves, credenciales, el ZIP y los archivos QA |
| `zipbuilder.html` | Generado | **Fuera de la carpeta**: herramienta local de empaquetado movida a `Desktop\Aurora Music Page\zipbuilder.html` (no subir a GitHub) |

## 2. `docs/` (10 documentos)

| Archivo | Contenido | Estado |
|---|---|---|
| `01_SERVICE_EVALUATION.md` | Fase 1: servicios gratuitos, límites, costes | Diseñado (datos verificados el 2026-12-08) |
| `02_GITHUB_SETUP_GUIDE.md` | Fase 2: repositorio público/privado y estructura | Diseñado / Pendiente de autorización |
| `03_GITHUB_PAGES_GUIDE.md` | Fase 3: publicación del sitio (2 opciones) | Configurado |
| `04_BETA_RELEASE_GUIDE.md` | Fase 4: procedimiento de publicación de APK | Diseñado / Configurado |
| `05_TESTER_ONBOARDING_GUIDE.md` | Fase 5: alta, seguimiento y privacidad | Diseñado |
| `06_BUG_REPORTING_GUIDE.md` | Fase 6: plantillas, etiquetas y triage | Configurado |
| `07_VERSIONING_POLICY.md` | Versiones, builds, tags y changelog | Diseñado |
| `08_SECURITY_GUIDE.md` | Credenciales, SHA-256, riesgos del sideload | Diseñado |
| `09_WEBSITE_CONTENT.md` | Contenido y reglas editoriales del sitio | Generado |
| `10_PROJECT_INFRASTRUCTURE_REPORT.md` | Informe general de entrega | Generado |

## 3. `website/` (16 archivos)

| Archivo | Estado |
|---|---|
| `index.html` | Generado (probado en navegador) |
| `.nojekyll` | Generado |
| `robots.txt` | Generado (actualizar el sitemap al publicar) |
| `qa-test-subpage.html` | Temporal de QA — **movida fuera de la carpeta** por el propietario |
| `css/style.css` | Generado (tema AMOLED, responsive, accesible) |
| `js/config.js` | Generado — ✅ usuario `erickemj-ctrl` configurado |
| `js/releases.js` | Generado — **vacío: sin versiones inventadas** |
| `js/main.js` | Generado |
| `assets/logo.svg`, `assets/favicon.svg` | Generado |
| `assets/images/README.md` | Generado (carpeta de capturas vacía) |
| `pages/downloads.html` | Generado |
| `pages/changelog.html` | Generado |
| `pages/beta.html` | Generado |
| `pages/gallery.html` | Generado |
| `pages/support.html` | Generado |

## 4. `.github/` (6 archivos)

| Archivo | Estado |
|---|---|
| `ISSUE_TEMPLATE/bug_report.yml` | Configurado |
| `ISSUE_TEMPLATE/feature_request.yml` | Configurado |
| `ISSUE_TEMPLATE/general_feedback.yml` | Configurado |
| `ISSUE_TEMPLATE/config.yml` | Configurado — ✅ enlaces con `erickemj-ctrl` |
| `workflows/pages.yml` | Configurado (despliegue de Pages) |
| `workflows/validate.yml` | Configurado (estructura, secretos, enlaces) |

## 5. `templates/` (5 archivos)

`RELEASE_NOTES_TEMPLATE.md`, `BETA_ANNOUNCEMENT_TEMPLATE.md`,
`TESTER_APPLICATION_QUESTIONS.md`, `TESTER_WELCOME_MESSAGE.md`,
`issue_template_bug.md` — todos **Generados**.

## 6. `scripts/` (7 archivos)

| Script | Estado | Requisitos |
|---|---|---|
| `verify-apk.ps1` | Generado | PowerShell |
| `scan-secrets.ps1` | Generado | PowerShell |
| `validate-site.ps1` | Generado | PowerShell |
| `validate-repo.ps1` | Generado | PowerShell |
| `set-labels.ps1` | Generado | GitHub CLI (`gh auth login`) |
| `publish-release.ps1` | Generado | GitHub CLI + `-Confirmar` explícito |
| `create-delivery-zip.ps1` | Generado | PowerShell |

## 7. `reports/` (2 archivos)

`DELIVERY_MANIFEST.md` (este archivo) y `QUALITY_CONTROL_REPORT.md`.

## 8. Contenido NO incluido (a propósito)

- Código fuente de AURORA MUSIC.
- APK, claves de firma, credenciales, tokens.
- Versiones, compilaciones, fechas o hashes inventados.
- Capturas de pantalla no existentes (huecos marcados como pendientes).
- Datos personales de testers.
- Ninguna acción publicada en GitHub.

## 9. ZIP de entrega

- Nombre: `AURORA_MUSIC_GITHUB_INFRASTRUCTURE.zip`
- Ubicación: junto a esta carpeta (ver `QUALITY_CONTROL_REPORT.md`).
- SHA-256: registrado en `QUALITY_CONTROL_REPORT.md` y en el archivo `.sha256.txt`
  generado por `scripts/create-delivery-zip.ps1`.

## 10. Pendientes de autorización / acciones del propietario

1. Crear el repositorio en GitHub.
2. ✅ Rellenar el usuario — **hecho: `erickemj-ctrl`** en `website/js/config.js`,
   `.github/ISSUE_TEMPLATE/config.yml` y `website/robots.txt`.
3. Activar GitHub Pages (Source = GitHub Actions).
4. Activar Issues, Discussions y etiquetas (`scripts/set-labels.ps1`).
5. Publicar la primera beta real (necesita APK autorizada).
