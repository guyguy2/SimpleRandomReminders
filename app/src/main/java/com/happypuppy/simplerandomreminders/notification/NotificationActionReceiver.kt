package com.happypuppy.simplerandomreminders.notification

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.happypuppy.simplerandomreminders.data.local.dao.ActionItemDao
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

@AndroidEntryPoint
class NotificationActionReceiver : BroadcastReceiver() {

    @Inject lateinit var actionItemDao: ActionItemDao

    override fun onReceive(context: Context, intent: Intent) {
        val actionItemId = intent.getLongExtra(EXTRA_ACTION_ITEM_ID, -1)
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)

        if (actionItemId == -1L) return

        val pendingResult = goAsync()
        // Structured scope: SupervisorJob cancelled inside finally so the receiver's coroutine
        // cannot outlive its goAsync() lease.
        val job = SupervisorJob()
        val scope = CoroutineScope(Dispatchers.IO + job)
        scope.launch {
            try {
                val completed = withTimeoutOrNull(RECEIVER_TIMEOUT_MS) {
                    when (intent.action) {
                        ACTION_YES -> {
                            actionItemDao.setCompleted(
                                id = actionItemId,
                                isCompleted = true,
                                completedAt = System.currentTimeMillis(),
                            )
                        }
                        ACTION_NO -> {
                            actionItemDao.setCompleted(
                                id = actionItemId,
                                isCompleted = false,
                                completedAt = null,
                            )
                        }
                    }
                    // Dismiss the notification
                    if (notificationId != -1) {
                        val nm = context.getSystemService(NotificationManager::class.java)
                        nm.cancel(notificationId)
                    }
                    true
                }
                if (completed == null) {
                    Log.w(TAG, "NotificationActionReceiver timed out handling action=${intent.action}")
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.w(TAG, "NotificationActionReceiver failed handling action=${intent.action}", e)
            } finally {
                pendingResult.finish()
                job.cancel()
            }
        }
    }

    companion object {
        private const val TAG = "NotificationActionRx"
        private const val RECEIVER_TIMEOUT_MS = 8_000L
        const val ACTION_YES = "com.happypuppy.simplerandomreminders.ACTION_YES"
        const val ACTION_NO = "com.happypuppy.simplerandomreminders.ACTION_NO"
        const val EXTRA_ACTION_ITEM_ID = "extra_action_item_id"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
