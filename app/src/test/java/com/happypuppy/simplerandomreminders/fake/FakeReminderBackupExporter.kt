package com.happypuppy.simplerandomreminders.fake

import com.happypuppy.simplerandomreminders.domain.model.Reminder
import com.happypuppy.simplerandomreminders.util.FullBackupPayload
import com.happypuppy.simplerandomreminders.util.ReminderBackupExporter

/**
 * In-memory fake of [ReminderBackupExporter] for JVM unit tests.
 */
class FakeReminderBackupExporter : ReminderBackupExporter {

    data class ExportCall(val kind: Kind, val reminders: List<Reminder>, val uri: String)

    enum class Kind { PDF, JSON }

    val exports = mutableListOf<ExportCall>()
    val fullExports = mutableListOf<Pair<FullBackupPayload, String>>()
    val imports = mutableListOf<String>()
    val writtenTexts = mutableMapOf<String, String>()

    var importResult: List<Reminder> = emptyList()
    var fullImportResult: FullBackupPayload? = null
    var readTextResult: String? = null

    var exportPdfError: Throwable? = null
    var exportJsonError: Throwable? = null
    var importJsonError: Throwable? = null
    var writeTextError: Throwable? = null
    var readTextError: Throwable? = null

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

    override fun exportFullBackup(payload: FullBackupPayload, outputUri: String) {
        exportJsonError?.let { throw it }
        fullExports += payload to outputUri
        exports += ExportCall(Kind.JSON, payload.reminders, outputUri)
    }

    override fun importFullBackup(inputUri: String): FullBackupPayload {
        importJsonError?.let { throw it }
        imports += inputUri
        return fullImportResult ?: FullBackupPayload(reminders = importResult)
    }

    override fun writeText(outputUri: String, content: String) {
        writeTextError?.let { throw it }
        writtenTexts[outputUri] = content
    }

    override fun readText(inputUri: String): String? {
        readTextError?.let { throw it }
        return readTextResult
    }
}
