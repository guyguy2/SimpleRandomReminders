package com.happypuppy.simplerandomreminders.ui.screen.quotes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happypuppy.simplerandomreminders.data.preferences.PreferencesDataSource
import com.happypuppy.simplerandomreminders.data.quotes.BundledQuotesLoader
import com.happypuppy.simplerandomreminders.data.repository.QuoteRepository
import com.happypuppy.simplerandomreminders.domain.model.Quote
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class QuotesUiState(
    val quotes: List<Quote> = emptyList(),
    val categories: List<String> = emptyList(),
    val selectedCategory: String? = null,
    val searchQuery: String = "",
)

@HiltViewModel
class QuotesViewModel @Inject constructor(
    private val quoteRepository: QuoteRepository,
    private val preferencesDataStore: PreferencesDataSource,
    private val bundledQuotesLoader: BundledQuotesLoader,
) : ViewModel() {

    private val selectedCategory = MutableStateFlow<String?>(null)
    private val searchQuery = MutableStateFlow("")

    init {
        seedQuotesIfNeeded()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val quotes = combine(selectedCategory, searchQuery) { category, query ->
        Pair(category, query)
    }.flatMapLatest { (category, query) ->
        when {
            query.isNotBlank() -> quoteRepository.searchQuotes(query)
            category != null -> quoteRepository.getQuotesByCategory(category)
            else -> quoteRepository.getAllQuotes()
        }
    }

    private val categories = quoteRepository.getCategories()

    val uiState: StateFlow<QuotesUiState> = combine(
        quotes,
        categories,
        selectedCategory,
        searchQuery,
    ) { quoteList, categoryList, category, query ->
        QuotesUiState(
            quotes = quoteList,
            categories = categoryList,
            selectedCategory = category,
            searchQuery = query,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), QuotesUiState())

    fun onCategorySelected(category: String?) {
        selectedCategory.value = category
    }

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    private fun seedQuotesIfNeeded() {
        viewModelScope.launch {
            val prefs = preferencesDataStore.preferences.first()
            if (!prefs.quotesSeeded) {
                quoteRepository.seedQuotes(bundledQuotesLoader.loadBundledQuotes())
                preferencesDataStore.setQuotesSeeded()
            }
        }
    }
}
