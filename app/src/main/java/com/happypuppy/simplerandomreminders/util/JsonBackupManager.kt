package com.happypuppy.simplerandomreminders.util

import android.content.Context
import android.net.Uri
import com.happypuppy.simplerandomreminders.domain.model.ActionItem
import com.happypuppy.simplerandomreminders.domain.model.Quote
import com.happypuppy.simplerandomreminders.domain.model.QuotePool
import com.happypuppy.simplerandomreminders.domain.model.QuotePoolCategory
import com.happypuppy.simplerandomreminders.domain.model.QuotePoolId
import com.happypuppy.simplerandomreminders.domain.model.Reminder
import com.happypuppy.simplerandomreminders.domain.model.ReminderColor
import com.happypuppy.simplerandomreminders.domain.scheduler.ReminderSchedulerImpl
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.time.DayOfWeek

@Serializable
data class ReminderBackup(
    val message: String,
    val colorHex: String,
    val isActive: Boolean,
    val frequencyPerDay: Int,
    val timeWindowStartMinutes: Int,
    val timeWindowEndMinutes: Int,
    val activeDays: List<Int>,
    val notificationSoundUri: String? = null,
    val actionItems: List<ActionItemBackup> = emptyList(),
    val quoteCategory: String? = null,
    val iconEmoji: String? = null,
)

@Serializable
data class ActionItemBackup(
    val question: String,
)

@Serializable
data class QuotePoolBackup(
    val id: String,
    val name: String,
    val description: String = "",
    val emoji: String = "\u2728",
)

@Serializable
data class QuoteBackup(
    val text: String,
    val author: String = "",
    val category: String,
)

@Serializable
data class BackupData(
    val version: Int = CURRENT_BACKUP_VERSION,
    val reminders: List<ReminderBackup>,
    val customPools: List<QuotePoolBackup> = emptyList(),
    val customQuotes: List<QuoteBackup> = emptyList(),
    val installedBuiltInPackIds: List<String> = emptyList(),
) {
    companion object {
        const val CURRENT_BACKUP_VERSION = 2
    }
}

data class FullBackupPayload(
    val reminders: List<Reminder>,
    val customPools: List<QuotePool> = emptyList(),
    val customQuotes: List<Quote> = emptyList(),
    val installedBuiltInPackIds: List<String> = emptyList(),
)

object JsonBackupManager {

    const val MAX_IMPORT_BYTES = 5 * 1024 * 1024
    const val MAX_BACKUP_REMINDERS = 500
    const val MAX_BACKUP_CUSTOM_POOLS = 200
    const val MAX_BACKUP_CUSTOM_QUOTES = 10_000

    private const val DEFAULT_WINDOW_START_MINUTES = 540
    private const val DEFAULT_WINDOW_END_MINUTES = 1260
    private val ALLOWED_SOUND_SCHEMES = setOf("content", "android.resource")

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun encodeFullBackup(payload: FullBackupPayload): String {
        val backupReminders = payload.reminders.map { reminder ->
            ReminderBackup(
                message = reminder.message,
                colorHex = reminder.color.hex,
                isActive = reminder.isActive,
                frequencyPerDay = reminder.frequencyPerDay,
                timeWindowStartMinutes = reminder.timeWindowStartMinutes,
                timeWindowEndMinutes = reminder.timeWindowEndMinutes,
                activeDays = reminder.activeDays.map { it.value }.sorted(),
                notificationSoundUri = reminder.notificationSoundUri,
                actionItems = reminder.actionItems.map { ActionItemBackup(question = it.question) },
                quoteCategory = reminder.quoteCategory,
                iconEmoji = reminder.iconEmoji,
            )
        }
        val backupPools = payload.customPools.map { pool ->
            QuotePoolBackup(
                id = pool.id,
                name = pool.name,
                description = pool.description,
                emoji = pool.emoji,
            )
        }
        val backupQuotes = payload.customQuotes.map { quote ->
            QuoteBackup(
                text = quote.text,
                author = quote.author,
                category = quote.category,
            )
        }
        val data = BackupData(
            version = BackupData.CURRENT_BACKUP_VERSION,
            reminders = backupReminders,
            customPools = backupPools,
            customQuotes = backupQuotes,
            installedBuiltInPackIds = payload.installedBuiltInPackIds.distinct().sorted(),
        )
        return json.encodeToString(BackupData.serializer(), data)
    }

    fun decodeFullBackup(jsonString: String): FullBackupPayload {
        if (jsonString.length > MAX_IMPORT_BYTES) {
            throw IllegalArgumentException("Import file exceeds $MAX_IMPORT_BYTES characters")
        }
        val data = json.decodeFromString(BackupData.serializer(), jsonString)
        if (data.reminders.size > MAX_BACKUP_REMINDERS) {
            throw IllegalArgumentException("Backup exceeds maximum of $MAX_BACKUP_REMINDERS reminders")
        }
        if (data.customPools.size > MAX_BACKUP_CUSTOM_POOLS) {
            throw IllegalArgumentException("Backup exceeds maximum of $MAX_BACKUP_CUSTOM_POOLS custom pools")
        }
        if (data.customQuotes.size > MAX_BACKUP_CUSTOM_QUOTES) {
            throw IllegalArgumentException("Backup exceeds maximum of $MAX_BACKUP_CUSTOM_QUOTES custom quotes")
        }
        val now = System.currentTimeMillis()
        val reminders = data.reminders.mapNotNull { backup ->
            val message = backup.message.trim()
            if (message.isEmpty()) return@mapNotNull null

            val validWindow = backup.timeWindowStartMinutes in 0..1438 &&
                backup.timeWindowEndMinutes in (backup.timeWindowStartMinutes + 1)..1439
            val startMinutes = if (validWindow) backup.timeWindowStartMinutes else DEFAULT_WINDOW_START_MINUTES
            val endMinutes = if (validWindow) backup.timeWindowEndMinutes else DEFAULT_WINDOW_END_MINUTES

            val activeDays = backup.activeDays
                .filter { it in 1..7 }
                .map { DayOfWeek.of(it) }
                .toSet()
                .ifEmpty { DayOfWeek.entries.toSet() }

            Reminder(
                message = message,
                color = ReminderColor.fromHex(backup.colorHex),
                isActive = backup.isActive,
                frequencyPerDay = backup.frequencyPerDay.coerceIn(1, ReminderSchedulerImpl.MAX_DAILY_ALARMS),
                timeWindowStartMinutes = startMinutes,
                timeWindowEndMinutes = endMinutes,
                activeDays = activeDays,
                notificationSoundUri = sanitizeNotificationSoundUri(backup.notificationSoundUri),
                actionItems = backup.actionItems
                    .filter { it.question.isNotBlank() }
                    .map { ActionItem(question = it.question.trim()) },
                quoteCategory = backup.quoteCategory,
                iconEmoji = backup.iconEmoji?.trim()?.takeIf { it.isNotEmpty() && isSingleGrapheme(it) },
                createdAt = now,
                updatedAt = now,
            )
        }
        val seenPoolIds = mutableSetOf<String>()
        val pools = data.customPools.mapNotNull { pool ->
            val id = pool.id.trim()
            val name = pool.name.trim()
            if (!isValidCustomPoolId(id) || name.isEmpty() || !seenPoolIds.add(id)) {
                return@mapNotNull null
            }
            QuotePool(
                id = id,
                name = name,
                description = pool.description.trim(),
                emoji = pool.emoji.trim().ifBlank { "\u2728" },
                isBuiltIn = false,
                createdAt = now,
                updatedAt = now,
            )
        }
        val validPoolIds = pools.map { it.id }.toSet()
        val quotes = data.customQuotes.mapNotNull { quote ->
            val text = quote.text.trim()
            val category = quote.category.trim()
            if (text.isEmpty() || category !in validPoolIds) {
                return@mapNotNull null
            }
            Quote(
                text = text,
                author = quote.author.trim(),
                category = category,
            )
        }
        return FullBackupPayload(
            reminders = reminders,
            customPools = pools,
            customQuotes = quotes,
            installedBuiltInPackIds = data.installedBuiltInPackIds.distinct(),
        )
    }

    internal fun sanitizeNotificationSoundUri(rawUri: String?): String? {
        val trimmed = rawUri?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val colonIndex = trimmed.indexOf(':')
        if (colonIndex <= 0) return null
        val scheme = trimmed.substring(0, colonIndex).lowercase()
        if (scheme !in ALLOWED_SOUND_SCHEMES) return null
        val schemeSpecificPart = trimmed.substring(colonIndex + 1)
        if (schemeSpecificPart.removePrefix("//").isBlank()) return null
        return trimmed
    }

    internal fun isValidCustomPoolId(rawId: String): Boolean {
        val id = rawId.trim()
        if (id.isEmpty()) return false
        val normalized = id.lowercase()
        if (normalized == QuotePoolCategory.ALL) return false
        if (QuotePoolId.isBuiltInCategory(id) || QuotePoolId.isBuiltInCategory(normalized)) return false
        return true
    }

    fun exportToJson(
        context: Context,
        reminders: List<Reminder>,
        outputUri: Uri,
    ) {
        exportFullBackupToJson(
            context = context,
            payload = FullBackupPayload(reminders = reminders),
            outputUri = outputUri,
        )
    }

    fun exportFullBackupToJson(
        context: Context,
        payload: FullBackupPayload,
        outputUri: Uri,
    ) {
        writeText(context, outputUri, encodeFullBackup(payload))
    }

    fun importFromJson(
        context: Context,
        inputUri: Uri,
    ): List<Reminder> = importFullBackupFromJson(context, inputUri).reminders

    fun importFullBackupFromJson(
        context: Context,
        inputUri: Uri,
    ): FullBackupPayload {
        val jsonString = readText(context, inputUri) ?: return FullBackupPayload(emptyList())
        return decodeFullBackup(jsonString)
    }

    fun writeText(context: Context, outputUri: Uri, content: String) {
        context.contentResolver.openOutputStream(outputUri)?.use { outputStream ->
            outputStream.write(content.toByteArray(Charsets.UTF_8))
        }
    }

    fun readText(
        context: Context,
        inputUri: Uri,
        maxBytes: Int = MAX_IMPORT_BYTES,
    ): String? =
        context.contentResolver.openInputStream(inputUri)?.use { inputStream ->
            readBoundedUtf8(inputStream, maxBytes)
        }

    internal fun readBoundedUtf8(
        inputStream: InputStream,
        maxBytes: Int = MAX_IMPORT_BYTES,
    ): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0L
        while (true) {
            val read = inputStream.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                throw IllegalArgumentException("Import file exceeds $maxBytes bytes")
            }
            output.write(buffer, 0, read)
        }
        return output.toString(Charsets.UTF_8.name())
    }
}
