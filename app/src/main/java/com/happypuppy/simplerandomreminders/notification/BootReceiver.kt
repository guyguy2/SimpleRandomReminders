package com.happypuppy.simplerandomreminders.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.happypuppy.simplerandomreminders.domain.scheduler.ReminderScheduler
import dagger.hilt.android.AndroidEntryPoint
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
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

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
            } finally {
                pendingResult.finish()
                job.cancel()
            }
        }
    }

    private companion object {
        const val TAG = "BootReceiver"
        const val RECEIVER_TIMEOUT_MS = 8_000L
    }
}
