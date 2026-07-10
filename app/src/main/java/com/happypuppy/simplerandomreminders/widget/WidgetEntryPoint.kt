package com.happypuppy.simplerandomreminders.widget

import com.happypuppy.simplerandomreminders.data.repository.ReminderRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Glance widgets are not Hilt-injectable entry points, so dependencies are resolved
 * via [dagger.hilt.android.EntryPointAccessors] against the application [SingletonComponent].
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun reminderRepository(): ReminderRepository
}
