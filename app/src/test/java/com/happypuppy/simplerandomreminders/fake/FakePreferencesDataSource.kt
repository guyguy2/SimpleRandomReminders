package com.happypuppy.simplerandomreminders.fake

import com.happypuppy.simplerandomreminders.data.preferences.PreferencesDataSource
import com.happypuppy.simplerandomreminders.data.preferences.UserPreferences
import com.happypuppy.simplerandomreminders.domain.model.DarkModePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * In-memory fake of [PreferencesDataSource] for unit tests. Initial preferences are supplied at
 * construction so tests can assert how the editor ViewModel maps `defaultActiveDays` etc. onto
 * a fresh reminder. Mutations are reflected in the [preferences] flow on the next collection.
 */
class FakePreferencesDataSource(
    initial: UserPreferences = UserPreferences(),
) : PreferencesDataSource {

    private val state = MutableStateFlow(initial)

    override val preferences: Flow<UserPreferences> = state

    override suspend fun updateDefaultFrequency(value: Int) {
        state.value = state.value.copy(defaultFrequency = value)
    }

    override suspend fun updateDefaultStartMinutes(value: Int) {
        state.value = state.value.copy(defaultStartMinutes = value)
    }

    override suspend fun updateDefaultEndMinutes(value: Int) {
        state.value = state.value.copy(defaultEndMinutes = value)
    }

    override suspend fun updateDefaultActiveDays(value: String) {
        state.value = state.value.copy(defaultActiveDays = value)
    }

    override suspend fun updateDynamicColor(value: Boolean) {
        state.value = state.value.copy(dynamicColor = value)
    }

    override suspend fun updateDarkMode(value: DarkModePreference) {
        state.value = state.value.copy(darkMode = value)
    }

    override suspend fun setQuotesSeeded() {
        state.value = state.value.copy(quotesSeeded = true)
    }

    override suspend fun setQuotesPackVersion(version: Int) {
        state.value = state.value.copy(quotesPackVersion = version, quotesSeeded = true)
    }

    override suspend fun setQuotesOptInMigrated(version: Int) {
        state.value = state.value.copy(quotesOptInMigrated = true, quotesPackVersion = version)
    }

    override suspend fun setStartersSeeded() {
        state.value = state.value.copy(startersSeeded = true)
    }
}
