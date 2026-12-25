package com.happypuppy.simplerandomreminders.widget

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ReminderWidgetTest {

    private fun reminderWidgetFile(): File =
        listOf(
            File("src/main/java/com/happypuppy/simplerandomreminders/widget/ReminderWidget.kt"),
            File("app/src/main/java/com/happypuppy/simplerandomreminders/widget/ReminderWidget.kt"),
        ).firstOrNull { it.isFile }
            ?: error("Could not locate ReminderWidget.kt from ${File(".").absolutePath}")

    @Test
    fun `ReminderWidget applies appWidgetBackground, background, clickable, and padding in order`() {
        val source = reminderWidgetFile().readText()
        val modifierBlock = source.substringAfter("GlanceModifier")

        val appWidgetBackgroundIndex = modifierBlock.indexOf(".appWidgetBackground()")
        val backgroundIndex = modifierBlock.indexOf(".background(")
        val clickableIndex = modifierBlock.indexOf(".clickable(")
        val paddingIndex = modifierBlock.indexOf(".padding(")

        assertTrue("ReminderWidget must invoke .appWidgetBackground()", appWidgetBackgroundIndex >= 0)
        assertTrue("ReminderWidget must invoke .background(...)", backgroundIndex >= 0)
        assertTrue("ReminderWidget must invoke .clickable(...)", clickableIndex >= 0)
        assertTrue("ReminderWidget must invoke .padding(...)", paddingIndex >= 0)

        assertTrue(
            "Expected .appWidgetBackground() before .background(...)",
            appWidgetBackgroundIndex < backgroundIndex,
        )
        assertTrue(
            "Expected .background(...) before .clickable(...)",
            backgroundIndex < clickableIndex,
        )
        assertTrue(
            "Expected .clickable(...) before .padding(...)",
            clickableIndex < paddingIndex,
        )
    }
}
