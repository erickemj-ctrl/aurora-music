/* ============================================================
   AURORA MUSIC — Configuración del sitio
   >>> ÚNICO ARCHIVO QUE HAY QUE RELLENAR ANTES DE PUBLICAR <<<
   No incluir contraseñas, tokens ni datos privados en este archivo.
   ============================================================ */

window.AURORA = (function () {
  var owner = "erickemj-ctrl";
  var repo = "aurora-music";
  var repoUrl = "https://github.com/" + owner + "/" + repo;
  var pagesUrl = "https://" + owner.toLowerCase() + ".github.io/" + repo + "/";

  // Galería de capturas reales (verificadas en dispositivo, 2026-12-14).
  window.AURORA_GALLERY = [
    {
      src: "assets/images/screen-home.png",
      title: "Inicio",
      desc: "Hero dinámico con fondo aurora, canciones recientes, carrusel de álbumes y géneros.",
      caption: "Inicio — hero dinámico con fondo aurora"
    },
    {
      src: "assets/images/screen-player.png",
      title: "Reproductor",
      desc: "Full Player con carátula protagonista, VU-meter, controles completos y letra integrada.",
      caption: "Reproductor — carátula, VU-meter y controles"
    },
    {
      src: "assets/images/screen-library.png",
      title: "Biblioteca de Spotify",
      desc: "Tiles compactos con carátulas, buscador y acceso a playlists, álbumes y artistas.",
      caption: "Biblioteca de Spotify — tiles compactos"
    },
    {
      src: "assets/images/screen-genres.png",
      title: "Géneros y estados de ánimo",
      desc: "Acceso rápido por género con tiles de colores estilo premium.",
      caption: "Géneros — acceso rápido por estilo"
    },
    {
      src: "assets/images/screen-settings.png",
      title: "Ajustes",
      desc: "Configuración completa: apariencia, reproducción, Spotify y crossfade.",
      caption: "Ajustes — configuración completa"
    }
  ];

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
    status: {
      label: "Estado del proyecto: 0.1.0-beta.1 lista — publicación inminente",
      kind: "pending"
    },
    android: "Android 11 (API 30) o superior",
    contact: null,
    updated: "2026-12-14"
  };
})();
