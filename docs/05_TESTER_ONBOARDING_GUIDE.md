# Fase 5 — Sistema de testers (incorporación y seguimiento)

Estado: **Diseñado / Configurado** (plantillas en `templates/`).

---

## 1. Ciclo de vida de un tester

```
1. Solicitud        → Google Forms (plantilla en templates/TESTER_APPLICATION_QUESTIONS.md)
2. Registro         → Google Sheets privado (solo alias + correo + dispositivo)
3. Aceptación       → mensaje de condiciones (templates/TESTER_WELCOME_MESSAGE.md)
4. Acceso            → enlace a Releases + página /pages/beta.html
5. Instalación      → guía con permisos y "Instalar apps desconocidas"
6. Reporte          → plantillas de GitHub Issues (bug / feature / feedback)
7. Comentarios      → GitHub Discussions (categoría "Beta feedback")
8. Seguimiento      → tablero GitHub Projects (columnas: Nuevo → En revisión → Resuelto)
9. Nuevas versiones → anuncio en Discussions + correo opcional con
                      templates/BETA_ANNOUNCEMENT_TEMPLATE.md
```

## 2. Solicitud de participación (Google Forms)

Campos recomendados — **mínimo imprescindible, sin datos innecesarios**:

| Campo | Obligatorio | Nota |
|---|---|---|
| Nombre o alias | Sí | No exigir nombre completo |
| Correo electrónico | Sí | Único dato de contacto |
| Modelo de dispositivo | Sí | Ej. "Samsung Galaxy A54" |
| Versión de Android | Sí | Ej. "Android 14" |
| Experiencia probando apps | No | Opcional |
| Disposición a reportar errores | Sí | Casilla de aceptación |
| Aceptación de condiciones | Sí | Obligatorio |

**Prohibido recoger:** DNI, dirección, teléfono, fecha de nacimiento, datos de pago,
lista de contactos, cuentas de terceros.

**Privacidad:**
- El formulario y la hoja de cálculo en una cuenta personal/organización **privada**.
- Compartir la hoja solo con quien gestione la beta.
- Nunca publicar la lista de testers en el repositorio ni en el sitio.
- Conservar los datos solo mientras dure la beta; eliminarlos al cerrarla.

## 3. Aceptación de condiciones (resumen para el formulario)

> Estás participando en una versión beta de AURORA MUSIC. La aplicación puede fallar,
> perder datos o consumir más batería. Recomendamos no usarla como reproductor único
> en esta fase. Puedes dejar la beta en cualquier momento. Tus datos de contacto se
> usan solo para informarte de nuevas versiones. Los APK se descargan desde GitHub
> Releases y puedes verificar su integridad con el SHA-256 publicado.

Texto completo: `templates/TESTER_WELCOME_MESSAGE.md`.

## 4. Registro de participantes (Google Sheets)

Columnas sugeridas:

| Alias | Correo | Modelo | Android | Fecha alta | Versión actual | Estado | Última actividad |
|---|---|---|---|---|---|---|---|

- Estado: `activo` / `baja` / `pausado`.
- Nunca se copian estas filas a Issues ni a ningún sitio público.

## 5. Acceso a descargas

1. Se envía el enlace público del sitio: `https://erickemj-ctrl.github.io/aurora-music/`.
2. La sección **Descargas** muestra la última beta (versión, fecha, build, tamaño,
   requisitos, SHA-256, enlace).
3. Si se opta por restringir descargas (ver `docs/02_GITHUB_SETUP_GUIDE.md` §5),
   el enlace de Releases se envía solo a los testers aprobados.

## 6. Canal de reportes

- **Errores** → Issue con plantilla *Bug Report*.
- **Sugerencias** → Issue con plantilla *Feature Request*.
- **Impresión general** → Issue con plantilla *General Feedback*.
- **Dudas y charla** → Discussions categoría *Beta feedback*.
- Guía completa: `docs/06_BUG_REPORTING_GUIDE.md`.

Normas para testers:
- No publicar capturas con datos personales.
- No publicar el enlace del APK en foros externos.
- Usar su alias, no datos personales, en los reportes.

## 7. Seguimiento de problemas

Tablero GitHub Projects (gratis):

| Columna | Contenido |
|---|---|
| Nuevo | Issues recién creados |
| En revisión | El equipo reproduce/analiza |
| En fix | Corrección en curso (sin comprometer fechas) |
| Resuelto | Cerrado con la beta que lo incluye |
| Duplicado/Descartado | Con motivo |

## 8. Comunicación de nuevas versiones

1. Anuncio en Discussions (plantilla `BETA_ANNOUNCEMENT_TEMPLATE.md`).
2. Correo opcional a los testers activos (solo versión, novedades y enlace).
3. La web se actualiza sola al regenerar `website/js/releases.js`.

## 9. Escalado inicial recomendado (primera beta)

- **3–5 testers**, con al menos **2 dispositivos Android distintos** (gama baja/media
  y una versión Android antigua + una reciente).
- Comprometer: mínimo 1 reporte por tester en la primera semana.
- Reunión de cierre a los 7 días para decidir si se amplía el grupo.
