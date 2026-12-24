package com.happypuppy.simplerandomreminders.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.happypuppy.simplerandomreminders.ui.screen.editor.ReminderEditorScreen
import com.happypuppy.simplerandomreminders.ui.screen.home.HomeScreen
import com.happypuppy.simplerandomreminders.ui.screen.quotes.QuotesScreen
import com.happypuppy.simplerandomreminders.ui.screen.settings.AboutScreen
import com.happypuppy.simplerandomreminders.ui.screen.settings.SettingsScreen

@Composable
fun YappNavGraph(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = YappRoute.Home,
        modifier = modifier,
    ) {
        composable<YappRoute.Home> {
            HomeScreen(
                onCreateReminder = { navController.navigate(YappRoute.Editor()) },
                onEditReminder = { id -> navController.navigate(YappRoute.Editor(reminderId = id)) },
                onCustomizePreset = { presetId -> navController.navigate(YappRoute.Editor(presetId = presetId)) },
                onNavigateToSettings = { navController.navigate(YappRoute.Settings) },
                onNavigateToQuotes = { navController.navigate(YappRoute.Quotes) },
            )
        }
        composable<YappRoute.Editor> { backStackEntry ->
            val route = backStackEntry.toRoute<YappRoute.Editor>()
            ReminderEditorScreen(
                reminderId = route.reminderId,
                initialMessage = route.initialMessage,
                presetId = route.presetId,
                initialQuoteCategory = route.initialQuoteCategory,
                initialEmoji = route.initialEmoji,
                onManageQuotePools = { navController.navigate(YappRoute.Quotes) },
                onNavigateBack = { navController.popBackStack() },
            )
        }
        composable<YappRoute.Settings> {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToQuotes = { navController.navigate(YappRoute.Quotes) },
                onNavigateToAbout = { navController.navigate(YappRoute.About) },
            )
        }
        composable<YappRoute.About> {
            AboutScreen(
                onNavigateBack = { navController.popBackStack() },
            )
        }
        composable<YappRoute.Quotes> {
            QuotesScreen(
                onNavigateBack = { navController.popBackStack() },
                onAddAsReminder = { quoteText ->
                    navController.popBackStack()
                    navController.navigate(YappRoute.Editor(initialMessage = quoteText))
                },
                onUsePackAsRotatingReminder = { categoryId, packTitle, packEmoji ->
                    navController.popBackStack()
                    navController.navigate(
                        YappRoute.Editor(
                            initialMessage = packTitle,
                            initialQuoteCategory = categoryId,
                            initialEmoji = packEmoji,
                        ),
                    )
                },
            )
        }
    }
}
