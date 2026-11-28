package com.happypuppy.simplerandomreminders.notification

/**
 * Narrow contract that exposes only the preview-notification entry point used by the reminder
 * editor. Lets the editor ViewModel depend on a small interface that can be faked in unit tests
 * without standing up Android's NotificationManager / Context.
 *
 * Concrete implementation: [ReminderNotificationManager].
 */
interface NotificationPreviewer {
    fun showPreviewNotification(
        message: String,
        soundUri: String?,
        title: String? = null,
        iconEmoji: String? = null,
    )
}
