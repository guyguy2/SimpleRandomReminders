package com.happypuppy.simplerandomreminders

import android.Manifest
import android.os.Build
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.happypuppy.simplerandomreminders.domain.model.ReminderPresets
import org.junit.Assert.assertTrue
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

    private fun ensureQuotePackInstalled() {
        val usePackLabel = composeRule.activity.getString(R.string.quotes_use_pack_as_reminder)
        val browseBuiltInLabel = composeRule.activity.getString(R.string.quotes_browse_built_in)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(usePackLabel).fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText(browseBuiltInLabel).fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithText(usePackLabel).fetchSemanticsNodes().isEmpty()) {
            composeRule.onNodeWithText(browseBuiltInLabel).performClick()
            val installPackLabel = composeRule.activity.getString(R.string.quotes_install_pack)
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText(installPackLabel).fetchSemanticsNodes().isNotEmpty()
            }
            checkAllWindows()
            composeRule.onAllNodesWithText(installPackLabel).onFirst().performClick()
            val installedBadge = composeRule.activity.getString(R.string.quotes_badge_installed)
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText(installedBadge).fetchSemanticsNodes().isNotEmpty()
            }
            val installedToastPrefix =
                composeRule.activity.getString(R.string.quotes_toast_pack_installed, "")
            composeRule.waitUntil(timeoutMillis = 8_000) {
                composeRule.onAllNodesWithText(installedToastPrefix, substring = true)
                    .fetchSemanticsNodes()
                    .isEmpty()
            }
            val libraryTabLabel = composeRule.activity.getString(R.string.quotes_tab_library)
            composeRule.onNodeWithText(libraryTabLabel).performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText(usePackLabel).fetchSemanticsNodes().isNotEmpty()
            }
        }
    }

    @Test
    fun quotesScreen_passesAccessibilityChecks() {
        val quotesLabel = composeRule.activity.getString(R.string.cd_quotes)
        composeRule.onNodeWithContentDescription(quotesLabel).performClick()
        val quotesTitle = composeRule.activity.getString(R.string.quotes_title)
        composeRule.onNodeWithText(quotesTitle).assertExists()
        checkAllWindows()
        ensureQuotePackInstalled()
        val usePackLabel = composeRule.activity.getString(R.string.quotes_use_pack_as_reminder)
        composeRule.onNodeWithText(usePackLabel).assertExists()
        checkAllWindows()
    }

    @Test
    fun quotesScreen_usePackOpensRotatingEditor_passesAccessibilityChecks() {
        val quotesLabel = composeRule.activity.getString(R.string.cd_quotes)
        composeRule.onNodeWithContentDescription(quotesLabel).performClick()
        ensureQuotePackInstalled()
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
        val dynamicColorTitle = composeRule.activity.getString(R.string.settings_dynamic_color_title)
        val dynamicColorRow = composeRule.onNode(hasText(dynamicColorTitle) and isToggleable())
        dynamicColorRow.assertExists()
        dynamicColorRow.performScrollTo().performClick()
        composeRule.waitForIdle()
        dynamicColorRow.performClick()
        checkAllWindows()
    }

    @Test
    fun createEditPoolDialog_emojiChipsHaveLocalizedLabels_passesAccessibilityChecks() {
        val quotesLabel = composeRule.activity.getString(R.string.cd_quotes)
        composeRule.onNodeWithContentDescription(quotesLabel).performClick()
        val newPoolLabel = composeRule.activity.getString(R.string.cd_quotes_new_pool)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithContentDescription(newPoolLabel).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription(newPoolLabel).performClick()
        val dialogTitle = composeRule.activity.getString(R.string.quotes_dialog_create_pool_title)
        composeRule.onNodeWithText(dialogTitle).assertExists()
        val sparklesLabel = composeRule.activity.getString(R.string.emoji_label_inspiration)
        val speechBalloonLabel = composeRule.activity.getString(R.string.emoji_label_speech_balloon)
        composeRule.onNodeWithContentDescription(sparklesLabel)
            .assertExists()
            .assertHasClickAction()
        composeRule.onNodeWithContentDescription(speechBalloonLabel)
            .assertExists()
            .assertHasClickAction()
            .performClick()
        checkAllWindows()
    }

    @Test
    fun homeReminderCard_exposesDeleteCustomAction_andEditorShowsDeleteButton() {
        val preset = ReminderPresets.findById("posture_stretch")!!
        val presetsLabel = composeRule.activity.getString(R.string.cd_presets)
        composeRule.onNodeWithContentDescription(presetsLabel).performClick()
        val habitsCategoryLabel = composeRule.activity.getString(R.string.presets_category_habits)
        composeRule.onNodeWithText(habitsCategoryLabel).performClick()
        val addPresetCd = composeRule.activity.getString(R.string.cd_add_preset, preset.title)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithContentDescription(addPresetCd).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription(addPresetCd).performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(preset.message).fetchSemanticsNodes().isNotEmpty()
        }

        val deleteActionLabel = composeRule.activity.getString(R.string.action_delete)
        val reminderNode = composeRule.onAllNodesWithText(preset.message).onFirst().fetchSemanticsNode()
        val customActions = reminderNode.config.getOrNull(SemanticsActions.CustomActions).orEmpty()
        assertTrue(
            "Expected custom accessibility action '$deleteActionLabel' on reminder card",
            customActions.any { it.label == deleteActionLabel },
        )

        composeRule.onAllNodesWithText(preset.message).onFirst().performClick()
        val editTitle = composeRule.activity.getString(R.string.editor_title_edit)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(editTitle).fetchSemanticsNodes().isNotEmpty()
        }
        val deleteReminderCd = composeRule.activity.getString(R.string.cd_delete_reminder)
        composeRule.onNodeWithContentDescription(deleteReminderCd).assertExists()
        checkAllWindows()

        composeRule.onNodeWithContentDescription(deleteReminderCd).performClick()
        val deleteDialogTitle = composeRule.activity.getString(R.string.editor_delete_dialog_title)
        composeRule.onNodeWithText(deleteDialogTitle).assertExists()
        checkAllWindows()
        composeRule.onNodeWithText(deleteActionLabel).performClick()

        val homeTitle = composeRule.activity.getString(R.string.home_title)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(homeTitle).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun aboutScreen_passesAccessibilityChecks() {
        val settingsLabel = composeRule.activity.getString(R.string.cd_settings)
        composeRule.onNodeWithContentDescription(settingsLabel).performClick()
        val aboutRow = composeRule.activity.getString(R.string.settings_about_row_title)
        composeRule.onNodeWithText(aboutRow).performScrollTo().performClick()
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
