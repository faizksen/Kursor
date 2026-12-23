package dev.faizksen.kursor.alerts.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import dev.faizksen.kursor.alerts.AlertsScreen
import kotlinx.serialization.Serializable

@Serializable
data object AlertsRoute

fun NavGraphBuilder.alertsScreen() {
    composable<AlertsRoute> { AlertsScreen() }
}
