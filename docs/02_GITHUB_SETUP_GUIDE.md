# Fase 2 — Repositorio oficial (`aurora-music`)

Estado: **Diseñado / Configurado** (ningún repositorio ha sido creado todavía).

---

## 1. Decisión de visibilidad: público o privado

### Opción A — Recomendada: dos repositorios

| Repositorio | Visibilidad | Contenido |
|---|---|---|
| `aurora-music` | **Público** | Este paquete: sitio web, documentación, plantillas, workflows, **Releases con APK beta** |
| `aurora-music-source` | **Privado** | Código fuente de la aplicación, claves, recursos internos |

**Por qué:**
- Los testers deben poder ver la documentación y descargar APK **sin pedir permiso**.
- El código fuente queda protegido.
- La documentación pública no contiene información sensible (revisado en `docs/08_SECURITY_GUIDE.md`).
- GitHub Pages y Releases funcionan sin fricción en repositorio público.

### Opción B — Un único repositorio privado

- Ventaja: todo oculto.
- Desventaja: los testers necesitan invitación explícita, Pages pública detrás de
  autenticación no existe de forma sencilla, y cada descarga exige cuenta con permiso.
- Conclusión: **no recomendada** para una beta con testers externos.

**No se toma ninguna decisión irreversible hasta que el propietario autorice.**

---

## 2. Estructura del repositorio público propuesto

```
aurora-music/
├── README.md                     Presentación + estado + enlaces
├── LICENSE                       Licencia propietaria
├── CONTRIBUTING.md               Cómo colaborar / cómo reportar
├── CHANGELOG.md                  Historial de versiones (fuente de verdad)
├── SECURITY.md                   Política de seguridad y divulgación responsable
├── .gitignore                    Bloquea APK, claves, credenciales
├── docs/                         Toda la documentación (los 10 documentos)
├── website/                      Fuentes del sitio GitHub Pages
│   ├── index.html
│   ├── pages/ css/ js/ assets/
├── .github/
│   ├── ISSUE_TEMPLATE/
│   │   ├── bug_report.yml
│   │   ├── feature_request.yml
│   │   ├── general_feedback.yml
│   │   └── config.yml
│   ├── workflows/
│   │   ├── pages.yml             Despliegue del sitio
│   │   └── validate.yml          Validación de estructura/documentación
│   └── labels.yml                Definición de etiquetas (documentada)
├── templates/                    Notas de versión, avisos, alta de testers
├── scripts/                      SHA-256, checklist, validaciones
└── reports/                      Control de calidad
```

Este paquete ya contiene esa estructura lista para copiarse tal cual.

## 3. Repositorio privado del código (recomendación)

```
aurora-music-source/   (PRIVADO — jamás público)
├── código de la aplicación
├── keystore de firma  (EXCLUIDO por .gitignore; mejor aún: fuera de Git)
├── .env / credenciales (EXCLUIDO; usar GitHub Secrets)
└── documentación interna
```

Reglas:
1. `.gitignore` con `*.jks`, `*.keystore`, `*.apk`, `.env`, `secrets/`.
2. Activar **Secret scanning** y **Push protection** si están disponibles.
3. Colaboradores con permiso **mínimo necesario** (triage para testers, write para equipo).
4. Nunca compartir el enlace del repo privado en Issues, Discussions, Releases ni en el sitio.

## 4. Separación de contenidos

| Contenido | Dónde vive | Visibilidad |
|---|---|---|
| Código fuente | `aurora-music-source` | Privado |
| Página oficial | `aurora-music/website` → GitHub Pages | Público |
| Documentación | `aurora-music/docs` | Público (revisado) |
| Versiones beta (APK) | GitHub Releases de `aurora-music` | Público (o restringido, ver §5) |
| Recursos gráficos | `aurora-music/website/assets` | Público |
| Información para testers | `aurora-music/docs` + `templates/` | Público |
| Datos personales de testers | Google Sheets privado (nunca en Git) | Privado |

## 5. Si se quiere restringir la descarga de APK

Opciones gratuitas (de menos a más control):

1. **Repositorio público + Releases públicos** — más simple; los APK viajan por enlace directo.
2. **Repositorio público + Releases en repo privado** — el APK vive en un repo privado al que
   solo tienen acceso los testers invitados; el sitio público enlaza al repo privado.
3. **Google Drive con enlace no listado** — control débil, no trazable. No recomendado.

Recomendación inicial: **opción 1** (los APK son de prueba y se distribuyen abiertamente),
pasando a la **opción 2** si el propietario quiere control estricto de quién descarga.

## 6. Credenciales — reglas

- Ningún token, contraseña o clave de firma en el repositorio, **jamás**, ni en el historial.
- Usar **GitHub Secrets** (`Settings → Secrets and variables → Actions`) para lo automatizado.
- Rotar cualquier credencial que haya estado expuesta.
- Revisión previa al push: `scripts/validate-repo.ps1` y `docs/08_SECURITY_GUIDE.md`.

## 7. Pasos exactos de creación (cuando haya autorización)

Ver §7 de este documento para el paso a paso de creación y configuración.

Estado de ejecución:
- Creación del repositorio → **Pendiente de autorización**
- Subida de este paquete → **Pendiente de autorización**
- Activación de Pages/Issues/Discussions → **Pendiente de autorización**
