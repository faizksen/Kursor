package dev.faizksen.kursor.alerts

import dev.faizksen.kursor.model.AlertDirection
import dev.faizksen.kursor.model.AlertMode
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.Rate
import dev.faizksen.kursor.ui.UiAction
import dev.faizksen.kursor.ui.UiEffect
import dev.faizksen.kursor.ui.UiState
import kotlin.time.Instant

data class WatchedChoice(
    val id: Long,
    val pair: CurrencyPair,
    val provider: ProviderKey?,
    val rate: Rate?,
    val inverted: Boolean,
)

data class AlertRow(
    val id: Long,
    val watchedPairId: Long,
    val pair: CurrencyPair,
    val provider: ProviderKey,
    val direction: AlertDirection,
    val threshold: Rate,
    val enabled: Boolean,
    val mode: AlertMode,
    val lastFiredAt: Instant?,
    val waiting: Boolean,
)

data class FireRow(
    val id: Long,
    val pair: CurrencyPair,
    val direction: AlertDirection,
    val threshold: Rate,
    val value: Rate,
    val firedAt: Instant,
)

data class AlertDraft(
    val ruleId: Long?,
    val watchedPairId: Long,
    val pair: CurrencyPair,
    val provider: ProviderKey?,
    val inverted: Boolean,
    val currentRate: Rate?,
    val direction: AlertDirection,
    val threshold: String,
    val mode: AlertMode,
    val enabled: Boolean,
    val pickingPair: Boolean,
) {
    val savable: Boolean
        get() = Rate.parse(threshold.replace(',', '.'))?.units?.let { units -> units > 0 } == true
}

sealed interface AlertsUiState : UiState {
    data object Loading : AlertsUiState

    data object NothingWatched : AlertsUiState

    data class Listing(
        val rules: List<AlertRow>,
        val fires: List<FireRow>,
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
    data class ModePicked(val mode: AlertMode) : AlertsUiAction
    data class EnabledToggled(val enabled: Boolean) : AlertsUiAction
    data object SaveClicked : AlertsUiAction
}

sealed interface AlertsUiEffect : UiEffect {
    data object RuleArmed : AlertsUiEffect
}

internal fun AlertDirection.flipped(): AlertDirection = when (this) {
    AlertDirection.ABOVE -> AlertDirection.BELOW
    AlertDirection.BELOW -> AlertDirection.ABOVE
}
