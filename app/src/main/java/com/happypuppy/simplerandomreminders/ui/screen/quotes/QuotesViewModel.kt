package com.happypuppy.simplerandomreminders.ui.screen.quotes

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happypuppy.simplerandomreminders.R
import com.happypuppy.simplerandomreminders.data.preferences.UserPreferencesDataStore
import com.happypuppy.simplerandomreminders.data.repository.QuoteRepository
import com.happypuppy.simplerandomreminders.domain.model.Quote
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject

@Serializable
private data class QuoteJson(
    val text: String,
    val author: String,
    val category: String,
)

data class QuotesUiState(
    val quotes: List<Quote> = emptyList(),
    val categories: List<String> = emptyList(),
    val selectedCategory: String? = null,
    val searchQuery: String = "",
)

@HiltViewModel
class QuotesViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val quoteRepository: QuoteRepository,
    private val preferencesDataStore: UserPreferencesDataStore,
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
                val jsonString = context.resources.openRawResource(R.raw.quotes)
                    .bufferedReader().readText()
                val quoteJsonList = Json.decodeFromString<List<QuoteJson>>(jsonString)
                val quotes = quoteJsonList.map { Quote(text = it.text, author = it.author, category = it.category) }
                quoteRepository.seedQuotes(quotes)
                preferencesDataStore.setQuotesSeeded()
            }
        }
    }
}
