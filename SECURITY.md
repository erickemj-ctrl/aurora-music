# Seguridad de AURORA MUSIC

## Alcance

Esta política cubre:

- La aplicación AURORA MUSIC (APK distribuidas en GitHub Releases).
- Este repositorio de infraestructura (sitio web, documentación y plantillas).

## Reportar una vulnerabilidad

**No abras un Issue público** para vulnerabilidades de seguridad.

Usa uno de estos canales privados:

1. **GitHub Security Advisories** del repositorio
   (*Security → Report a vulnerability*), o
2. El correo de contacto del proyecto cuando esté publicado.

Incluye:

- Versión de AURORA MUSIC afectada.
- Descripción clara del problema y su impacto.
- Pasos de reproducción o prueba de concepto.
- Si detectas una APK alterada, adjunta el hash calculado.

Compromiso de respuesta: **7 días laborables** desde el reporte.

## Políticas

- No se publicarán detalles hasta disponer de una corrección.
- No se recompensarán hallazgos en esta fase beta (sin programa de bounty).
- Los reportes responsables serán reconocidos si así lo solicita su autor.

## Distribución segura

- Única fuente oficial de APK: GitHub Releases de este repositorio.
- Cada APK publica su **SHA-256** en las notas del release.
- Verifica siempre el hash antes de instalar.
- Si el hash no coincide, **no instales** el archivo y repórtalo de forma privada.

## Claves de firma

- Las claves de firma Android **jamás** se almacenan en Git.
- Si una clave llega a exponerse, se considera comprometida, se rotará y se
  notificará a los testers para reinstalar la aplicación.

Más información: `docs/08_SECURITY_GUIDE.md`.
