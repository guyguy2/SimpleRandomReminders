package com.happypuppy.simplerandomreminders.util

import android.content.Context
import androidx.core.net.toUri
import com.happypuppy.simplerandomreminders.domain.model.Reminder
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Abstraction over PDF/JSON backup and pool file I/O so ViewModels can be unit-tested on the JVM
 * without Android's `ContentResolver` or `Uri` stubs.
 */
interface ReminderBackupExporter {
    fun exportPdf(reminders: List<Reminder>, outputUri: String)
    fun exportJson(reminders: List<Reminder>, outputUri: String)
    fun importJson(inputUri: String): List<Reminder>
    fun exportFullBackup(payload: FullBackupPayload, outputUri: String) {
        exportJson(payload.reminders, outputUri)
    }
    fun importFullBackup(inputUri: String): FullBackupPayload =
        FullBackupPayload(reminders = importJson(inputUri))
    fun writeText(outputUri: String, content: String) {}
    fun readText(inputUri: String): String? = null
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

    override fun exportFullBackup(payload: FullBackupPayload, outputUri: String) {
        JsonBackupManager.exportFullBackupToJson(context, payload, outputUri.toUri())
    }

    override fun importFullBackup(inputUri: String): FullBackupPayload =
        JsonBackupManager.importFullBackupFromJson(context, inputUri.toUri())

    override fun writeText(outputUri: String, content: String) {
        JsonBackupManager.writeText(context, outputUri.toUri(), content)
    }

    override fun readText(inputUri: String): String? =
        JsonBackupManager.readText(context, inputUri.toUri())
}
