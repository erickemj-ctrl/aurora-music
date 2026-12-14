# AURORA MUSIC — reglas ProGuard/R8 del módulo app (FASE 3A → P3.7-C24 release firmada)
# Las librerías (Media3, Glance, Coil, DataStore…) ya traen sus consumer-rules.
# El AAR de Spotify App Remote también: protege sus tipos Item del protocolo,
# los locators y ConnectionParams.Builder (verificado en su proguard.txt).

# P3.7-C24: Gson lo usa el JsonMapper del SDK de Spotify para (de)serializar
# los tipos del protocolo por reflexión. Se conserva entero a propósito en la
# beta: el sobrecoste de tamaño es menor que el riesgo de romper el remoto.
-keepattributes Signature, InnerClasses, EnclosingMethod
-keep class com.google.gson.** { *; }
-dontwarn com.google.gson.**

# Campos de los tipos del protocolo (PlayerState y demás): el SDK lee/escribe
# por reflexión vía sus Item; esta regla es la red de seguridad explícita.
-keepclassmembers class com.spotify.protocol.types.** {
    <fields>;
}

# SpotifyLocator instancia ReleaseSpotifyLocator por reflexión
# (Class.forName + getConstructor): R8 eliminaba su constructor vacío y
# el SDK concluía "Spotify no está instalado" en la release. Keep total.
-keep class com.spotify.android.appremote.internal.ReleaseSpotifyLocator { *; }

# Room vía WorkManager (arranca por androidx.startup): la clase generada
# WorkDatabase_Impl se instancia por reflexión y R8 la rompe sin estas
# reglas (crash al abrir la app en la primera release, cazado en el Pixel).
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class androidx.work.impl.WorkDatabase_Impl { *; }

# El AAR referencia clases Jackson y anotaciones base que NO empaqueta
# (en debug tampoco están y App Remote funciona: esas rutas de mapper no se
# ejecutan en nuestro proceso). R8 exige silenciarlas (missing_rules.txt).
-dontwarn com.fasterxml.jackson.databind.deser.std.StdDeserializer
-dontwarn com.fasterxml.jackson.databind.ser.std.StdSerializer
-dontwarn com.spotify.base.annotations.NotNull
