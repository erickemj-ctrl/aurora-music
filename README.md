# AURORA MUSIC — Infraestructura de GitHub, GitHub Pages y Beta

Infraestructura oficial de presentación y distribución de **AURORA MUSIC**.

Este paquete es **independiente** del desarrollo de la aplicación: no contiene código
fuente de AURORA MUSIC, no modifica el proyecto principal y no requiere tocarlo.

---

## Estado de este paquete

Leyenda de estados usada en toda la documentación:

| Estado | Significado |
|---|---|
| **Diseñado** | Definido en documentos o plantillas, todavía no ejecutado. |
| **Generado** | El archivo existe y está listo para usarse. |
| **Configurado** | Configuración preparada, requiere aplicarse en GitHub. |
| **Publicado** | Visible en GitHub / GitHub Pages. |
| **Pendiente de autorización** | No se ejecuta hasta que el propietario lo autorice. |

**Estado actual: Generado / Configurado localmente. Nada está publicado en GitHub.**

---

## Contenido

```
AURORA_MUSIC_GITHUB_INFRASTRUCTURE/
├── README.md                     ← este archivo
├── LICENSE                       ← licencia propietaria (todo reservado)
├── .gitignore                    ← evita subir APK, claves y credenciales
├── docs/                         ← documentación técnica y procedimientos
│   ├── 01_SERVICE_EVALUATION.md            (Fase 1: investigación de servicios)
│   ├── 02_GITHUB_SETUP_GUIDE.md            (Fase 2: repositorio oficial)
│   ├── 03_GITHUB_PAGES_GUIDE.md            (Fase 3: sitio web)
│   ├── 04_BETA_RELEASE_GUIDE.md            (Fase 4: distribución beta)
│   ├── 05_TESTER_ONBOARDING_GUIDE.md       (Fase 5: testers)
│   ├── 06_BUG_REPORTING_GUIDE.md           (Fase 6: reportes)
│   ├── 07_VERSIONING_POLICY.md             (Fase: versiones y builds)
│   ├── 08_SECURITY_GUIDE.md                (Fase: seguridad y credenciales)
│   ├── 09_WEBSITE_CONTENT.md               (Fase 8: contenido del sitio)
│   └── 10_PROJECT_INFRASTRUCTURE_REPORT.md (Fase 9: informe de entrega)
├── website/                      ← sitio para GitHub Pages (HTML/CSS/JS)
│   ├── index.html
│   ├── .nojekyll
│   ├── pages/  (downloads, changelog, beta, gallery, support)
│   ├── css/    (style.css)
│   ├── js/     (config.js, releases.js, main.js)
│   └── assets/ (logo.svg, favicon.svg, images/)
├── .github/
│   ├── ISSUE_TEMPLATE/           (bug, feature, feedback + config)
│   └── workflows/                (despliegue de Pages + validación)
├── templates/                    (notas de versión, avisos, alta de testers)
├── scripts/                      (verificación SHA-256, checklist, ZIP, labels)
└── reports/                      (control de calidad y manifiesto de entrega)
```

---

## Puesta en marcha (resumen)

1. Leer `docs/01_SERVICE_EVALUATION.md` y `docs/10_PROJECT_INFRASTRUCTURE_REPORT.md`.
2. **Solicitar autorización** para crear el repositorio (nada se publica sin ella).
3. Crear el repositorio siguiendo `docs/02_GITHUB_SETUP_GUIDE.md`.
4. Subir este contenido y activar GitHub Pages según `docs/03_GITHUB_PAGES_GUIDE.md`.
5. Activar Issues + Discussions + Labels con `scripts/set-labels.ps1`.
6. Publicar la primera beta real con `docs/04_BETA_RELEASE_GUIDE.md`.
7. Incorporar testers con `docs/05_TESTER_ONBOARDING_GUIDE.md`.

## Reglas innegociables

- El **código fuente de AURORA MUSIC nunca se sube a un repositorio público**.
- **Nunca** se suben claves de firma Android (`.jks`, `.keystore`), contraseñas ni tokens.
- **No se publican** versiones, números de compilación ni capturas inventados.
- **No se modifica** el proyecto principal de AURORA MUSIC.
- Ninguna acción externa (crear repositorio, publicar, subir APK) sin autorización previa.

## Verificación de integridad del ZIP

Si recibiste este paquete como `AURORA_MUSIC_GITHUB_INFRASTRUCTURE.zip`, verifica su
SHA-256 con:

```powershell
Get-FileHash .\AURORA_MUSIC_GITHUB_INFRASTRUCTURE.zip -Algorithm SHA256
```

y compáralo con el valor publicado en `reports/DELIVERY_MANIFEST.md`.
