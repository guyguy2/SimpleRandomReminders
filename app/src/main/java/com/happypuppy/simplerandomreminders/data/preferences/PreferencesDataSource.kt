package com.happypuppy.simplerandomreminders.data.preferences

import com.happypuppy.simplerandomreminders.domain.model.DarkModePreference
import kotlinx.coroutines.flow.Flow

/**
 * Read/write contract for user-facing preferences (defaults for new reminders, theme settings,
 * one-shot quote seed flag). Exposed as an interface so ViewModels can be unit-tested against a
 * fake implementation without spinning up Android's DataStore on the JVM.
 *
 * Concrete implementation: [UserPreferencesDataStore].
 */
interface PreferencesDataSource {

    val preferences: Flow<UserPreferences>

    suspend fun updateDefaultFrequency(value: Int)
    suspend fun updateDefaultStartMinutes(value: Int)
    suspend fun updateDefaultEndMinutes(value: Int)
    suspend fun updateDefaultActiveDays(value: String)
    suspend fun updateDynamicColor(value: Boolean)
    suspend fun updateDarkMode(value: DarkModePreference)
    suspend fun setQuotesSeeded()
    suspend fun setQuotesPackVersion(version: Int)
    suspend fun setQuotesOptInMigrated(version: Int)
    suspend fun setStartersSeeded()
}
