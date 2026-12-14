package com.auroramusic.app.ui

import com.auroramusic.app.designsystem.AuroraThemeVariant
import com.auroramusic.app.designsystem.ThemeCatalog
import com.auroramusic.app.domain.theme.ThemeMode

/**
 * Puente entre el modelo de dominio ([ThemeMode], sin dependencias) y el
 * design system ([AuroraThemeVariant], que vive en Compose).
 *
 * **FASE 5B-3.2:** la vía canónica para aplicar cualquier tema es
 * `AuroraTheme(themeMode = …)`, que resuelve el descriptor completo del
 * [ThemeCatalog]. Este puente por variante solo cubre la representación
 * DARK/AMOLED/LIGHT (Previews y compatibilidad): los temas Beta se
 * representan por su luminosidad (`descriptor.isLight`).
 */
fun ThemeMode.toAuroraThemeVariant(): AuroraThemeVariant = when (this) {
    ThemeMode.DARK -> AuroraThemeVariant.DARK
    ThemeMode.AMOLED -> AuroraThemeVariant.AMOLED
    ThemeMode.LIGHT -> AuroraThemeVariant.LIGHT
    else -> if (ThemeCatalog.resolve(this).isLight) {
        AuroraThemeVariant.LIGHT
    } else {
        AuroraThemeVariant.DARK
    }
}
