package com.happypuppy.simplerandomreminders.ui.screen.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happypuppy.simplerandomreminders.data.preferences.PreferencesDataSource
import com.happypuppy.simplerandomreminders.data.repository.ReminderRepository
import com.happypuppy.simplerandomreminders.domain.model.Reminder
import com.happypuppy.simplerandomreminders.domain.model.ReminderColor
import com.happypuppy.simplerandomreminders.domain.model.ReminderPreset
import com.happypuppy.simplerandomreminders.domain.model.ReminderPresets
import com.happypuppy.simplerandomreminders.domain.model.SortMode
import com.happypuppy.simplerandomreminders.domain.scheduler.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val reminders: List<Reminder> = emptyList(),
    val searchQuery: String = "",
    val sortMode: SortMode = SortMode.DATE_NEWEST,
    val isLoading: Boolean = true,
)

sealed interface HomeEvent {
    data class PresetAdded(val title: String) : HomeEvent
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val reminderRepository: ReminderRepository,
    private val reminderScheduler: ReminderScheduler,
    private val preferencesDataStore: PreferencesDataSource,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val sortMode = MutableStateFlow(SortMode.DATE_NEWEST)

    private val _events = Channel<HomeEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        seedStarterRemindersIfNeeded()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val reminders = searchQuery.flatMapLatest { query ->
        if (query.isBlank()) {
            reminderRepository.getAllReminders()
        } else {
            reminderRepository.searchReminders(query)
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        reminders,
        searchQuery,
        sortMode,
    ) { reminderList, query, sort ->
        val sorted = when (sort) {
            SortMode.DATE_NEWEST -> reminderList.sortedByDescending { it.createdAt }
            SortMode.DATE_OLDEST -> reminderList.sortedBy { it.createdAt }
            SortMode.ALPHABETICAL -> reminderList.sortedBy { it.message.lowercase() }
            SortMode.COLOR -> reminderList.sortedBy { ReminderColor.entries.indexOf(it.color) }
        }
        HomeUiState(
            reminders = sorted,
            searchQuery = query,
            sortMode = sort,
            isLoading = false,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        HomeUiState(),
    )

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun onSortModeChanged(mode: SortMode) {
        sortMode.value = mode
    }

    fun onToggleReminder(reminder: Reminder) {
        viewModelScope.launch {
            reminderRepository.setReminderActive(reminder.id, !reminder.isActive)
            if (reminder.isActive) {
                reminderScheduler.cancelReminder(reminder)
            } else {
                reminderScheduler.scheduleReminder(reminder.copy(isActive = true))
            }
        }
    }

    fun onDeleteReminder(reminder: Reminder) {
        viewModelScope.launch {
            reminderScheduler.cancelReminder(reminder)
            reminderRepository.deleteReminder(reminder.id)
        }
    }

    /**
     * Re-inserts a previously deleted reminder. A new row id is generated so the original
     * row id is not preserved; the user-visible content (message, color, action items, etc.)
     * is restored intact. The reminder is rescheduled only if it was active when deleted.
     */
    fun onUndoDeleteReminder(reminder: Reminder) {
        viewModelScope.launch {
            val restored = reminder.copy(id = 0)
            val newId = reminderRepository.insertReminder(restored)
            if (restored.isActive) {
                reminderScheduler.scheduleReminder(restored.copy(id = newId))
            }
        }
    }

    fun onAddPreset(preset: ReminderPreset) {
        viewModelScope.launch {
            val reminder = preset.toReminder(isActive = true)
            val newId = reminderRepository.insertReminder(reminder)
            reminderScheduler.scheduleReminder(reminder.copy(id = newId))
            _events.send(HomeEvent.PresetAdded(preset.title))
        }
    }

    fun onExactAlarmPermissionGranted() {
        viewModelScope.launch {
            reminderScheduler.ensureRemindersScheduled()
        }
    }

    private fun seedStarterRemindersIfNeeded() {
        viewModelScope.launch {
            val prefs = preferencesDataStore.preferences.first()
            if (prefs.startersSeeded) return@launch

            if (reminderRepository.getReminderCount() == 0) {
                val baseTime = System.currentTimeMillis()
                ReminderPresets.starters.forEachIndexed { index, preset ->
                    // Descending timestamps so the first starter (Quote of the Day) appears first.
                    val timestamp = baseTime - index * 1_000L
                    reminderRepository.insertReminder(
                        preset.toReminder(isActive = false, nowMillis = timestamp),
                    )
                }
            }
            preferencesDataStore.setStartersSeeded()
        }
    }
}
