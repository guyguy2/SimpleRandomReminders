package com.happypuppy.simplerandomreminders.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.happypuppy.simplerandomreminders.data.local.dao.ActionItemDao
import com.happypuppy.simplerandomreminders.data.local.dao.QuoteDao
import com.happypuppy.simplerandomreminders.data.local.dao.ReminderDao
import com.happypuppy.simplerandomreminders.data.local.entity.ActionItemEntity
import com.happypuppy.simplerandomreminders.data.local.entity.QuoteEntity
import com.happypuppy.simplerandomreminders.data.local.entity.ReminderEntity

@Database(
    entities = [ReminderEntity::class, ActionItemEntity::class, QuoteEntity::class],
    version = 3,
    exportSchema = true,
)
abstract class YappDatabase : RoomDatabase() {
    abstract fun reminderDao(): ReminderDao
    abstract fun actionItemDao(): ActionItemDao
    abstract fun quoteDao(): QuoteDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE reminders ADD COLUMN quoteCategory TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE reminders ADD COLUMN iconEmoji TEXT DEFAULT NULL")
            }
        }
    }
}
