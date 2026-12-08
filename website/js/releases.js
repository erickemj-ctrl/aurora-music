/* ============================================================
   AURORA MUSIC — Datos de versiones publicadas
   ------------------------------------------------------------
   IMPORTANTE: este array está VACÍO a propósito.
   Aún no existe ninguna beta publicada en GitHub Releases, y
   este proyecto no inventa versiones, compilaciones, fechas,
   tamaños ni hashes.

   Cuando se publique un release REAL, añadir un objeto con este
   formato (el primero es el más reciente):

   {
     version: "0.1.0-beta.1",
     build: 1,
     date: "2026-01-15",           // fecha real de publicación
     size: "24,3 MB",              // tamaño real del APK
     sha256: "abc123...",           // hash real (64 caracteres)
     android: "Android 8.0+",
     url: "https://github.com/erickemj-ctrl/aurora-music/releases/tag/v0.1.0-beta.1",
     notes: ["Novedad real 1", "Novedad real 2"],
     fixed: ["Corrección real 1"],
     known: ["Problema conocido real 1"]
   }

   Ver docs/04_BETA_RELEASE_GUIDE.md y docs/07_VERSIONING_POLICY.md.
   ============================================================ */

window.AURORA_RELEASES = [];

/* ============================================================
   Galería de capturas.
   Vacío hasta que existan capturas REALES de una versión
   funcional. Colocar los archivos en website/assets/images/.
   Formato: { src: "assets/images/archivo.png", alt: "Descripción", caption: "..." }
   ============================================================ */

window.AURORA_GALLERY = [];
