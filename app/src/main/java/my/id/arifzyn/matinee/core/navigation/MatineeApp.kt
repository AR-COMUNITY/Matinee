package my.id.arifzyn.matinee.core.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import my.id.arifzyn.matinee.core.theme.MatineeTheme
import my.id.arifzyn.matinee.library.LibraryScreen
import my.id.arifzyn.matinee.online.OnlineScreen
import my.id.arifzyn.matinee.settings.SettingsRoute

private const val FADE_MILLIS = 200

@Composable
fun MatineeApp(navController: NavHostController = rememberNavController()) {
    val currentEntry by navController.currentBackStackEntryAsState()
    val selected = TopLevelDestination.entries
        .firstOrNull { it.route == currentEntry?.destination?.route }
        ?: TopLevelDestination.Video

    Scaffold(
        containerColor = MatineeTheme.colors.background,
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
        ),
        bottomBar = {
            MatineeBottomBar(selected = selected, onSelect = navController::navigateToTopLevel)
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.Video.route,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            enterTransition = { fadeIn(tween(FADE_MILLIS)) },
            exitTransition = { fadeOut(tween(FADE_MILLIS)) },
        ) {
            composable(TopLevelDestination.Video.route) { LibraryScreen() }
            composable(TopLevelDestination.Online.route) { OnlineScreen() }
            composable(TopLevelDestination.Settings.route) { SettingsRoute() }
        }
    }
}

/** Keeps one entry per tab, saves the state of the tab being left, and makes back return to Video. */
private fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(TopLevelDestination.Video.route) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
