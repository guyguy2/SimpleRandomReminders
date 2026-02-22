package com.happypuppy.simplerandomreminders.ui.screen.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happypuppy.simplerandomreminders.data.repository.ReminderRepository
import com.happypuppy.simplerandomreminders.domain.model.Reminder
import com.happypuppy.simplerandomreminders.domain.model.ReminderColor
import com.happypuppy.simplerandomreminders.domain.model.SortMode
import com.happypuppy.simplerandomreminders.domain.scheduler.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val reminders: List<Reminder> = emptyList(),
    val searchQuery: String = "",
    val sortMode: SortMode = SortMode.DATE_NEWEST,
    val isLoading: Boolean = true,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val reminderRepository: ReminderRepository,
    private val reminderScheduler: ReminderScheduler,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val sortMode = MutableStateFlow(SortMode.DATE_NEWEST)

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
}
