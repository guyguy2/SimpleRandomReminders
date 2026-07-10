package com.happypuppy.simplerandomreminders.di

import com.happypuppy.simplerandomreminders.data.preferences.PreferencesDataSource
import com.happypuppy.simplerandomreminders.data.preferences.UserPreferencesDataStore
import com.happypuppy.simplerandomreminders.data.quotes.BundledQuotesLoader
import com.happypuppy.simplerandomreminders.data.quotes.RawResourceBundledQuotesLoader
import com.happypuppy.simplerandomreminders.data.repository.QuoteRepository
import com.happypuppy.simplerandomreminders.data.repository.QuoteRepositoryImpl
import com.happypuppy.simplerandomreminders.data.repository.ReminderRepository
import com.happypuppy.simplerandomreminders.data.repository.ReminderRepositoryImpl
import com.happypuppy.simplerandomreminders.domain.scheduler.ReminderScheduler
import com.happypuppy.simplerandomreminders.domain.scheduler.ReminderSchedulerImpl
import com.happypuppy.simplerandomreminders.notification.NotificationPreviewer
import com.happypuppy.simplerandomreminders.notification.ReminderNotificationManager
import com.happypuppy.simplerandomreminders.util.DefaultReminderBackupExporter
import com.happypuppy.simplerandomreminders.util.ReminderBackupExporter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindReminderRepository(impl: ReminderRepositoryImpl): ReminderRepository

    @Binds
    @Singleton
    abstract fun bindQuoteRepository(impl: QuoteRepositoryImpl): QuoteRepository

    @Binds
    @Singleton
    abstract fun bindReminderScheduler(impl: ReminderSchedulerImpl): ReminderScheduler

    @Binds
    @Singleton
    abstract fun bindPreferencesDataSource(
        impl: UserPreferencesDataStore,
    ): PreferencesDataSource

    @Binds
    @Singleton
    abstract fun bindNotificationPreviewer(
        impl: ReminderNotificationManager,
    ): NotificationPreviewer

    @Binds
    @Singleton
    abstract fun bindReminderBackupExporter(
        impl: DefaultReminderBackupExporter,
    ): ReminderBackupExporter

    @Binds
    @Singleton
    abstract fun bindBundledQuotesLoader(
        impl: RawResourceBundledQuotesLoader,
    ): BundledQuotesLoader
}
