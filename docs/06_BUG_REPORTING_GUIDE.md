# Fase 6 — Sistema de reportes (GitHub Issues)

Estado: **Configurado**. Plantillas en `.github/ISSUE_TEMPLATE/`.

---

## 1. Plantillas incluidas

| Archivo | Tipo | Campos |
|---|---|---|
| `bug_report.yml` | Bug Report | Versión instalada, modelo, Android, descripción, pasos, esperado, obtenido, evidencias, frecuencia |
| `feature_request.yml` | Feature Request | Propuesta, problema que resuelve, beneficio, ejemplo de uso |
| `general_feedback.yml` | General Feedback | Experiencia, facilidad de uso, rendimiento, diseño, problemas, recomendaciones |
| `config.yml` | Configuración | Enlaces a guías + opciones de contacto |

Se usan **Issue Forms** (YAML): validan campos, son más fáciles de cumplimentar que el
Markdown antiguo y bloquean el envío vacío.

## 2. Etiquetas propuestas

| Etiqueta | Color | Uso |
|---|---|---|
| `bug` | `#d73a4a` | Error confirmado |
| `enhancement` | `#a2eeef` | Sugerencia de mejora |
| `feedback` | `#0e8a16` | Opinión general de testers |
| `ui-ux` | `#5319e7` | Diseño, interfaz, usabilidad |
| `performance` | `#f9d0c4` | Lentitud, batería, memoria |
| `compatibility` | `#bfd4f2` | Incompatibilidad con dispositivos/Android |
| `beta` | `#1d76db` | Relacionado con el programa beta |
| `critical` | `#b60205` | Bloquea el uso: prioridad máxima |

Etiquetas auxiliares recomendadas: `needs-triage`, `confirmed`, `in-progress`,
`fixed-in-next-beta`, `duplicate`, `invalid`.

Crearlas con:

```powershell
.\scripts\set-labels.ps1
```

(o manualmente: **Issues → Labels → New label**).

## 3. Reglas de triage

1. Todo Issue nuevo recibe `beta` + (`bug` | `enhancement` | `feedback`).
2. Revisión en 48–72 h: confirmar, pedir aclaración o marcar duplicado.
3. `critical` solo cuando impide usar la app (crásh permanente, pérdida de datos).
4. Cerrar siempre con comentario indicando en qué beta se resolvió.
5. Ningún Issue se cierra por silencio: se etiqueta `stale` y se avisa antes.

## 4. Qué NO debe aparecer en un reporte

- Nombres completos, teléfonos, direcciones o cuentas.
- Capturas con datos personales visibles (blurear antes de adjuntar).
- Contenido del código fuente de la aplicación.
- Enlaces a APK alojados fuera de Releases oficiales.

## 5. Plantilla de ejemplo (Markdown, para el repo)

Si en algún momento se prefiere plantilla Markdown, el equivalente está en
`templates/issue_template_bug.md`.

## 6. Diagrama del flujo

```
Tester → Issue (plantilla) → etiqueta automática/triage → Projects → fix en desarrollo
       → nueva beta → comentario "resuelto en vX.Y.Z-beta.N" → cierre
```
