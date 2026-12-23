package dev.faizksen.kursor.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.window.core.layout.WindowSizeClass
import dev.faizksen.kursor.designsystem.KursorTheme
import dev.faizksen.kursor.domain.ObserveSettingsUseCase
import dev.faizksen.kursor.model.AppSettings
import dev.faizksen.kursor.model.ThemeChoice
import dev.faizksen.kursor.navigation.KursorNavHost
import dev.faizksen.kursor.navigation.TopLevelDestination
import dev.faizksen.kursor.pairdetail.navigation.navigateToPairDetail
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun KursorApp(
    appState: KursorAppState = rememberKursorAppState(),
    windowAdaptiveInfo: WindowAdaptiveInfo = currentWindowAdaptiveInfoV2(),
    openPairId: Long? = null,
    onPairOpened: () -> Unit = { },
    observeSettings: ObserveSettingsUseCase = koinInject(),
) {
    val settings by observeSettings().collectAsState(AppSettings.Default)

    KursorTheme(darkTheme = settings.theme.isDark()) {
        KursorContent(
            appState = appState,
            windowAdaptiveInfo = windowAdaptiveInfo,
            openPairId = openPairId,
            onPairOpened = onPairOpened,
        )
    }
}

@Composable
private fun ThemeChoice.isDark(): Boolean = when (this) {
    ThemeChoice.SYSTEM -> isSystemInDarkTheme()
    ThemeChoice.LIGHT -> false
    ThemeChoice.DARK -> true
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
private fun KursorContent(
    appState: KursorAppState,
    windowAdaptiveInfo: WindowAdaptiveInfo,
    openPairId: Long?,
    onPairOpened: () -> Unit,
) {
    LaunchedEffect(openPairId) {
        val pairId = openPairId ?: return@LaunchedEffect

        appState.navController.navigateToPairDetail(pairId)
        onPairOpened()
    }

    val currentDestination = appState.currentTopLevelDestination
    val showsNavigation = appState.showsNavigation
    NavigationSuiteScaffold(
        navigationSuiteItems = {
            TopLevelDestination.entries.forEach { destination ->
                item(
                    icon = { Icon(imageVector = destination.icon, contentDescription = null) },
                    label = { Text(stringResource(destination.labelRes)) },
                    selected = destination == currentDestination,
                    onClick = { appState.navigateToTopLevelDestination(destination) }
                )
            }
        },
        layoutType = if (!showsNavigation) {
            NavigationSuiteType.None
        } else {
            navigationTypeFor(windowAdaptiveInfo)
        }
    ) {
        KursorNavHost(appState = appState)
    }
}

private fun navigationTypeFor(adaptiveInfo: WindowAdaptiveInfo): NavigationSuiteType =
    if (adaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)) {
        NavigationSuiteType.WideNavigationRailCollapsed
    } else {
        NavigationSuiteType.ShortNavigationBarCompact
    }
