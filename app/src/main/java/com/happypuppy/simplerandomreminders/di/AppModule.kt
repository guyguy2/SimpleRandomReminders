package com.happypuppy.simplerandomreminders.di

import android.content.Context
import androidx.room.Room
import com.happypuppy.simplerandomreminders.data.local.YappDatabase
import com.happypuppy.simplerandomreminders.data.local.dao.ActionItemDao
import com.happypuppy.simplerandomreminders.data.local.dao.QuoteDao
import com.happypuppy.simplerandomreminders.data.local.dao.ReminderDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): YappDatabase =
        Room.databaseBuilder(
            context,
            YappDatabase::class.java,
            "yapp_database",
        )
            .addMigrations(
                YappDatabase.MIGRATION_1_2,
                YappDatabase.MIGRATION_2_3,
            )
            .build()

    @Provides
    @Singleton
    fun provideReminderDao(db: YappDatabase): ReminderDao = db.reminderDao()

    @Provides
    @Singleton
    fun provideActionItemDao(db: YappDatabase): ActionItemDao = db.actionItemDao()

    @Provides
    @Singleton
    fun provideQuoteDao(db: YappDatabase): QuoteDao = db.quoteDao()
}
