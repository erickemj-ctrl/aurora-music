/* ============================================================
   AURORA MUSIC — Configuración del sitio
   ============================================================ */

window.AURORA = (function () {
  var owner = "erickemj-ctrl";
  var repo = "aurora-music";
  var repoUrl = "https://github.com/" + owner + "/" + repo;
  var pagesUrl = "https://" + owner.toLowerCase() + ".github.io/" + repo + "/";

  // Base URL para imágenes: se adapta a pages/ o raíz.
  var imgBase = (function () {
    var p = window.location.pathname;
    return p.indexOf("/pages/") >= 0 ? "../assets/images/" : "assets/images/";
  })();

  window.AURORA_GALLERY = [
    {
      src: imgBase + "screen-home.png",
      title: "Inicio",
      desc: "Hero dinámico con fondo aurora, canciones recientes, carrusel de álbumes y géneros.",
      caption: "Inicio — hero dinámico con fondo aurora"
    },
    {
      src: imgBase + "screen-player.png",
      title: "Reproductor",
      desc: "Full Player con carátula protagonista, VU-meter, controles y letra.",
      caption: "Reproductor — carátula, VU-meter y controles"
    },
    {
      src: imgBase + "screen-library.png",
      title: "Biblioteca de Spotify",
      desc: "Tiles compactos, buscador y acceso a playlists, álbumes y artistas.",
      caption: "Biblioteca de Spotify — tiles compactos"
    },
    {
      src: imgBase + "screen-genres.png",
      title: "Géneros y estados de ánimo",
      desc: "Acceso rápido por género con tiles de colores premium.",
      caption: "Géneros — acceso rápido por estilo"
    },
    {
      src: imgBase + "screen-settings.png",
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
      label: "Estado del proyecto: 0.1.0-beta.1 publicada",
      kind: "live"
    },
    android: "Android 11 (API 30) o superior",
    contact: null,
    updated: "2026-12-14"
  };
})();
