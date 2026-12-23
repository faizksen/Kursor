package dev.faizksen.kursor.converter.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import dev.faizksen.kursor.converter.ConverterScreen
import kotlinx.serialization.Serializable

@Serializable
data object ConverterRoute

fun NavGraphBuilder.converterScreen(onPairClick: (Long) -> Unit) {
    composable<ConverterRoute> {
        ConverterScreen(onPairClick = onPairClick)
    }
}
