# Fase 1 — Evaluación de servicios (investigación)

Fecha de la evaluación: 2026-12-08
Fuente principal: documentación y página de precios de GitHub (docs.github.com, github.com/pricing),
consultadas el mismo día. Los valores marcados con **(verificar)** deben confirmarse antes de
tomar decisiones con coste.

## 1. Resumen ejecutivo

Para la primera etapa de AURORA MUSIC **no se necesita ningún servicio de pago**.
GitHub Free cubre: repositorios ilimitados públicos y privados, Issues, Projects,
GitHub Pages, GitHub Releases y GitHub Actions (2.000 minutos/mes).

## 2. Matriz de servicios

| Servicio | Para qué se usa | Limitaciones conocidas | Ventajas | Configuración necesaria | Coste futuro |
|---|---|---|---|---|---|
| **GitHub Free** | Alojar el repositorio de infraestructura, Issues, Projects | 2.000 min CI/CD al mes; 500 MB de Packages; soporte comunitario | $0, ilimitado en repos públicos/privados | Cuenta personal u organización gratuita | $0 para este proyecto |
| **GitHub Repositories** | Repositorio público `aurora-music` (docs + web) y repositorio privado del código | El código fuente privado no puede exponerse nunca; sin reglas avanzadas de rama en Free | Públicos y privados sin límite de cantidad | Crear 2 repositorios (ver Fase 2) | $0 |
| **GitHub Pages** | Sitio oficial `owner.github.io/aurora-music` | Sitio ≤ 1 GB; ancho de banda *soft* 100 GB/mes; 10 builds/h (no aplica con workflow propio); despliegues de 10 min; 1 sitio de usuario/organización | Gratis, HTTPS, CDN global, sin mantenimiento | Activar Pages desde la rama `main`/`docs` o con workflow de Actions | $0 (dominio propio ~10-15 $/año, opcional) |
| **GitHub Releases** | Distribución de APK beta + changelog | Un archivo por release hasta 2 GiB **(verificar)**; cuota de descarga del repositorio (soft limit) **(verificar)** | Descarga directa con enlace estable, notas de versión, etiquetas Git | Etiqueta Git `vX.Y.Z-beta.N` + adjuntar APK + SHA-256 en las notas | $0 en la primera etapa |
| **GitHub Issues** | Bug Report / Feature Request / Feedback con plantillas | Issues ilimitados en Free | Plantillas de formulario, etiquetas, vinculación con releases | `settings → Labels` + `.github/ISSUE_TEMPLATE/` | $0 |
| **GitHub Discussions** | Canal de comunidad, FAQ, anuncios de beta | Visible para quien pueda ver el repo; en repos privados hereda su visibilidad | Categorías, encuestas, se marca respuesta aceptada | Activar en Settings → Features | $0 |
| **GitHub Actions** | Despliegue de Pages, validación de docs y enlaces | 2.000 min/mes en Free (Linux razona 1 min = 1 min) | Integrado, sin tarjeta | `.github/workflows/*.yml` | $0 mientras no se automatice compilación de APK |
| **GitHub Projects** | Tablero Kanban de la beta y del backlog | Funciones básicas suficientes en Free | Vista de tabla/tablero sin coste | Activar pestaña Projects | $0 |
| **GitHub Secret Scanning / Push protection** | Evitar que subas claves por error | Disponibilidad **(verificar)** según plan | Alerta automática de credenciales | Activar en Settings → Code security | Posible coste si se requieren funciones avanzadas |

## 3. Servicios externos gratuitos evaluados (Fase 5 — testers)

| Opción | Uso | Ventajas | Limitaciones | Recomendación |
|---|---|---|---|---|
| **Google Forms + Sheets** | Solicitud de participación en la beta | Cero coste, fácil, exportable | Datos personales en Google; requiere disciplina de privacidad | **Recomendado** para el alta, con política de datos mínimos |
| **GitHub Issues** | Reportes de error y sugerencias | Integrado, con plantillas, público y trazable | Todo lo que se escribe es público | **Recomendado** para reportes (sin datos personales) |
| **GitHub Discussions** | Preguntas, anuncios, encuestas de beta | Moderación, categorías, sin coste | Requiere cuenta de GitHub del tester | **Recomendado** como canal de comunicación |
| **Google Sheets** | Registro interno de testers | Consultable, con filtros | Contiene datos personales → acceso restringido, nunca público | **Recomendado** como registro privado |
| **Discord/Telegram** | Chat rápido | Inmediato | Sin integración con Issues; datos en plataforma externa | Opcional, fuera del alcance inicial |

## 4. Riesgos y costes futuros

- **Dominio propio (opcional):** ~10-15 $/año. Requiere autorización explícita; GitHub Pages
  permite dominio personalizado gratis.
- **Ancho de banda de Pages:** 100 GB/mes *soft*. Si se supera, mover descargas grandes a
  Releases (que ya es donde van los APK) o usar CDN.
- **Almacenamiento de Releases:** si la beta crece mucho y se publican muchas versiones,
  valorar Git LFS (de pago) o eliminar releases antiguas (manteniendo el changelog).
- **Google Play Console:** 25 $ de alta única si se quiere usar Testing interno/avanzado.
  **No autorizado** en esta etapa; solo como posibilidad futura.
- **GitHub Team (4 $/usuario/mes):** solo si se necesita reglas de rama obligatorias o
  Pages/Wikis avanzados. No necesario ahora.

## 5. Decisión propuesta (pendiente de autorización)

1. Todo el trabajo de infraestructura en **GitHub Free**.
2. **0 $ de coste** en esta etapa.
3. Ningún servicio de pago contratado.

Estado: **Diseñado** → requiere aprobación antes de crear nada en GitHub.
