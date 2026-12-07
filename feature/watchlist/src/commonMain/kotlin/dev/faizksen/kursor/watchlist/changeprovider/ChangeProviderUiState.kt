package dev.faizksen.kursor.watchlist.changeprovider

import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.Provider
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.ProviderMerit
import dev.faizksen.kursor.ui.UiAction
import dev.faizksen.kursor.ui.UiEffect
import dev.faizksen.kursor.ui.UiState

sealed interface ChangeProviderUiState: UiState {
    data object Loading: ChangeProviderUiState

    data object Gone: ChangeProviderUiState

    data class Picking(
        val pair: CurrencyPair,
        val current: ProviderKey?,
        val currentIsOffered: Boolean,
        val selected: ProviderKey?,
        val providers: List<Provider>,
        val everyProviderCount: Int,
        val showingEveryProvider: Boolean,
        val query: String,
        val recommended: ProviderKey?,
        val merits: Map<ProviderKey, ProviderMerit>,
    ): ChangeProviderUiState
}

sealed interface ChangeProviderUiAction: UiAction {
    data class ProviderPicked(val key: ProviderKey): ChangeProviderUiAction
    data class QueryChanged(val query: String): ChangeProviderUiAction
    data object ShowEveryProviderClicked: ChangeProviderUiAction
    data object ConfirmClicked: ChangeProviderUiAction
}

sealed interface ChangeProviderUiEffect: UiEffect {
    data object Changed: ChangeProviderUiEffect
}
