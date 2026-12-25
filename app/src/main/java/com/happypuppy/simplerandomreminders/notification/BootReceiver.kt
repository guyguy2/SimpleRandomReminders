package com.happypuppy.simplerandomreminders.notification

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.happypuppy.simplerandomreminders.domain.scheduler.ReminderScheduler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject lateinit var reminderScheduler: ReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        if (!isRescheduleAction(intent.action)) return

        val pendingResult = goAsync()
        // Structured scope: SupervisorJob is cancelled inside the finally so the receiver's
        // coroutine cannot outlive its goAsync() lease.
        val job = SupervisorJob()
        val scope = CoroutineScope(Dispatchers.IO + job)
        scope.launch {
            try {
                val completed = withTimeoutOrNull(RECEIVER_TIMEOUT_MS) {
                    reminderScheduler.rescheduleAllReminders()
                    true
                }
                if (completed == null) {
                    Log.w(TAG, "BootReceiver timed out rescheduling reminders")
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.w(TAG, "BootReceiver failed handling action=${intent.action}", e)
            } finally {
                pendingResult.finish()
                job.cancel()
            }
        }
    }

    companion object {
        private const val TAG = "BootReceiver"
        private const val RECEIVER_TIMEOUT_MS = 8_000L
        private val RESCHEDULE_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
        )

        internal fun isRescheduleAction(action: String?): Boolean = action in RESCHEDULE_ACTIONS
    }
}
