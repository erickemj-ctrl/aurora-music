package com.auroramusic.app.ui.settings

import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auroramusic.app.R
import com.auroramusic.app.designsystem.AuroraDimensions
import com.auroramusic.app.designsystem.AuroraShapes
import com.auroramusic.app.designsystem.AuroraSpacing
import com.auroramusic.app.domain.library.LibrarySortDirection
import com.auroramusic.app.domain.library.LibrarySortMode
import com.auroramusic.app.domain.theme.ThemeMode
import com.auroramusic.app.player.RepeatMode
import com.auroramusic.app.ui.components.SectionLabel
import com.auroramusic.app.ui.components.ThemeSelector
import com.auroramusic.app.data.spotify.isValidSpotifyClientId
import com.auroramusic.app.ui.spotify.SpotifyViewModel
import com.auroramusic.app.ui.spotify.spotifyLoginIntent
import kotlinx.coroutines.launch

/**
 * Pantalla Ajustes (FASE 6-2.1 → 6-2.2) — punto central de configuración.
 *
 * Estructura:
 * - Encabezado: volver + título «Ajustes» + subtítulo.
 * - **APARIENCIA DE LA APLICACIÓN** (P2.6): fondo ambiental/plano.
 * - **APARIENCIA DE LOS WIDGETS** (P2.6): «Tema de los widgets» con el
 *   [ThemeSelector] existente alimentado por el tema histórico guardado.
 * - **ACERCA DE**: nombre, versión real instalada (dinámica, vía `PackageInfo`)
 *   y descripción breve.
 * - **LICENCIAS Y ATRIBUCIONES**: acceso a la pantalla [LicensesScreen].
 *
 * Sin categorías vacías ni controles ficticios; la pantalla no crea estado
 * propio y la persistencia del tema sigue en DataStore.
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    storedThemeMode: ThemeMode,
    ambientEnabled: Boolean,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAmbientEnabledChange: (Boolean) -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenSpotifyLibrary: () -> Unit = {},
    modifier: Modifier = Modifier,
    playbackDefaults: SettingsViewModel = hiltViewModel(),
    spotifyViewModel: SpotifyViewModel = hiltViewModel(),
) {
    val defaultShuffle by playbackDefaults.defaultShuffleEnabled.collectAsStateWithLifecycle()
    val defaultRepeat by playbackDefaults.defaultRepeatMode.collectAsStateWithLifecycle()
    val crossfadeMs by playbackDefaults.crossfadeDurationMs.collectAsStateWithLifecycle()
    val sortMode by playbackDefaults.sortMode.collectAsStateWithLifecycle()
    val sortDirection by playbackDefaults.sortDirection.collectAsStateWithLifecycle()
    val extraFoldersEnabled by playbackDefaults.extraFoldersEnabled.collectAsStateWithLifecycle()
    val extraFolderUris by playbackDefaults.extraFolderUris.collectAsStateWithLifecycle()
    val spotifySession by spotifyViewModel.session.collectAsStateWithLifecycle()
    val spotifyConfigured by spotifyViewModel.isConfigured.collectAsStateWithLifecycle()
    val spotifyClientIdOverride by spotifyViewModel.clientIdOverride.collectAsStateWithLifecycle()
    val spotifyScope = rememberCoroutineScope()
    val spotifyContext = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = AuroraSpacing.screenHorizontal,
                vertical = AuroraSpacing.md,
            ),
        verticalArrangement = Arrangement.spacedBy(AuroraSpacing.lg),
    ) {
        SettingsTopBar(onBack = onBack)

        // P2.6: apariencia de la APLICACIÓN (ambiental/plano), separada de
        // los widgets. El estado procede del flujo del ViewModel raíz.
        SectionLabel(stringResource(R.string.settings_app_appearance_title))
        SettingsAppAppearanceCard(
            ambientEnabled = ambientEnabled,
            onAmbientEnabledChange = onAmbientEnabledChange,
        )

        // P2.6: apariencia de los WIDGETS (doce temas históricos). Recibe
        // el tema ALMACENADO, no el modo derivado de la aplicación.
        SectionLabel(stringResource(R.string.settings_widget_appearance_title))
        SettingsThemeCard(
            storedThemeMode = storedThemeMode,
            onThemeModeChange = onThemeModeChange,
        )

        SectionLabel(stringResource(R.string.settings_playback))
        SettingsShuffleCard(
            checked = defaultShuffle,
            onCheckedChange = playbackDefaults::setDefaultShuffleEnabled,
        )
        SettingsRepeatCard(
            selected = defaultRepeat,
            onSelected = playbackDefaults::setDefaultRepeatMode,
        )
        // P3.7-C30: crossfade entre canciones.
        SettingsCrossfadeCard(
            durationMs = crossfadeMs,
            onDurationChange = playbackDefaults::setCrossfadeDuration,
        )

        SectionLabel(stringResource(R.string.settings_library))
        SettingsChoiceCard(
            title = stringResource(R.string.settings_sort_title),
            description = stringResource(R.string.settings_sort_description),
            currentLabel = stringResource(sortMode.labelRes()),
            options = LibrarySortMode.entries.map { mode ->
                stringResource(mode.labelRes()) to { playbackDefaults.setSortMode(mode) }
            },
        )
        SettingsChoiceCard(
            title = stringResource(R.string.settings_sort_direction_title),
            description = stringResource(R.string.settings_sort_direction_description),
            currentLabel = stringResource(sortDirection.labelRes()),
            options = LibrarySortDirection.entries.map { direction ->
                stringResource(direction.labelRes()) to { playbackDefaults.setSortDirection(direction) }
            },
        )
        // P3.7-C7: carpetas adicionales (SAF) además de MediaStore.
        SettingsExtraFoldersCard(
            enabled = extraFoldersEnabled,
            folderUris = extraFolderUris,
            onEnabledChange = playbackDefaults::setExtraFoldersEnabled,
            onAddFolder = playbackDefaults::addExtraFolder,
            onRemoveFolder = playbackDefaults::removeExtraFolder,
        )

        // P3.7-C10: Spotify (login PKCE + biblioteca + control remoto).
        SectionLabel(stringResource(R.string.spotify_settings_title))
        SettingsSpotifyCard(
            sessionName = spotifySession?.displayName,
            isConfigured = spotifyConfigured,
            clientIdOverride = spotifyClientIdOverride,
            onClientIdSave = spotifyViewModel::setClientIdOverride,
            onConnect = {
                spotifyScope.launch {
                    val url = spotifyViewModel.createLoginUrl()
                    if (url != null) {
                        spotifyContext.startActivity(spotifyLoginIntent(url))
                    }
                }
            },
            onDisconnect = spotifyViewModel::disconnect,
            onOpenLibrary = onOpenSpotifyLibrary,
        )

        SectionLabel(stringResource(R.string.settings_about))
        SettingsAboutCard()

        SectionLabel(stringResource(R.string.settings_licenses))
        SettingsLicensesCard(onOpenLicenses = onOpenLicenses)
    }
}

// ── Encabezado ───────────────────────────────────────────────────────────────

@Composable
private fun SettingsTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.player_back_cd),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.settings_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ── Categoría Apariencia ─────────────────────────────────────────────────────

/**
 * Tarjeta de apariencia de la aplicación (P2.6): dos opciones radio,
 * ambiental dinámico o plano neutro. El cambio se aplica al instante
 * (sin reinicio ni diálogos) y no afecta a los widgets.
 */
@Composable
private fun SettingsAppAppearanceCard(
    ambientEnabled: Boolean,
    onAmbientEnabledChange: (Boolean) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = AuroraShapes.medium,
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(
            width = AuroraDimensions.dividerThickness,
            color = MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = AuroraSpacing.md,
                    vertical = AuroraSpacing.sm,
                ),
            verticalArrangement = Arrangement.spacedBy(AuroraSpacing.xs),
        ) {
            Text(
                text = stringResource(R.string.settings_app_background_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.settings_app_background_description),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SettingsAppearanceOption(
                selected = ambientEnabled,
                title = stringResource(R.string.settings_app_background_ambient_title),
                description = stringResource(R.string.settings_app_background_ambient_description),
                onSelect = { onAmbientEnabledChange(true) },
            )
            SettingsAppearanceOption(
                selected = !ambientEnabled,
                title = stringResource(R.string.settings_app_background_flat_title),
                description = stringResource(R.string.settings_app_background_flat_description),
                onSelect = { onAmbientEnabledChange(false) },
            )
        }
    }
}

@Composable
private fun SettingsAppearanceOption(
    selected: Boolean,
    title: String,
    description: String,
    onSelect: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(vertical = AuroraSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Column(modifier = Modifier.padding(start = AuroraSpacing.sm)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Tarjeta «Tema de los widgets»: reutiliza el [ThemeSelector] existente sin duplicarlo. */
@Composable
private fun SettingsThemeCard(
    storedThemeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = AuroraShapes.medium,
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(
            width = AuroraDimensions.dividerThickness,
            color = MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = AuroraSpacing.md,
                    vertical = AuroraSpacing.sm,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_widget_theme_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.settings_widget_theme_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            ThemeSelector(
                currentThemeMode = storedThemeMode,
                onThemeModeChange = onThemeModeChange,
            )
        }
    }
}

// ── Categoría Reproducción ──────────────────────────────────────────────────

/**
 * «Reproducción aleatoria»: switch que refleja el valor persistido y lo
 * actualiza. Solo afecta a **nuevas sesiones** (no cambia el shuffle de una
 * reproducción en curso).
 */
@Composable
private fun SettingsShuffleCard(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = AuroraShapes.medium,
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(
            width = AuroraDimensions.dividerThickness,
            color = MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                // FASE 6-2.5A (F1): `toggleable` en la fila crea el nodo accesible
                // único (Role.Switch + estado activado/desactivado) que AGREGA
                // título y descripción: TalkBack anuncia el nombre del control y
                // su estado sin lecturas duplicadas. El interruptor queda como
                // representación visual; pulsar la fila o el interruptor conmuta.
                .toggleable(
                    value = checked,
                    role = Role.Switch,
                    onValueChange = onCheckedChange,
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                )
                .padding(
                    horizontal = AuroraSpacing.md,
                    vertical = AuroraSpacing.sm,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_shuffle_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.settings_shuffle_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Switch(
                checked = checked,
                // Interacción gestionada por la fila (toggleable): el interruptor
                // conserva su animación y valor persistidos.
                onCheckedChange = null,
            )
        }
    }
}

/**
 * «Modo de repetición»: selector desplegable con los tres valores del dominio
 * ([RepeatMode]). El valor mostrado es el persistido; cambiarlo solo afecta a
 * **nuevas sesiones**.
 */
@Composable
private fun SettingsRepeatCard(
    selected: RepeatMode,
    onSelected: (RepeatMode) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = AuroraShapes.medium,
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(
            width = AuroraDimensions.dividerThickness,
            color = MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                // FASE 6-2.5A (F4): `clickable` en la fila = activador accesible
                // único que AGREGA nombre + descripción + valor actual (sin
                // lecturas duplicadas) con rol de botón, y expone el estado
                // expandido/contraído con las acciones nativas expand/collapse.
                .clickable(
                    role = Role.Button,
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                ) { expanded = true }
                .semantics {
                    if (expanded) {
                        collapse { expanded = false; true }
                    } else {
                        expand { expanded = true; true }
                    }
                }
                .padding(
                    horizontal = AuroraSpacing.md,
                    vertical = AuroraSpacing.sm,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_repeat_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.settings_repeat_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box {
                Text(
                    text = stringResource(selected.labelRes()),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(AuroraSpacing.sm),
                )
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                ) {
                    RepeatMode.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(mode.labelRes()),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (mode == selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            },
                            trailingIcon = {
                                // FASE 6-2.5A (F4): la selección se distingue
                                // también sin depender del color (icono check).
                                if (mode == selected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = stringResource(R.string.settings_option_selected),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(AuroraDimensions.iconSm),
                                    )
                                }
                            },
                            onClick = {
                                expanded = false
                                onSelected(mode)
                            },
                        )
                    }
                }
            }
        }
    }
}

/** Etiqueta visible de cada [RepeatMode] (reutiliza las cadenas del reproductor). */
private fun RepeatMode.labelRes(): Int = when (this) {
    RepeatMode.OFF -> R.string.player_repeat_off
    RepeatMode.ONE -> R.string.player_repeat_one
    RepeatMode.ALL -> R.string.player_repeat_all
}

/** Etiqueta visible de cada [LibrarySortMode] (mapea su `labelKey` estable). */
private fun LibrarySortMode.labelRes(): Int = when (this) {
    LibrarySortMode.TITLE -> R.string.settings_sort_by_title
    LibrarySortMode.ARTIST -> R.string.settings_sort_by_artist
    LibrarySortMode.ALBUM -> R.string.settings_sort_by_album
    LibrarySortMode.DURATION -> R.string.settings_sort_by_duration
    LibrarySortMode.DATE_ADDED -> R.string.settings_sort_by_date_added
}

/** Etiqueta visible de cada [LibrarySortDirection]. */
private fun LibrarySortDirection.labelRes(): Int = when (this) {
    LibrarySortDirection.ASC -> R.string.settings_sort_asc
    LibrarySortDirection.DESC -> R.string.settings_sort_desc
}

/**
 * Tarjeta genérica de opción (FASE 6-2.3.4): título + descripción + valor
 * actual con desplegable de opciones. Mismo patrón visual que la tarjeta de
 * repetición; sin escrituras redundantes (el guard vive en el ViewModel).
 */
@Composable
private fun SettingsChoiceCard(
    title: String,
    description: String,
    currentLabel: String,
    options: List<Pair<String, () -> Unit>>,
) {
    var expanded by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = AuroraShapes.medium,
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(
            width = AuroraDimensions.dividerThickness,
            color = MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                // FASE 6-2.5A (F4): mismo patrón semántico que la tarjeta de
                // repetición (activador único + rol botón + expand/collapse).
                .clickable(
                    role = Role.Button,
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                ) { expanded = true }
                .semantics {
                    if (expanded) {
                        collapse { expanded = false; true }
                    } else {
                        expand { expanded = true; true }
                    }
                }
                .padding(
                    horizontal = AuroraSpacing.md,
                    vertical = AuroraSpacing.sm,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box {
                Text(
                    text = currentLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(AuroraSpacing.sm),
                )
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                ) {
                    options.forEach { (label, onSelect) ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (label == currentLabel) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            },
                            trailingIcon = {
                                // FASE 6-2.5A (F4): check en la opción vigente.
                                if (label == currentLabel) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = stringResource(R.string.settings_option_selected),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(AuroraDimensions.iconSm),
                                    )
                                }
                            },
                            onClick = {
                                expanded = false
                                onSelect()
                            },
                        )
                    }
                }
            }
        }
    }
}

// ── Categoría Acerca de ─────────────────────────────────────────────────────

/**
 * Tarjeta «Acerca de»: nombre, **versión real instalada** y descripción
 * breve. La versión se lee de `PackageInfo` (los valores reales de
 * `build.gradle.kts` instalados en el dispositivo): es dinámica y no se
 * codifica a mano.
 */
@Composable
private fun SettingsAboutCard() {
    val context = LocalContext.current
    val packageInfo = remember(context) {
        context.packageManager.getPackageInfo(context.packageName, 0)
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = AuroraShapes.medium,
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(
            width = AuroraDimensions.dividerThickness,
            color = MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = AuroraSpacing.md,
                vertical = AuroraSpacing.sm,
            ),
            verticalArrangement = Arrangement.spacedBy(AuroraSpacing.xs),
        ) {
            Text(
                text = stringResource(R.string.settings_about_name),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(
                    R.string.settings_version_label,
                    packageInfo.versionName ?: "—",
                    packageInfo.longVersionCode,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = stringResource(R.string.settings_about_description),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ── Categoría Licencias y atribuciones ──────────────────────────────────────

/** Tarjeta que abre la pantalla [LicensesScreen] (destino de pila). */
@Composable
private fun SettingsLicensesCard(onOpenLicenses: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenLicenses),
        shape = AuroraShapes.medium,
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(
            width = AuroraDimensions.dividerThickness,
            color = MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = AuroraSpacing.md,
                vertical = AuroraSpacing.sm,
            ),
            verticalArrangement = Arrangement.spacedBy(AuroraSpacing.xs),
        ) {
            Text(
                text = stringResource(R.string.settings_licenses_card_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.settings_licenses_card_description),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * P3.7-C30: tarjeta de crossfade — slider 0–12 s para la transición
 * suave entre canciones. 0 = desactivado.
 */
@Composable
private fun SettingsCrossfadeCard(
    durationMs: Long,
    onDurationChange: (Long) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = AuroraShapes.medium,
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(
            width = AuroraDimensions.dividerThickness,
            color = MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = AuroraSpacing.md,
                vertical = AuroraSpacing.sm,
            ),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_crossfade_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.settings_crossfade_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = if (durationMs == 0L) stringResource(R.string.settings_crossfade_off)
                    else stringResource(R.string.settings_crossfade_seconds, durationMs / 1000),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(AuroraSpacing.sm),
                )
            }
            Slider(
                value = durationMs.toFloat(),
                onValueChange = { onDurationChange(it.toLong()) },
                valueRange = 0f..12000f,
                steps = 11,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

// ── Categoría Biblioteca: carpetas adicionales (P3.7-C7) ────────────────────

/**
 * «Carpetas adicionales»: interruptor + selector de carpetas SAF.
 *
 * Al elegir una carpeta se toma el permiso de lectura **persistente**
 * (sin pedir acceso total a archivos) y se guarda su URI de árbol; al
 * quitarla se libera el permiso. Sin el interruptor activo, la biblioteca
 * es exactamente la de MediaStore (comportamiento previo).
 */
@Composable
private fun SettingsExtraFoldersCard(
    enabled: Boolean,
    folderUris: List<String>,
    onEnabledChange: (Boolean) -> Unit,
    onAddFolder: (String) -> Unit,
    onRemoveFolder: (String) -> Unit,
) {
    val context = LocalContext.current
    val folderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            val granted = runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }.isSuccess
            if (granted) {
                onAddFolder(uri.toString())
            }
        }
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = AuroraShapes.medium,
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(
            width = AuroraDimensions.dividerThickness,
            color = MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = AuroraSpacing.md,
                vertical = AuroraSpacing.sm,
            ),
            verticalArrangement = Arrangement.spacedBy(AuroraSpacing.xs),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = enabled,
                        role = Role.Switch,
                        onValueChange = onEnabledChange,
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                    )
                    .padding(vertical = AuroraSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_extra_folders_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.settings_extra_folders_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Switch(checked = enabled, onCheckedChange = null)
            }
            if (enabled) {
                TextButton(onClick = { folderLauncher.launch(null) }) {
                    Icon(
                        imageVector = Icons.Filled.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(AuroraDimensions.iconSm),
                    )
                    Spacer(Modifier.width(AuroraSpacing.sm))
                    Text(
                        text = stringResource(R.string.settings_extra_folders_add),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                if (folderUris.isEmpty()) {
                    Text(
                        text = stringResource(R.string.settings_extra_folders_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    folderUris.forEach { uriString ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = extraFolderLabel(uriString),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = {
                                    runCatching {
                                        context.contentResolver
                                            .releasePersistableUriPermission(
                                                Uri.parse(uriString),
                                                Intent.FLAG_GRANT_READ_URI_PERMISSION,
                                            )
                                    }
                                    onRemoveFolder(uriString)
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(
                                        R.string.settings_extra_folders_remove,
                                    ),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Etiqueta legible de una carpeta SAF: el último segmento de su documentId. */
private fun extraFolderLabel(treeUriString: String): String =
    runCatching {
        DocumentsContract.getTreeDocumentId(Uri.parse(treeUriString))
            .substringAfterLast(':')
            .ifBlank { treeUriString }
    }.getOrDefault(treeUriString)

// ── Categoría Spotify (P3.7-C10) ────────────────────────────────────────────

/**
 * Tarjeta «Spotify»: conectar/desconectar la cuenta (PKCE, sin contraseña
 * en Aurora) y abrir «Tu biblioteca de Spotify». Sin Client ID configurado
 * se muestra el aviso honesto en vez de un botón roto.
 */
@Composable
private fun SettingsSpotifyCard(
    sessionName: String?,
    isConfigured: Boolean,
    clientIdOverride: String,
    onClientIdSave: (String) -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onOpenLibrary: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = AuroraShapes.medium,
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(
            width = AuroraDimensions.dividerThickness,
            color = MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = AuroraSpacing.md,
                vertical = AuroraSpacing.sm,
            ),
            verticalArrangement = Arrangement.spacedBy(AuroraSpacing.xs),
        ) {
            Text(
                text = stringResource(R.string.spotify_settings_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.spotify_settings_description),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            // P3.7-C21 (BYO): Client ID propio del usuario; vacío = el incluido.
            var clientIdText by remember(clientIdOverride) {
                mutableStateOf(clientIdOverride)
            }
            val trimmedId = clientIdText.trim()
            val idValid = trimmedId.isEmpty() || isValidSpotifyClientId(trimmedId)
            OutlinedTextField(
                value = clientIdText,
                onValueChange = { clientIdText = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = !idValid,
                label = { Text(stringResource(R.string.spotify_client_id_label)) },
                placeholder = { Text(stringResource(R.string.spotify_client_id_hint_default)) },
                supportingText = {
                    Text(
                        stringResource(
                            when {
                                trimmedId.isEmpty() ->
                                    R.string.spotify_client_id_help_default
                                idValid -> R.string.spotify_client_id_help_valid
                                else -> R.string.spotify_client_id_invalid
                            },
                        ),
                    )
                },
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = { onClientIdSave(trimmedId) },
                    enabled = trimmedId != clientIdOverride && idValid,
                ) {
                    Text(stringResource(R.string.spotify_client_id_save))
                }
            }
            when {
                !isConfigured -> Text(
                    text = stringResource(R.string.spotify_not_configured),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                sessionName == null -> TextButton(onClick = onConnect) {
                    Text(stringResource(R.string.spotify_connect))
                }
                else -> {
                    Text(
                        text = stringResource(R.string.spotify_connected_as, sessionName),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row {
                        TextButton(onClick = onOpenLibrary) {
                            Text(stringResource(R.string.spotify_library_title))
                        }
                        TextButton(onClick = onDisconnect) {
                            Text(stringResource(R.string.spotify_disconnect))
                        }
                    }
                }
            }
        }
    }
}
