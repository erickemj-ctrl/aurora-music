# Informe de control de calidad — AURORA MUSIC (infraestructura)

Fecha: 2026-12-08
Alcance: carpeta `AURORA_MUSIC_GITHUB_INFRASTRUCTURE/` y su paquete ZIP.

---

## 1. Metodología

1. Revisión manual de todos los archivos generados.
2. Apertura real del sitio en un navegador (6 páginas) con registro de errores de consola.
3. Navegación real por los enlaces del sitio.
4. Auditoría Lighthouse (accesibilidad, buenas prácticas, SEO).
5. Pruebas de diseño responsive a 1296 px, 768 px y 375 px.
6. Revisión de contenidos: ausencia de versiones, capturas o funciones inventadas.
7. Búsqueda de credenciales y rutas locales en los archivos del sitio.

**Limitación declarada:** esta sesión no puede ejecutar comandos del sistema
(acceso de proceso bloqueado), por lo que los scripts de PowerShell se han revisado
código a código pero **no se han ejecutado aquí**. Ejecutar en la máquina del
propietario: `scripts\validate-repo.ps1`.

## 2. Resultados

### 2.1 Sitio web

| Prueba | Resultado |
|---|---|
| `index.html` carga | ✔ sin errores de consola |
| `pages/downloads.html` | ✔ estilo y JS correctos, 0 errores |
| `pages/changelog.html` | ✔ 0 errores |
| `pages/beta.html` | ✔ 0 errores |
| `pages/gallery.html` | ✔ 0 errores |
| `pages/support.html` | ✔ 0 errores |
| Navegación por enlaces reales | ✔ todas las páginas alcanzables y coherentes |
| Menú móvil | ✔ hamburguesa activa ≤ 940 px; escritorio > 940 px |
| Desbordamiento horizontal | ✔ ninguno en 1296 / 768 / 375 px |
| Lighthouse accesibilidad | ✔ 100 |
| Lighthouse buenas prácticas | ✔ 100 |
| Lighthouse SEO | 80 → fallo únicamente `robots.txt` **no disponible en la previsualización local**; el archivo `website/robots.txt` sí existe y se servirá en GitHub Pages |
| Jerarquía de encabezados | ✔ corregida (h1 → h2 → h3) |
| Enlaces internos relativos | ✔ revisados uno a uno |
| Recursos externos de pago/CDN | ✔ ninguno (tipografías y scripts locales) |

### 2.2 Integridad editorial

| Comprobación | Resultado |
|---|---|
| Versiones de APK inventadas | ✔ ninguna: `js/releases.js` está vacío y la web muestra "sin publicaciones" |
| Números de compilación inventados | ✔ ninguno |
| SHA-256 inventados | ✔ ninguno |
| Capturas simuladas | ✔ ninguna: huecos marcados "captura pendiente" |
| Funciones no confirmadas | ✔ todas marcadas como "pendiente de confirmación" |
| Datos personales de testers | ✔ ninguno |
| Costes de pago incorporados | ✔ ninguno (0 $ en esta etapa) |

### 2.3 Seguridad

| Comprobación | Resultado |
|---|---|
| Claves de firma Android en el paquete | ✔ ausentes |
| APK en el paquete | ✔ ausente |
| Tokens/contraseñas en el contenido | ✔ no detectados (revisión manual; `scripts/scan-secrets.ps1` para re-ejecución) |
| Rutas locales `C:\Users\...` en el sitio | ✔ ausentes |
| `.gitignore` con bloqueos de secretos | ✔ presente (APK, claves, `.env`, `keystore.properties`) |
| Workflow que impide subir APK/claves | ✔ `.github/workflows/validate.yml` |

### 2.4 Documentación

| Elemento | Resultado |
|---|---|
| 10 documentos de las fases | ✔ presentes y completos |
| README / LICENSE / CONTRIBUTING / CHANGELOG / SECURITY | ✔ presentes |
| Plantillas de Issues (3 + config) | ✔ presentes |
| Guía de publicación y de versiones | ✔ presentes |
| Scripts (7) | ✔ presentes, revisados, no ejecutados aquí |

## 3. Incidencias detectadas y corregidas

1. Error de sintaxis en `main.js` (mapa de escape HTML) → corregido.
2. Jerarquía de encabezados (h2 → h4) → renombrado a h3.
3. Navegación partía a 768 px → colapso del menú subido a 940 px.
4. Tipografías "direchas" en dos textos → corregido.
5. `robots.txt` añadido tras la auditoría SEO.

## 4. Pendientes conocidos

- [x] Rellenar `TU_USUARIO` en `website/js/config.js` → ✅ `erickemj-ctrl`.
- [x] Rellenar `USUARIO` en `.github/ISSUE_TEMPLATE/config.yml` y `website/robots.txt` → ✅ `erickemj-ctrl`.
- [ ] Ejecutar `scripts\validate-repo.ps1` en el equipo del propietario.
- [ ] Ejecutar `scripts\set-labels.ps1 -Repo erickemj-ctrl/aurora-music`.
- [ ] Añadir capturas reales y características confirmadas.
- [ ] Crear el repositorio y publicar (requiere autorización).

## 5. Integridad del paquete ZIP

- Nombre: `AURORA_MUSIC_GITHUB_INFRASTRUCTURE.zip`
- Contenido: documentación, sitio, plantillas, workflows, scripts e informes
  (sin archivos temporales de QA ni binarios).
- SHA-256: se entrega en el archivo
  `AURORA_MUSIC_GITHUB_INFRASTRUCTURE.zip.sha256.txt` junto al ZIP, y en el mensaje
  de entrega de esta sesión.
- Verificación local:

```powershell
Get-FileHash .\AURORA_MUSIC_GITHUB_INFRASTRUCTURE.zip -Algorithm SHA256
```

> El paquete puede regenerarse en cualquier momento con
> `scripts\create-delivery-zip.ps1` (el resultado tendrá otro hash si el contenido
> cambió).
