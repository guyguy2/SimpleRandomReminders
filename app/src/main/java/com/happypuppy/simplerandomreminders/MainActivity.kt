package com.happypuppy.simplerandomreminders

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import com.happypuppy.simplerandomreminders.data.preferences.PreferencesDataSource
import com.happypuppy.simplerandomreminders.data.preferences.UserPreferences
import com.happypuppy.simplerandomreminders.domain.scheduler.ReminderScheduler
import com.happypuppy.simplerandomreminders.notification.ReminderNotificationManager
import com.happypuppy.simplerandomreminders.ui.navigation.YappNavGraph
import com.happypuppy.simplerandomreminders.ui.theme.SimpleRandomRemindersTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var notificationManager: ReminderNotificationManager
    @Inject lateinit var reminderScheduler: ReminderScheduler
    @Inject lateinit var preferencesDataStore: PreferencesDataSource

    private var initialPreferences by mutableStateOf<UserPreferences?>(null)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* User responded to permission dialog */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        splashScreen.setKeepOnScreenCondition { initialPreferences == null }

        lifecycleScope.launch {
            initialPreferences = withTimeoutOrNull(SPLASH_PREFS_TIMEOUT_MS) {
                preferencesDataStore.preferences.first()
            } ?: UserPreferences()
        }

        notificationManager.createNotificationChannel()
        requestNotificationPermissionIfNeeded()
        verifyScheduling()

        setContent {
            val loadedInitial = initialPreferences ?: UserPreferences()
            val preferences by preferencesDataStore.preferences
                .collectAsStateWithLifecycle(initialValue = loadedInitial)

            SimpleRandomRemindersTheme(
                darkModePreference = preferences.darkMode,
                dynamicColor = preferences.dynamicColor,
            ) {
                val navController = rememberNavController()
                YappNavGraph(navController = navController)
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun verifyScheduling() {
        lifecycleScope.launch(Dispatchers.IO) {
            reminderScheduler.ensureRemindersScheduled()
        }
    }

    private companion object {
        const val SPLASH_PREFS_TIMEOUT_MS = 1_000L
    }
}
