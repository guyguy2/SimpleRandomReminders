package com.happypuppy.simplerandomreminders.util

import android.content.Context
import android.net.Uri
import com.happypuppy.simplerandomreminders.domain.model.Reminder
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Narrow contract for PDF/JSON backup used by [com.happypuppy.simplerandomreminders.ui.screen.settings.SettingsViewModel].
 * Destinations are URI *strings* (not [Uri]) so ViewModel unit tests stay free of android.jar
 * stub limitations (`Uri.EMPTY` is null on the JVM unit-test classpath).
 *
 * Concrete implementation: [DefaultReminderBackupExporter].
 */
interface ReminderBackupExporter {
    fun exportPdf(reminders: List<Reminder>, outputUri: String)
    fun exportJson(reminders: List<Reminder>, outputUri: String)
    fun importJson(inputUri: String): List<Reminder>
}

@Singleton
class DefaultReminderBackupExporter @Inject constructor(
    @ApplicationContext private val context: Context,
) : ReminderBackupExporter {

    override fun exportPdf(reminders: List<Reminder>, outputUri: String) {
        PdfExporter.exportToPdf(context, reminders, Uri.parse(outputUri))
    }

    override fun exportJson(reminders: List<Reminder>, outputUri: String) {
        JsonBackupManager.exportToJson(context, reminders, Uri.parse(outputUri))
    }

    override fun importJson(inputUri: String): List<Reminder> {
        return JsonBackupManager.importFromJson(context, Uri.parse(inputUri))
    }
}
