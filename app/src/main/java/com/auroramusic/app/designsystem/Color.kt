package com.auroramusic.app.designsystem

import androidx.compose.ui.graphics.Color

/**
 * Paleta cruda de AURORA MUSIC — ÚNICA fuente de valores hexadecimales.
 *
 * Regla de la identidad visual: ningún componente de UI declara colores propios;
 * todos referencian estos tokens (directamente o mediante los esquemas semánticos
 * de [AuroraTheme]). Así el sistema permanece centralizado y es gobernable.
 *
 * Personalidad: futurismo, elegancia, exclusividad, premium — nunca neón constante.
 */
object AuroraPalette {

    // ── Negro espacial (base) ────────────────────────────────────────────
    val SpaceBlack = Color(0xFF05060B)   // base opaca del tema Dark (histórico)

    /**
     * P3.3: base plana APROBADA del modo FLAT — `#181C27` exacto,
     * opaco, sin dependencia de portada ni de tintes ambientales.
     *
     * Familia `#171C26` de la referencia (Anton Lapko, Dribbble) con el
     * ajuste aprobado por el usuario (Δ±1 por canal). Es el color raíz de
     * FLAT (esquema `background` + `windowBackground`); no debe usarse en
     * los doce temas históricos ni en widgets.
     */
    val FlatBase = Color(0xFF000000)

    /**
     * P2.6 (alternativa B de R04) / P3.3: token decorativo transparente del
     * modo plano neutro. RGB idéntico a [FlatBase] (`#181C27`) con alfa 0.
     *
     * Las raíces de Inicio/Biblioteca/Buscar/Hotlist componen degradados
     * con `decorDeepBlue.copy(alpha = 0,45–0,50)` sobre el fondo: con
     * `Color.Transparent` (RGB 0) eso resucita un velo oscuro; con este
     * token, el alfa aplicado compone el mismo `#181C27` sobre la base
     * plana y el degradado resulta invisible y uniforme.
     * Solo debe usarse en los tokens decor del descriptor FLAT.
     *
     * P3.3: el RGB cambió de `#05060B` a `#181C27` junto con [FlatBase]
     * para que la composición siga siendo exacta (base y token, mismo RGB).
     */
    val FlatDecorTransparent = Color(0x00000000)
    val PureBlack = Color(0xFF000000)    // superficies auténticas (AMOLED)
    val NebulaBlack = Color(0xFF0A0D1A)  // superficies elevadas (Dark)
    val OledGrey = Color(0xFF0B0B10)     // superficies elevadas (AMOLED)

    // ── Azul profundo (superficies y profundidad) ────────────────────────
    val DeepBlue = Color(0xFF0E1638)
    val DeepBlueBright = Color(0xFF1B2A66)

    // ── Violeta (identidad y acentos) ────────────────────────────────────
    val Violet = Color(0xFF7C5CFF)          // primario Dark/AMOLED
    val VioletSoft = Color(0xFFA996FF)      // texto/acentos sobre oscuro
    val VioletDeep = Color(0xFF5A3BE0)      // primario Light (contraste con blanco)
    val VioletContainer = Color(0xFF2A1F5E)
    val VioletLightContainer = Color(0xFFE7E1FF)
    val OnVioletLightContainer = Color(0xFF2A1F5E)

    // ── Cian (interacción y énfasis) ─────────────────────────────────────
    val Cyan = Color(0xFF38E1FF)
    val CyanDeep = Color(0xFF0093B8)        // secundario Light
    val CyanContainer = Color(0xFF0E3A46)
    val CyanLightContainer = Color(0xFFC9F2FD)
    val OnCyanLightContainer = Color(0xFF003441)

    // ── Magenta (acentos visuales) ───────────────────────────────────────
    val Magenta = Color(0xFFFF4FD8)
    val MagentaDeep = Color(0xFFC72BA6)     // tertiary Light

    // ── Turquesa (estados activos y detalles) ────────────────────────────
    val Turquoise = Color(0xFF2DD4A7)
    val TurquoiseDeep = Color(0xFF0E9B7E)

    // ── Neutros oscuros ──────────────────────────────────────────────────
    val White = Color(0xFFFFFFFF)
    val OnDark = Color(0xFFECEEF6)
    val OnDarkMuted = Color(0xFFA6ACC4)
    val OutlineDark = Color(0xFF3A4160)

    // ── Neutros claros ───────────────────────────────────────────────────
    val OnLight = Color(0xFF14161F)
    val OnLightMuted = Color(0xFF555A6E)
    val OutlineLight = Color(0xFFC4C8D6)
    val SurfaceLight = Color(0xFFF6F7FB)
    val SurfaceLightHigh = Color(0xFFECEEF6)
    val BackgroundLight = Color(0xFFFAFBFF)

    // ── Error (uso mínimo en FASE 3A) ────────────────────────────────────
    val ErrorRed = Color(0xFFFF6B6B)
}
