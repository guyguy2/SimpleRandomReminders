package com.happypuppy.simplerandomreminders.fake

import com.happypuppy.simplerandomreminders.domain.model.Reminder
import com.happypuppy.simplerandomreminders.util.ReminderBackupExporter

/**
 * In-memory fake of [ReminderBackupExporter]. Records export invocations and can be configured
 * to throw or to return a fixed import payload so SettingsViewModel success/error event paths
 * are testable without ContentResolver / PdfDocument.
 */
class FakeReminderBackupExporter : ReminderBackupExporter {

    data class ExportCall(val kind: Kind, val reminders: List<Reminder>, val uri: String)

    enum class Kind { PDF, JSON }

    val exports = mutableListOf<ExportCall>()
    val imports = mutableListOf<String>()

    /** Reminders returned from [importJson]. Empty by default. */
    var importResult: List<Reminder> = emptyList()

    /** When non-null, the matching export/import method throws this instead of succeeding. */
    var exportPdfError: Throwable? = null
    var exportJsonError: Throwable? = null
    var importJsonError: Throwable? = null

    override fun exportPdf(reminders: List<Reminder>, outputUri: String) {
        exportPdfError?.let { throw it }
        exports += ExportCall(Kind.PDF, reminders, outputUri)
    }

    override fun exportJson(reminders: List<Reminder>, outputUri: String) {
        exportJsonError?.let { throw it }
        exports += ExportCall(Kind.JSON, reminders, outputUri)
    }

    override fun importJson(inputUri: String): List<Reminder> {
        importJsonError?.let { throw it }
        imports += inputUri
        return importResult
    }
}
