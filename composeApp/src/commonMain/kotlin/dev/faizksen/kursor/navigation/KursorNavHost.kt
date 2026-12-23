package dev.faizksen.kursor.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import dev.faizksen.kursor.resources.Res
import dev.faizksen.kursor.resources.top_level_alerts
import dev.faizksen.kursor.resources.top_level_converter
import dev.faizksen.kursor.resources.top_level_more
import dev.faizksen.kursor.alerts.navigation.AlertsRoute
import dev.faizksen.kursor.converter.navigation.ConverterRoute
import dev.faizksen.kursor.settings.navigation.SettingsRoute
import dev.faizksen.kursor.settings.navigation.navigateToRunDetail
import dev.faizksen.kursor.settings.navigation.navigateToSyncStatus
import dev.faizksen.kursor.settings.navigation.runDetailScreen
import dev.faizksen.kursor.settings.navigation.syncStatusScreen
import dev.faizksen.kursor.ui.KursorAppState
import dev.faizksen.kursor.watchlist.navigation.WatchlistRoute
import dev.faizksen.kursor.watchlist.navigation.addPairScreen
import dev.faizksen.kursor.watchlist.navigation.changeProviderScreen
import dev.faizksen.kursor.watchlist.navigation.navigateToChangeProvider
import dev.faizksen.kursor.watchlist.navigation.navigateToAddPair
import dev.faizksen.kursor.pairdetail.navigation.navigateToPairDetail
import dev.faizksen.kursor.pairdetail.navigation.pairDetailScreen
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
        enterTransition = { fadeIn(tween(ScreenFadeMillis)) },
        exitTransition = { fadeOut(tween(ScreenFadeMillis)) },
        popEnterTransition = { fadeIn(tween(ScreenFadeMillis)) },
        popExitTransition = { fadeOut(tween(ScreenFadeMillis)) },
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
        composable<ConverterRoute> { PlaceholderScreen(stringResource(Res.string.top_level_converter)) }
        composable<AlertsRoute> { PlaceholderScreen(stringResource(Res.string.top_level_alerts)) }
        composable<SettingsRoute> { PlaceholderScreen(stringResource(Res.string.top_level_more)) }
    }
}

private const val ScreenFadeMillis = 100

@Composable
private fun PlaceholderScreen(name: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = name)
    }
}