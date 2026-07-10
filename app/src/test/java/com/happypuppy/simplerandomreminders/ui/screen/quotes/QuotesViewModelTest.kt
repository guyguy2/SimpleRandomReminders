package com.happypuppy.simplerandomreminders.ui.screen.quotes

import app.cash.turbine.test
import com.happypuppy.simplerandomreminders.data.preferences.UserPreferences
import com.happypuppy.simplerandomreminders.domain.model.Quote
import com.happypuppy.simplerandomreminders.fake.FakeBundledQuotesLoader
import com.happypuppy.simplerandomreminders.fake.FakePreferencesDataSource
import com.happypuppy.simplerandomreminders.fake.FakeQuoteRepository
import com.happypuppy.simplerandomreminders.util.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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

    private fun quote(
        id: Long,
        text: String = "quote-$id",
        author: String = "author-$id",
        category: String = "General",
    ) = Quote(id = id, text = text, author = author, category = category)

    private fun viewModel(
        prefs: FakePreferencesDataSource = FakePreferencesDataSource(
            UserPreferences(quotesSeeded = true),
        ),
        loader: FakeBundledQuotesLoader = FakeBundledQuotesLoader(),
    ) = QuotesViewModel(
        quoteRepository = repo,
        preferencesDataStore = prefs,
        bundledQuotesLoader = loader,
    )

    @Test
    fun `uiState lists all quotes and distinct categories when unfiltered`() = runTest {
        repo.seed(
            listOf(
                quote(1, text = "be kind", category = "Kindness"),
                quote(2, text = "keep going", category = "Motivation"),
                quote(3, text = "breathe", category = "Kindness"),
            ),
        )
        val vm = viewModel()

        vm.uiState.test {
            val state = expectMostRecentItem()
            assertEquals(listOf(1L, 2L, 3L), state.quotes.map { it.id })
            assertEquals(listOf("Kindness", "Motivation"), state.categories)
            assertNull(state.selectedCategory)
            assertEquals("", state.searchQuery)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `onCategorySelected filters quotes to that category`() = runTest {
        repo.seed(
            listOf(
                quote(1, category = "Kindness"),
                quote(2, category = "Motivation"),
                quote(3, category = "Kindness"),
            ),
        )
        val vm = viewModel()
        vm.onCategorySelected("Kindness")

        vm.uiState.test {
            val state = expectMostRecentItem()
            assertEquals("Kindness", state.selectedCategory)
            assertEquals(listOf(1L, 3L), state.quotes.map { it.id })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `onCategorySelected null clears category filter`() = runTest {
        repo.seed(listOf(quote(1, category = "A"), quote(2, category = "B")))
        val vm = viewModel()
        vm.onCategorySelected("A")
        vm.onCategorySelected(null)

        vm.uiState.test {
            val state = expectMostRecentItem()
            assertNull(state.selectedCategory)
            assertEquals(2, state.quotes.size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `search query filters by text and author and takes precedence over category`() = runTest {
        repo.seed(
            listOf(
                quote(1, text = "walk gently", author = "Ada", category = "Kindness"),
                quote(2, text = "run hard", author = "Bob", category = "Motivation"),
                quote(3, text = "rest well", author = "Ada Lovelace", category = "Kindness"),
            ),
        )
        val vm = viewModel()
        // Category would only leave Kindness; search for author "Ada" must win.
        vm.onCategorySelected("Motivation")
        vm.onSearchQueryChanged("ada")

        vm.uiState.test {
            val state = expectMostRecentItem()
            assertEquals("ada", state.searchQuery)
            assertEquals(listOf(1L, 3L), state.quotes.map { it.id })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `clearing search query restores category filter`() = runTest {
        repo.seed(
            listOf(
                quote(1, text = "alpha", category = "A"),
                quote(2, text = "beta", category = "B"),
            ),
        )
        val vm = viewModel()
        vm.onCategorySelected("B")
        vm.onSearchQueryChanged("alpha")
        vm.onSearchQueryChanged("")

        vm.uiState.test {
            val state = expectMostRecentItem()
            assertEquals("", state.searchQuery)
            assertEquals("B", state.selectedCategory)
            assertEquals(listOf(2L), state.quotes.map { it.id })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `seeds bundled quotes when preferences quotesSeeded is false`() = runTest {
        val bundled = listOf(
            Quote(text = "seed one", author = "A", category = "C1"),
            Quote(text = "seed two", author = "B", category = "C2"),
        )
        val loader = FakeBundledQuotesLoader(bundled)
        val prefs = FakePreferencesDataSource(UserPreferences(quotesSeeded = false))

        viewModel(prefs = prefs, loader = loader)

        assertEquals(1, loader.loadCount)
        assertEquals(1, repo.seedCalls.size)
        assertEquals(listOf("seed one", "seed two"), repo.currentQuotes().map { it.text })
        assertTrue(prefs.preferences.first().quotesSeeded)
    }

    @Test
    fun `does not re-seed when quotesSeeded is already true`() = runTest {
        repo.seed(listOf(quote(10, text = "already there")))
        val loader = FakeBundledQuotesLoader(
            listOf(Quote(text = "should not appear", author = "X", category = "Y")),
        )
        val prefs = FakePreferencesDataSource(UserPreferences(quotesSeeded = true))

        viewModel(prefs = prefs, loader = loader)

        assertEquals(0, loader.loadCount)
        assertTrue(repo.seedCalls.isEmpty())
        assertEquals(listOf("already there"), repo.currentQuotes().map { it.text })
    }
}
