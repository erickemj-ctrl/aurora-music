// AURORA MUSIC — raíz del proyecto (FASE 3A; ampliada en FASE 3B)
// Los plugins se declaran aquí con `apply false`; cada módulo los aplica.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    // FASE 3B
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
}
