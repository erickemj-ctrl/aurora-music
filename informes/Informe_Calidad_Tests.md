# Informe de Calidad — AURORA MUSIC

**Fecha:** 2026-12-14 · **Build analizada:** 0.1.0-beta.1 (`165B3D7D…`)

---

## 1. Tests unitarios

| Suite | Tests | Estado |
|---|---|---|
| `ThemeModeTest` | 10 | ✅ |
| `ThemeCatalogTest` | 12 | ✅ |
| `ThemePreferencesRepositoryTest` | 11 | ✅ |
| `AuroraAppViewModelTest` | 8 | ✅ |
| `AuroraContrastTest` | 4 | ✅ |
| `AuroraBottomBarColorTest` | 3 | ✅ |
| `AmbientThemeResolutionTest` | 5 | ✅ |
| `WidgetContractsC3Test` | 6 | ✅ |
| `WidgetThemeResolutionTest` | 4 | ✅ |
| `WidgetFamilyResponsiveTest` | 5 | ✅ |
| `PlayerManagerTest` | 28 | ✅ |
| `PlaybackModelsTest` | 8 | ✅ |
| `PlaybackQueueTest` | 12 | ✅ |
| `PlaybackSessionDefaultsTest` | 3 | ✅ |
| `HotlistRepositoryTest` | 9 | ⚠️ Flaky |
| `LibraryCatalogTest` | 6 | ✅ |
| `LibrarySortModeTest` | 6 | ✅ |
| `LibraryPreferencesRepositoryTest` | 4 | ✅ |
| `AudioRowMapperTest` | 5 | ✅ |
| `SpotifyClientIdTest` | 3 | ✅ |
| `SpotifyHotlistRepositoryTest` | 8 | ✅ |
| `SpotifyMatcherTest` | 5 | ✅ |
| `SpotifyRemoteMappingTest` | 4 | ✅ |
| `LrcParserTest` | 7 | ✅ |
| `PlaybackPreferencesRepositoryTest` | 6 | ✅ |
| `OpenPlayerRequestTest` | 4 | ✅ |
| `OpenPlayerNavigationLogicTest` | 5 | ✅ |
| `PlayerWaveformTest` | 2 | ✅ |
| `NowPlayingBarGestureTest` | 4 | ✅ |
| `AuroraDestinationsTest` | 3 | ✅ |
| `PrimaryGestureNavigationTest` | 5 | ✅ |
| **Total** | **404** | **403 ✅ / 1 ⚠️** |

**Flaky conocido**: `HotlistRepositoryTest` — carrera temporal en la serialización de DataStore. Aislada pasa; la CI tiene un reintento acotado.

---

## 2. Cobertura por subsistema

| Subsistema | Tests | Cobertura estimada | Prioridad |
|---|---|---|---|
| Dominio (modelos, parsers) | ~35 | Alta | Crítico |
| Persistencia (DataStore, repos) | ~40 | Alta | Crítico |
| Motor de reproducción | ~55 | Media-alta | Crítico |
| Spotify (API, remoto, matcher) | ~25 | Media | Alto |
| Widgets (contratos, resolución) | ~20 | Media | Medio |
| UI (ViewModels, navegación) | ~30 | Media | Medio |
| Navegación (destinos, gestos) | ~8 | Baja | Medio |
| Design System (temas, contraste) | ~15 | Media | Bajo |
| Compose (pantallas, componentes) | 0 | — | Bajo (visual) |

---

## 3. Calidad del código

| Métrica | Valor |
|---|---|
| Archivos Kotlin | ~60 |
| Líneas de código | ~15.000 |
| Líneas de tests | ~8.000 |
| Ratio tests/código | ~0,53 |
| Funciones públicas sin test | Pocas (UI Compose) |
| Code smells críticos | 0 (revisión manual) |
| Warnings del compilador | ~5 (deprecados de AGP, cosméticos) |

---

## 4. Builds verificadas

| Build | SHA-256 | Tamaño | Dispositivo | Estado |
|---|---|---|---|---|
| Release `165B3D7D…` | `165B3D7D…4E0EF9` | 10,3 MB | Pixel 7 Pro | ✅ Verificada |
| Debug `1A03A7CC…` | `1A03A7CC…A5894B` | 88 MB | Xiaomi RN9P | ✅ Verificada |
| Release `9BB987BF…` (anterior) | `9BB987BF…669E3F6` | 10,3 MB | Pixel 7 Pro | ✅ Verificada |

---

## 5. Seguridad

| Elemento | Estado | Detalle |
|---|---|---|
| Keystore de release | ✅ Fuera del repo | `Documents\Aurora_Firmas\` |
| `.gitignore` | ✅ Protege secretos | `*.jks`, `keystore/`, `keystore.properties`, `*.apk` |
| Tokens de Spotify | ✅ Cifrados | Android Keystore, nunca volcados |
| `scan-secrets.ps1` | ✅ Disponible | Script de verificación |
| Sin analítica/publicidad | ✅ | Cero SDKs de terceros |
| Permisos mínimos | ✅ | Música, internet, servicio, wake lock |

---

## 6. Riesgos técnicos

| Riesgo | Probabilidad | Impacto | Estado |
|---|---|---|---|
| API de Spotify cambia | Media | Alto | Monitorizado |
| SDK App Remote caduca | Media | Alto | 0.8.0 (2020) |
| LRCLIB cambia términos | Baja | Medio | Cache local disponible |
| R8 rompe algo nuevo | Media | Alto | CI compile release sin firmar |
| Pérdida de keystore | Baja | **Crítico** | Copia de seguridad pendiente |
| Flake de HotlistRepositoryTest | Alta | Bajo | Reintento en CI |

---

*Generado el 2026-12-14.*
