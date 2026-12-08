# Contenido del sitio web (fuente de verdad editorial)

Estado: **Generado**. El sitio completo está en `website/`.

---

## 1. Dirección visual

| Elemento | Decisión |
|---|---|
| Fondo | Negro profundo AMOLED `#000000` / `#05060a` |
| Acentos | Cian eléctrico `#22d3ee` → violeta `#8b5cf6` (gradientes) |
| Tarjetas | `#0d0f16` con borde `rgba(255,255,255,.08)`, radio 16–20 px |
| Tipografía | Sistema (`Segoe UI`, `Roboto`, `Inter` fallback) → sin dependencias externas |
| Efectos | Glow moderado en hero y botones, transiciones 150–300 ms |
| Animaciones | Fade-in al hacer scroll (IntersectionObserver), desactivadas con `prefers-reduced-motion` |
| Responsive | Mobile-first; breakpoints 640 / 900 / 1200 px |
| Accesibilidad | Contraste AA, foco visible, `alt` en imágenes, navegación por teclado, lightbox accesible |

**Sin dependencias de pago ni CDNs externas**: todo funciona con archivos locales,
requisito para un sitio gratuito y mantenible.

## 2. Estructura de páginas

| Página | Contenido |
|---|---|
| `index.html` | Hero + estado del proyecto + características + galería + beta + descargas + soporte |
| `pages/downloads.html` | Versión actual, fecha, build, novedades, requisitos, tamaño, enlace, SHA-256, instalación |
| `pages/changelog.html` | Historial completo de versiones |
| `pages/beta.html` | Qué es la beta, qué se espera, cómo reportar, cómo recibir versiones |
| `pages/gallery.html` | Capturas con visor ampliado (lightbox) |
| `pages/support.html` | FAQ, reporte de errores, sugerencias, contacto |

## 3. Datos dinámicos (único punto a editar)

### `website/js/config.js`

```js
owner: "erickemj-ctrl",   // ← usuario configurado
repo:  "aurora-music", // ← confirmar
status: "..."           // estado textual del proyecto
```

### `website/js/releases.js`

Array `RELEASES` con un objeto por versión publicada. **Hoy está vacío a propósito.**

```js
{
  version: "0.1.0-beta.1",       // ← solo cuando exista el release real
  build: 1,
  date: "AAAA-MM-DD",
  size: "0 MB",
  sha256: "...",
  android: "Android 8.0+",
  url: "https://github.com/OWNER/aurora-music/releases/latest",
  notes: ["..."],
  fixed: ["..."],
  known: ["..."]
}
```

Reglas:
- **No inventar versiones, fechas, tamaños ni hashes.**
- La web muestra "Sin publicaciones todavía" mientras `RELEASES` esté vacío.
- Mantener el orden: el primero es el más reciente.

## 4. Sección Características

Como todavía no hay documentación confirmada de funcionalidades, la sección usa
**tarjetas marcadas como "Pendiente de confirmación"** con un aviso visible:

> Esta sección se completará con las funcionalidades confirmadas en la
> documentación oficial de AURORA MUSIC.

Cuando exista la documentación: editar `website/index.html` (bloque `#caracteristicas`)
y sustituir cada tarjeta por una funcionalidad real, sin exagerar.

## 5. Sección Galería

- `website/assets/images/` está preparada y **vacía** (solo `README.md` de instrucciones).
- La galería muestra marcos con el texto **"Captura pendiente"**.
- Al añadir capturas reales, listarlas en `website/js/main.js` (array `GALLERY`).
- **Prohibido** usar mockups como si fueran capturas de una versión funcional.

Nombres sugeridos para las capturas reales:

```
home-0.1.0-beta.1.png
player-0.1.0-beta.1.png
library-0.1.0-beta.1.png
settings-0.1.0-beta.1.png
```

## 6. Textos institucionales

- Nombre comercial: **AURORA MUSIC**.
- Tono: profesional, cercano, sin promesas exageradas.
- No se afirma que nada esté "terminado": el estado real del proyecto se muestra en el
  hero (`config.js → status`).
- Los enlaces de contacto reales se añaden en `config.js → contact` cuando se faciliten;
  mientras tanto se apunta a GitHub Issues.

## 7. Cómo actualizar el sitio

| Cambio | Archivo |
|---|---|
| Estado del proyecto | `website/js/config.js` |
| Nueva versión publicada | `website/js/releases.js` + `CHANGELOG.md` |
| Características confirmadas | `website/index.html` (§ características) |
| Capturas | `website/assets/images/` + array `GALLERY` en `main.js` |
| FAQ | `website/pages/support.html` |
| Textos de beta | `website/pages/beta.html` |

Commit + push → el workflow de Pages publica automáticamente.
