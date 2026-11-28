package com.happypuppy.simplerandomreminders.ui.screen.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happypuppy.simplerandomreminders.data.preferences.PreferencesDataSource
import com.happypuppy.simplerandomreminders.data.preferences.UserPreferences
import com.happypuppy.simplerandomreminders.data.repository.ReminderRepository
import com.happypuppy.simplerandomreminders.domain.model.DarkModePreference
import com.happypuppy.simplerandomreminders.util.ReminderBackupExporter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Typed export/import failures mapped to localized user-friendly copy in the UI layer. */
enum class SettingsErrorType {
    EXPORT_PDF_FAILED,
    EXPORT_JSON_FAILED,
    IMPORT_JSON_FAILED,
}

sealed interface SettingsEvent {
    data class ExportPdfSuccess(val count: Int) : SettingsEvent
    data class ExportJsonSuccess(val count: Int) : SettingsEvent
    data class ImportJsonSuccess(val count: Int) : SettingsEvent
    data class Error(val type: SettingsErrorType) : SettingsEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesDataStore: PreferencesDataSource,
    private val reminderRepository: ReminderRepository,
    private val backupExporter: ReminderBackupExporter,
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesDataStore.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    private val _events = Channel<SettingsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun updateDefaultFrequency(value: Int) {
        viewModelScope.launch { preferencesDataStore.updateDefaultFrequency(value) }
    }

    fun updateDefaultStartMinutes(value: Int) {
        viewModelScope.launch { preferencesDataStore.updateDefaultStartMinutes(value) }
    }

    fun updateDefaultEndMinutes(value: Int) {
        viewModelScope.launch { preferencesDataStore.updateDefaultEndMinutes(value) }
    }

    fun updateDefaultActiveDays(value: String) {
        viewModelScope.launch { preferencesDataStore.updateDefaultActiveDays(value) }
    }

    fun updateDynamicColor(value: Boolean) {
        viewModelScope.launch { preferencesDataStore.updateDynamicColor(value) }
    }

    fun updateDarkMode(value: DarkModePreference) {
        viewModelScope.launch { preferencesDataStore.updateDarkMode(value) }
    }

    fun exportPdf(uri: Uri) = exportPdf(uri.toString())

    fun exportJson(uri: Uri) = exportJson(uri.toString())

    fun importJson(uri: Uri) = importJson(uri.toString())

    /** Test-friendly overload that avoids constructing [Uri] on the JVM unit-test classpath. */
    fun exportPdf(uriString: String) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val reminders = reminderRepository.getAllReminders().first()
                    backupExporter.exportPdf(reminders, uriString)
                    reminders.size
                }
            }.onSuccess { count ->
                _events.send(SettingsEvent.ExportPdfSuccess(count))
            }.onFailure {
                _events.send(SettingsEvent.Error(SettingsErrorType.EXPORT_PDF_FAILED))
            }
        }
    }

    fun exportJson(uriString: String) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val reminders = reminderRepository.getAllReminders().first()
                    backupExporter.exportJson(reminders, uriString)
                    reminders.size
                }
            }.onSuccess { count ->
                _events.send(SettingsEvent.ExportJsonSuccess(count))
            }.onFailure {
                _events.send(SettingsEvent.Error(SettingsErrorType.EXPORT_JSON_FAILED))
            }
        }
    }

    fun importJson(uriString: String) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val imported = backupExporter.importJson(uriString)
                    imported.forEach { reminderRepository.insertReminder(it) }
                    imported.size
                }
            }.onSuccess { count ->
                _events.send(SettingsEvent.ImportJsonSuccess(count))
            }.onFailure {
                _events.send(SettingsEvent.Error(SettingsErrorType.IMPORT_JSON_FAILED))
            }
        }
    }
}
