package com.happypuppy.simplerandomreminders.ui.screen.home

import app.cash.turbine.test
import com.happypuppy.simplerandomreminders.data.preferences.UserPreferences
import com.happypuppy.simplerandomreminders.domain.model.Reminder
import com.happypuppy.simplerandomreminders.domain.model.ReminderColor
import com.happypuppy.simplerandomreminders.domain.model.ReminderPresets
import com.happypuppy.simplerandomreminders.domain.model.SortMode
import com.happypuppy.simplerandomreminders.fake.FakePreferencesDataSource
import com.happypuppy.simplerandomreminders.fake.FakeReminderRepository
import com.happypuppy.simplerandomreminders.fake.FakeReminderScheduler
import com.happypuppy.simplerandomreminders.util.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repo = FakeReminderRepository()
    private val scheduler = FakeReminderScheduler()

    private fun viewModel(
        prefs: FakePreferencesDataSource = FakePreferencesDataSource(
            UserPreferences(startersSeeded = true),
        ),
    ) = HomeViewModel(repo, scheduler, prefs)

    private fun reminder(
        id: Long,
        message: String = "msg-$id",
        color: ReminderColor = ReminderColor.TEAL,
        createdAt: Long = id * 1_000L,
        isActive: Boolean = true,
    ) = Reminder(
        id = id,
        message = message,
        color = color,
        isActive = isActive,
        createdAt = createdAt,
        updatedAt = createdAt,
    )

    @Test
    fun `uiState emits sorted reminders newest first by default`() = runTest {
        repo.seed(
            listOf(
                reminder(id = 1, message = "old", createdAt = 100),
                reminder(id = 2, message = "new", createdAt = 300),
                reminder(id = 3, message = "mid", createdAt = 200),
            )
        )

        val vm = viewModel()

        vm.uiState.test {
            // With UnconfinedTestDispatcher + a pre-seeded repo, stateIn lands on the
            // sorted state in a single emission. We skip the initial default and assert
            // the loaded payload.
            val loaded = expectMostRecentItem()
            assertFalse(loaded.isLoading)
            assertEquals(SortMode.DATE_NEWEST, loaded.sortMode)
            assertEquals(listOf(2L, 3L, 1L), loaded.reminders.map { it.id })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `changing sort mode to ALPHABETICAL sorts case-insensitively`() = runTest {
        repo.seed(
            listOf(
                reminder(id = 1, message = "banana"),
                reminder(id = 2, message = "Apple"),
                reminder(id = 3, message = "cherry"),
            )
        )

        val vm = viewModel()
        vm.onSortModeChanged(SortMode.ALPHABETICAL)

        vm.uiState.test {
            val state = expectMostRecentItem()
            assertEquals(SortMode.ALPHABETICAL, state.sortMode)
            assertEquals(listOf("Apple", "banana", "cherry"), state.reminders.map { it.message })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `search query filters reminders by message`() = runTest {
        repo.seed(
            listOf(
                reminder(id = 1, message = "walk the dog"),
                reminder(id = 2, message = "buy milk"),
                reminder(id = 3, message = "call mom"),
            )
        )

        val vm = viewModel()
        vm.onSearchQueryChanged("mom")

        vm.uiState.test {
            val state = expectMostRecentItem()
            assertEquals("mom", state.searchQuery)
            assertEquals(listOf(3L), state.reminders.map { it.id })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `onToggleReminder flips active flag and cancels alarm when toggled off`() = runTest {
        val r = reminder(id = 7, isActive = true)
        repo.seed(listOf(r))
        val vm = viewModel()

        vm.onToggleReminder(r)

        assertFalse(repo.currentReminders().first().isActive)
        assertEquals(1, scheduler.cancelled.size)
        assertEquals(7L, scheduler.cancelled.single().id)
        assertTrue(scheduler.scheduled.isEmpty())
    }

    @Test
    fun `onToggleReminder schedules alarm when toggled on from inactive`() = runTest {
        val r = reminder(id = 8, isActive = false)
        repo.seed(listOf(r))
        val vm = viewModel()

        vm.onToggleReminder(r)

        assertTrue(repo.currentReminders().first().isActive)
        assertEquals(1, scheduler.scheduled.size)
        assertTrue(scheduler.scheduled.single().isActive)
        assertEquals(8L, scheduler.scheduled.single().id)
        assertTrue(scheduler.cancelled.isEmpty())
    }

    @Test
    fun `onDeleteReminder cancels alarm and removes from repository`() = runTest {
        val r = reminder(id = 9)
        repo.seed(listOf(r))
        val vm = viewModel()

        vm.onDeleteReminder(r)

        assertTrue(repo.currentReminders().isEmpty())
        assertEquals(listOf(9L), scheduler.cancelled.map { it.id })
    }

    @Test
    fun `onUndoDeleteReminder re-inserts with fresh id and reschedules when active`() = runTest {
        val original = reminder(id = 42, message = "yoga", isActive = true)
        // Simulate the delete-then-undo flow: nothing in the repo, we hand the cached snapshot back.
        val vm = viewModel()

        vm.onUndoDeleteReminder(original)

        // FakeReminderRepository starts allocating at id=1 since the repo was never seeded.
        val restored = repo.currentReminders().single()
        assertEquals("yoga", restored.message)
        assertEquals(1L, restored.id)
        assertEquals(1, scheduler.scheduled.size)
        // The scheduled reminder must carry the freshly-assigned id, not the original 42.
        assertEquals(1L, scheduler.scheduled.single().id)
    }

    @Test
    fun `onUndoDeleteReminder does not reschedule when reminder was inactive`() = runTest {
        val original = reminder(id = 50, isActive = false)
        val vm = viewModel()

        vm.onUndoDeleteReminder(original)

        assertEquals(1, repo.currentReminders().size)
        assertTrue(scheduler.scheduled.isEmpty())
    }

    @Test
    fun `onExactAlarmPermissionGranted ensures reminders are scheduled`() = runTest {
        val vm = viewModel()

        vm.onExactAlarmPermissionGranted()

        assertEquals(1, scheduler.ensureScheduledCount)
    }

    @Test
    fun `first launch seeds paused starter reminders without scheduling alarms`() = runTest {
        val prefs = FakePreferencesDataSource(UserPreferences(startersSeeded = false))

        viewModel(prefs)

        assertEquals(ReminderPresets.starters.size, repo.currentReminders().size)
        assertTrue(repo.currentReminders().none { it.isActive })
        assertTrue(repo.currentReminders().any { it.isRotatingQuote })
        assertTrue(scheduler.scheduled.isEmpty())
        assertTrue(prefs.preferences.first().startersSeeded)
    }

    @Test
    fun `does not seed starters when user already has reminders`() = runTest {
        val prefs = FakePreferencesDataSource(UserPreferences(startersSeeded = false))
        repo.seed(listOf(reminder(id = 1, message = "existing")))

        viewModel(prefs)

        assertEquals(1, repo.currentReminders().size)
        assertEquals("existing", repo.currentReminders().single().message)
        assertTrue(prefs.preferences.first().startersSeeded)
    }

    @Test
    fun `onAddPreset inserts active reminder, schedules alarm, and emits PresetAdded`() = runTest {
        val vm = viewModel()
        val preset = ReminderPresets.all.first { it.id == "quote_of_the_day" }

        vm.events.test {
            vm.onAddPreset(preset)
            assertEquals(HomeEvent.PresetAdded(preset.title), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        val inserted = repo.currentReminders().single()
        assertTrue(inserted.isActive)
        assertTrue(inserted.isRotatingQuote)
        assertEquals(preset.quoteCategory, inserted.quoteCategory)
        assertEquals(1, scheduler.scheduled.size)
        assertEquals(inserted.id, scheduler.scheduled.single().id)
    }
}
