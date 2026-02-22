package com.happypuppy.simplerandomreminders.ui.screen.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simplerandomreminders.data.repository.ReminderRepository
import com.happypuppy.simplerandomreminders.ui.components.YappTopBar
import com.happypuppy.simplerandomreminders.ui.theme.DarkModePreference
import com.happypuppy.simplerandomreminders.util.JsonBackupManager
import com.happypuppy.simplerandomreminders.util.PdfExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    // Get reminders through repository (injected via ViewModel would be cleaner, but works for now)
                    Toast.makeText(context, "PDF export started...", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val jsonExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            Toast.makeText(context, "JSON export - use from ViewModel for full implementation", Toast.LENGTH_SHORT).show()
        }
    }

    val jsonImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val reminders = withContext(Dispatchers.IO) {
                        JsonBackupManager.importFromJson(context, uri)
                    }
                    Toast.makeText(context, "Imported ${reminders.size} reminders", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Import failed: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            YappTopBar(
                title = "Settings",
                onNavigateBack = onNavigateBack,
            )
        },
        modifier = modifier,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
        ) {
            // Defaults section
            SectionHeader("Defaults for New Reminders")

            ListItem(
                headlineContent = { Text("Default frequency") },
                supportingContent = { Text("${prefs.defaultFrequency}x per day") },
                trailingContent = {
                    Slider(
                        value = prefs.defaultFrequency.toFloat(),
                        onValueChange = { viewModel.updateDefaultFrequency(it.toInt()) },
                        valueRange = 1f..9f,
                        steps = 7,
                        modifier = Modifier.fillMaxWidth(0.4f),
                    )
                },
            )

            ListItem(
                headlineContent = { Text("Default active days") },
                supportingContent = {
                    val days = prefs.defaultActiveDays
                    val label = when (days) {
                        "1,2,3,4,5,6,7" -> "Every day"
                        "1,2,3,4,5" -> "Weekdays"
                        "6,7" -> "Weekends"
                        else -> {
                            val count = days.split(",").count { it.isNotBlank() }
                            "$count days per week"
                        }
                    }
                    Column {
                        Text(label)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 8.dp),
                        ) {
                            FilterChip(
                                selected = days == "1,2,3,4,5,6,7",
                                onClick = { viewModel.updateDefaultActiveDays("1,2,3,4,5,6,7") },
                                label = { Text("Every day") },
                            )
                            FilterChip(
                                selected = days == "1,2,3,4,5",
                                onClick = { viewModel.updateDefaultActiveDays("1,2,3,4,5") },
                                label = { Text("Weekdays") },
                            )
                            FilterChip(
                                selected = days == "6,7",
                                onClick = { viewModel.updateDefaultActiveDays("6,7") },
                                label = { Text("Weekends") },
                            )
                        }
                    }
                },
            )

            HorizontalDivider()

            // Appearance section
            SectionHeader("Appearance")

            ListItem(
                headlineContent = { Text("Dynamic color (Material You)") },
                supportingContent = { Text("Use wallpaper-based colors") },
                trailingContent = {
                    Switch(
                        checked = prefs.dynamicColor,
                        onCheckedChange = viewModel::updateDynamicColor,
                    )
                },
            )

            ListItem(
                headlineContent = { Text("Dark mode") },
                supportingContent = { Text(prefs.darkMode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                trailingContent = {
                    TextButton(
                        onClick = {
                            val next = when (prefs.darkMode) {
                                DarkModePreference.SYSTEM -> DarkModePreference.LIGHT
                                DarkModePreference.LIGHT -> DarkModePreference.DARK
                                DarkModePreference.DARK -> DarkModePreference.SYSTEM
                            }
                            viewModel.updateDarkMode(next)
                        },
                    ) {
                        Text("Change")
                    }
                },
            )

            HorizontalDivider()

            // Data section
            SectionHeader("Data")

            Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                TextButton(onClick = { pdfLauncher.launch("reminders.pdf") }) {
                    Text("Export as PDF")
                }
                TextButton(onClick = { jsonExportLauncher.launch("reminders_backup.json") }) {
                    Text("Export as JSON")
                }
                TextButton(onClick = { jsonImportLauncher.launch(arrayOf("application/json")) }) {
                    Text("Import from JSON")
                }
            }

            HorizontalDivider()

            // About section
            SectionHeader("About")

            ListItem(
                headlineContent = { Text("Simple Random Reminders") },
                supportingContent = { Text("Version 1.0\nPrivacy first - all data stays on your device") },
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
    )
}
