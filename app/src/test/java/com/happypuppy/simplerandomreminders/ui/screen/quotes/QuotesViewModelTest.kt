package com.happypuppy.simplerandomreminders.ui.screen.quotes

import app.cash.turbine.test
import com.happypuppy.simplerandomreminders.data.preferences.UserPreferences
import com.happypuppy.simplerandomreminders.data.quotes.BundledQuotesLoader
import com.happypuppy.simplerandomreminders.domain.model.Quote
import com.happypuppy.simplerandomreminders.domain.model.QuotePack
import com.happypuppy.simplerandomreminders.domain.model.QuotePool
import com.happypuppy.simplerandomreminders.domain.quotes.QuoteExportFormat
import com.happypuppy.simplerandomreminders.domain.quotes.QuoteLibraryManager
import com.happypuppy.simplerandomreminders.fake.FakeBundledQuotesLoader
import com.happypuppy.simplerandomreminders.fake.FakePreferencesDataSource
import com.happypuppy.simplerandomreminders.fake.FakeQuoteRepository
import com.happypuppy.simplerandomreminders.fake.FakeReminderBackupExporter
import com.happypuppy.simplerandomreminders.fake.FakeReminderRepository
import com.happypuppy.simplerandomreminders.util.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QuotesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repo = FakeQuoteRepository()
    private val reminderRepo = FakeReminderRepository()
    private val exporter = FakeReminderBackupExporter()

    private fun quote(
        id: Long,
        text: String = "quote-$id",
        author: String = "author-$id",
        category: String = "custom_general",
    ) = Quote(id = id, text = text, author = author, category = category)

    private fun viewModel(
        prefs: FakePreferencesDataSource = FakePreferencesDataSource(
            UserPreferences(
                quotesOptInMigrated = true,
                quotesPackVersion = BundledQuotesLoader.CURRENT_PACK_VERSION,
            ),
        ),
        loader: FakeBundledQuotesLoader = FakeBundledQuotesLoader(),
    ): QuotesViewModel {
        val manager = QuoteLibraryManager(
            quoteRepository = repo,
            reminderRepository = reminderRepo,
            preferencesDataStore = prefs,
            bundledQuotesLoader = loader,
        )
        return QuotesViewModel(
            quoteRepository = repo,
            quoteLibraryManager = manager,
            backupExporter = exporter,
        )
    }

    @Test
    fun `fresh install starts with empty library and exposes available built-in packs`() = runTest {
        val pack = QuotePack("stoic", "Stoic Wisdom", "Resilience", "\uD83C\uDFDB\uFE0F", listOf(quote(1, category = "stoic")))
        val vm = viewModel(
            prefs = FakePreferencesDataSource(UserPreferences()),
            loader = FakeBundledQuotesLoader(packs = listOf(pack)),
        )

        vm.uiState.test {
            val state = expectMostRecentItem()
            assertTrue(state.isLoaded)
            assertTrue(state.installedPools.isEmpty())
            assertEquals(1, state.availablePacks.size)
            assertEquals("stoic", state.availablePacks.first().id)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `installPack and removeBuiltInPack toggle pool in library`() = runTest {
        val pack = QuotePack("stoic", "Stoic Wisdom", "Resilience", "\uD83C\uDFDB\uFE0F", listOf(quote(0, text = "Be calm", category = "stoic")))
        val vm = viewModel(loader = FakeBundledQuotesLoader(packs = listOf(pack)))

        vm.installPack(pack)
        vm.uiState.test {
            val installed = expectMostRecentItem()
            assertEquals(listOf("stoic"), installed.installedPools.map { it.pool.id })
            assertEquals(1, installed.quotes.size)
            cancelAndIgnoreRemainingEvents()
        }

        vm.removeBuiltInPack("stoic", "Stoic Wisdom")
        vm.uiState.test {
            val removed = expectMostRecentItem()
            assertTrue(removed.installedPools.isEmpty())
            assertTrue(removed.quotes.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `createCustomPool selects it and switches to library tab`() = runTest {
        val vm = viewModel()
        vm.onTabSelected(QuotesTab.BUILT_IN_PACKS)
        vm.createCustomPool("Morning Pep", "\u2600\uFE0F", "Start strong")

        vm.uiState.test {
            val state = expectMostRecentItem()
            assertEquals(QuotesTab.LIBRARY, state.activeTab)
            assertEquals("custom_morning_pep", state.selectedCategory)
            assertEquals("Morning Pep", state.selectedPoolWithCount?.pool?.name)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `search query filters by text and author within selected pool or all pools`() = runTest {
        repo.seedPools(
            listOf(
                QuotePool(id = "kindness", name = "Kindness"),
                QuotePool(id = "motivation", name = "Motivation"),
            ),
        )
        repo.seed(
            listOf(
                quote(1, text = "walk gently", author = "Ada", category = "kindness"),
                quote(2, text = "run hard", author = "Bob", category = "motivation"),
                quote(3, text = "rest well", author = "Ada Lovelace", category = "kindness"),
            ),
        )
        val vm = viewModel()
        vm.onCategorySelected(null)
        vm.onSearchQueryChanged("ada")

        vm.uiState.test {
            val state = expectMostRecentItem()
            assertEquals(listOf(1L, 3L), state.quotes.map { it.id })
            cancelAndIgnoreRemainingEvents()
        }

        vm.onSearchQueryChanged("")
        vm.onCategorySelected("motivation")
        vm.uiState.test {
            val state = expectMostRecentItem()
            assertEquals("motivation", state.selectedCategory)
            assertEquals(listOf(2L), state.quotes.map { it.id })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `importPoolFromUriString parses text file into new custom pool and emits event`() = runTest {
        exporter.readTextResult = "# Focus Notes\nBreathe deeply\nTake one step - Seneca"
        val vm = viewModel()

        vm.events.test {
            vm.importPoolFromUriString("content://test/focus.txt", "focus")
            val event = awaitItem()
            assertEquals(QuotesEvent.PoolImported("Focus Notes", 2), event)
            cancelAndIgnoreRemainingEvents()
        }

        assertEquals(1, repo.currentPools().size)
        assertEquals(2, repo.currentQuotes().size)
    }

    @Test
    fun `exportPoolToUriString writes JSON format and emits PoolExported`() = runTest {
        val pool = QuotePool(id = "custom_focus", name = "Focus", emoji = "\uD83C\uDFAF", isBuiltIn = false)
        repo.seedPools(listOf(pool))
        repo.seed(listOf(quote(1, text = "Do the work", author = "Pressfield", category = pool.id)))
        val vm = viewModel()

        vm.events.test {
            vm.exportPoolToUriString(pool, "content://test/focus.json", QuoteExportFormat.JSON)
            assertEquals(QuotesEvent.PoolExported, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        val written = exporter.writtenTexts["content://test/focus.json"]
        assertTrue(written != null && written.contains("Do the work"))
        assertNull(exporter.writeTextError)
    }

    @Test
    fun `importPoolFromUriString imports multi-pool CSV and emits PoolsImported`() = runTest {
        exporter.readTextResult = "quote,author,pool\nStay calm,Seneca,Stoic Notes\nStart small,,Habits\nBe steady,Marcus,Stoic Notes\n"
        val vm = viewModel()

        vm.events.test {
            vm.importPoolFromUriString("content://test/pools.csv", "pools", fileExtension = "csv")
            assertEquals(QuotesEvent.PoolsImported(poolCount = 2, quoteCount = 3), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        assertEquals(2, repo.currentPools().size)
        assertEquals(3, repo.currentQuotes().size)
    }

    @Test
    fun `importPoolFromUriString merges into matching custom pool and emits PoolMerged`() = runTest {
        val existing = QuotePool(id = "custom_focus", name = "Focus", emoji = "\uD83C\uDFAF", isBuiltIn = false)
        repo.seedPools(listOf(existing))
        repo.seed(listOf(quote(1, text = "Do the work", author = "Pressfield", category = existing.id)))
        exporter.readTextResult = "text,author\nDo the work,Pressfield\nKeep it simple,\n"
        val vm = viewModel()

        vm.events.test {
            vm.importPoolFromUriString("content://test/Focus.csv", "Focus", fileExtension = "csv")
            assertEquals(QuotesEvent.PoolMerged("Focus", 1), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        assertEquals(1, repo.currentPools().size)
        assertEquals(2, repo.getQuotesByCategoryOnce(existing.id).size)
    }

    @Test
    fun `saveSampleCsvToUriString writes template and emits SampleCsvSaved`() = runTest {
        val vm = viewModel()

        vm.events.test {
            vm.saveSampleCsvToUriString("content://test/sample.csv")
            assertEquals(QuotesEvent.SampleCsvSaved, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        val written = exporter.writtenTexts["content://test/sample.csv"]
        assertTrue(written != null && written.startsWith("text,author,pool"))
    }

    @Test
    fun `importPoolFromUriString with targetPoolId merges single-pool CSV directly regardless of filename`() = runTest {
        val existing = QuotePool(id = "custom_focus", name = "Daily Focus", emoji = "\uD83C\uDFAF", isBuiltIn = false)
        repo.seedPools(listOf(existing))
        repo.seed(listOf(quote(1, text = "Do the work", author = "Pressfield", category = existing.id)))
        exporter.readTextResult = "text,author\nDo the work,Pressfield\nStart small,Ada\n"
        val vm = viewModel()

        vm.events.test {
            vm.importPoolFromUriString(
                uriString = "content://test/random_notes.csv",
                fallbackName = "random notes",
                fileExtension = "csv",
                targetPoolId = existing.id,
            )
            assertEquals(QuotesEvent.PoolMerged("Daily Focus", 1), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        assertEquals(1, repo.currentPools().size)
        assertEquals(2, repo.getQuotesByCategoryOnce(existing.id).size)
    }

    @Test
    fun `importPoolFromUriString with targetPoolId merges JSON directly into target pool`() = runTest {
        val existing = QuotePool(id = "custom_focus", name = "Daily Focus", emoji = "\uD83C\uDFAF", isBuiltIn = false)
        repo.seedPools(listOf(existing))
        exporter.readTextResult = """{"name":"Other Name","quotes":[{"text":"Stay curious","author":"Walt"}]}"""
        val vm = viewModel()

        vm.events.test {
            vm.importPoolFromUriString(
                uriString = "content://test/other.json",
                fallbackName = "other",
                fileExtension = "json",
                targetPoolId = existing.id,
            )
            assertEquals(QuotesEvent.PoolMerged("Daily Focus", 1), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        assertEquals(1, repo.currentPools().size)
        assertEquals(1, repo.getQuotesByCategoryOnce(existing.id).size)
    }

    @Test
    fun `importPoolFromUriString with targetPoolId still routes CSV with explicit pool column by pool name`() = runTest {
        val existing = QuotePool(id = "custom_focus", name = "Daily Focus", emoji = "\uD83C\uDFAF", isBuiltIn = false)
        repo.seedPools(listOf(existing))
        exporter.readTextResult = "text,author,pool\nStay calm,Seneca,Stoic Notes\nStart small,,Habits\n"
        val vm = viewModel()

        vm.events.test {
            vm.importPoolFromUriString(
                uriString = "content://test/pools.csv",
                fallbackName = "pools",
                fileExtension = "csv",
                targetPoolId = existing.id,
            )
            assertEquals(QuotesEvent.PoolsImported(poolCount = 2, quoteCount = 2), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        assertEquals(3, repo.currentPools().size)
        assertEquals(0, repo.getQuotesByCategoryOnce(existing.id).size)
    }

    @Test
    fun `importPoolFromUriString with targetPoolId honors explicit pool column even for single-pool CSV`() = runTest {
        val existing = QuotePool(id = "custom_focus", name = "Daily Focus", emoji = "\uD83C\uDFAF", isBuiltIn = false)
        repo.seedPools(listOf(existing))
        exporter.readTextResult = "text,author,pool\nStay calm,Seneca,Stoic Notes\n"
        val vm = viewModel()

        vm.events.test {
            vm.importPoolFromUriString(
                uriString = "content://test/stoic.csv",
                fallbackName = "stoic",
                fileExtension = "csv",
                targetPoolId = existing.id,
            )
            assertEquals(QuotesEvent.PoolImported("Stoic Notes", 1), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        assertEquals(2, repo.currentPools().size)
        assertEquals(0, repo.getQuotesByCategoryOnce(existing.id).size)
    }

    @Test
    fun `exportPoolByIdToUriString exports cleanly by pool id without collecting uiState`() = runTest {
        val pool = QuotePool(id = "custom_focus", name = "Focus", emoji = "\uD83C\uDFAF", isBuiltIn = false)
        repo.seedPools(listOf(pool))
        repo.seed(listOf(quote(1, text = "Finish what you start", author = "Ada", category = pool.id)))
        val vm = viewModel()

        vm.events.test {
            vm.exportPoolByIdToUriString(pool.id, "content://test/focus_by_id.json", QuoteExportFormat.JSON)
            assertEquals(QuotesEvent.PoolExported, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        val written = exporter.writtenTexts["content://test/focus_by_id.json"]
        assertTrue(written != null && written.contains("Finish what you start"))
    }

    @Test
    fun `exportPoolByIdToUriString emits ExportFailed when pool id does not exist`() = runTest {
        val vm = viewModel()

        vm.events.test {
            vm.exportPoolByIdToUriString("missing_pool", "content://test/missing.json", QuoteExportFormat.JSON)
            assertEquals(QuotesEvent.ExportFailed, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        assertNull(exporter.writtenTexts["content://test/missing.json"])
    }

    @Test
    fun `notifyExportFailed emits ExportFailed`() = runTest {
        val vm = viewModel()

        vm.events.test {
            vm.notifyExportFailed()
            assertEquals(QuotesEvent.ExportFailed, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
