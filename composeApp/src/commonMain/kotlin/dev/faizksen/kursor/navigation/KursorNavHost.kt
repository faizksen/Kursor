package dev.faizksen.kursor.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import dev.faizksen.kursor.alerts.navigation.alertsScreen
import dev.faizksen.kursor.converter.navigation.converterScreen
import dev.faizksen.kursor.pairdetail.navigation.navigateToPairDetail
import dev.faizksen.kursor.pairdetail.navigation.pairDetailScreen
import dev.faizksen.kursor.settings.navigation.navigateToRunDetail
import dev.faizksen.kursor.settings.navigation.navigateToSyncStatus
import dev.faizksen.kursor.settings.navigation.runDetailScreen
import dev.faizksen.kursor.settings.navigation.settingsScreen
import dev.faizksen.kursor.settings.navigation.syncStatusScreen
import dev.faizksen.kursor.ui.KursorAppState
import dev.faizksen.kursor.watchlist.navigation.WatchlistRoute
import dev.faizksen.kursor.watchlist.navigation.addPairScreen
import dev.faizksen.kursor.watchlist.navigation.changeProviderScreen
import dev.faizksen.kursor.watchlist.navigation.navigateToAddPair
import dev.faizksen.kursor.watchlist.navigation.navigateToChangeProvider
import dev.faizksen.kursor.watchlist.navigation.watchlistScreen

@Composable
fun KursorNavHost(
    appState: KursorAppState,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = appState.navController,
        startDestination = WatchlistRoute,
        modifier = modifier,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None },
    ) {
        watchlistScreen(
            onPairClick = appState.navController::navigateToPairDetail,
            onAddPairClick = appState.navController::navigateToAddPair,
            onSyncStatusClick = appState.navController::navigateToSyncStatus,
            onRunClick = appState.navController::navigateToRunDetail,
        )
        pairDetailScreen(
            onBackClick = appState.navController::popBackStack,
            onChangeProviderClick = appState.navController::navigateToChangeProvider,
            onDeleted = { appState.navController.popBackStack() },
        )
        addPairScreen(onClose = { appState.navController.popBackStack() })
        changeProviderScreen(onClose = { appState.navController.popBackStack() })
        syncStatusScreen(
            onBackClick = appState.navController::popBackStack,
            onRunClick = appState.navController::navigateToRunDetail,
        )
        runDetailScreen(onBackClick = appState.navController::popBackStack)
        converterScreen()
        alertsScreen()
        settingsScreen()
    }
}
