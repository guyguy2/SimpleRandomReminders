package com.happypuppy.simplerandomreminders.ui.screen.editor

import app.cash.turbine.test
import com.happypuppy.simplerandomreminders.data.preferences.UserPreferences
import com.happypuppy.simplerandomreminders.data.repository.ReminderRepository
import com.happypuppy.simplerandomreminders.domain.model.ActionItem
import com.happypuppy.simplerandomreminders.domain.model.Quote
import com.happypuppy.simplerandomreminders.domain.model.QuotePoolCategory
import com.happypuppy.simplerandomreminders.domain.model.Reminder
import com.happypuppy.simplerandomreminders.domain.model.ReminderColor
import com.happypuppy.simplerandomreminders.domain.quotes.QuoteLibraryManager
import com.happypuppy.simplerandomreminders.domain.quotes.QuoteMessageResolver
import com.happypuppy.simplerandomreminders.fake.FakeBundledQuotesLoader
import com.happypuppy.simplerandomreminders.fake.FakeNotificationPreviewer
import com.happypuppy.simplerandomreminders.fake.FakePreferencesDataSource
import com.happypuppy.simplerandomreminders.fake.FakeQuoteRepository
import com.happypuppy.simplerandomreminders.fake.FakeReminderRepository
import com.happypuppy.simplerandomreminders.fake.FakeReminderScheduler
import com.happypuppy.simplerandomreminders.util.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.DayOfWeek

@OptIn(ExperimentalCoroutinesApi::class)
class ReminderEditorViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repo = FakeReminderRepository()
    private val scheduler = FakeReminderScheduler()
    private val previewer = FakeNotificationPreviewer()
    private val quoteRepo = FakeQuoteRepository()
    private val quotesLoader = FakeBundledQuotesLoader(
        listOf(
            Quote(id = 1, text = "Keep going.", author = "Sam", category = QuotePoolCategory.MOTIVATION),
        ),
    )

    private fun viewModel(
        prefs: FakePreferencesDataSource = FakePreferencesDataSource(),
        reminderRepository: ReminderRepository = repo,
    ): ReminderEditorViewModel {
        val libraryManager = QuoteLibraryManager(quoteRepo, reminderRepository, prefs, quotesLoader)
        return ReminderEditorViewModel(
            reminderRepository = reminderRepository,
            reminderScheduler = scheduler,
            preferencesDataStore = prefs,
            notificationManager = previewer,
            quoteMessageResolver = QuoteMessageResolver(quoteRepo, libraryManager),
            quoteRepository = quoteRepo,
            quoteLibraryManager = libraryManager,
        )
    }

    // --- load defaults / load existing ---

    @Test
    fun `loadReminder with -1 id seeds state from preferences defaults`() = runTest {
        val prefs = FakePreferencesDataSource(
            UserPreferences(
                defaultFrequency = 5,
                defaultStartMinutes = 600,
                defaultEndMinutes = 1200,
                defaultActiveDays = "1,3,5",
            ),
        )
        val vm = viewModel(prefs)

        vm.loadReminder(reminderId = -1L, initialMessage = "preset")

        val state = vm.uiState.value
        assertEquals("preset", state.message)
        assertEquals(5, state.frequencyPerDay)
        assertEquals(600, state.timeWindowStartMinutes)
        assertEquals(1200, state.timeWindowEndMinutes)
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY), state.activeDays)
        assertFalse(state.isEditing)
        assertTrue(state.isLoaded)
    }

    @Test
    fun `loadReminder with existing id populates state from repository`() = runTest {
        val existing = Reminder(
            id = 7,
            message = "drink water",
            color = ReminderColor.ORANGE,
            frequencyPerDay = 4,
            timeWindowStartMinutes = 480,
            timeWindowEndMinutes = 1080,
            activeDays = setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY),
            notificationSoundUri = "content://uri",
            actionItems = listOf(ActionItem(question = "did you?")),
            isActive = true,
        )
        repo.seed(listOf(existing))
        val vm = viewModel()

        vm.loadReminder(reminderId = 7L)

        val state = vm.uiState.value
        assertEquals("drink water", state.message)
        assertEquals(ReminderColor.ORANGE, state.color)
        assertEquals(4, state.frequencyPerDay)
        assertEquals(480, state.timeWindowStartMinutes)
        assertEquals(1080, state.timeWindowEndMinutes)
        assertEquals(setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY), state.activeDays)
        assertEquals("content://uri", state.notificationSoundUri)
        assertEquals(1, state.actionItems.size)
        assertTrue(state.isEditing)
        assertTrue(state.isLoaded)
    }

    @Test
    fun `loadReminder is idempotent once state is loaded`() = runTest {
        val prefs = FakePreferencesDataSource(UserPreferences(defaultFrequency = 5))
        val vm = viewModel(prefs)
        vm.loadReminder(reminderId = -1L, initialMessage = "first")

        // Mutate state — a second loadReminder must not blow away the user's edits.
        vm.onMessageChanged("user typed")
        vm.loadReminder(reminderId = -1L, initialMessage = "second")

        assertEquals("user typed", vm.uiState.value.message)
    }

    // --- validation ---

    @Test
    fun `save with blank message sets validationError and does not persist`() = runTest {
        val vm = viewModel()
        vm.loadReminder(reminderId = -1L)
        vm.onMessageChanged("   ")

        vm.events.test {
            vm.save()
            expectNoEvents()
        }

        assertEquals(
            EditorValidationError.EMPTY_MESSAGE,
            vm.uiState.value.validationError,
        )
        assertTrue(repo.currentReminders().isEmpty())
        assertTrue(scheduler.scheduled.isEmpty())
    }

    @Test
    fun `save with end time not after start time sets validationError`() = runTest {
        val vm = viewModel()
        vm.loadReminder(reminderId = -1L)
        vm.onMessageChanged("hydrate")
        vm.onStartTimeChanged(600)
        vm.onEndTimeChanged(600)

        vm.events.test {
            vm.save()
            expectNoEvents()
        }

        assertEquals(
            EditorValidationError.INVALID_TIME_WINDOW,
            vm.uiState.value.validationError,
        )
        assertTrue(scheduler.scheduled.isEmpty())
    }

    @Test
    fun `onMessageChanged clears existing validationError`() = runTest {
        val vm = viewModel()
        vm.loadReminder(reminderId = -1L)
        vm.save() // triggers blank-message error
        assertNotNull(vm.uiState.value.validationError)

        vm.onMessageChanged("now valid")

        assertNull(vm.uiState.value.validationError)
    }

    // --- save: insert / update / scheduling ---

    @Test
    fun `save inserts new reminder and schedules exactly once`() = runTest {
        val vm = viewModel()
        vm.loadReminder(reminderId = -1L)
        vm.onMessageChanged("stretch")

        vm.events.test {
            vm.save()
            assertEquals(EditorEvent.Saved, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        assertFalse(vm.uiState.value.isSaving)
        assertEquals(1, repo.currentReminders().size)
        val saved = repo.currentReminders().single()
        assertEquals("stretch", saved.message)
        // Wave-2 regression guard: exactly one schedule call, never two.
        assertEquals(1, scheduler.scheduled.size)
        // And the scheduled reminder carries the id Room assigned, not 0.
        assertEquals(saved.id, scheduler.scheduled.single().id)
        assertTrue(scheduler.cancelled.isEmpty())
    }

    @Test
    fun `save updates existing reminder, cancels old alarm, schedules new exactly once`() = runTest {
        val existing = Reminder(
            id = 11,
            message = "old",
            frequencyPerDay = 2,
            timeWindowStartMinutes = 540,
            timeWindowEndMinutes = 1260,
            isActive = true,
        )
        repo.seed(listOf(existing))
        val vm = viewModel()
        vm.loadReminder(reminderId = 11L)
        vm.onMessageChanged("updated")
        vm.onFrequencyChanged(4)

        vm.events.test {
            vm.save()
            assertEquals(EditorEvent.Saved, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        val stored = repo.currentReminders().single()
        assertEquals(11L, stored.id)
        assertEquals("updated", stored.message)
        assertEquals(4, stored.frequencyPerDay)

        // Wave-2 regression: the editor used to cancel + schedule + insert-and-schedule-again,
        // which resulted in two scheduling calls for an update. Locked to exactly one.
        assertEquals(1, scheduler.cancelled.size)
        assertEquals(11L, scheduler.cancelled.single().id)
        assertEquals(1, scheduler.scheduled.size)
        assertEquals(11L, scheduler.scheduled.single().id)
    }

    @Test
    fun `save does not schedule when editing an inactive reminder`() = runTest {
        val existing = Reminder(
            id = 21,
            message = "snoozed",
            isActive = false,
        )
        repo.seed(listOf(existing))
        val vm = viewModel()
        vm.loadReminder(reminderId = 21L)
        vm.onMessageChanged("still snoozed")

        vm.events.test {
            vm.save()
            assertEquals(EditorEvent.Saved, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        // Still cancels any pre-existing alarm to be safe, but never schedules an inactive one.
        assertEquals(1, scheduler.cancelled.size)
        assertTrue(scheduler.scheduled.isEmpty())
    }

    @Test
    fun `save filters out blank action items before persisting`() = runTest {
        val vm = viewModel()
        vm.loadReminder(reminderId = -1L)
        vm.onMessageChanged("with actions")
        vm.onAddActionItem()
        vm.onAddActionItem()
        vm.onActionItemQuestionChanged(0, "did you?")
        // Leave index 1 blank — it should be dropped.

        vm.save()

        val saved = repo.currentReminders().single()
        assertEquals(listOf("did you?"), saved.actionItems.map { it.question })
    }

    @Test
    fun `save emits SaveFailed and resets isSaving when insert throws`() = runTest {
        repo.failOnWrite = true
        val vm = viewModel()
        vm.loadReminder(reminderId = -1L)
        vm.onMessageChanged("will fail")

        vm.events.test {
            vm.save()
            assertEquals(EditorEvent.SaveFailed, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        assertFalse(vm.uiState.value.isSaving)
        assertTrue(scheduler.scheduled.isEmpty())
    }

    @Test
    fun `save emits SaveFailed and resets isSaving when update throws`() = runTest {
        val existing = Reminder(id = 15, message = "before", isActive = true)
        repo.seed(listOf(existing))
        repo.failOnWrite = true
        val vm = viewModel()
        vm.loadReminder(reminderId = 15L)
        vm.onMessageChanged("after")

        vm.events.test {
            vm.save()
            assertEquals(EditorEvent.SaveFailed, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        assertFalse(vm.uiState.value.isSaving)
        assertTrue(scheduler.cancelled.isEmpty())
        assertTrue(scheduler.scheduled.isEmpty())
    }

    // --- preview ---

    @Test
    fun `previewNotification forwards current message and sound to previewer`() = runTest {
        val vm = viewModel()
        vm.loadReminder(reminderId = -1L)
        vm.onMessageChanged("preview me")
        vm.onSoundUriChanged("content://sound")

        vm.previewNotification()

        assertEquals(1, previewer.previews.size)
        assertEquals(
            FakeNotificationPreviewer.PreviewCall("preview me", "content://sound"),
            previewer.previews.single(),
        )
    }

    @Test
    fun `loadReminder with presetId populates preset configuration`() = runTest {
        val vm = viewModel()

        vm.loadReminder(reminderId = -1L, presetId = "quote_of_the_day")

        val state = vm.uiState.value
        assertEquals("Quote of the Day", state.message)
        assertEquals(ReminderColor.PURPLE, state.color)
        assertEquals(1, state.frequencyPerDay)
        assertEquals(QuotePoolCategory.ALL, state.quoteCategory)
        assertTrue(state.isRotatingQuote)
        assertFalse(state.isEditing)
        assertTrue(state.isLoaded)
    }

    @Test
    fun `switching to rotating quote auto-fills title and persists quoteCategory`() = runTest {
        val vm = viewModel()
        vm.loadReminder(reminderId = -1L)
        vm.onQuoteCategoryChanged(QuotePoolCategory.MOTIVATION)

        assertEquals("Motivation Quotes", vm.uiState.value.message)
        assertEquals(QuotePoolCategory.MOTIVATION, vm.uiState.value.quoteCategory)

        vm.events.test {
            vm.save()
            assertEquals(EditorEvent.Saved, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        val saved = repo.currentReminders().single()
        assertEquals(QuotePoolCategory.MOTIVATION, saved.quoteCategory)
        assertTrue(saved.isRotatingQuote)
    }

    @Test
    fun `previewNotification resolves a live rotating quote when quoteCategory pack is installed`() = runTest {
        val vm = viewModel()
        vm.loadReminder(reminderId = -1L, presetId = "daily_inspiration")
        quoteRepo.seed(listOf(Quote(id = 1, text = "Keep going.", author = "Sam", category = QuotePoolCategory.MOTIVATION)))

        vm.previewNotification()

        assertEquals(1, previewer.previews.size)
        assertEquals(
            "\u201CKeep going.\u201D \u2014 Sam",
            previewer.previews.single().message,
        )
        assertEquals("Motivation Boost", previewer.previews.single().title)
        assertEquals("\uD83D\uDE80", previewer.previews.single().iconEmoji)
    }

    @Test
    fun `iconEmoji accepts single grapheme, rejects multi-grapheme, and persists on save`() = runTest {
        val vm = viewModel()
        vm.loadReminder(reminderId = -1L)
        vm.onMessageChanged("Drink water")
        vm.onIconEmojiChanged("\uD83D\uDCA7") // 💧
        assertEquals("\uD83D\uDCA7", vm.uiState.value.iconEmoji)

        // Multi-grapheme input should be ignored, keeping the previous valid emoji.
        vm.onIconEmojiChanged("\uD83D\uDCA7\uD83D\uDCAA")
        assertEquals("\uD83D\uDCA7", vm.uiState.value.iconEmoji)

        // Variation-selector emoji should be accepted.
        vm.onIconEmojiChanged("\u2600\uFE0F") // ☀️
        assertEquals("\u2600\uFE0F", vm.uiState.value.iconEmoji)

        vm.events.test {
            vm.save()
            assertEquals(EditorEvent.Saved, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        assertEquals("\u2600\uFE0F", repo.currentReminders().single().iconEmoji)

        // Clearing icon resets to null.
        vm.onIconEmojiChanged("")
        assertNull(vm.uiState.value.iconEmoji)
    }

    @Test
    fun `loadReminder preserves existing iconEmoji and supports pack deep-link arguments`() = runTest {
        val existing = Reminder(id = 42, message = "Stoic note", iconEmoji = "\uD83C\uDFDB\uFE0F")
        repo.seed(listOf(existing))

        val editVm = viewModel()
        editVm.loadReminder(reminderId = 42L)
        assertEquals("\uD83C\uDFDB\uFE0F", editVm.uiState.value.iconEmoji)

        val packVm = viewModel()
        packVm.loadReminder(
            reminderId = -1L,
            initialMessage = "Stoic Wisdom",
            initialQuoteCategory = QuotePoolCategory.STOIC,
            initialEmoji = "\uD83C\uDFDB\uFE0F",
        )
        assertEquals("Stoic Wisdom", packVm.uiState.value.message)
        assertEquals(QuotePoolCategory.STOIC, packVm.uiState.value.quoteCategory)
        assertEquals("\uD83C\uDFDB\uFE0F", packVm.uiState.value.iconEmoji)
        assertTrue(packVm.uiState.value.isRotatingQuote)
    }

    // --- delete ---

    @Test
    fun `delete cancels alarm, deletes reminder from repository, and emits Deleted`() = runTest {
        val existing = Reminder(id = 31, message = "to delete", isActive = true)
        repo.seed(listOf(existing))
        val vm = viewModel()
        vm.loadReminder(reminderId = 31L)

        vm.events.test {
            vm.delete()
            assertEquals(EditorEvent.Deleted, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        assertFalse(vm.uiState.value.isSaving)
        assertEquals(listOf(31L), scheduler.cancelled.map { it.id })
        assertTrue(repo.currentReminders().isEmpty())
    }

    @Test
    fun `delete does nothing when creating a new reminder`() = runTest {
        val vm = viewModel()
        vm.loadReminder(reminderId = -1L)

        vm.events.test {
            vm.delete()
            expectNoEvents()
        }

        assertFalse(vm.uiState.value.isSaving)
        assertTrue(scheduler.cancelled.isEmpty())
    }

    @Test
    fun `delete emits DeleteFailed and resets isSaving when delete throws`() = runTest {
        val existing = Reminder(id = 32, message = "cannot delete", isActive = true)
        repo.seed(listOf(existing))
        val failingRepo = object : ReminderRepository by repo {
            override suspend fun deleteReminder(id: Long) {
                throw IllegalStateException("Simulated delete failure")
            }
        }
        val vm = viewModel(reminderRepository = failingRepo)
        vm.loadReminder(reminderId = 32L)

        vm.events.test {
            vm.delete()
            assertEquals(EditorEvent.DeleteFailed, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        assertFalse(vm.uiState.value.isSaving)
        assertEquals(1, repo.currentReminders().size)
    }
}
