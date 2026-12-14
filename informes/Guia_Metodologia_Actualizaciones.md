# Guía de Metodología — Futuras actualizaciones de AURORA MUSIC

**Propósito:** Estandarizar cómo se trabaja en cada fase para mantener calidad, evidencia y consistencia.  
**Alcance:** Toda modificación de código, UI, documentación o infraestructura.

---

## 1. Protocolo obligatorio por fase

```
┌─────────────┐    ┌─────────────┐    ┌─────────────┐
│  1. INVENTARIO│───▶│ 2. BACKUP    │───▶│ 3. CAMBIOS  │
│  (leer estado)│    │ (hashes SHA) │    │ (quirúrgicos)│
└─────────────┘    └─────────────┘    └─────────────┘
                                              │
┌─────────────┐    ┌─────────────┐    ┌─────────────┐
│ 6. INFORME  │◀───│ 5. EVIDENCIA │◀───│ 4. BUILD +  │
│  (doc final) │    │ (capturas)   │    │   TESTS     │
└─────────────┘    └─────────────┘    └─────────────┘
```

### Paso 1 — Inventario
- Listar archivos que se van a modificar.
- Leer su contenido actual (grep, read).
- Identificar dependencias y efectos secundarios.

### Paso 2 — Backup externo verificado
```powershell
Copy-Item <archivo> <backup> -Force
Get-FileHash <archivo> -Algorithm SHA256  # comparar origen vs backup
```
- Guardar hashes en `Documents\P3.7-CXX_backup_externo\hashes\hashes_antes.txt`.
- Siempre `copias_identicas=True` antes de tocar nada.

### Paso 3 — Cambios quirúrgicos
- Modificar **solo lo necesario**.
- No tocar motores protegidos sin autorización.
- Seguir convenciones de naming del proyecto.
- Añadir comentarios `// P3.7-CXX:` explicando el cambio.

### Paso 4 — Build + Tests
```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest
```
- **404 tests deben pasar** (o el flaky de HotlistRepositoryTest puede fallar intermitentemente; repetir).
- Si falla → corregir ANTES de continuar a verificación física.

### Paso 5 — Verificación física
- **Xiaomi** (`bab28ac9`): build debug (misma firma que ya tiene).
- **Pixel** (`29221FDH300G3F`): build release (misma firma que ya tiene).
- Instalar con `install -r`, verificar hash por pull.
- Navegar a la pantalla afectada, capturar, comprobar logs.

### Paso 6 — Evidencia
Carpeta `Documents\P3\P3.7-CXX-FV\`:
- `cambios_CXX.txt` — resumen técnico
- `estado_final.txt` — hashes, builds, limitaciones
- `incidentes_P3.7-CXX-FV.txt` — problemas encontrados y resueltos
- `INDICE_EVIDENCIAS_P3.7-CXX-FV.md` — índice de capturas
- `manifiesto_SHA256.txt` — hashes de toda la evidencia
- Capturas `PX_*.png` / `MI_*.png`

### Paso 7 — Informe
`Documents\P3\Informe_P3.7-CXX_*.md`:
- Qué se hizo (cambios, archivos tocados).
- Verificación (builds, tests, capturas).
- Limitaciones y pendientes.

---

## 2. Creación de release

```powershell
# 1. Actualizar versión en app/build.gradle.kts
#    versionName = "0.2.0-beta.1"  (por ejemplo)
#    versionCode = 2

# 2. Build + tests
./gradlew :app:assembleRelease :app:bundleRelease :app:testDebugUnitTest

# 3. Verificar firma
apksigner verify --print-certs app-release.apk

# 4. Verificar en dispositivo
#    (install -r, smoke test, pull + hash)

# 5. Commit + push
git add -A && git commit -m "Release 0.2.0-beta.1" && git push

# 6. Crear release en GitHub
gh release create v0.2.0-beta.1 app-release.apk --title "..." --notes "..."

# 7. Actualizar website/js/releases.js con datos reales
# 8. Deploy de Pages
gh workflow run "Deploy: sitio web (GitHub Pages)"
```

---

## 3. Estándares de código

### Estructura de paquetes
```
com.auroramusic.app/
├── data/          # Repositorios (Spotify, Hotlist, Library, Lyrics, Playback)
├── domain/        # Modelos puros (Track, ThemeMode, LibraryCatalog, PlaybackModels)
├── player/        # Motor (PlayerManager, PlayerEngine, MediaControllerEngine)
├── designsystem/  # Colores, temas, ambient, efectos
├── ui/            # Compose (pantallas, componentes, ViewModels)
│   ├── demo/      # Inicio
│   ├── library/   # Biblioteca + Buscar
│   ├── hotlist/   # Hotlist
│   ├── player/    # Reproductor + Mini + Lyrics
│   ├── settings/  # Ajustes
│   ├── spotify/   # Biblioteca Spotify + Cola + Hotlist Spotify
│   ├── widget/    # Glance widgets
│   └── components/ # Componentes compartidos
├── navigation/    # AuroraApp, Destinations, BottomBar
└── di/            # Hilt modules
```

### Reglas de naming
- **Fases**: `P3.7-CXX` (ej: `P3.7-C31`).
- **Capturas**: `PX_CXX_<descripcion>.png` (Pixel) / `MI_CXX_<descripcion>.png` (Xiaomi).
- **Informes**: `Informe_P3.7-CXX_<Titulo>.md`.
- **Evidencia**: `Documents\P3\P3.7-CXX-FV\`.
- **Backup**: `Documents\P3.7-CXX_backup_externo\`.
- **Comentarios en código**: `// P3.7-CXX: <explicación>`.

### Tests
- Todo método público nuevo → test unitario.
- Todo parser/conversor → test con casos límite.
- Todo repositorio → test de persistencia (con `InMemoryPreferencesDataStore`).
- Todo ViewModel → test de estados.

---

## 4. Protecciones (no tocar sin autorización)

| Elemento | Archivos | Por qué |
|---|---|---|
| Motor de reproducción | `PlayerManager.kt`, `PlayerEngine.kt`, `MediaControllerEngine.kt`, `AuroraPlaybackService.kt` | Regresiones de audio = crítica |
| Navegación | `AuroraApp.kt`, `AuroraDestinations.kt`, `AuroraBottomBar.kt` | Rompe toda la app |
| Hotlist / DataStore | `HotlistRepository.kt`, `ThemePreferencesRepository.kt`, `PlaybackPreferencesRepository.kt` | Pérdida de datos del usuario |
| Design System | `ThemeCatalog.kt`, `Color.kt`, `AuroraBackground.kt` | Cambios visuales masivos |
| Widgets | `AuroraWidget.kt`, `WidgetActions.kt` | Compatibilidad Glance |

**Excepción**: autorización expresa del usuario para esa fase concreta.

---

## 5. Notas específicas por subsistema

### Spotify
- **Web API**: endpoints cambian (2025: `/playlists/{id}/tracks` → `/items`). Monitorear changelog de Spotify.
- **App Remote**: SDK 0.8.0 (2020). Valida huellas de Spotify hardcodeadas. Si Spotify cambia su certificado, rompe.
- **BYO**: cada usuario necesita su Client ID. El incluido solo sirve para las cuentas de la lista del dashboard del proyecto.
- **Scopes actuales**: `playlist-read-private`, `playlist-read-collaborative`, `playlist-modify-private`, `user-library-read`, `user-read-playback-state`, `user-modify-playback-state`, `user-follow-read`, `app-remote-control`.

### R8 / ProGuard
- Siempre compilar release y hacer smoke test en dispositivo.
- El AAR de Spotify necesita keeps específicos (ya en `proguard-rules.pro`).
- `WorkDatabase` de Room necesita keeps (crash al abrir si faltan).
- `ReleaseSpotifyLocator` necesita keep completo («no está instalado» falso si falta).

### CI (GitHub Actions)
- `build.yml`: tests + assemble (release sin firmar en CI a propósito).
- `pages.yml`: deploy de la web (solo al cambiar `website/**`).
- `validate.yml`: archivos obligatorios + seguridad.
- Si CI falla: revisar logs en GitHub → corregir → push.

### Web (GitHub Pages)
- `config.js`: datos del proyecto + galería (imágenes con `imgBase` relativo).
- `releases.js`: datos de releases + NO sobreescribir `AURORA_GALLERY`.
- `main.js`: renderiza galería, releases, timeline, lightbox.
- Imágenes: `assets/images/` con nombres `screen-*.png`.
- Deploy: automático al cambiar `website/**`, o manual vía `gh workflow run`.

---

## 6. Checklist de release

- [ ] `versionName` y `versionCode` actualizados en `build.gradle.kts`
- [ ] `CHANGELOG.md` actualizado
- [ ] `website/js/releases.js` actualizado con datos reales
- [ ] `README.md` revisado
- [ ] Tests: 404/404 (o flaky conocido + reintento)
- [ ] Build release + `apksigner verify`
- [ ] Smoke test en Pixel (release) y Xiaomi (debug)
- [ ] Commit + push (CI en verde)
- [ ] `gh release create` con APK adjunta y notas
- [ ] Deploy de Pages
- [ ] Evidencia + informe generados

---

*Guía viva: actualizar cuando cambie la metodología o la arquitectura.*
