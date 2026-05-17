package com.happypuppy.simplerandomreminders.fake

import com.happypuppy.simplerandomreminders.notification.NotificationPreviewer

/**
 * Records [showPreviewNotification] invocations so the editor ViewModel preview path can be
 * asserted without depending on Android's NotificationManager.
 */
class FakeNotificationPreviewer : NotificationPreviewer {

    data class PreviewCall(val message: String, val soundUri: String?)

    val previews = mutableListOf<PreviewCall>()

    override fun showPreviewNotification(message: String, soundUri: String?) {
        previews += PreviewCall(message, soundUri)
    }
}
