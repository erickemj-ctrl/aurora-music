/* ============================================================
   AURORA MUSIC — Lógica del sitio (sin dependencias)
   ------------------------------------------------------------
   - Menú móvil
   - Estado del proyecto
   - Renderizado de descargas e historial desde AURORA_RELEASES
   - Galería con visor ampliado (lightbox) accesible
   - Animación de aparición al hacer scroll
   ============================================================ */
(function () {
  "use strict";

  var cfg = window.AURORA || {};
  var releases = window.AURORA_RELEASES || [];
  var gallery = window.AURORA_GALLERY || [];

  function $(sel, ctx) { return (ctx || document).querySelector(sel); }
  function $$(sel, ctx) { return Array.prototype.slice.call((ctx || document).querySelectorAll(sel)); }
  function esc(s) {
    return String(s == null ? "" : s).replace(/[&<>"']/g, function (c) {
      return { "&": "&", "<": "<", ">": ">", '"': '"', "'": "'" }[c];
    });
  }
  function fmtDate(iso) {
    if (!iso) return "—";
    try {
      return new Date(iso + "T00:00:00").toLocaleDateString("es-ES", {
        day: "2-digit", month: "long", year: "numeric"
      });
    } catch (e) { return iso; }
  }

  /* ---------- Menú móvil ---------- */
  function initNav() {
    var toggle = $(".nav-toggle");
    var links = $("#nav-links");
    if (!toggle || !links) return;
    toggle.addEventListener("click", function () {
      var open = links.classList.toggle("open");
      toggle.setAttribute("aria-expanded", open ? "true" : "false");
      toggle.textContent = open ? "✕" : "☰";
    });
    $$("a", links).forEach(function (a) {
      a.addEventListener("click", function () {
        links.classList.remove("open");
        toggle.setAttribute("aria-expanded", "false");
        toggle.textContent = "☰";
      });
    });
  }

  /* ---------- Estado del proyecto / año ---------- */
  function initStatus() {
    $$("[data-status]").forEach(function (el) {
      el.textContent = (cfg.status && cfg.status.label) || "";
    });
    var dot = $(".dot");
    if (dot && cfg.status && cfg.status.kind === "live") dot.classList.add("ok");
    $$("[data-updated]").forEach(function (el) { el.textContent = cfg.updated || "—"; });
    $$("[data-year]").forEach(function (el) { el.textContent = new Date().getFullYear(); });
    $$("[data-app]").forEach(function (el) { el.textContent = cfg.appName || "AURORA MUSIC"; });
    $$("[data-android]").forEach(function (el) { el.textContent = cfg.android || "—"; });
    // Enlaces derivados de la configuración
    $$("[data-link]").forEach(function (a) {
      var key = a.getAttribute("data-link");
      if (cfg[key]) a.setAttribute("href", cfg[key]);
      if (cfg.contact === null && key === "mailto") a.removeAttribute("href");
    });
  }

  /* ---------- Tarjeta de última versión (índice) ---------- */
  function renderLatestPreview() {
    var host = $("#downloads-preview");
    if (!host) return;
    if (!releases.length) {
      host.innerHTML =
        '<div class="empty-state">' +
        "<strong>Aún no hay versiones publicadas</strong>" +
        "<p>La primera beta de " + esc(cfg.appName || "AURORA MUSIC") +
        " aparecerá aquí en cuanto se publique en GitHub Releases. " +
        "Mientras tanto puedes consultar el programa para testers.</p>" +
        '<p style="margin-top:14px"><a class="btn btn-ghost" href="' +
        esc(cfg.releasesUrl || "#") + '">Ver GitHub Releases</a></p>' +
        "</div>";
      return;
    }
    var r = releases[0];
    host.innerHTML = releaseCard(r, true);
    bindDownloadLinks(host);
  }

  /* ---------- Tarjeta de versión ---------- */
  function releaseCard(r, withDetails) {
    var notes = (r.notes || []).map(function (n) { return "<li>" + esc(n) + "</li>"; }).join("");
    var known = (r.known || []).map(function (n) { return "<li>" + esc(n) + "</li>"; }).join("");
    var html =
      '<article class="release">' +
      '<div class="release-head">' +
      "<div><h3>" + esc(cfg.appName || "AURORA MUSIC") + " " + esc(r.version) + "</h3>" +
      '<span class="tag">Beta · compilación ' + esc(r.build) + "</span></div>" +
      '<a class="btn btn-primary" href="' + esc(r.url || cfg.latestUrl || "#") + '" data-download>' +
      "Descargar APK</a>" +
      "</div>" +
      '<div class="release-meta">' +
      meta("Versión", r.version) +
      meta("Fecha de publicación", fmtDate(r.date)) +
      meta("Compilación", r.build) +
      meta("Tamaño del APK", r.size || "—") +
      meta("Sistema operativo", r.android || cfg.android || "—") +
      meta("Tipo", "Pre-release (beta)") +
      "</div>" +
      '<p class="meta-item"><span class="label">SHA-256 del APK</span>' +
      '<span class="value hash">' + esc(r.sha256 || "pendiente") + "</span></p>";
    if (withDetails && notes) html += '<h4 style="margin:18px 0 0">Novedades</h4><ul class="clean">' + notes + "</ul>";
    if (withDetails && known) html += '<h4 style="margin:18px 0 0">Problemas conocidos</h4><ul class="clean">' + known + "</ul>";
    html += "</article>";
    return html;
  }
  function meta(label, value) {
    return '<div class="meta-item"><span class="label">' + esc(label) +
      '</span><span class="value">' + esc(value) + "</span></div>";
  }

  function bindDownloadLinks(root) {
    $$("[data-download]", root).forEach(function (a) {
      a.addEventListener("click", function () {
        // Punto único de registro de descargas (analytics externo: ninguno)
      });
    });
  }

  /* ---------- Página de descargas ---------- */
  function renderDownloads() {
    var host = $("#release-list");
    if (!host) return;
    if (!releases.length) {
      host.innerHTML =
        '<div class="empty-state">' +
        "<strong>Sin publicaciones todavía</strong>" +
        "<p>No existe ninguna versión de " + esc(cfg.appName || "AURORA MUSIC") +
        " publicada. Esta sección se rellena automáticamente con los datos reales de " +
        "GitHub Releases: versión, fecha, compilación, novedades, requisitos, tamaño y SHA-256.</p>" +
        '<p style="margin-top:14px"><a class="btn btn-ghost" href="' +
        esc(cfg.releasesUrl || "#") + '">Ir a GitHub Releases</a></p>' +
        "</div>";
      return;
    }
    host.innerHTML = releases.map(function (r) { return releaseCard(r, true); }).join("");
    bindDownloadLinks(host);
  }

  /* ---------- Historial de versiones ---------- */
  function renderChangelog() {
    var host = $("#timeline");
    if (!host) return;
    if (!releases.length) {
      host.innerHTML =
        '<div class="empty-state"><strong>El historial está vacío</strong>' +
        "<p>Cada versión publicada aparecerá aquí con sus novedades, correcciones y " +
        "problemas conocidos. La fuente de verdad es <code>CHANGELOG.md</code> del repositorio.</p></div>";
      return;
    }
    host.innerHTML = releases.map(function (r) {
      var fixed = (r.fixed || []).map(function (n) { return "<li>" + esc(n) + "</li>"; }).join("");
      return "<li>" +
        '<div><span class="version">' + esc(r.version) + "</span>" +
        '<span class="date">' + esc(fmtDate(r.date)) + " · compilación " + esc(r.build) + "</span></div>" +
        (r.notes && r.notes.length ? '<ul class="clean">' + r.notes.map(function (n) {
          return "<li>" + esc(n) + "</li>";
        }).join("") + "</ul>" : "") +
        (fixed ? '<p style="margin:10px 0 0;color:var(--text-muted)">Corregido: ' +
          (r.fixed || []).map(esc).join(" · ") + "</p>" : "") +
        (r.known && r.known.length ? '<p style="margin:6px 0 0;color:var(--warn)">Conocido: ' +
          (r.known || []).map(esc).join(" · ") + "</p>" : "") +
        "</li>";
    }).join("");
  }

  /* ---------- Tabla resumen de versiones ---------- */
  function renderVersionTable() {
    var body = $("#versions-table");
    if (!body) return;
    if (!releases.length) {
      body.innerHTML = '<tr><td colspan="5" style="color:var(--text-muted)">' +
        "Ninguna versión publicada todavía.</td></tr>";
      return;
    }
    body.innerHTML = releases.map(function (r) {
      return "<tr><td><strong>" + esc(r.version) + "</strong></td>" +
        "<td>" + esc(fmtDate(r.date)) + "</td>" +
        "<td>" + esc(r.build) + "</td>" +
        "<td>" + esc(r.size || "—") + "</td>" +
        '<td><a href="' + esc(r.url || cfg.releasesUrl || "#") + '">Descargar</a></td></tr>';
    }).join("");
  }

  /* ---------- Galería ---------- */
  function renderGallery() {
    var host = $("#gallery");
    if (!host) return;
    var shots = gallery.length
      ? gallery.map(function (g) {
          return '<figure class="shot" tabindex="0" role="button" data-full="' +
            esc(g.src) + '" data-caption="' + esc(g.caption || g.alt || "") + '">' +
            '<img src="' + esc(g.src) + '" alt="' + esc(g.alt || "") + '" loading="lazy">' +
            "</figure>";
        }).join("")
      : '<div class="empty-state" style="grid-column:1/-1">' +
        "<strong>Capturas pendientes</strong>" +
        "<p>Todavía no hay capturas de pantalla reales de una versión funcional de " +
        esc(cfg.appName || "AURORA MUSIC") +
        ". Este espacio se completará con capturas de las betas publicadas; " +
        "no se muestran mockups como si fueran capturas reales.</p></div>";
    // Huecos marcados como pendientes para mantener la composición
    var placeholders = gallery.length ? "" :
      ["Inicio", "Reproductor", "Biblioteca", "Ajustes"].map(function (name) {
        return '<div class="shot" aria-hidden="false"><div class="pending">' +
          "<strong>" + name + "</strong>Captura pendiente</div></div>";
      }).join("");
    host.innerHTML = placeholders + shots;
    initLightbox();
  }

  function initLightbox() {
    var box = $("#lightbox");
    if (!box) return;
    var img = $("#lightbox-img", box);
    var cap = $("#lightbox-caption", box);
    var closeBtn = $(".lightbox-close", box);

    function open(src, caption) {
      if (!src || src.indexOf("pending") === -1 && !/\.(png|jpe?g|webp|gif)$/i.test(src)) {
        // Elementos de "pendiente": no hay imagen real
        return;
      }
      img.src = src;
      img.alt = caption || "Captura de AURORA MUSIC";
      cap.textContent = caption || "";
      box.classList.add("open");
      box.setAttribute("aria-hidden", "false");
      closeBtn.focus();
    }
    function close() {
      box.classList.remove("open");
      box.setAttribute("aria-hidden", "true");
      img.src = "";
    }

    $$('#gallery [data-full]').forEach(function (el) {
      el.addEventListener("click", function () {
        open(el.getAttribute("data-full"), el.getAttribute("data-caption"));
      });
      el.addEventListener("keydown", function (e) {
        if (e.key === "Enter" || e.key === " ") {
          e.preventDefault();
          open(el.getAttribute("data-full"), el.getAttribute("data-caption"));
        }
      });
    });
    closeBtn.addEventListener("click", close);
    box.addEventListener("click", function (e) { if (e.target === box) close(); });
    document.addEventListener("keydown", function (e) {
      if (e.key === "Escape" && box.classList.contains("open")) close();
    });
  }

  /* ---------- Aparición al hacer scroll ---------- */
  function initReveal() {
    var items = $$(".reveal");
    if (!items.length) return;
    if (!("IntersectionObserver" in window) ||
        window.matchMedia("(prefers-reduced-motion: reduce)").matches) {
      items.forEach(function (el) { el.classList.add("visible"); });
      return;
    }
    var io = new IntersectionObserver(function (entries) {
      entries.forEach(function (en) {
        if (en.isIntersecting) {
          en.target.classList.add("visible");
          io.unobserve(en.target);
        }
      });
    }, { threshold: 0.12 });
    items.forEach(function (el) { io.observe(el); });
  }

  /* ---------- Inicio ---------- */
  document.addEventListener("DOMContentLoaded", function () {
    initNav();
    initStatus();
    renderLatestPreview();
    renderDownloads();
    renderChangelog();
    renderVersionTable();
    renderGallery();
    initReveal();
  });
})();
