AURORA MUSIC — GUÍA DE INSTALACIÓN MANUAL
Entrega: 7E · Biblioteca (lista limpia, categorías y detalle de álbum/artista)
APK de evaluación de usuario — instalación manual en tu teléfono

====================================================================
1. QUÉ CONTIENE ESTA ENTREGA
====================================================================
  - Aurora-Music-7E.apk        (la aplicación)
  - SHA256SUMS.txt             (huella digital del archivo .apk)
  - README-Instalacion.txt     (esta guía)

Versión de la entrega: **7E · Biblioteca**
Identificador del paquete: com.auroramusic.app
El teléfono de referencia de las pruebas fue un dispositivo Android 12;
esta APK es universal (arm64-v8a/armeabi-v7a/x86/x86_64) y requiere
Android con API 30 o superior.

Esta APK NO viene de Google Play. La instalación es manual y la realiza
usted. En el Pixel NO está instalada todavía: instálela siguiendo los
pasos siguientes.

====================================================================
2. CÓMO LOCALIZAR Y COPIAR LA APK AL TELÉFONO
====================================================================
1. En el ordenador, entra en la carpeta de esta entrega:
     Proyecto Aurora\Entregas\APK\7E-Biblioteca\
2. Copia el archivo Aurora-Music-7E.apk al teléfono.
   Opciones sencillas:
     - Cable USB: conecta el teléfono, copia el archivo a "Descargas".
     - Nube: sube el archivo a Google Drive/Dropbox y descárgalo en el teléfono.
     - Correo: envíate el archivo y ábrelo en el teléfono.

====================================================================
3. CÓMO PERMITIR LA INSTALACIÓN (una sola vez)
====================================================================
Al abrir el archivo .apk, Android mostrará un aviso de que no está
permitido instalar aplicaciones de esta fuente. Para permitirlo:

  1. Android te llevará a "Instalar aplicaciones desconocidas".
  2. Activa "Permitir desde esta fuente" para el gestor de archivos o el
     navegador que uses (p. ej. "Archivos" o Chrome).
  3. Vuelve atrás y continúa con la instalación.

(Si no te lleva automáticamente: Ajustes > Aplicaciones > Acceso especial
de aplicaciones > Instalar aplicaciones desconocidas > elige la app
desde la que abres el .apk > activa el permiso.)

====================================================================
4. CÓMO INSTALAR — IMPORTANTE ANTES DE DESINSTALAR
====================================================================
Si ya tienes una versión anterior de AURORA MUSIC instalada (p. ej. la
entrega 7D-2B.2.8):

  **NO la desinstales primero.** Instala esta versión ENCIMA de la
  anterior. Así se conservan tus datos locales (preferencias, tema,
  ordenación de la biblioteca, etc.).

Esta entrega 7E lleva la MISMA firma digital que la entrega 7D-2B.2.8,
por lo que Android puede actualizarla encima sin borrar datos
(mismo applicationId y misma clave de firma; ver sección 6).

Si es la primera instalación, simplemente pulsa "Instalar" y luego
"Abrir".

====================================================================
5. CÓMO COMPROBAR QUE FUNCIONA (puntos a probar en 7E)
====================================================================
1. Abre AURORA MUSIC y ve a **Biblioteca** (barra inferior).
2. Las filas de canciones se ven como una lista limpia, sin cajas:
   portada, título, artista y duración.
3. Toca una canción: debe reproducirse y aparecer el mini reproductor.
4. En "Secciones", toca **Canciones**: lleva a la colección completa.
5. Toca **Álbumes**: se abre la pantalla de álbumes con datos reales.
   Toca un álbum: se abre su detalle con sus canciones (sin reproducir
   automáticamente al abrirlo).
6. Toca **Artistas**: se abre la pantalla de artistas. Toca un artista:
   se abre su detalle con sus canciones.
7. Desde un detalle, toca una canción: debe reproducirse.
8. Prueba el regreso (botón atrás): detalle → lista → Biblioteca.
9. Prueba el mini reproductor (play/pausa, siguiente) y abrir el
   reproductor completo tocando la barra.

Si todo eso funciona, la instalación es correcta.

====================================================================
6. NOTA TÉCNICA SOBRE LA FIRMA — CONTINUIDAD DEBUG (LEER)
====================================================================
Esta APK está firmada con una clave de **depuración local** (Android
Debug, certificado SHA-256:
2bfd2e5ff68ed8a2224c008d3cdb68cc0f2e5daf19eff92679e2092297ed9cef).

Implicaciones:
  - Es la **misma firma** que la entrega 7D-2B.2.8: por eso puede
    instalarse ENCIMA de aquella sin desinstalar y sin perder datos.
  - Mientras las versiones siguientes se firmen con la MISMA clave,
    podrán actualizarse encima sin perder datos.
  - Si una versión futura se firma con otra clave distinta, Android
    NO permitirá actualizarla encima: habría que desinstalar la
    anterior (y se perderían los datos locales).
  - La clave de depuración vive en el entorno local que generó la APK.
    Debe conservarse para mantener la continuidad de firma.

No se comparte ni se entrega el keystore privado en esta carpeta.

Esta es una APK de EVALUACIÓN. No está publicada en Google Play.

====================================================================
7. CÓMO INFORMAR DE ERRORES O PROBLEMAS
====================================================================
Si algo falla, anota y comunica:
  1. Qué estabas haciendo (qué pantalla, qué tarjeta/botón, qué canción).
  2. Qué esperabas y qué pasó en realidad.
  3. El mensaje de error exacto, si aparece.
  4. La versión: **7E · Biblioteca**
     (huella SHA-256 del .apk indicado en SHA256SUMS.txt).

====================================================================
FIN DE LA GUÍA
====================================================================
