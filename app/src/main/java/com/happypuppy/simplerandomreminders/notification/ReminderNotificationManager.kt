package com.happypuppy.simplerandomreminders.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import androidx.core.app.NotificationCompat
import androidx.core.net.toUri
import com.happypuppy.simplerandomreminders.MainActivity
import com.happypuppy.simplerandomreminders.R
import com.happypuppy.simplerandomreminders.domain.model.Reminder
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderNotificationManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : NotificationPreviewer {
    private val notificationManager: NotificationManager
        get() = context.getSystemService(NotificationManager::class.java)

    fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notification_channel_description)
        }
        notificationManager.createNotificationChannel(channel)
    }

    fun showNotification(
        reminder: Reminder,
        resolvedMessage: String? = null,
    ) {
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tapPendingIntent = PendingIntent.getActivity(
            context,
            reminder.id.toInt(),
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val baseTitle = if (reminder.isRotatingQuote && reminder.message.isNotBlank()) {
            reminder.message
        } else {
            context.getString(R.string.app_name)
        }
        val displayTitle = formatNotificationTitle(baseTitle, reminder.iconEmoji)
        val displayBody = resolvedMessage?.takeIf { it.isNotBlank() } ?: reminder.message

        val channelId = resolveChannelId(reminder.notificationSoundUri)
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(displayTitle)
            .setContentText(displayBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(displayBody))
            .setAutoCancel(true)
            .setContentIntent(tapPendingIntent)

        val firstAction = reminder.actionItems.firstOrNull()
        if (firstAction != null) {
            val yesIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_YES
                putExtra(NotificationActionReceiver.EXTRA_ACTION_ITEM_ID, firstAction.id)
                putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, reminder.id.toInt())
            }
            val yesPendingIntent = PendingIntent.getBroadcast(
                context,
                (reminder.id * 100 + 1).toInt(),
                yesIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val noIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_NO
                putExtra(NotificationActionReceiver.EXTRA_ACTION_ITEM_ID, firstAction.id)
                putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, reminder.id.toInt())
            }
            val noPendingIntent = PendingIntent.getBroadcast(
                context,
                (reminder.id * 100 + 2).toInt(),
                noIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            builder.addAction(
                0,
                context.getString(R.string.notification_action_yes, firstAction.question),
                yesPendingIntent,
            )
            builder.addAction(
                0,
                context.getString(R.string.notification_action_no),
                noPendingIntent,
            )
        }

        notificationManager.notify(reminder.id.toInt(), builder.build())
    }

    override fun showPreviewNotification(
        message: String,
        soundUri: String?,
        title: String?,
        iconEmoji: String?,
    ) {
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tapPendingIntent = PendingIntent.getActivity(
            context,
            PREVIEW_NOTIFICATION_ID,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val baseTitle = title?.takeIf { it.isNotBlank() } ?: context.getString(R.string.app_name)
        val displayTitle = formatNotificationTitle(baseTitle, iconEmoji)
        val resolvedText = message.ifBlank { context.getString(R.string.notification_preview_fallback) }
        val channelId = resolveChannelId(soundUri)
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(displayTitle)
            .setContentText(resolvedText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(resolvedText))
            .setAutoCancel(true)
            .setContentIntent(tapPendingIntent)

        notificationManager.notify(PREVIEW_NOTIFICATION_ID, builder.build())
    }

    fun pruneUnusedSoundChannels(activeSoundUris: Collection<String?>) {
        val existingChannelIds = notificationManager.notificationChannels.map { it.id }
        staleSoundChannelIds(existingChannelIds, activeSoundUris).forEach { channelId ->
            notificationManager.deleteNotificationChannel(channelId)
        }
    }

    private fun resolveChannelId(soundUri: String?): String {
        val channelId = channelIdForSoundUri(soundUri)
        if (channelId == CHANNEL_ID) return CHANNEL_ID

        if (notificationManager.getNotificationChannel(channelId) == null) {
            val validatedUri = requireNotNull(soundUri).trim().toUri()
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val channel = NotificationChannel(
                channelId,
                context.getString(R.string.notification_channel_custom_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.notification_channel_description)
                setSound(validatedUri, attrs)
            }
            notificationManager.createNotificationChannel(channel)
        }
        return channelId
    }

    companion object {
        const val CHANNEL_ID = "reminder_channel"
        const val CUSTOM_SOUND_CHANNEL_PREFIX = "reminder_sound_"
        private const val PREVIEW_NOTIFICATION_ID = -1
        private val SCHEME_REGEX = Regex("^[a-z][a-z0-9+.-]*$")
        private val ALLOWED_SOUND_SCHEMES = setOf("content", "android.resource")

        fun formatNotificationTitle(baseTitle: String, iconEmoji: String?): String {
            val emoji = iconEmoji?.trim().orEmpty()
            return if (emoji.isNotEmpty()) "$emoji $baseTitle" else baseTitle
        }

        internal fun isAllowedSoundUri(soundUri: String?): Boolean {
            val trimmed = soundUri?.trim() ?: return false
            if (trimmed.isEmpty()) return false
            val colonIndex = trimmed.indexOf(':')
            if (colonIndex <= 0) return false
            val scheme = trimmed.substring(0, colonIndex).lowercase()
            if (!SCHEME_REGEX.matches(scheme) || scheme !in ALLOWED_SOUND_SCHEMES) return false
            val schemeSpecificPart = trimmed.substring(colonIndex + 1)
            return schemeSpecificPart.isNotEmpty() && schemeSpecificPart.removePrefix("//").isNotBlank()
        }

        internal fun channelIdForSoundUri(soundUri: String?): String {
            if (!isAllowedSoundUri(soundUri)) return CHANNEL_ID
            val normalized = requireNotNull(soundUri).trim()
            return "$CUSTOM_SOUND_CHANNEL_PREFIX${normalized.hashCode().toUInt().toString(16)}"
        }

        internal fun staleSoundChannelIds(
            existingChannelIds: Collection<String>,
            activeSoundUris: Collection<String?>,
        ): List<String> {
            val activeCustomIds = activeSoundUris
                .mapNotNull { uri -> channelIdForSoundUri(uri).takeIf { it != CHANNEL_ID } }
                .toSet()
            return existingChannelIds.filter { id ->
                id.startsWith(CUSTOM_SOUND_CHANNEL_PREFIX) && id !in activeCustomIds
            }
        }
    }
}
