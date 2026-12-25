package com.happypuppy.simplerandomreminders.ui.screen.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happypuppy.simplerandomreminders.data.preferences.PreferencesDataSource
import com.happypuppy.simplerandomreminders.data.repository.QuoteRepository
import com.happypuppy.simplerandomreminders.data.repository.ReminderRepository
import com.happypuppy.simplerandomreminders.domain.model.ActionItem
import com.happypuppy.simplerandomreminders.domain.model.QuotePoolCategory
import com.happypuppy.simplerandomreminders.domain.model.QuotePoolId
import com.happypuppy.simplerandomreminders.domain.model.QuotePoolWithCount
import com.happypuppy.simplerandomreminders.domain.model.Reminder
import com.happypuppy.simplerandomreminders.domain.model.ReminderColor
import com.happypuppy.simplerandomreminders.domain.model.ReminderPresets
import com.happypuppy.simplerandomreminders.domain.quotes.QuoteLibraryManager
import com.happypuppy.simplerandomreminders.domain.quotes.QuoteMessageResolver
import com.happypuppy.simplerandomreminders.domain.scheduler.ReminderScheduler
import com.happypuppy.simplerandomreminders.notification.NotificationPreviewer
import com.happypuppy.simplerandomreminders.util.isSingleGrapheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import javax.inject.Inject

/** Typed validation errors mapped to localized string resources in the UI layer. */
enum class EditorValidationError {
    EMPTY_MESSAGE,
    INVALID_TIME_WINDOW,
}

data class EditorUiState(
    val message: String = "",
    val color: ReminderColor = ReminderColor.TEAL,
    val frequencyPerDay: Int = 3,
    val timeWindowStartMinutes: Int = 540,
    val timeWindowEndMinutes: Int = 1260,
    val activeDays: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val notificationSoundUri: String? = null,
    val actionItems: List<ActionItem> = emptyList(),
    val quoteCategory: String? = null,
    val installedPools: List<QuotePoolWithCount> = emptyList(),
    val iconEmoji: String? = null,
    val isEditing: Boolean = false,
    val isSaving: Boolean = false,
    val isLoaded: Boolean = false,
    val validationError: EditorValidationError? = null,
) {
    val isRotatingQuote: Boolean
        get() = !quoteCategory.isNullOrBlank()

    val isSelectedPoolMissing: Boolean
        get() {
            val category = quoteCategory ?: return false
            if (category == QuotePoolCategory.ALL) return false
            return installedPools.none { it.pool.id == category }
        }

    val canInstallSelectedPool: Boolean
        get() = isSelectedPoolMissing && quoteCategory?.let { QuotePoolId.isBuiltInCategory(it) } == true
}

/** One-shot events the editor screen reacts to (navigation or persistence failure), delivered via [ReminderEditorViewModel.events]. */
sealed interface EditorEvent {
    /** The reminder was persisted (and scheduled if active); the screen should navigate back. */
    data object Saved : EditorEvent

    /** Persisting or scheduling the reminder failed; the screen should inform the user. */
    data object SaveFailed : EditorEvent

    /** The reminder was cancelled and deleted; the screen should navigate back. */
    data object Deleted : EditorEvent

    /** Cancelling or deleting the reminder failed; the screen should inform the user. */
    data object DeleteFailed : EditorEvent
}

@HiltViewModel
class ReminderEditorViewModel @Inject constructor(
    private val reminderRepository: ReminderRepository,
    private val reminderScheduler: ReminderScheduler,
    private val preferencesDataStore: PreferencesDataSource,
    private val notificationManager: NotificationPreviewer,
    private val quoteMessageResolver: QuoteMessageResolver,
    private val quoteRepository: QuoteRepository,
    private val quoteLibraryManager: QuoteLibraryManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState

    private val _events = Channel<EditorEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var existingReminder: Reminder? = null

    init {
        viewModelScope.launch {
            quoteLibraryManager.ensureInitialized()
            quoteRepository.getPoolsWithCounts().collect { pools ->
                _uiState.update { it.copy(installedPools = pools) }
            }
        }
    }

    fun installQuotePack(packId: String) {
        viewModelScope.launch {
            quoteLibraryManager.installBuiltInPack(packId)
        }
    }

    fun loadReminder(
        reminderId: Long,
        initialMessage: String = "",
        presetId: String = "",
        initialQuoteCategory: String = "",
        initialEmoji: String = "",
    ) {
        if (_uiState.value.isLoaded) return
        viewModelScope.launch {
            if (reminderId != -1L) {
                val reminder = reminderRepository.getReminderById(reminderId)
                if (reminder != null) {
                    existingReminder = reminder
                    _uiState.update { current ->
                        EditorUiState(
                            message = reminder.message,
                            color = reminder.color,
                            frequencyPerDay = reminder.frequencyPerDay,
                            timeWindowStartMinutes = reminder.timeWindowStartMinutes,
                            timeWindowEndMinutes = reminder.timeWindowEndMinutes,
                            activeDays = reminder.activeDays,
                            notificationSoundUri = reminder.notificationSoundUri,
                            actionItems = reminder.actionItems,
                            quoteCategory = reminder.quoteCategory,
                            installedPools = current.installedPools,
                            iconEmoji = reminder.iconEmoji,
                            isEditing = true,
                            isLoaded = true,
                        )
                    }
                    return@launch
                }
            }
            if (presetId.isNotBlank()) {
                val preset = ReminderPresets.findById(presetId)
                if (preset != null) {
                    _uiState.update { current ->
                        EditorUiState(
                            message = preset.message,
                            color = preset.color,
                            frequencyPerDay = preset.frequencyPerDay,
                            timeWindowStartMinutes = preset.timeWindowStartMinutes,
                            timeWindowEndMinutes = preset.timeWindowEndMinutes,
                            activeDays = preset.activeDays,
                            actionItems = preset.actionItemQuestion?.let { listOf(ActionItem(question = it)) }.orEmpty(),
                            quoteCategory = preset.quoteCategory,
                            installedPools = current.installedPools,
                            iconEmoji = preset.iconEmoji,
                            isLoaded = true,
                        )
                    }
                    return@launch
                }
            }
            val prefs = preferencesDataStore.preferences.first()
            val resolvedQuoteCategory = initialQuoteCategory.takeIf { it.isNotBlank() }
            val resolvedMessage = when {
                initialMessage.isNotBlank() -> initialMessage
                resolvedQuoteCategory != null -> defaultTitleForQuoteCategory(resolvedQuoteCategory)
                else -> ""
            }
            val resolvedEmoji = initialEmoji.trim().takeIf { it.isNotEmpty() && isSingleGrapheme(it) }
            _uiState.update { current ->
                EditorUiState(
                    message = resolvedMessage,
                    frequencyPerDay = prefs.defaultFrequency,
                    timeWindowStartMinutes = prefs.defaultStartMinutes,
                    timeWindowEndMinutes = prefs.defaultEndMinutes,
                    activeDays = prefs.defaultActiveDays.split(",")
                        .filter { it.isNotBlank() }
                        .map { DayOfWeek.of(it.trim().toInt()) }
                        .toSet(),
                    quoteCategory = resolvedQuoteCategory,
                    installedPools = current.installedPools,
                    iconEmoji = resolvedEmoji,
                    isLoaded = true,
                )
            }
        }
    }

    fun onMessageChanged(message: String) {
        _uiState.update { it.copy(message = message, validationError = null) }
    }

    fun onIconEmojiChanged(raw: String) {
        if (raw.isEmpty()) {
            _uiState.update { it.copy(iconEmoji = null) }
            return
        }
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(iconEmoji = null) }
            return
        }
        if (isSingleGrapheme(trimmed)) {
            _uiState.update { it.copy(iconEmoji = trimmed) }
        }
    }

    fun onQuoteCategoryChanged(category: String?) {
        _uiState.update { state ->
            val updatedMessage = if (category != null && (state.message.isBlank() || state.message in DEFAULT_QUOTE_TITLES)) {
                defaultTitleForQuoteCategory(category)
            } else {
                state.message
            }
            state.copy(
                quoteCategory = category,
                message = updatedMessage,
                validationError = null,
            )
        }
    }

    fun onColorChanged(color: ReminderColor) {
        _uiState.update { it.copy(color = color) }
    }

    fun onFrequencyChanged(frequency: Int) {
        _uiState.update { it.copy(frequencyPerDay = frequency.coerceIn(1, 9)) }
    }

    fun onStartTimeChanged(minutes: Int) {
        _uiState.update { it.copy(timeWindowStartMinutes = minutes, validationError = null) }
    }

    fun onEndTimeChanged(minutes: Int) {
        _uiState.update { it.copy(timeWindowEndMinutes = minutes, validationError = null) }
    }

    fun onDayToggled(day: DayOfWeek) {
        _uiState.update { state ->
            val newDays = if (state.activeDays.contains(day)) {
                if (state.activeDays.size > 1) state.activeDays - day else state.activeDays
            } else {
                state.activeDays + day
            }
            state.copy(activeDays = newDays)
        }
    }

    fun onDaysSelected(days: Set<DayOfWeek>) {
        _uiState.update { it.copy(activeDays = days) }
    }

    fun previewNotification() {
        val state = _uiState.value
        viewModelScope.launch {
            val previewText = quoteMessageResolver.resolveForQuoteCategory(
                quoteCategory = state.quoteCategory,
                fallbackMessage = state.message,
            )
            val previewTitle = if (state.isRotatingQuote && state.message.isNotBlank()) {
                state.message
            } else {
                null
            }
            notificationManager.showPreviewNotification(
                message = previewText,
                soundUri = state.notificationSoundUri,
                title = previewTitle,
                iconEmoji = state.iconEmoji,
            )
        }
    }

    fun onSoundUriChanged(uri: String?) {
        _uiState.update { it.copy(notificationSoundUri = uri) }
    }

    fun onAddActionItem() {
        _uiState.update { state ->
            state.copy(actionItems = state.actionItems + ActionItem())
        }
    }

    fun onActionItemQuestionChanged(index: Int, question: String) {
        _uiState.update { state ->
            val items = state.actionItems.toMutableList()
            if (index in items.indices) {
                items[index] = items[index].copy(question = question)
            }
            state.copy(actionItems = items)
        }
    }

    fun onRemoveActionItem(index: Int) {
        _uiState.update { state ->
            val items = state.actionItems.toMutableList()
            if (index in items.indices) {
                items.removeAt(index)
            }
            state.copy(actionItems = items)
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving) return
        if (state.message.isBlank()) {
            _uiState.update { it.copy(validationError = EditorValidationError.EMPTY_MESSAGE) }
            return
        }
        if (state.timeWindowEndMinutes <= state.timeWindowStartMinutes) {
            _uiState.update { it.copy(validationError = EditorValidationError.INVALID_TIME_WINDOW) }
            return
        }

        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            try {
                val now = System.currentTimeMillis()
                val actionItems = state.actionItems.filter { it.question.isNotBlank() }

                val normalizedEmoji = state.iconEmoji?.trim()?.takeIf { it.isNotEmpty() && isSingleGrapheme(it) }
                val reminder = if (state.isEditing && existingReminder != null) {
                    existingReminder!!.copy(
                        message = state.message,
                        color = state.color,
                        frequencyPerDay = state.frequencyPerDay,
                        timeWindowStartMinutes = state.timeWindowStartMinutes,
                        timeWindowEndMinutes = state.timeWindowEndMinutes,
                        activeDays = state.activeDays,
                        notificationSoundUri = state.notificationSoundUri,
                        actionItems = actionItems,
                        quoteCategory = state.quoteCategory,
                        iconEmoji = normalizedEmoji,
                        updatedAt = now,
                    )
                } else {
                    Reminder(
                        message = state.message,
                        color = state.color,
                        frequencyPerDay = state.frequencyPerDay,
                        timeWindowStartMinutes = state.timeWindowStartMinutes,
                        timeWindowEndMinutes = state.timeWindowEndMinutes,
                        activeDays = state.activeDays,
                        notificationSoundUri = state.notificationSoundUri,
                        actionItems = actionItems,
                        quoteCategory = state.quoteCategory,
                        iconEmoji = normalizedEmoji,
                        createdAt = now,
                        updatedAt = now,
                    )
                }

                val savedReminder = if (state.isEditing) {
                    reminderRepository.updateReminder(reminder)
                    reminderScheduler.cancelReminder(reminder)
                    reminder
                } else {
                    val id = reminderRepository.insertReminder(reminder)
                    reminder.copy(id = id)
                }

                if (savedReminder.isActive) {
                    reminderScheduler.scheduleReminder(savedReminder)
                }

                _events.send(EditorEvent.Saved)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                _events.send(EditorEvent.SaveFailed)
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    fun delete() {
        val state = _uiState.value
        val target = existingReminder
        if (!state.isEditing || target == null || state.isSaving) return

        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            try {
                reminderScheduler.cancelReminder(target)
                reminderRepository.deleteReminder(target.id)
                _events.send(EditorEvent.Deleted)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                _events.send(EditorEvent.DeleteFailed)
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    private fun defaultTitleForQuoteCategory(category: String): String =
        _uiState.value.installedPools.firstOrNull { it.pool.id == category }?.pool?.name
            ?: when (category) {
                QuotePoolCategory.MOTIVATION -> "Motivation Quotes"
                QuotePoolCategory.POSITIVITY -> "Positive Messages"
                QuotePoolCategory.MINDFULNESS -> "Mindfulness Quotes"
                QuotePoolCategory.HEALTH -> "Health Quotes"
                QuotePoolCategory.GRATITUDE -> "Gratitude Quotes"
                QuotePoolCategory.STOIC -> "Stoic Wisdom"
                QuotePoolCategory.HABITS -> "Habits & Focus"
                else -> "Quote of the Day"
            }

    private companion object {
        val DEFAULT_QUOTE_TITLES = setOf(
            "Quote of the Day",
            "Motivation Quotes",
            "Motivation Boost",
            "Inspiration & Motivation",
            "Positive Messages",
            "Positive Message",
            "Mindfulness Quotes",
            "Mindful Moment",
            "Mindfulness & Calm",
            "Health Quotes",
            "Health & Fitness",
            "Gratitude Quotes",
            "Evening Gratitude",
            "Gratitude",
            "Stoic Wisdom",
            "Habits & Focus",
        )
    }
}
