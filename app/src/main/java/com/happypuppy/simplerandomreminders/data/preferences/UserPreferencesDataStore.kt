package com.happypuppy.simplerandomreminders.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.happypuppy.simplerandomreminders.domain.model.DarkModePreference
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "user_preferences")

data class UserPreferences(
    val defaultFrequency: Int = 3,
    val defaultStartMinutes: Int = 540,
    val defaultEndMinutes: Int = 1260,
    val defaultActiveDays: String = "1,2,3,4,5,6,7",
    val dynamicColor: Boolean = true,
    val darkMode: DarkModePreference = DarkModePreference.SYSTEM,
    val quotesSeeded: Boolean = false,
    val quotesPackVersion: Int = 0,
    val quotesOptInMigrated: Boolean = false,
    val startersSeeded: Boolean = false,
)

@Singleton
class UserPreferencesDataStore @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : PreferencesDataSource {
    private object Keys {
        val DEFAULT_FREQUENCY = intPreferencesKey("default_frequency")
        val DEFAULT_START_MINUTES = intPreferencesKey("default_start_minutes")
        val DEFAULT_END_MINUTES = intPreferencesKey("default_end_minutes")
        val DEFAULT_ACTIVE_DAYS = stringPreferencesKey("default_active_days")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val DARK_MODE = stringPreferencesKey("dark_mode")
        val QUOTES_SEEDED = booleanPreferencesKey("quotes_seeded")
        val QUOTES_PACK_VERSION = intPreferencesKey("quotes_pack_version")
        val QUOTES_OPT_IN_MIGRATED = booleanPreferencesKey("quotes_opt_in_migrated")
        val STARTERS_SEEDED = booleanPreferencesKey("starters_seeded")
    }

    override val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            defaultFrequency = prefs[Keys.DEFAULT_FREQUENCY] ?: 3,
            defaultStartMinutes = prefs[Keys.DEFAULT_START_MINUTES] ?: 540,
            defaultEndMinutes = prefs[Keys.DEFAULT_END_MINUTES] ?: 1260,
            defaultActiveDays = prefs[Keys.DEFAULT_ACTIVE_DAYS] ?: "1,2,3,4,5,6,7",
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: true,
            darkMode = prefs[Keys.DARK_MODE]?.let {
                try { DarkModePreference.valueOf(it) } catch (_: Exception) { DarkModePreference.SYSTEM }
            } ?: DarkModePreference.SYSTEM,
            quotesSeeded = prefs[Keys.QUOTES_SEEDED] ?: false,
            quotesPackVersion = prefs[Keys.QUOTES_PACK_VERSION] ?: 0,
            quotesOptInMigrated = prefs[Keys.QUOTES_OPT_IN_MIGRATED] ?: false,
            startersSeeded = prefs[Keys.STARTERS_SEEDED] ?: false,
        )
    }

    override suspend fun updateDefaultFrequency(value: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_FREQUENCY] = value }
    }

    override suspend fun updateDefaultStartMinutes(value: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_START_MINUTES] = value }
    }

    override suspend fun updateDefaultEndMinutes(value: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_END_MINUTES] = value }
    }

    override suspend fun updateDefaultActiveDays(value: String) {
        context.dataStore.edit { it[Keys.DEFAULT_ACTIVE_DAYS] = value }
    }

    override suspend fun updateDynamicColor(value: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_COLOR] = value }
    }

    override suspend fun updateDarkMode(value: DarkModePreference) {
        context.dataStore.edit { it[Keys.DARK_MODE] = value.name }
    }

    override suspend fun setQuotesSeeded() {
        context.dataStore.edit { it[Keys.QUOTES_SEEDED] = true }
    }

    override suspend fun setQuotesPackVersion(version: Int) {
        context.dataStore.edit {
            it[Keys.QUOTES_PACK_VERSION] = version
            it[Keys.QUOTES_SEEDED] = true
        }
    }

    override suspend fun setQuotesOptInMigrated(version: Int) {
        context.dataStore.edit {
            it[Keys.QUOTES_OPT_IN_MIGRATED] = true
            it[Keys.QUOTES_PACK_VERSION] = version
        }
    }

    override suspend fun setStartersSeeded() {
        context.dataStore.edit { it[Keys.STARTERS_SEEDED] = true }
    }
}
