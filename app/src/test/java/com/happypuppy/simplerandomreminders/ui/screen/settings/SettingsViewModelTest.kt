package com.happypuppy.simplerandomreminders.ui.screen.settings

import app.cash.turbine.test
import com.happypuppy.simplerandomreminders.data.preferences.UserPreferences
import com.happypuppy.simplerandomreminders.domain.model.DarkModePreference
import com.happypuppy.simplerandomreminders.domain.model.Quote
import com.happypuppy.simplerandomreminders.domain.model.QuotePool
import com.happypuppy.simplerandomreminders.domain.model.QuotePoolCategory
import com.happypuppy.simplerandomreminders.domain.model.Reminder
import com.happypuppy.simplerandomreminders.domain.model.ReminderColor
import com.happypuppy.simplerandomreminders.domain.quotes.QuoteLibraryManager
import com.happypuppy.simplerandomreminders.fake.FakeBundledQuotesLoader
import com.happypuppy.simplerandomreminders.fake.FakePreferencesDataSource
import com.happypuppy.simplerandomreminders.fake.FakeQuoteRepository
import com.happypuppy.simplerandomreminders.fake.FakeReminderBackupExporter
import com.happypuppy.simplerandomreminders.fake.FakeReminderRepository
import com.happypuppy.simplerandomreminders.fake.FakeReminderScheduler
import com.happypuppy.simplerandomreminders.util.FullBackupPayload
import com.happypuppy.simplerandomreminders.util.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repo = FakeReminderRepository()
    private val quoteRepo = FakeQuoteRepository()
    private val quotesLoader = FakeBundledQuotesLoader()
    private val prefs = FakePreferencesDataSource()
    private val exporter = FakeReminderBackupExporter()
    private val scheduler = FakeReminderScheduler()

    private val testUri = "content://test/backup"

    private fun viewModel() = SettingsViewModel(
        preferencesDataStore = prefs,
        reminderRepository = repo,
        quoteRepository = quoteRepo,
        quoteLibraryManager = QuoteLibraryManager(quoteRepo, repo, prefs, quotesLoader),
        backupExporter = exporter,
        reminderScheduler = scheduler,
    )

    private fun reminder(id: Long, message: String = "msg-$id") = Reminder(
        id = id,
        message = message,
        color = ReminderColor.TEAL,
        isActive = true,
        createdAt = id * 1_000L,
        updatedAt = id * 1_000L,
    )

    // --- preference updates ---

    @Test
    fun `updateDefaultFrequency writes through to preferences`() = runTest {
        val vm = viewModel()
        vm.updateDefaultFrequency(7)
        assertEquals(7, prefs.preferences.first().defaultFrequency)
    }

    @Test
    fun `updateDarkMode writes through to preferences`() = runTest {
        val vm = viewModel()
        vm.updateDarkMode(DarkModePreference.DARK)
        assertEquals(DarkModePreference.DARK, prefs.preferences.first().darkMode)
    }

    @Test
    fun `preferences StateFlow reflects initial FakePreferencesDataSource values`() = runTest {
        val custom = FakePreferencesDataSource(
            UserPreferences(defaultFrequency = 9, dynamicColor = false),
        )
        val vm = SettingsViewModel(
            preferencesDataStore = custom,
            reminderRepository = repo,
            quoteRepository = quoteRepo,
            quoteLibraryManager = QuoteLibraryManager(quoteRepo, repo, custom, quotesLoader),
            backupExporter = exporter,
            reminderScheduler = scheduler,
        )

        // stateIn with WhileSubscribed needs a collector before it leaves the default.
        vm.preferences.test {
            val loaded = expectMostRecentItem()
            // Skip the stateIn seed value if the upstream has not won yet.
            val state = if (loaded.defaultFrequency == 9) loaded else awaitItem()
            assertEquals(9, state.defaultFrequency)
            assertEquals(false, state.dynamicColor)
            cancelAndIgnoreRemainingEvents()
        }
    }

    // --- export / import events ---

    @Test
    fun `exportPdf success emits ExportPdfSuccess with reminder count`() = runTest {
        repo.seed(listOf(reminder(1), reminder(2)))
        val vm = viewModel()

        vm.events.test {
            vm.exportPdf(testUri)
            assertEquals(SettingsEvent.ExportPdfSuccess(2), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        assertEquals(1, exporter.exports.size)
        assertEquals(FakeReminderBackupExporter.Kind.PDF, exporter.exports.single().kind)
        assertEquals(listOf(1L, 2L), exporter.exports.single().reminders.map { it.id })
        assertEquals(testUri, exporter.exports.single().uri)
    }

    @Test
    fun `exportPdf failure emits typed Error without leaking exception message`() = runTest {
        repo.seed(listOf(reminder(1)))
        exporter.exportPdfError = IllegalStateException("disk full")
        val vm = viewModel()

        vm.events.test {
            vm.exportPdf(testUri)
            assertEquals(SettingsEvent.Error(SettingsErrorType.EXPORT_PDF_FAILED), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        assertTrue(exporter.exports.isEmpty())
    }

    @Test
    fun `exportJson success emits ExportJsonSuccess with reminder and custom pool counts`() = runTest {
        repo.seed(listOf(reminder(3, "hydrate")))
        quoteRepo.seedPools(
            listOf(
                QuotePool(id = "custom_calm", name = "Calm", isBuiltIn = false),
                QuotePool(id = "stoic", name = "Stoic", isBuiltIn = true),
            ),
        )
        val vm = viewModel()

        vm.events.test {
            vm.exportJson(testUri)
            assertEquals(SettingsEvent.ExportJsonSuccess(count = 1, poolCount = 1), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        assertEquals(FakeReminderBackupExporter.Kind.JSON, exporter.exports.single().kind)
        assertEquals("hydrate", exporter.exports.single().reminders.single().message)
    }

    @Test
    fun `exportJson failure emits typed Error when throwable has no message`() =
        runTest {
            exporter.exportJsonError = RuntimeException()
            val vm = viewModel()

            vm.events.test {
                vm.exportJson(testUri)
                assertEquals(SettingsEvent.Error(SettingsErrorType.EXPORT_JSON_FAILED), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `importJson success inserts reminders and emits ImportJsonSuccess`() = runTest {
        exporter.importResult = listOf(
            reminder(id = 0, message = "imported-a"),
            reminder(id = 0, message = "imported-b"),
        )
        val vm = viewModel()

        vm.events.test {
            vm.importJson(testUri)
            assertEquals(SettingsEvent.ImportJsonSuccess(2), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        assertEquals(listOf("imported-a", "imported-b"), repo.currentReminders().map { it.message })
        // Fresh autoGenerate ids from the fake repo (1, 2) — not the zero placeholders.
        assertEquals(listOf(1L, 2L), repo.currentReminders().map { it.id })
        assertEquals(listOf(testUri), exporter.imports)
    }

    @Test
    fun `importJson failure emits typed Error and does not insert`() = runTest {
        exporter.importJsonError = IllegalArgumentException("bad backup")
        val vm = viewModel()

        vm.events.test {
            vm.importJson(testUri)
            assertEquals(SettingsEvent.Error(SettingsErrorType.IMPORT_JSON_FAILED), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        assertTrue(repo.currentReminders().isEmpty())
    }

    @Test
    fun `importJson restores custom pools and quotes alongside reminders`() = runTest {
        val customPool = QuotePool(id = "custom_calm", name = "Calm Notes", emoji = "\uD83C\uDF3F", isBuiltIn = false)
        exporter.fullImportResult = FullBackupPayload(
            reminders = listOf(reminder(id = 0, message = "Daily Calm").copy(quoteCategory = customPool.id)),
            customPools = listOf(customPool),
            customQuotes = listOf(Quote(text = "Breathe in slowly.", author = "", category = customPool.id)),
            installedBuiltInPackIds = emptyList(),
        )
        val vm = viewModel()

        vm.events.test {
            vm.importJson(testUri)
            assertEquals(SettingsEvent.ImportJsonSuccess(count = 1, poolCount = 1), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        assertEquals(listOf("custom_calm"), quoteRepo.currentPools().map { it.id })
        assertEquals(listOf("Breathe in slowly."), quoteRepo.getQuotesByCategoryOnce("custom_calm").map { it.text })
    }

    @Test
    fun `importJson schedules active reminders with assigned ids and skips inactive ones`() = runTest {
        exporter.fullImportResult = FullBackupPayload(
            reminders = listOf(
                reminder(id = 0, message = "active-1").copy(isActive = true),
                reminder(id = 0, message = "inactive-1").copy(isActive = false),
                reminder(id = 0, message = "active-2").copy(isActive = true),
            ),
        )
        val vm = viewModel()

        vm.events.test {
            vm.importJson(testUri)
            assertEquals(SettingsEvent.ImportJsonSuccess(count = 3, poolCount = 0), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        assertEquals(listOf("active-1", "active-2"), scheduler.scheduled.map { it.message })
        assertEquals(listOf(1L, 3L), scheduler.scheduled.map { it.id })
        assertTrue(scheduler.scheduled.none { it.id == 0L })
    }

    @Test
    fun `importJson runs ensureInitialized before restoring built-in packs on fresh install`() = runTest {
        val freshPrefs = FakePreferencesDataSource(
            UserPreferences(
                quotesSeeded = false,
                quotesPackVersion = 0,
                quotesOptInMigrated = false,
            ),
        )
        val bundledLoader = FakeBundledQuotesLoader(
            quotes = listOf(
                Quote(text = "Amor fati.", author = "Marcus", category = QuotePoolCategory.STOIC),
                Quote(text = "Be thankful.", author = "Maya", category = QuotePoolCategory.GRATITUDE),
                Quote(text = "Keep pushing.", author = "Ada", category = QuotePoolCategory.MOTIVATION),
            ),
        )
        val libraryManager = QuoteLibraryManager(quoteRepo, repo, freshPrefs, bundledLoader)
        val vm = SettingsViewModel(
            preferencesDataStore = freshPrefs,
            reminderRepository = repo,
            quoteRepository = quoteRepo,
            quoteLibraryManager = libraryManager,
            backupExporter = exporter,
            reminderScheduler = scheduler,
        )

        exporter.fullImportResult = FullBackupPayload(
            reminders = listOf(
                reminder(id = 0, message = "All Quotes").copy(quoteCategory = QuotePoolCategory.ALL),
            ),
            installedBuiltInPackIds = listOf(QuotePoolCategory.STOIC),
        )

        vm.events.test {
            vm.importJson(testUri)
            assertEquals(SettingsEvent.ImportJsonSuccess(count = 1, poolCount = 1), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        assertTrue(freshPrefs.preferences.first().quotesOptInMigrated)
        assertEquals(listOf(QuotePoolCategory.STOIC), quoteRepo.currentPools().map { it.id })

        // Calling ensureInitialized again after import must not treat the imported data as a legacy install.
        libraryManager.ensureInitialized()
        assertEquals(listOf(QuotePoolCategory.STOIC), quoteRepo.currentPools().map { it.id })
    }

    @Test
    fun `importJson defensively ignores reserved built-in and blank custom pool ids`() = runTest {
        val validPool = QuotePool(id = "custom_safe", name = "Safe Notes", isBuiltIn = false)
        exporter.fullImportResult = FullBackupPayload(
            reminders = emptyList(),
            customPools = listOf(
                QuotePool(id = "", name = "Blank", isBuiltIn = false),
                QuotePool(id = "   ", name = "Whitespace", isBuiltIn = false),
                QuotePool(id = QuotePoolCategory.ALL, name = "All", isBuiltIn = false),
                QuotePool(id = "ALL", name = "All Upper", isBuiltIn = false),
                QuotePool(id = QuotePoolCategory.STOIC, name = "Stoic", isBuiltIn = false),
                QuotePool(id = QuotePoolCategory.MOTIVATION, name = "Motivation", isBuiltIn = false),
                validPool,
            ),
            customQuotes = listOf(
                Quote(text = "Bad quote", author = "Spoof", category = QuotePoolCategory.STOIC),
                Quote(text = "Good quote", author = "Me", category = validPool.id),
            ),
        )
        val vm = viewModel()

        vm.events.test {
            vm.importJson(testUri)
            assertEquals(SettingsEvent.ImportJsonSuccess(count = 0, poolCount = 1), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        assertEquals(listOf("custom_safe"), quoteRepo.currentPools().map { it.id })
        assertEquals(listOf("Good quote"), quoteRepo.getQuotesByCategoryOnce("custom_safe").map { it.text })
        assertTrue(quoteRepo.getQuotesByCategoryOnce(QuotePoolCategory.STOIC).isEmpty())
    }
}
