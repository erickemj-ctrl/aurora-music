# Informe W2.6 — Evolución visual integral de widgets Small, Medium y Large

- **APK W2.6**: `Entregas\W2.6_Evolucion_Visual_Widgets\Aurora-Music-W2.6.apk`
  — SHA-256 `C468D3AC29092F855498F9BBD3B2603351FD012203EDF045479D707FE65A0B5C`,
  84.567.200 bytes, firma debug (cert. SHA-256
  `2bfd2e5ff68ed8a2224c008d3cdb68cc0f2e5daf19eff92679e2092297ed9cef`, vía
  `apksigner verify --print-certs`). Idéntica a la instalada y validada en el
  Xiaomi (pull de `base.apk`). No sobrescribe ninguna entrega anterior.
- **Evidencias**: `Documents\W2.6_Evolucion_Visual_Widgets\evidencias\`.
- **Estado**: **implementada y validada en Xiaomi, pendiente de validación
  Pixel** (§M). No se declara W2.6 globalmente cerrada.

## A. Resumen ejecutivo

Evolución visual aplicada en el orden Medium → Large → Small con tests y
validación física por subfase. Resultados en el Xiaomi: Medium con carátula
dinámica por presupuesto (96 dp a 283×205, 56 dp a 208×205 con texto más
ancho que antes), Large con carátula hasta 148 dp en alto y controles a todo
el ancho, Small anclado arriba con carátula proporcional (77–90 dp según
superficie). Sin tocar artwork (384 px), temas, colector ni motor.

## B. Backup y verificación de integridad

- **Backup externo real** (corrige la no conformidad de C4-A3):
  `C:\Users\erick\Documents\W2.6_backup_externo\` (**fuera** del proyecto),
  con las copias de `AuroraWidget.kt` y los dos tests de widgets,
  `hashes_antes.txt` y verificación byte a byte **3/3 OK** antes de editar.
- Inspección inicial: repo idéntico a W2.5 (hashes iniciales = finales W2.5),
  APK W2.5 intacta (`FA9891E1…`), Xiaomi `joyeuse` con la W2.5 instalada y
  ~1,9 GB libres (sin limpiezas; la instalación deja ~1,8 GB).

## C. W2.6-M1 Medium — PASS

- Fórmula por presupuesto (§5.2 de la autorización):
  `min(útilAlto×0,62, útilAlto−77, útilAncho−126)` clamp [56,128].
  La contradicción dimensional de la SPEC queda resuelta como allí se
  definió: mínimo de referencia de columna **96 dp** (a 208 dp resultan
  104 dp; 110 dp solo cuando la geometría lo permite, p. ej. 283 dp ⇒ 139 dp).
  Algoritmo: predicado Medium→Small sin cambios (no hizo falta).
- JVM: casos 208×205→56, 283×205→96, 283×318→125, 356×318→128 en verde.
- Físico Xiaomi: 283×205 carátula 96 dp sin recortes
  (`Xiaomi_Medium_M1_283.png`); 208×205 carátula 56 dp y texto 104 dp
  (`Xiaomi_Medium_M1_208.png`); título largo `AUD-20260128-WA0002` a
  2 líneas limpio con barra/tiempos/controles
  (`Xiaomi_Medium_M1_titulo_largo2.png`). Alto 318 en físico: **no probado**
  (el Mediano ocupa las filas 5–6; el dock bloquea crecer — caso cubierto
  por JVM).

## D. W2.6-M2 Large — PASS (con reserva de inmediatez)

- Fórmula: `min(útilAlto−61, útilAncho−176, 160)` clamp [92,160];
  `grandeUsesMediumLayout` por ancho (<320 dp), equivalente hoy al umbral
  por columna; controles a todo el ancho (sin offset). `familyArtworkMaxPx`
  **sin tocar (384 px)**, sin cambios en `WidgetArtwork.kt`.
- JVM: 356×205→112 (sin cambio), 356×318→148, umbral 320 dp exacto.
- Físico Xiaomi a 356×318: carátula 148 dp, eyebrow, columna legible,
  barra en columna, controles distribuidos a todo el ancho operativos
  (`Xiaomi_Large_M2_356x318.png`). Transición a Mediana al estrechar:
  **vía toque en control** (`…_estrechado_tras_play.png`, carátula Mediana
  125 dp a 283×318 —también valida la fórmula Medium en alto—); la
  recomposición **en vivo inmediata no se observó** en esa dirección
  dentro de las ventanas de captura (latencia de sesión del host, ya
  documentada en W2.5), aunque la recuperación a Grande al ensanchar sí se
  observó sin tocar controles en una ocasión
  (`Xiaomi_Large_M2_reensanchado.png`). Nominal 205 dp en físico: no
  alcanzable desde la colocación actual (Y↓ rechazado por el host); la
  fórmula da 112 dp idénticos a W2.5 (JVM).
- Sin errores Binder observados (logcat sin nuevos FATAL tras el fix de
  W2.5; el único FATAL del buffer es el de 11:44, anterior y corregido).

## E. W2.6-M3 Small — PASS

- Fórmula `min(clamp(útilAlto×0,52,64,104), clamp(útilAncho−8,64,104))`
  (con redondeo a dp entero — un fallo inicial de test por coma flotante
  se corrigió así, no relajando la expectativa) y pila anclada arriba
  (sin spacer superior). Rama solo-carátula intacta.
- JVM: 135×205→90, 180×180→77, 216×205→90.
- Físico: recolocado tras purga (§F) con pila arriba y carátula
  proporcional, título/artista legibles, sin recortes
  (`Xiaomi_Small_M3_reanadido.png`). El caso 135×205 físico previo a la
  purga (C3) no se reprodujo tras la recolocación (bounds UIAutomator no
  re-medidos; visualmente ~77–90 dp según superficie colocada).

## F. Regresión integral

- **JVM**: corrida final **275/275 en verde** (baseline W2.5: 274; +1 test
  nuevo de Large). Registro honesto de la inestabilidad H-W1-03
  (`HotlistRepositoryTest`, ajena a widgets): en la fase M1 la suite falló
  en 2 ejecuciones (1 y 2 tests de Hotlist, distintos cada vez) y pasó en
  la tercera; los tests de widgets pasaron en todas. No se modificó
  Hotlist para «arreglarla».
- **Build**: `assembleDebug` OK (solo warnings preexistentes de deprecación
  de `hiltViewModel` en pantallas no tocadas).
- **Físico Xiaomi (build final `C468D3AC…`)**: blur ambiental a toda la
  tarjeta en las tres familias; frescura sin tocar widgets (probada en M1
  con el mismo colector sin cambios desde W2.5); controles exactos por
  bounds (M2) sin abrir la app; resize X con recomposición; fondo.
- **Force-stop / relanzamiento**: tras force-stop el host conserva la
  última imagen (Ezio 3:59); al relanzar y reproducir, el colector
  resincroniza (`Xiaomi_Medium_R_force_stop.png` →
  `Xiaomi_Medium_R_recuperado.png`). Sin autoplay ni segunda sesión.
- **Hotlist**: 16 entradas intactas (pb verificado). **Tema**: Arctic
  Silver (sin cambios); contraste ×12 cubierto por la suite JVM, spot
  físico solo Arctic. **TalkBack: NOT TESTED** (sin sesión real).

## G. Resultados JVM (detalle)

| Suite | Resultado |
|---|---|
| `WidgetFamilyResponsiveTest` (predicados, presupuestos M1/M2/M3, viñeta, clave de frescura) | PASS |
| `WidgetLayoutTierTest` (tiers heredado) | PASS (sin cambios) |
| `WidgetThemeResolutionTest` (contraste 12 temas) | PASS (incluida en la suite) |
| Suite completa final | **275 tests, 0 fallos** |
| Media3 aislado | No reejecutado (sin dependencias tocadas; hashes del motor intactos) |

## H. Build y APK

- Ruta: `app\build\outputs\apk\debug\app-debug.apk` →
  `Entregas\W2.6_Evolucion_Visual_Widgets\Aurora-Music-W2.6.apk`
  (copia verificada byte a byte: mismo SHA-256).
- Tamaño 84.567.200 bytes; firma debug `2bfd2e5f…` (misma identidad que
  W2.4/W2.5: actualizable sin perder datos).
- Instalada en Xiaomi y verificada por pull (`C468D3AC…`).

## I. Validación física Xiaomi (resumen por familia)

- **Small**: anclado arriba, carátula proporcional, legible, sin recortes.
- **Medium**: 283×205 (96 dp) y 208×205 (56 dp/texto 104 dp) PASS;
  título largo PASS; alto 318 POR JVM (dock bloquea Y↑ en su página).
- **Large**: 356×318 (148 dp, controles a todo el ancho) PASS;
  356×205 por fórmula (inalcanzable desde la colocación actual);
  transición a Mediana vía control PASS; en-vivo al ensanchar observado
  una vez, al estrechar no dentro de ventana (latencia del host).
- **Comunes**: blur, frescura, controles, vacío/recuperación, resize X.

## J. Archivos modificados y hashes

| Archivo | SHA-256 final |
|---|---|
| `ui/widget/AuroraWidget.kt` | `3C0EC0DE79E6DBC83D1778B4F61D7D60FC66CDA22A6D3AC83E74A7F824FAC9EC` |
| `test/.../WidgetFamilyResponsiveTest.kt` | `F18F7A40256F800B917230D5ED95AC6A11ED2543E401F0F37882E7EE27BD7C0B` |

`WidgetLayoutTierTest.kt` se respaldó pero **no necesitó edición** (su
caso de `widgetActualSize` sigue válido con la lógica W2.5).

## K. Archivos protegidos y confirmación de integridad

- Protegidos del inventario W2.5 (26 entradas): únicas diferencias =
  `WidgetActions.kt`, `WidgetArtwork.kt`, `aurora_widget_medium_info.xml`
  (whitelist **W2.5**, no tocados en W2.6; sus hashes actuales son los
  finales de W2.5). Ningún archivo protegido nuevo modificado en W2.6.
- Backup externo verificado (3/3 byte a byte) y recuperable en
  `C:\Users\erick\Documents\W2.6_backup_externo\`.
- Entregas W2.4 (`BA8E8067…`) y W2.5 (`FA9891E1…`) intactas y no
  sobrescritas. Pixel: no usado en W2.6 (solo constaba conectado al
  inicio; ni ADB ni instalación sobre él).

## L. Reservas y limitaciones

1. **Pixel completo NOT TESTED** (sin autorización en esta fase): previews,
   blur, resize, frescura, temas y TalkBack pendientes de la sesión §M.
2. **Inmediatez de la recomposición al redimensionar**: observada a veces
   en segundos y a veces no dentro de la ventana de captura (worker de
   sesión/WorkManager + políticas MIUI). La transición funcional existe
   (vía sesión de resize/acción) pero su latencia depende del host.
3. **Y↓ bajo 2 filas**: sigue rechazado por el host en Xiaomi; las ramas
   por alto bajo ya no se prometen (§C/D de la SPEC).
4. **Mediano→Pequeña por ancho**: predicado correcto por JVM; en Xiaomi
   el escalón mínimo aceptado (208 dp) no entra en la ventana.
5. **Progreso continuo**: foto por trigger (decisión por defecto de la
   SPEC; sin refresco de 5 s). La barra se congela entre triggers.
6. **H-W1-03** `HotlistRepositoryTest`: intermitente entre ejecuciones
   (visto en M1: dos corridas con fallos solo ahí, tercera limpia).
7. **Pequeño purgado por MIUI** en una de las reinstalaciones de la fase:
   recolocado manualmente por arrastre ADB (con la misma técnica de
   W2.5-C); las 4 instancias quedaron enlazadas al cierre.
8. **Almacenamiento Xiaomi** al 99 % (~1,8 GB libres): suficiente para
   esta validación, justo para futuras instalaciones.
9. **TalkBack** sin sesión real; **12 temas** solo por JVM + spot Arctic.

## M. Estado de preparación para validación Pixel

- APK W2.6 identificada y lista para instalar en el Pixel (misma firma
  debug: actualiza sobre la W2.4 instalada conservando datos/sesión).
- Checklist para esa sesión (cuando el usuario conecte y autorice):
  instalación por ADB + hash por pull; previews de las 4 fichas; blur en
  Small/Medium/Large con la miniatura DJI; frescura al cambiar de pista
  desde la app (biblioteca de 1 pista: limitarse a play/parada y vacío);
  resize X en vivo del Grande con captures a 3–4 s y ≥15 s; controles con
  bounds exactos; tema Solar Veil; TalkBack solo si se autoriza sesión.
- Hasta entonces, **W2.6 queda implementada y validada en Xiaomi,
  pendiente de Pixel**. La decisión de cierre global es del usuario.

## Incidencias registradas en esta ejecución

- Dos corridas completas con fallos **solo** en `HotlistRepositoryTest`
  (H-W1-03) y una tercera limpia (275/275): registrado, sin tocar Hotlist.
- Un test nuevo falló por redondeo de coma flotante (89,96≠90 dp):
  corregido redondeando en la implementación, no relajando el test.
- La reinstalación de la build final purgó la instancia Pequeña en MIUI;
  se recolocó por bandeja y se verificó (4/4 instancias al cierre).
- El arrastre sintético del tirador derecho del Pequeño no lo agarró en
  dos intentos (resuelto con la recolocación por bandeja).
