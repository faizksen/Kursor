package dev.faizksen.kursor.watchlist.pairdetail

import dev.faizksen.kursor.model.HistoryPeriod
import dev.faizksen.kursor.model.PairHistory
import dev.faizksen.kursor.model.Provider
import dev.faizksen.kursor.model.WatchedPairWithRate
import dev.faizksen.kursor.ui.UiAction
import dev.faizksen.kursor.ui.UiEffect
import dev.faizksen.kursor.ui.UiState

sealed interface PairDetailUiState: UiState {
    data object Loading: PairDetailUiState

    data object Gone: PairDetailUiState

    data class Watching(
        val watched: WatchedPairWithRate,
        val provider: Provider?,
        val period: HistoryPeriod,
        val history: PairHistory?,
    ): PairDetailUiState
}

sealed interface PairDetailUiAction: UiAction {
    data object FlipClicked: PairDetailUiAction
    data class PeriodPicked(val period: HistoryPeriod): PairDetailUiAction
    data object DeleteClicked: PairDetailUiAction
}

sealed interface PairDetailUiEffect: UiEffect {
    data object Deleted: PairDetailUiEffect
}
