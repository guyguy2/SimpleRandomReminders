package com.happypuppy.simplerandomreminders.ui.screen.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simplerandomreminders.R
import com.happypuppy.simplerandomreminders.data.preferences.UserPreferences
import com.happypuppy.simplerandomreminders.domain.model.DarkModePreference
import com.happypuppy.simplerandomreminders.ui.components.YappTopBar
import com.happypuppy.simplerandomreminders.ui.screen.editor.components.FrequencySlider
import com.happypuppy.simplerandomreminders.ui.theme.AppSpacing
import com.happypuppy.simplerandomreminders.ui.theme.LocalIsDarkTheme
import com.happypuppy.simplerandomreminders.ui.theme.SimpleRandomRemindersTheme
import com.happypuppy.simplerandomreminders.util.AppVersionInfo
import com.happypuppy.simplerandomreminders.util.launchSafely
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToQuotes: () -> Unit = {},
    onNavigateToAbout: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val message = when (event) {
                is SettingsEvent.ExportPdfSuccess -> resources.getQuantityString(
                    R.plurals.settings_export_pdf_success,
                    event.count,
                    event.count,
                )
                is SettingsEvent.ExportJsonSuccess -> if (event.poolCount > 0) {
                    val remindersPart = resources.getQuantityString(
                        R.plurals.settings_reminder_count,
                        event.count,
                        event.count,
                    )
                    val poolsPart = resources.getQuantityString(
                        R.plurals.settings_custom_pool_count,
                        event.poolCount,
                        event.poolCount,
                    )
                    resources.getString(R.string.settings_export_json_with_pools_success, remindersPart, poolsPart)
                } else {
                    resources.getQuantityString(
                        R.plurals.settings_export_json_success,
                        event.count,
                        event.count,
                    )
                }
                is SettingsEvent.ImportJsonSuccess -> if (event.poolCount > 0) {
                    val remindersPart = resources.getQuantityString(
                        R.plurals.settings_reminder_count,
                        event.count,
                        event.count,
                    )
                    val poolsPart = resources.getQuantityString(
                        R.plurals.settings_pool_count,
                        event.poolCount,
                        event.poolCount,
                    )
                    resources.getString(R.string.settings_import_json_with_pools_success, remindersPart, poolsPart)
                } else {
                    resources.getQuantityString(
                        R.plurals.settings_import_json_success,
                        event.count,
                        event.count,
                    )
                }
                is SettingsEvent.Error -> when (event.type) {
                    SettingsErrorType.EXPORT_PDF_FAILED -> resources.getString(R.string.settings_error_export_pdf)
                    SettingsErrorType.EXPORT_JSON_FAILED -> resources.getString(R.string.settings_error_export_json)
                    SettingsErrorType.IMPORT_JSON_FAILED -> resources.getString(R.string.settings_error_import_json)
                }
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        if (uri != null) viewModel.exportPdf(uri)
    }

    val jsonExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) viewModel.exportJson(uri)
    }

    val jsonImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.importJson(uri)
    }

    val appVersion = remember(context) { AppVersionInfo.getFullVersionInfo(context) }

    SettingsScreenContent(
        prefs = prefs,
        appVersion = appVersion,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onUpdateDefaultFrequency = viewModel::updateDefaultFrequency,
        onUpdateDefaultActiveDays = viewModel::updateDefaultActiveDays,
        onUpdateDynamicColor = viewModel::updateDynamicColor,
        onUpdateDarkMode = viewModel::updateDarkMode,
        onExportPdf = {
            launchSafely(
                launch = { pdfLauncher.launch("reminders.pdf") },
                onUnavailable = {
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            resources.getString(R.string.error_file_picker_unavailable),
                        )
                    }
                },
            )
        },
        onExportJson = {
            launchSafely(
                launch = { jsonExportLauncher.launch("reminders_backup.json") },
                onUnavailable = {
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            resources.getString(R.string.error_file_picker_unavailable),
                        )
                    }
                },
            )
        },
        onImportJson = {
            launchSafely(
                launch = { jsonImportLauncher.launch(arrayOf("application/json")) },
                onUnavailable = {
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            resources.getString(R.string.error_file_picker_unavailable),
                        )
                    }
                },
            )
        },
        onNavigateToQuotes = onNavigateToQuotes,
        onNavigateToAbout = onNavigateToAbout,
        onRateApp = {
            openPlayStore(
                packageName = context.packageName,
                launchUri = { uri ->
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, uri.toUri()).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        },
                    )
                },
                onUnavailable = {
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            resources.getString(R.string.settings_error_open_store),
                        )
                    }
                },
            )
        },
        modifier = modifier,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsScreenContent(
    prefs: UserPreferences,
    appVersion: String,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onUpdateDefaultFrequency: (Int) -> Unit,
    onUpdateDefaultActiveDays: (String) -> Unit,
    onUpdateDynamicColor: (Boolean) -> Unit,
    onUpdateDarkMode: (DarkModePreference) -> Unit,
    onExportPdf: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onNavigateToQuotes: () -> Unit = {},
    onNavigateToAbout: () -> Unit = {},
    onRateApp: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val cardBorder = if (isDark) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null

    Scaffold(
        topBar = {
            YappTopBar(
                title = stringResource(R.string.settings_title),
                onNavigateBack = onNavigateBack,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = AppSpacing.maxContentWidth)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.lg),
            ) {
                // Defaults section
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                    SectionHeader(stringResource(R.string.settings_section_defaults))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                        border = cardBorder,
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Column(
                            modifier = Modifier.padding(AppSpacing.lg),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.lg),
                        ) {
                            FrequencySlider(
                                frequency = prefs.defaultFrequency,
                                onFrequencyChanged = onUpdateDefaultFrequency,
                                label = stringResource(R.string.settings_default_frequency),
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                                val days = prefs.defaultActiveDays
                                val summaryLabel = when (days) {
                                    "1,2,3,4,5,6,7" -> stringResource(R.string.days_every_day)
                                    "1,2,3,4,5" -> stringResource(R.string.days_weekdays)
                                    "6,7" -> stringResource(R.string.days_weekends)
                                    else -> {
                                        val count = days.split(",").count { it.isNotBlank() }
                                        pluralStringResource(R.plurals.days_custom_count, count, count)
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.settings_default_active_days),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = summaryLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                                    verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                                ) {
                                    FilterChip(
                                        selected = days == "1,2,3,4,5,6,7",
                                        onClick = { onUpdateDefaultActiveDays("1,2,3,4,5,6,7") },
                                        label = { Text(stringResource(R.string.days_every_day)) },
                                    )
                                    FilterChip(
                                        selected = days == "1,2,3,4,5",
                                        onClick = { onUpdateDefaultActiveDays("1,2,3,4,5") },
                                        label = { Text(stringResource(R.string.days_weekdays)) },
                                    )
                                    FilterChip(
                                        selected = days == "6,7",
                                        onClick = { onUpdateDefaultActiveDays("6,7") },
                                        label = { Text(stringResource(R.string.days_weekends)) },
                                    )
                                }
                            }
                        }
                    }
                }

                // Appearance section
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                    SectionHeader(stringResource(R.string.settings_section_appearance))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                        border = cardBorder,
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Column(
                            modifier = Modifier.padding(AppSpacing.lg),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.lg),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 56.dp)
                                    .toggleable(
                                        value = prefs.dynamicColor,
                                        role = Role.Switch,
                                        onValueChange = onUpdateDynamicColor,
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp),
                                )
                                Spacer(modifier = Modifier.width(AppSpacing.lg))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.settings_dynamic_color_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_dynamic_color_subtitle),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(modifier = Modifier.width(AppSpacing.md))
                                Switch(
                                    checked = prefs.dynamicColor,
                                    onCheckedChange = null,
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                                Text(
                                    text = stringResource(R.string.settings_theme_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                                    verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                                ) {
                                    DarkModePreference.entries.forEach { mode ->
                                        val labelRes = when (mode) {
                                            DarkModePreference.SYSTEM -> R.string.theme_system
                                            DarkModePreference.LIGHT -> R.string.theme_light
                                            DarkModePreference.DARK -> R.string.theme_dark
                                        }
                                        val icon = when (mode) {
                                            DarkModePreference.SYSTEM -> Icons.Outlined.BrightnessAuto
                                            DarkModePreference.LIGHT -> Icons.Outlined.LightMode
                                            DarkModePreference.DARK -> Icons.Outlined.DarkMode
                                        }
                                        FilterChip(
                                            selected = prefs.darkMode == mode,
                                            onClick = { onUpdateDarkMode(mode) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            },
                                            label = { Text(stringResource(labelRes)) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Data section
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                    SectionHeader(stringResource(R.string.settings_section_data))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                        border = cardBorder,
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Column {
                            SettingsActionRow(
                                icon = Icons.Default.PictureAsPdf,
                                title = stringResource(R.string.settings_export_pdf),
                                subtitle = stringResource(R.string.settings_export_pdf_subtitle),
                                onClick = onExportPdf,
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.padding(horizontal = AppSpacing.lg),
                            )
                            SettingsActionRow(
                                icon = Icons.Default.Code,
                                title = stringResource(R.string.settings_export_json),
                                subtitle = stringResource(R.string.settings_export_json_subtitle),
                                onClick = onExportJson,
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.padding(horizontal = AppSpacing.lg),
                            )
                            SettingsActionRow(
                                icon = Icons.Default.FileOpen,
                                title = stringResource(R.string.settings_import_json),
                                subtitle = stringResource(R.string.settings_import_json_subtitle),
                                onClick = onImportJson,
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.padding(horizontal = AppSpacing.lg),
                            )
                            SettingsActionRow(
                                icon = Icons.Default.FormatQuote,
                                title = stringResource(R.string.quotes_title),
                                subtitle = stringResource(R.string.settings_quote_pools_subtitle),
                                onClick = onNavigateToQuotes,
                            )
                        }
                    }
                }

                // About section
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                    SectionHeader(stringResource(R.string.settings_section_about))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                        border = cardBorder,
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Column {
                            SettingsActionRow(
                                icon = Icons.Outlined.StarOutline,
                                title = stringResource(R.string.settings_rate_app),
                                subtitle = stringResource(R.string.settings_rate_app_subtitle),
                                showChevron = true,
                                onClick = onRateApp,
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.padding(horizontal = AppSpacing.lg),
                            )
                            SettingsActionRow(
                                icon = Icons.Outlined.Info,
                                title = stringResource(R.string.settings_about_row_title),
                                subtitle = stringResource(R.string.settings_version_format, appVersion),
                                tabularSubtitle = true,
                                showChevron = true,
                                onClick = onNavigateToAbout,
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = AppSpacing.sm),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                ) {
                    Image(
                        painter = painterResource(R.drawable.happy_puppy_logo_badge),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(68.dp),
                    )
                    Text(
                        text = stringResource(R.string.settings_studio_brand),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                Spacer(modifier = Modifier.height(AppSpacing.xl))
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    showChevron: Boolean = false,
    tabularSubtitle: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.width(AppSpacing.lg))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = if (tabularSubtitle) {
                    MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
                } else {
                    MaterialTheme.typography.bodyMedium
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (showChevron) {
            Spacer(modifier = Modifier.width(AppSpacing.sm))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(horizontal = AppSpacing.xs)
            .semantics { heading() },
    )
}

internal fun openPlayStore(
    packageName: String,
    launchUri: (String) -> Unit,
    onUnavailable: () -> Unit,
) {
    try {
        launchUri("market://details?id=$packageName")
    } catch (_: ActivityNotFoundException) {
        try {
            launchUri("https://play.google.com/store/apps/details?id=$packageName")
        } catch (_: ActivityNotFoundException) {
            onUnavailable()
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun SettingsScreenPreview() {
    SimpleRandomRemindersTheme(darkModePreference = DarkModePreference.SYSTEM, dynamicColor = false) {
        SettingsScreenContent(
            prefs = UserPreferences(defaultFrequency = 4, dynamicColor = false),
            appVersion = "1.1.1 (4)",
            snackbarHostState = remember { SnackbarHostState() },
            onNavigateBack = {},
            onUpdateDefaultFrequency = {},
            onUpdateDefaultActiveDays = {},
            onUpdateDynamicColor = {},
            onUpdateDarkMode = {},
            onExportPdf = {},
            onExportJson = {},
            onImportJson = {},
            onNavigateToAbout = {},
        )
    }
}
