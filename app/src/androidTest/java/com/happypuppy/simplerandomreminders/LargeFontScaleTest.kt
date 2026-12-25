package com.happypuppy.simplerandomreminders

import androidx.activity.ComponentActivity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.happypuppy.simplerandomreminders.domain.model.DarkModePreference
import com.happypuppy.simplerandomreminders.domain.model.ReminderPresets
import com.happypuppy.simplerandomreminders.ui.components.YappTopBar
import com.happypuppy.simplerandomreminders.ui.screen.home.components.PresetRowCard
import com.happypuppy.simplerandomreminders.ui.screen.quotes.QuotesTab
import com.happypuppy.simplerandomreminders.ui.screen.quotes.QuotesTabSelector
import com.happypuppy.simplerandomreminders.ui.screen.settings.AboutScreen
import com.happypuppy.simplerandomreminders.ui.theme.SimpleRandomRemindersTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LargeFontScaleTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUp() {
        composeRule.enableAccessibilityChecks()
    }

    private fun setScaledContent(
        fontScale: Float = 2.0f,
        content: @Composable () -> Unit,
    ) {
        composeRule.setContent {
            val current = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = current.density, fontScale = fontScale),
            ) {
                SimpleRandomRemindersTheme(
                    darkModePreference = DarkModePreference.LIGHT,
                    dynamicColor = false,
                ) {
                    content()
                }
            }
        }
    }

    private fun checkAllWindows() {
        composeRule.waitForIdle()
        composeRule.onAllNodes(isRoot()).tryPerformAccessibilityChecks()
    }

    @Test
    fun yappTopBar_at2xFontScale_stacksTitleBelowActionIcons() {
        setScaledContent(fontScale = 2.0f) {
            YappTopBar(
                title = stringResource(R.string.home_title),
                actions = {
                    IconButton(onClick = {}) {
                        Icon(Icons.Default.Search, contentDescription = stringResource(R.string.cd_search))
                    }
                    IconButton(onClick = {}) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = stringResource(R.string.cd_presets))
                    }
                    IconButton(onClick = {}) {
                        Icon(Icons.Default.FormatQuote, contentDescription = stringResource(R.string.cd_quotes))
                    }
                    IconButton(onClick = {}) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.cd_settings))
                    }
                },
            )
        }

        val homeTitle = composeRule.activity.getString(R.string.home_title)
        val settingsCd = composeRule.activity.getString(R.string.cd_settings)

        val titleBounds = composeRule.onNodeWithText(homeTitle).assertIsDisplayed().getUnclippedBoundsInRoot()
        val settingsBounds = composeRule.onNodeWithContentDescription(settingsCd).assertIsDisplayed().getUnclippedBoundsInRoot()

        assertTrue(
            "Expected top bar title (${titleBounds.top}) to stack below actions (${settingsBounds.bottom}) at 2.0x",
            titleBounds.top >= settingsBounds.bottom - 2.dp,
        )
        checkAllWindows()
    }

    @Test
    fun quotesTabSelector_at2xFontScale_stacksTabsAndSwitchesSelection() {
        var activeTab by mutableStateOf(QuotesTab.LIBRARY)

        setScaledContent(fontScale = 2.0f) {
            QuotesTabSelector(
                activeTab = activeTab,
                onTabSelected = { activeTab = it },
            )
        }

        val libraryLabel = composeRule.activity.getString(R.string.quotes_tab_library)
        val storeLabel = composeRule.activity.getString(R.string.quotes_tab_store)

        val libraryBounds = composeRule.onNodeWithText(libraryLabel).assertIsDisplayed().getUnclippedBoundsInRoot()
        val storeBounds = composeRule.onNodeWithText(storeLabel).assertIsDisplayed().getUnclippedBoundsInRoot()

        assertTrue(
            "Expected stacked quote tabs at 2.0x (store.top=${storeBounds.top}, library.bottom=${libraryBounds.bottom})",
            storeBounds.top >= libraryBounds.bottom,
        )

        composeRule.onNodeWithText(storeLabel).performClick()
        composeRule.waitForIdle()
        assertEquals(QuotesTab.BUILT_IN_PACKS, activeTab)
        checkAllWindows()
    }

    @Test
    fun presetRowCard_at2xFontScale_stacksAddButtonBelowSubtitle() {
        val firstPreset = ReminderPresets.all.first()
        setScaledContent(fontScale = 2.0f) {
            PresetRowCard(
                preset = firstPreset,
                onAdd = {},
                onCustomize = {},
            )
        }

        val addPresetCd = composeRule.activity.getString(R.string.cd_add_preset, firstPreset.title)

        val subtitleBounds = composeRule
            .onNodeWithText(firstPreset.subtitle, useUnmergedTree = true)
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val addNode = composeRule
            .onNodeWithContentDescription(addPresetCd)
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        val addBounds = addNode.getUnclippedBoundsInRoot()

        assertTrue(
            "Expected preset Add button (${addBounds.top}) below subtitle (${subtitleBounds.bottom}) at 2.0x",
            addBounds.top >= subtitleBounds.bottom,
        )
        checkAllWindows()
    }

    @Test
    fun aboutLicensesDialog_at2xFontScale_isScrollableAndAccessible() {
        setScaledContent(fontScale = 2.0f) {
            AboutScreen(onNavigateBack = {})
        }

        val licensesTitle = composeRule.activity.getString(R.string.about_licenses_title)
        composeRule.onNodeWithText(licensesTitle).performScrollTo().performClick()

        composeRule.onNode(hasScrollAction() and hasAnyAncestor(isDialog())).assertExists()

        val closeLabel = composeRule.activity.getString(R.string.about_licenses_close)
        composeRule.onAllNodesWithText(closeLabel).onFirst().assertIsDisplayed()
        checkAllWindows()
    }
}
