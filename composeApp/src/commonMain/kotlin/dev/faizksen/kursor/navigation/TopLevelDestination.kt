package dev.faizksen.kursor.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.ui.graphics.vector.ImageVector
import dev.faizksen.kursor.alerts.navigation.AlertsRoute
import dev.faizksen.kursor.converter.navigation.ConverterRoute
import dev.faizksen.kursor.resources.Res
import dev.faizksen.kursor.resources.top_level_alerts
import dev.faizksen.kursor.resources.top_level_converter
import dev.faizksen.kursor.resources.top_level_more
import dev.faizksen.kursor.resources.top_level_rates
import dev.faizksen.kursor.settings.navigation.SettingsRoute
import dev.faizksen.kursor.watchlist.navigation.WatchlistRoute
import org.jetbrains.compose.resources.StringResource
import kotlin.reflect.KClass

enum class TopLevelDestination(
    val labelRes: StringResource,
    val icon: ImageVector,
    val route: KClass<*>,
) {
    RATES(
        labelRes = Res.string.top_level_rates,
        icon = Icons.AutoMirrored.Filled.List,
        route = WatchlistRoute::class,
    ),
    CONVERTER(
        labelRes = Res.string.top_level_converter,
        icon = Icons.Default.Refresh,
        route = ConverterRoute::class,
    ),
    ALERTS(
        labelRes = Res.string.top_level_alerts,
        icon = Icons.Default.Notifications,
        route = AlertsRoute::class,
    ),
    MORE(
        labelRes = Res.string.top_level_more,
        icon = Icons.Default.MoreVert,
        route = SettingsRoute::class,
    )
}
