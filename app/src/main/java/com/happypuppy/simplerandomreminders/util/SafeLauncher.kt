package com.happypuppy.simplerandomreminders.util

import android.content.ActivityNotFoundException

internal fun launchSafely(
    launch: () -> Unit,
    onUnavailable: () -> Unit,
): Boolean {
    return try {
        launch()
        true
    } catch (_: ActivityNotFoundException) {
        onUnavailable()
        false
    } catch (_: SecurityException) {
        onUnavailable()
        false
    }
}
