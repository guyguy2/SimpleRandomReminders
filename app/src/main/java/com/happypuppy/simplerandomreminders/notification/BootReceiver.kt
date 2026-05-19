package com.happypuppy.simplerandomreminders.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.happypuppy.simplerandomreminders.domain.scheduler.ReminderScheduler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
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
                reminderScheduler.rescheduleAllReminders()
            } finally {
                pendingResult.finish()
                job.cancel()
            }
        }
    }
}
