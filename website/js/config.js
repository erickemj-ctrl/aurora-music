/* ============================================================
   AURORA MUSIC — Configuración del sitio
   >>> ÚNICO ARCHIVO QUE HAY QUE RELLENAR ANTES DE PUBLICAR <<<
   Reemplaza "TU_USUARIO" por el usuario u organización de GitHub.
   (Usuario real ya configurado: erickemj-ctrl)
   No incluir contraseñas, tokens ni datos privados en este archivo.
   ============================================================ */

window.AURORA = (function () {
  var owner = "erickemj-ctrl";   // ← usuario real de GitHub (configurado 2026-12-08)
  var repo = "aurora-music";     // ← confirmar nombre del repositorio

  var repoUrl = "https://github.com/" + owner + "/" + repo;
  var pagesUrl = "https://" + owner.toLowerCase() + ".github.io/" + repo + "/";

  return {
    appName: "AURORA MUSIC",
    tagline: "Tu música, en formato aurora.",
    owner: owner,
    repo: repo,
    repoUrl: repoUrl,
    releasesUrl: repoUrl + "/releases",
    latestUrl: repoUrl + "/releases/latest",
    issuesUrl: repoUrl + "/issues/new/choose",
    discussionsUrl: repoUrl + "/discussions",
    pagesUrl: pagesUrl,

    // Estado real y verificable del proyecto. Editar cuando cambie.
    status: {
      label: "Estado del proyecto: infraestructura preparada · primera beta pendiente de publicación",
      kind: "pending" // "pending" | "live"
    },

    // Requisitos mínimos de la app. Rellenar con datos REALES cuando existan.
    android: "Android 8.0 o superior (confirmar con el equipo de desarrollo)",

    // Correo de contacto: null hasta que se facilite uno público.
    contact: null,

    // Fecha de actualización del contenido (AAAA-MM-DD)
    updated: "2026-12-08"
  };
})();
