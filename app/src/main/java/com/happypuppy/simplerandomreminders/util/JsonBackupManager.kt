package com.happypuppy.simplerandomreminders.util

import android.content.Context
import android.net.Uri
import com.happypuppy.simplerandomreminders.domain.model.ActionItem
import com.happypuppy.simplerandomreminders.domain.model.Quote
import com.happypuppy.simplerandomreminders.domain.model.QuotePool
import com.happypuppy.simplerandomreminders.domain.model.Reminder
import com.happypuppy.simplerandomreminders.domain.model.ReminderColor
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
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
        val data = json.decodeFromString(BackupData.serializer(), jsonString)
        val now = System.currentTimeMillis()
        val reminders = data.reminders.map { backup ->
            Reminder(
                message = backup.message,
                color = ReminderColor.fromHex(backup.colorHex),
                isActive = backup.isActive,
                frequencyPerDay = backup.frequencyPerDay,
                timeWindowStartMinutes = backup.timeWindowStartMinutes,
                timeWindowEndMinutes = backup.timeWindowEndMinutes,
                activeDays = backup.activeDays.map { DayOfWeek.of(it) }.toSet(),
                notificationSoundUri = backup.notificationSoundUri,
                actionItems = backup.actionItems.map { ActionItem(question = it.question) },
                quoteCategory = backup.quoteCategory,
                iconEmoji = backup.iconEmoji?.trim()?.takeIf { it.isNotEmpty() && isSingleGrapheme(it) },
                createdAt = now,
                updatedAt = now,
            )
        }
        val pools = data.customPools.map { pool ->
            QuotePool(
                id = pool.id,
                name = pool.name,
                description = pool.description,
                emoji = pool.emoji.ifBlank { "\u2728" },
                isBuiltIn = false,
                createdAt = now,
                updatedAt = now,
            )
        }
        val quotes = data.customQuotes.map { quote ->
            Quote(
                text = quote.text,
                author = quote.author,
                category = quote.category,
            )
        }
        return FullBackupPayload(
            reminders = reminders,
            customPools = pools,
            customQuotes = quotes,
            installedBuiltInPackIds = data.installedBuiltInPackIds.distinct(),
        )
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

    fun readText(context: Context, inputUri: Uri): String? =
        context.contentResolver.openInputStream(inputUri)?.use { inputStream ->
            inputStream.bufferedReader(Charsets.UTF_8).readText()
        }
}
