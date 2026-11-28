package com.happypuppy.simplerandomreminders.util

import android.content.Context
import android.net.Uri
import com.happypuppy.simplerandomreminders.domain.model.ActionItem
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
data class BackupData(
    val version: Int = 1,
    val reminders: List<ReminderBackup>,
)

object JsonBackupManager {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun exportToJson(
        context: Context,
        reminders: List<Reminder>,
        outputUri: Uri,
    ) {
        val backupReminders = reminders.map { reminder ->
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
        val data = BackupData(reminders = backupReminders)
        val jsonString = json.encodeToString(BackupData.serializer(), data)

        context.contentResolver.openOutputStream(outputUri)?.use { outputStream ->
            outputStream.write(jsonString.toByteArray())
        }
    }

    fun importFromJson(
        context: Context,
        inputUri: Uri,
    ): List<Reminder> {
        val jsonString = context.contentResolver.openInputStream(inputUri)?.use { inputStream ->
            inputStream.bufferedReader().readText()
        } ?: return emptyList()

        val data = json.decodeFromString(BackupData.serializer(), jsonString)
        val now = System.currentTimeMillis()

        return data.reminders.map { backup ->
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
    }
}
