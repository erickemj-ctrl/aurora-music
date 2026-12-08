# Contribuir a AURORA MUSIC

Gracias por tu interés. Este repositorio contiene la **infraestructura pública** del
proyecto (sitio oficial, documentación y plantillas).

## Tipos de contribución

| Tipo | Cómo |
|---|---|
| Reportar un error de la app | Plantilla **Bug Report** (Issues) |
| Proponer una mejora | Plantilla **Feature Request** (Issues) |
| Compartir impresiones | Plantilla **General Feedback** o Discussions |
| Corregir documentación | Pull Request sobre `docs/` |
| Mejorar el sitio web | Pull Request sobre `website/` |

## Normas

1. **No subir código fuente de la aplicación**, claves de firma, APK ni credenciales.
2. Usar las plantillas de Issue; los Issues sin plantilla se cerrarán con indicación.
3. No publicar datos personales propios ni de terceros (incluidas capturas con datos).
4. Mantener el tono respetuoso.
5. Las funcionalidades que se anuncian en el sitio deben estar **confirmadas**.

## Cambios en el sitio

```powershell
cd .\website\
python -m http.server 8080   # previsualizar en http://localhost:8080
```

- Comprobar PC y móvil (320 px – 1920 px).
- No introducir dependencias de pago ni CDNs externas sin autorización.
- Actualizar `docs/09_WEBSITE_CONTENT.md` si cambia la estructura de contenido.

## Commits

Formato recomendado: `tipo: descripción corta`

```
docs: corrige enlace de la guía de beta
website: añade sección de FAQ
changelog: registra 0.1.0-beta.1
```

## Licencia

Ver [LICENSE](LICENSE). Todo derechos reservados salvo autorización expresa.
