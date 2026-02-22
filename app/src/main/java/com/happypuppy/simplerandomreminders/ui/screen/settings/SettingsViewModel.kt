package com.happypuppy.simplerandomreminders.ui.screen.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happypuppy.simplerandomreminders.data.preferences.UserPreferences
import com.happypuppy.simplerandomreminders.data.preferences.UserPreferencesDataStore
import com.happypuppy.simplerandomreminders.ui.theme.DarkModePreference
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesDataStore: UserPreferencesDataStore,
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesDataStore.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    fun updateDefaultFrequency(value: Int) {
        viewModelScope.launch { preferencesDataStore.updateDefaultFrequency(value) }
    }

    fun updateDefaultStartMinutes(value: Int) {
        viewModelScope.launch { preferencesDataStore.updateDefaultStartMinutes(value) }
    }

    fun updateDefaultEndMinutes(value: Int) {
        viewModelScope.launch { preferencesDataStore.updateDefaultEndMinutes(value) }
    }

    fun updateDefaultActiveDays(value: String) {
        viewModelScope.launch { preferencesDataStore.updateDefaultActiveDays(value) }
    }

    fun updateDynamicColor(value: Boolean) {
        viewModelScope.launch { preferencesDataStore.updateDynamicColor(value) }
    }

    fun updateDarkMode(value: DarkModePreference) {
        viewModelScope.launch { preferencesDataStore.updateDarkMode(value) }
    }
}
