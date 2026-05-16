package com.happypuppy.simplerandomreminders.ui.screen.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happypuppy.simplerandomreminders.data.preferences.UserPreferences
import com.happypuppy.simplerandomreminders.data.preferences.UserPreferencesDataStore
import com.happypuppy.simplerandomreminders.data.repository.ReminderRepository
import com.happypuppy.simplerandomreminders.ui.theme.DarkModePreference
import com.happypuppy.simplerandomreminders.util.JsonBackupManager
import com.happypuppy.simplerandomreminders.util.PdfExporter
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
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

sealed interface SettingsEvent {
    data class ExportPdfSuccess(val count: Int) : SettingsEvent
    data class ExportJsonSuccess(val count: Int) : SettingsEvent
    data class ImportJsonSuccess(val count: Int) : SettingsEvent
    data class Error(val message: String) : SettingsEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val reminderRepository: ReminderRepository,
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

    fun exportPdf(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val reminders = reminderRepository.getAllReminders().first()
                    PdfExporter.exportToPdf(appContext, reminders, uri)
                    reminders.size
                }
            }.onSuccess { count ->
                _events.send(SettingsEvent.ExportPdfSuccess(count))
            }.onFailure { e ->
                _events.send(SettingsEvent.Error(e.message ?: "PDF export failed"))
            }
        }
    }

    fun exportJson(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val reminders = reminderRepository.getAllReminders().first()
                    JsonBackupManager.exportToJson(appContext, reminders, uri)
                    reminders.size
                }
            }.onSuccess { count ->
                _events.send(SettingsEvent.ExportJsonSuccess(count))
            }.onFailure { e ->
                _events.send(SettingsEvent.Error(e.message ?: "JSON export failed"))
            }
        }
    }

    fun importJson(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val imported = JsonBackupManager.importFromJson(appContext, uri)
                    imported.forEach { reminderRepository.insertReminder(it) }
                    imported.size
                }
            }.onSuccess { count ->
                _events.send(SettingsEvent.ImportJsonSuccess(count))
            }.onFailure { e ->
                _events.send(SettingsEvent.Error(e.message ?: "JSON import failed"))
            }
        }
    }
}
