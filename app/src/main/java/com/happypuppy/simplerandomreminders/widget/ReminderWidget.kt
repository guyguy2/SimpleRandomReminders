package com.happypuppy.simplerandomreminders.widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.compose.ui.graphics.Color
import androidx.glance.unit.ColorProvider
import androidx.room.Room
import com.happypuppy.simplerandomreminders.MainActivity
import com.happypuppy.simplerandomreminders.data.local.YappDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ReminderWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val reminderText = withContext(Dispatchers.IO) {
            try {
                val db = Room.databaseBuilder(
                    context,
                    YappDatabase::class.java,
                    "yapp_database",
                ).build()
                val activeReminders = db.reminderDao().getActiveWithActions()
                db.close()
                activeReminders.randomOrNull()?.reminder?.message ?: "No active reminders"
            } catch (_: Exception) {
                "Tap to open"
            }
        }

        provideContent {
            GlanceTheme {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .padding(12.dp)
                        .background(GlanceTheme.colors.widgetBackground)
                        .clickable(actionStartActivity<MainActivity>()),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Reminder",
                        style = TextStyle(
                            fontWeight = FontWeight.Bold,
                            color = ColorProvider(Color(0xFF35B5B5)),
                        ),
                    )
                    Text(
                        text = reminderText,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                        ),
                        maxLines = 3,
                    )
                }
            }
        }
    }
}
