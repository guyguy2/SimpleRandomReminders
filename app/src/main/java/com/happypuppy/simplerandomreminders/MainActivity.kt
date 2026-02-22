package com.happypuppy.simplerandomreminders

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.happypuppy.simplerandomreminders.data.preferences.UserPreferencesDataStore
import com.happypuppy.simplerandomreminders.domain.scheduler.ReminderScheduler
import com.happypuppy.simplerandomreminders.notification.ReminderNotificationManager
import com.happypuppy.simplerandomreminders.ui.navigation.YappNavGraph
import com.happypuppy.simplerandomreminders.ui.theme.SimpleRandomRemindersTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var notificationManager: ReminderNotificationManager
    @Inject lateinit var reminderScheduler: ReminderScheduler
    @Inject lateinit var preferencesDataStore: UserPreferencesDataStore

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* User responded to permission dialog */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        notificationManager.createNotificationChannel()
        requestNotificationPermissionIfNeeded()
        requestExactAlarmPermissionIfNeeded()
        verifyScheduling()

        setContent {
            val preferences by preferencesDataStore.preferences
                .collectAsStateWithLifecycle(
                    initialValue = com.happypuppy.simplerandomreminders.data.preferences.UserPreferences()
                )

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
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun requestExactAlarmPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(AlarmManager::class.java)
            if (!alarmManager.canScheduleExactAlarms()) {
                startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
            }
        }
    }

    private fun verifyScheduling() {
        CoroutineScope(Dispatchers.IO).launch {
            reminderScheduler.rescheduleAllReminders()
        }
    }
}
