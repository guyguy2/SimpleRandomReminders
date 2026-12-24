package com.happypuppy.simplerandomreminders

import android.Manifest
import android.os.Build
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScreenAccessibilityTest {

    private val grantNotificationPermissionRule = object : ExternalResource() {
        override fun before() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val instrumentation = InstrumentationRegistry.getInstrumentation()
                instrumentation.uiAutomation.grantRuntimePermission(
                    instrumentation.targetContext.packageName,
                    Manifest.permission.POST_NOTIFICATIONS,
                )
            }
        }
    }

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(grantNotificationPermissionRule)
        .around(composeRule)

    @Before
    fun setUp() {
        composeRule.enableAccessibilityChecks()
    }

    private fun checkAllWindows() {
        composeRule.waitForIdle()
        composeRule.onAllNodes(isRoot()).tryPerformAccessibilityChecks()
    }

    @Test
    fun homeScreen_passesAccessibilityChecks() {
        val homeTitle = composeRule.activity.getString(R.string.home_title)
        composeRule.onNodeWithText(homeTitle).assertExists()
        checkAllWindows()
    }

    @Test
    fun editorScreen_passesAccessibilityChecks() {
        val addLabel = composeRule.activity.getString(R.string.cd_add_reminder)
        composeRule.onNodeWithContentDescription(addLabel).performClick()
        val editorTitle = composeRule.activity.getString(R.string.editor_title_new)
        composeRule.onNodeWithText(editorTitle).assertExists()
        val iconLabel = composeRule.activity.getString(R.string.editor_icon_label)
        composeRule.onNodeWithText(iconLabel).assertExists()
        val waterEmojiLabel = composeRule.activity.getString(R.string.emoji_label_water)
        composeRule.onNodeWithContentDescription(waterEmojiLabel).performClick()
        checkAllWindows()
    }

    @Test
    fun quotesScreen_passesAccessibilityChecks() {
        val quotesLabel = composeRule.activity.getString(R.string.cd_quotes)
        composeRule.onNodeWithContentDescription(quotesLabel).performClick()
        val quotesTitle = composeRule.activity.getString(R.string.quotes_title)
        composeRule.onNodeWithText(quotesTitle).assertExists()
        val usePackLabel = composeRule.activity.getString(R.string.quotes_use_pack_as_reminder)
        composeRule.onNodeWithText(usePackLabel).assertExists()
        checkAllWindows()
    }

    @Test
    fun quotesScreen_usePackOpensRotatingEditor_passesAccessibilityChecks() {
        val quotesLabel = composeRule.activity.getString(R.string.cd_quotes)
        composeRule.onNodeWithContentDescription(quotesLabel).performClick()
        val usePackLabel = composeRule.activity.getString(R.string.quotes_use_pack_as_reminder)
        composeRule.onNodeWithText(usePackLabel).performClick()
        val editorTitle = composeRule.activity.getString(R.string.editor_title_new)
        composeRule.onNodeWithText(editorTitle).assertExists()
        checkAllWindows()
    }

    @Test
    fun settingsScreen_passesAccessibilityChecks() {
        val settingsLabel = composeRule.activity.getString(R.string.cd_settings)
        composeRule.onNodeWithContentDescription(settingsLabel).performClick()
        val themeHeading = composeRule.activity.getString(R.string.settings_theme_title)
        composeRule.onNodeWithText(themeHeading).assertExists()
        checkAllWindows()
    }

    @Test
    fun aboutScreen_passesAccessibilityChecks() {
        val settingsLabel = composeRule.activity.getString(R.string.cd_settings)
        composeRule.onNodeWithContentDescription(settingsLabel).performClick()
        val aboutRow = composeRule.activity.getString(R.string.settings_about_row_title)
        composeRule.onNodeWithText(aboutRow).performClick()
        val privacyPolicy = composeRule.activity.getString(R.string.settings_privacy_policy)
        composeRule.onNodeWithText(privacyPolicy).assertExists()
        checkAllWindows()
    }

    @Test
    fun presetsSheet_passesAccessibilityChecks() {
        val presetsLabel = composeRule.activity.getString(R.string.cd_presets)
        composeRule.onNodeWithContentDescription(presetsLabel).performClick()
        val presetsTitle = composeRule.activity.getString(R.string.presets_title)
        composeRule.onNodeWithText(presetsTitle).assertExists()
        checkAllWindows()
    }
}
