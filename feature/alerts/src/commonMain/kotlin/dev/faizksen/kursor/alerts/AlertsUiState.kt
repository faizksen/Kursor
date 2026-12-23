package dev.faizksen.kursor.alerts

import dev.faizksen.kursor.model.AlertDirection
import dev.faizksen.kursor.model.AlertFire
import dev.faizksen.kursor.model.AlertRule
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.Rate
import dev.faizksen.kursor.ui.UiAction
import dev.faizksen.kursor.ui.UiState

data class WatchedChoice(
    val id: Long,
    val pair: CurrencyPair,
    val provider: ProviderKey?,
    val rate: Rate?,
)

data class AlertDraft(
    val ruleId: Long?,
    val watchedPairId: Long,
    val pair: CurrencyPair,
    val provider: ProviderKey?,
    val currentRate: Rate?,
    val direction: AlertDirection,
    val threshold: String,
    val pauseAfterFire: Boolean,
    val pickingPair: Boolean,
) {
    val savable: Boolean
        get() = Rate.parse(threshold.replace(',', '.'))?.units?.let { units -> units > 0 } == true
}

sealed interface AlertsUiState : UiState {
    data object Loading : AlertsUiState

    data object NothingWatched : AlertsUiState

    data class Listing(
        val rules: List<AlertRule>,
        val fires: List<AlertFire>,
        val choices: List<WatchedChoice>,
        val draft: AlertDraft?,
    ) : AlertsUiState
}

sealed interface AlertsUiAction : UiAction {
    data object NewRuleClicked : AlertsUiAction
    data class RuleClicked(val id: Long) : AlertsUiAction
    data class RuleToggled(val id: Long, val enabled: Boolean) : AlertsUiAction
    data object DeleteClicked : AlertsUiAction
    data object SheetDismissed : AlertsUiAction
    data object PairRowClicked : AlertsUiAction
    data class PairPicked(val watchedPairId: Long) : AlertsUiAction
    data class DirectionPicked(val direction: AlertDirection) : AlertsUiAction
    data class ThresholdTyped(val text: String) : AlertsUiAction
    data class PauseToggled(val pause: Boolean) : AlertsUiAction
    data object SaveClicked : AlertsUiAction
}
