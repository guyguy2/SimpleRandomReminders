package com.happypuppy.simplerandomreminders.ui.screen.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happypuppy.simplerandomreminders.data.preferences.PreferencesDataSource
import com.happypuppy.simplerandomreminders.data.preferences.UserPreferences
import com.happypuppy.simplerandomreminders.data.repository.QuoteRepository
import com.happypuppy.simplerandomreminders.data.repository.ReminderRepository
import com.happypuppy.simplerandomreminders.domain.model.DarkModePreference
import com.happypuppy.simplerandomreminders.domain.quotes.QuoteLibraryManager
import com.happypuppy.simplerandomreminders.domain.scheduler.ReminderScheduler
import com.happypuppy.simplerandomreminders.util.FullBackupPayload
import com.happypuppy.simplerandomreminders.util.JsonBackupManager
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
    data class ExportJsonSuccess(val count: Int, val poolCount: Int = 0) : SettingsEvent
    data class ImportJsonSuccess(val count: Int, val poolCount: Int = 0) : SettingsEvent
    data class Error(val type: SettingsErrorType) : SettingsEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesDataStore: PreferencesDataSource,
    private val reminderRepository: ReminderRepository,
    private val quoteRepository: QuoteRepository,
    private val quoteLibraryManager: QuoteLibraryManager,
    private val backupExporter: ReminderBackupExporter,
    private val reminderScheduler: ReminderScheduler,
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
                    val pools = quoteRepository.getAllPoolsOnce()
                    val customPools = pools.filter { !it.isBuiltIn }
                    val customPoolIds = customPools.map { it.id }.toSet()
                    val customQuotes = quoteRepository.getAllQuotesOnce()
                        .filter { it.category in customPoolIds }
                    val installedBuiltInIds = pools.filter { it.isBuiltIn }.map { it.id }
                    backupExporter.exportFullBackup(
                        payload = FullBackupPayload(
                            reminders = reminders,
                            customPools = customPools,
                            customQuotes = customQuotes,
                            installedBuiltInPackIds = installedBuiltInIds,
                        ),
                        outputUri = uriString,
                    )
                    reminders.size to customPools.size
                }
            }.onSuccess { (count, poolCount) ->
                _events.send(SettingsEvent.ExportJsonSuccess(count = count, poolCount = poolCount))
            }.onFailure {
                _events.send(SettingsEvent.Error(SettingsErrorType.EXPORT_JSON_FAILED))
            }
        }
    }

    fun importJson(uriString: String) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val payload = backupExporter.importFullBackup(uriString)
                    quoteLibraryManager.ensureInitialized()
                    val existingPools = quoteRepository.getAllPoolsOnce().associateBy { it.id }
                    val existingBuiltInIds = existingPools.values
                        .filter { it.isBuiltIn }
                        .map { it.id }
                        .toSet()

                    var importedPoolCount = 0
                    payload.installedBuiltInPackIds
                        .filter { it !in existingBuiltInIds }
                        .forEach { packId ->
                            if (quoteLibraryManager.installBuiltInPack(packId)) {
                                importedPoolCount++
                            }
                        }

                    payload.customPools.forEach { pool ->
                        if (!JsonBackupManager.isValidCustomPoolId(pool.id)) return@forEach
                        val poolQuotes = payload.customQuotes
                            .filter { it.category == pool.id }
                            .map { it.copy(id = 0, category = pool.id) }
                        if (pool.id !in existingPools) {
                            quoteRepository.installOrReplacePool(pool.copy(isBuiltIn = false), poolQuotes)
                            importedPoolCount++
                        } else if (existingPools[pool.id]?.isBuiltIn == false) {
                            // Merge non-duplicate quotes into an existing custom pool
                            val existingKeys = quoteRepository.getQuotesByCategoryOnce(pool.id)
                                .map { "${it.text.trim().lowercase()}|${it.author.trim().lowercase()}" }
                                .toSet()
                            val newQuotes = poolQuotes.filter {
                                "${it.text.trim().lowercase()}|${it.author.trim().lowercase()}" !in existingKeys
                            }
                            if (newQuotes.isNotEmpty()) {
                                quoteRepository.seedQuotes(newQuotes)
                                importedPoolCount++
                            }
                        }
                    }

                    payload.reminders.forEach { reminder ->
                        val id = reminderRepository.insertReminder(reminder)
                        if (reminder.isActive) {
                            reminderScheduler.scheduleReminder(reminder.copy(id = id))
                        }
                    }
                    payload.reminders.size to importedPoolCount
                }
            }.onSuccess { (count, poolCount) ->
                _events.send(SettingsEvent.ImportJsonSuccess(count = count, poolCount = poolCount))
            }.onFailure {
                _events.send(SettingsEvent.Error(SettingsErrorType.IMPORT_JSON_FAILED))
            }
        }
    }
}
