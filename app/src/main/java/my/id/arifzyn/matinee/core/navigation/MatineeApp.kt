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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import my.id.arifzyn.matinee.core.theme.MatineeTheme
import my.id.arifzyn.matinee.library.FOLDER_ROUTE
import my.id.arifzyn.matinee.library.FolderRoute
import my.id.arifzyn.matinee.library.LibraryRoute
import my.id.arifzyn.matinee.library.folderRoute
import my.id.arifzyn.matinee.online.OnlineRoute
import my.id.arifzyn.matinee.settings.SettingsRoute

private const val FADE_MILLIS = 200

@Composable
fun MatineeApp(
    sharedLink: String? = null,
    onSharedLinkTaken: () -> Unit = {},
    navController: NavHostController = rememberNavController(),
) {
    val currentEntry by navController.currentBackStackEntryAsState()
    val route = currentEntry?.destination?.route
    // Everything that is not a tab itself opens from Video.
    val selected = TopLevelDestination.entries.firstOrNull { it.route == route }
        ?: TopLevelDestination.Video

    Scaffold(
        containerColor = MatineeTheme.colors.background,
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
        ),
        bottomBar = {
            MatineeBottomBar(selected = selected, onSelect = { tab ->
                if (tab == selected) {
                    navController.popBackStack(tab.route, inclusive = false)
                } else {
                    navController.navigateToTopLevel(tab)
                }
            })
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
            composable(TopLevelDestination.Video.route) {
                LibraryRoute(
                    onOpenFolder = { id -> navController.navigate(folderRoute(id)) { launchSingleTop = true } },
                )
            }
            composable(FOLDER_ROUTE) { FolderRoute(onBack = navController::popBackStack) }
            composable(TopLevelDestination.Online.route) { OnlineRoute(sharedLink, onSharedLinkTaken) }
            composable(TopLevelDestination.Settings.route) { SettingsRoute() }
        }
    }

    // The Online screen takes the link once it is open.
    LaunchedEffect(sharedLink) {
        if (sharedLink != null) navController.navigateToTopLevel(TopLevelDestination.Online)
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
