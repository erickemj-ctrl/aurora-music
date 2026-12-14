# Fase 3 / 8 — GitHub Pages: guía de publicación del sitio

Estado: **Generado** (todo el sitio existe en `website/`) · **Configurado** (workflows incluidos) ·
**Pendiente de autorización** para publicar.

---

## 1. Qué hay preparado

| Archivo | Función |
|---|---|
| `website/index.html` | Portada: hero, características, galería, beta, descargas, contacto |
| `website/pages/downloads.html` | Descargas desde GitHub Releases (datos reales) |
| `website/pages/changelog.html` | Historial de versiones |
| `website/pages/beta.html` | Programa para testers |
| `website/pages/gallery.html` | Galería con huecos de capturas reales |
| `website/pages/support.html` | Contacto, FAQ y enlaces de reporte |
| `website/css/style.css` | Diseño AMOLED + cian/violeta, responsive, accesible |
| `website/js/config.js` | **Configuración**: URLs del repo (rellenar) |
| `website/js/releases.js` | **Datos de releases** (vacío a propósito: sin versiones inventadas) |
| `website/js/main.js` | Renderizado, lightbox, menú móvil, año dinámico |
| `website/assets/` | Logotipo SVG, favicon, carpeta `images/` para capturas |
| `website/.nojekyll` | Evita que Jekyll procese el sitio |
| `.github/workflows/pages.yml` | Despliegue automático con GitHub Actions |

## 2. Configuración previa (una sola vez)

1. Editar `website/js/config.js` y sustituir los marcadores:

   ```js
   export const SITE = {
     owner: "erickemj-ctrl",           // ← usuario configurado
     repo:  "aurora-music",            // ← confirmar nombre
     ...
   };
   ```

   Todos los enlaces del sitio se derivan de `owner`/`repo`, así que solo hay que
   rellenar estos dos campos.

2. Colocar las capturas reales (cuando existan) en `website/assets/images/` con los
   nombres referenciados en `docs/09_WEBSITE_CONTENT.md`. **No sustituir por mockups.**

## 3. Opción A — Publicar con GitHub Actions (recomendada)

1. Repo → **Settings → Pages → Build and deployment → Source: GitHub Actions**.
2. Subir los cambios a `main`.
3. El workflow `.github/workflows/pages.yml` compila y publica automáticamente.
4. URL final: `https://erickemj-ctrl.github.io/aurora-music/`

Ventajas: sin límite de 10 builds/hora, despliegue versionado y auditable.

## 4. Opción B — Publicar desde una rama (más simple)

1. Mover el contenido de `website/` a la raíz de la rama `main` (o usar la rama `docs/`).
2. **Settings → Pages → Branch: `main` / (root)** → Save.
3. Limitación: máximo 10 builds por hora y se sirven los archivos tal cual.

> **Recomendación:** Opción A, porque el sitio ya viene preparado con el workflow.

## 5. Vista local antes de publicar

```powershell
# Servidor estático mínimo con Python
cd .\website\
python -m http.server 8080
# abrir http://localhost:8080
```

```powershell
# Alternativa con PowerShell (Windows 10+)
Start-Process ".\website\index.html"
```

También puede previsualizarse abriendo `website/index.html` directamente en el navegador.

## 6. Comprobaciones tras publicar

- [ ] `https://erickemj-ctrl.github.io/aurora-music/` carga sin errores.
- [ ] Menú funcional en PC, tablet y móvil (320 px – 1920 px).
- [ ] Todas las páginas internas abren (`/pages/downloads.html`, etc.).
- [ ] El botón "Descargar beta" lleva a Releases **o** muestra "sin versiones publicadas".
- [ ] No aparecen enlaces rotos ni recursos 404 (ver `scripts/validate-site.ps1`).
- [ ] HTTPS forzado (Settings → Pages → Enforce HTTPS).
- [ ] Sin credenciales visibles en el código del sitio (búsqueda de tokens, rutas locales).

## 7. Actualizaciones posteriores

1. Editar el archivo correspondiente en `website/`.
2. Commit + push a `main`.
3. Actions despliega automáticamente (Opción A).
4. Comprobar la URL pública.

## 8. Personalización futura (opcional, con autorización)

- Dominio propio: Settings → Pages → Custom domain (~10-15 $/año).
- Google Analytics: **no recomendado** (requiere política de cookies y recogida de datos).
- Formulario de contacto embebido: **no recomendado** en esta etapa (GitHub Issues + Forms
  cubren la necesidad sin tratar datos personales en el sitio).
