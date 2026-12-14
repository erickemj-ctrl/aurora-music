package com.auroramusic.app.domain.theme

/**
 * Preferencia de tema de AURORA MUSIC.
 *
 * Modelo de dominio PURO: no importa Android ni Compose, de modo que pueda
 * probarse en una JVM normal (FASE 3B, `app/src/test`).
 *
 * El valor de persistencia ([storageValue]) es estable: cambiarlo rompería la
 * preferencia ya guardada por los usuarios.
 */
enum class ThemeMode(val storageValue: String) {
    /** Negro espacial (#05060B) — tema por defecto. */
    DARK("dark"),

    /** Negro auténtico (#000000) — identidad AMOLED propia, no es "oscuro" renombrado. */
    AMOLED("amoled"),

    /** Superficies claras conservando la identidad violeta/cian. */
    LIGHT("light"),

    // ── Temas Beta (FASE 5B-3.2) — IDs nuevos, sin colisión con los originales ──

    /** Midnight Core — identidad «Instrumentación orbital». */
    MIDNIGHT_CORE("midnight_core"),

    /** Black Infinity — identidad de negro auténtico con acento menta. */
    BLACK_INFINITY("black_infinity"),

    /** Arctic Silver — identidad «Editorial polar» (tema claro). */
    ARCTIC_SILVER("arctic_silver"),

    /** Cosmic Pulse — identidad «Vórtice neón» violeta. */
    COSMIC_PULSE("cosmic_pulse"),

    /** Northern Lights — identidad «Luz boreal» turquesa. */
    NORTHERN_LIGHTS("northern_lights"),

    // ── Temas Premium (FASE 7B) — Premium Visual Pack V4 ─────────────────

    /** Aurora Luxe — identidad «Cristal iridiscente». */
    AURORA_LUXE("aurora_luxe"),

    /** Polar Pulse — identidad «Precisión glacial». */
    POLAR_PULSE("polar_pulse"),

    /** Boreal Harmony — identidad «Luz orgánica». */
    BOREAL_HARMONY("boreal_harmony"),

    /** Solar Veil — identidad «Elegancia dorada». */
    SOLAR_VEIL("solar_veil"),

    /**
     * P2.4: identidad ambiental única de la aplicación (AURORA Light of the
     * nights). La app se resuelve siempre a este modo (mapeo M-A en la capa
     * de presentación); `theme_mode` jamás se reescribe a este valor y los
     * widgets nunca lo almacenan: solo existe en memoria/sesión.
     */
    AMBIENT("ambient"),

    /**
     * P2.6: apariencia plana neutra de la aplicación (fondo oscuro uniforme
     * sin colores de portadas). Forma interna de la app junto a [AMBIENT]:
     * `theme_mode` jamás se reescribe a este valor; solo existe en
     * memoria/sesión, seleccionado por la preferencia `ambient_enabled`.
     */
    FLAT("flat");

    companion object {
        /** Tema inicial: DARK, tanto al primer arranque como ante cualquier fallo de lectura. */
        val DEFAULT: ThemeMode = DARK

        /**
         * Convierte el valor persistido en el tema correspondiente.
         *
         * Cualquier valor desconocido, corrupto o ausente (`null`) degrada de
         * forma segura a [DEFAULT] en lugar de fallar.
         */
        fun fromStorageValue(value: String?): ThemeMode =
            entries.firstOrNull { it.storageValue == value } ?: DEFAULT

        /**
         * P2.6: los doce temas históricos persistibles en `theme_mode`.
         * Son exclusivamente los temas de los widgets. Allowlist explícita
         * (nunca derivada por exclusión): un valor interno futuro no se
         * vuelve persistible por accidente, y añadir un tema de widget
         * exige incorporarlo aquí a conciencia.
         */
        val WIDGET_THEME_MODES: Set<ThemeMode> = setOf(
            DARK, AMOLED, LIGHT,
            MIDNIGHT_CORE, BLACK_INFINITY, ARCTIC_SILVER, COSMIC_PULSE, NORTHERN_LIGHTS,
            AURORA_LUXE, POLAR_PULSE, BOREAL_HARMONY, SOLAR_VEIL,
        )

        /**
         * P3.7-C23: temas de widget ofrecidos en el selector (curación a 5).
         * Los otros siete históricos quedan archivados: sus valores ya
         * guardados se siguen leyendo (ver [curatedWidgetMode]) pero no se
         * ofrecen ni se escriben nuevos. Subconjunto de
         * [WIDGET_THEME_MODES]; [WIDGET_THEME_MODES] no cambia (compatibilidad
         * de almacenamiento y de tests de catálogo).
         */
        val WIDGET_SELECTOR_MODES: Set<ThemeMode> = setOf(
            DARK, AMOLED, LIGHT, NORTHERN_LIGHTS, AURORA_LUXE,
        )

        /**
         * P3.7-C23: tema de widget efectivo. Los curados se devuelven tal
         * cual; los archivados migran al curated más cercano sin reescribir
         * el valor guardado (la migración ocurre al leer); los internos
         * (`AMBIENT`/`FLAT`, nunca persistidos) degradan a [DEFAULT] a la
         * defensiva.
         */
        fun curatedWidgetMode(mode: ThemeMode): ThemeMode {
            if (mode in WIDGET_SELECTOR_MODES) return mode
            return when (mode) {
                MIDNIGHT_CORE -> DARK
                BLACK_INFINITY -> AMOLED
                ARCTIC_SILVER, POLAR_PULSE -> LIGHT
                COSMIC_PULSE, SOLAR_VEIL -> AURORA_LUXE
                BOREAL_HARMONY -> NORTHERN_LIGHTS
                else -> DEFAULT
            }
        }

        /**
         * P2.6: modos internos de apariencia de la aplicación. Nunca
         * persistibles en `theme_mode`; los selecciona la preferencia
         * independiente `ambient_enabled` en la capa de presentación.
         */
        val INTERNAL_MODES: Set<ThemeMode> = setOf(AMBIENT, FLAT)
    }
}
