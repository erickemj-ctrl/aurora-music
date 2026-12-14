import java.io.FileInputStream
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    // FASE 3B: KSP procesa Hilt. NO se usa KAPT en ningún punto del proyecto.
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// P3.7-C24: firma release desde keystore.properties (ignorado por git;
// la clave vive fuera del repo en Documents\Aurora_Firmas). Sin ese
// fichero, la release queda sin firmar (solo para quien compila).
val releaseKeystoreProperties = Properties()
val releaseKeystorePropertiesFile = rootProject.file("keystore.properties")
if (releaseKeystorePropertiesFile.exists()) {
    FileInputStream(releaseKeystorePropertiesFile).use {
        releaseKeystoreProperties.load(it)
    }
}
val hasReleaseSigning =
    releaseKeystoreProperties.getProperty("storeFile") != null

android {
    namespace = "com.auroramusic.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.auroramusic.app"
        minSdk = 30
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0-beta.1"
    }

    signingConfigs {
        create("release") {
            if (hasReleaseSigning) {
                storeFile = file(releaseKeystoreProperties.getProperty("storeFile"))
                storePassword = releaseKeystoreProperties.getProperty("storePassword")
                keyAlias = releaseKeystoreProperties.getProperty("keyAlias")
                keyPassword = releaseKeystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

// Sintaxis oficial actual (kotlinlang.org/docs/gradle-compiler-options.html):
// migrar desde android.kotlinOptions deprecado hacia kotlin.compilerOptions.
kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    // FASE 3B: collectAsStateWithLifecycle (recogida con ciclo de vida).
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    // FASE 3B: navegación real (Inicio <-> Biblioteca).
    implementation(libs.androidx.navigation.compose)
    // FASE 3B: persistencia de la preferencia de tema.
    implementation(libs.androidx.datastore.preferences)

    // FASE 3B: Hilt — runtime + integración con ViewModels de Compose.
    implementation(libs.hilt.android)
    implementation(libs.androidx.hilt.navigation.compose)
    // FASE 3B: procesamiento de anotaciones con KSP (no KAPT).
    ksp(libs.hilt.compiler)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)

    debugImplementation(libs.compose.ui.tooling)

    // FASE 3B: pruebas unitarias de ThemeMode y del repositorio de tema.
    testImplementation(libs.junit)
    // P2.6-B-C1: corrutinas de test deterministas (ViewModel). Solo tests.
    testImplementation(libs.kotlinx.coroutines.test)

    // FASE 3C: carátulas locales (MediaStore content://) con fallback visual.
    implementation(libs.coil.compose)

    // FASE 4: motor de reproducción (ExoPlayer) + MediaSessionService.
    // Solo estos dos módulos: sin media3-ui (la UI es propia) y sin
    // módulos añadidos al proyecto (sigue habiendo únicamente :app).
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.session)
    // W1: widget compacto de pantalla de inicio (Jetpack Glance).
    // Sin glance-material3: el Text del core de Glance es suficiente.
    implementation(libs.glance.appwidget)

    // P3.7-C11: Spotify App Remote (SDK oficial). AAR local porque el artefacto
    // no se publica en Maven Central; verificado por SHA-256 al descargarlo
    // (release oficial spotify/android-sdk v0.8.0). Gson: JsonMapper del SDK.
    implementation(files("libs/spotify-app-remote-release-0.8.0.aar"))
    implementation(libs.gson)
}
