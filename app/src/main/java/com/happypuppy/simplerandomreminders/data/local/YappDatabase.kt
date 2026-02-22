package com.happypuppy.simplerandomreminders.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.happypuppy.simplerandomreminders.data.local.dao.ActionItemDao
import com.happypuppy.simplerandomreminders.data.local.dao.QuoteDao
import com.happypuppy.simplerandomreminders.data.local.dao.ReminderDao
import com.happypuppy.simplerandomreminders.data.local.entity.ActionItemEntity
import com.happypuppy.simplerandomreminders.data.local.entity.QuoteEntity
import com.happypuppy.simplerandomreminders.data.local.entity.ReminderEntity

@Database(
    entities = [ReminderEntity::class, ActionItemEntity::class, QuoteEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class YappDatabase : RoomDatabase() {
    abstract fun reminderDao(): ReminderDao
    abstract fun actionItemDao(): ActionItemDao
    abstract fun quoteDao(): QuoteDao
}
