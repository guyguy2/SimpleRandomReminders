package com.happypuppy.simplerandomreminders.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.happypuppy.simplerandomreminders.data.local.dao.ActionItemDao
import com.happypuppy.simplerandomreminders.data.local.dao.QuoteDao
import com.happypuppy.simplerandomreminders.data.local.dao.QuotePoolDao
import com.happypuppy.simplerandomreminders.data.local.dao.QuoteShuffleDao
import com.happypuppy.simplerandomreminders.data.local.dao.ReminderDao
import com.happypuppy.simplerandomreminders.data.local.entity.ActionItemEntity
import com.happypuppy.simplerandomreminders.data.local.entity.QuoteEntity
import com.happypuppy.simplerandomreminders.data.local.entity.QuotePoolEntity
import com.happypuppy.simplerandomreminders.data.local.entity.QuoteShuffleStateEntity
import com.happypuppy.simplerandomreminders.data.local.entity.ReminderEntity

@Database(
    entities = [
        ReminderEntity::class,
        ActionItemEntity::class,
        QuoteEntity::class,
        QuotePoolEntity::class,
        QuoteShuffleStateEntity::class,
    ],
    version = 4,
    exportSchema = true,
)
abstract class YappDatabase : RoomDatabase() {
    abstract fun reminderDao(): ReminderDao
    abstract fun actionItemDao(): ActionItemDao
    abstract fun quoteDao(): QuoteDao
    abstract fun quotePoolDao(): QuotePoolDao
    abstract fun quoteShuffleDao(): QuoteShuffleDao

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

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `quote_pools` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `emoji` TEXT NOT NULL,
                        `isBuiltIn` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `quote_shuffle_state` (
                        `reminderId` INTEGER NOT NULL,
                        `poolCategory` TEXT NOT NULL,
                        `shownQuoteIds` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`reminderId`),
                        FOREIGN KEY(`reminderId`) REFERENCES `reminders`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
            }
        }
    }
}
