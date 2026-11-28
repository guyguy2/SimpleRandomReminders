package com.happypuppy.simplerandomreminders.util

import android.content.Context
import androidx.core.net.toUri
import com.happypuppy.simplerandomreminders.domain.model.Reminder
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Abstraction over PDF/JSON backup I/O so [com.happypuppy.simplerandomreminders.ui.screen.settings.SettingsViewModel]
 * can be unit-tested on the JVM without Android's `ContentResolver` or `Uri` stubs.
 */
interface ReminderBackupExporter {
    fun exportPdf(reminders: List<Reminder>, outputUri: String)
    fun exportJson(reminders: List<Reminder>, outputUri: String)
    fun importJson(inputUri: String): List<Reminder>
}

@Singleton
class DefaultReminderBackupExporter @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : ReminderBackupExporter {

    override fun exportPdf(reminders: List<Reminder>, outputUri: String) {
        PdfExporter.exportToPdf(context, reminders, outputUri.toUri())
    }

    override fun exportJson(reminders: List<Reminder>, outputUri: String) {
        JsonBackupManager.exportToJson(context, reminders, outputUri.toUri())
    }

    override fun importJson(inputUri: String): List<Reminder> =
        JsonBackupManager.importFromJson(context, inputUri.toUri())
}
