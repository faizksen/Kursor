package dev.faizksen.kursor.alerts

import androidx.lifecycle.viewModelScope
import dev.faizksen.kursor.domain.DeleteAlertRuleUseCase
import dev.faizksen.kursor.domain.ObserveAlertFiresUseCase
import dev.faizksen.kursor.domain.ObserveAlertRulesUseCase
import dev.faizksen.kursor.domain.ObserveWatchlistUseCase
import dev.faizksen.kursor.domain.SaveAlertRuleUseCase
import dev.faizksen.kursor.domain.SetAlertEnabledUseCase
import dev.faizksen.kursor.model.AlertDirection
import dev.faizksen.kursor.model.AlertFire
import dev.faizksen.kursor.model.AlertRule
import dev.faizksen.kursor.model.Rate
import dev.faizksen.kursor.model.canonicalDecimal
import dev.faizksen.kursor.ui.BaseMviViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class AlertsViewModel(
    private val observeAlertRules: ObserveAlertRulesUseCase,
    private val observeAlertFires: ObserveAlertFiresUseCase,
    private val observeWatchlist: ObserveWatchlistUseCase,
    private val saveAlertRule: SaveAlertRuleUseCase,
    private val setAlertEnabled: SetAlertEnabledUseCase,
    private val deleteAlertRule: DeleteAlertRuleUseCase,
) : BaseMviViewModel<AlertsUiState, AlertsUiAction, Nothing>(AlertsUiState.Loading) {

    init {
        combine(
            observeAlertRules(),
            observeAlertFires(),
            observeWatchlist(),
        ) { rules, fires, watchlist ->
            val choices = watchlist.map { watched ->
                WatchedChoice(
                    id = watched.watchedPair.id,
                    pair = watched.watchedPair.pair,
                    provider = watched.watchedPair.provider,
                    rate = watched.rate?.value,
                )
            }

            Triple(rules, fires, choices)
        }
            .onEach { (rules, fires, choices) -> show(rules, fires, choices) }
            .launchIn(viewModelScope)
    }

    private fun show(
        rules: List<AlertRule>,
        fires: List<AlertFire>,
        choices: List<WatchedChoice>,
    ) {
        if (choices.isEmpty()) {
            updateState { AlertsUiState.NothingWatched }
            return
        }

        updateState {
            AlertsUiState.Listing(
                rules = rules,
                fires = fires,
                choices = choices,
                draft = (this as? AlertsUiState.Listing)?.draft?.refreshed(choices),
            )
        }
    }

    override fun handleActions(action: AlertsUiAction) {
        when (action) {
            AlertsUiAction.NewRuleClicked -> listing { copy(draft = newDraft()) }

            is AlertsUiAction.RuleClicked -> listing {
                val rule = rules.firstOrNull { rule -> rule.id == action.id } ?: return@listing this

                copy(draft = rule.toDraft())
            }

            is AlertsUiAction.RuleToggled -> viewModelScope.launch {
                setAlertEnabled(id = action.id, enabled = action.enabled)
            }

            AlertsUiAction.SheetDismissed -> listing { copy(draft = null) }

            AlertsUiAction.PairRowClicked -> drafting { copy(pickingPair = true) }

            is AlertsUiAction.PairPicked -> drafting {
                val choice = choiceOf(action.watchedPairId) ?: return@drafting this

                copy(
                    watchedPairId = choice.id,
                    pair = choice.pair,
                    provider = choice.provider,
                    currentRate = choice.rate,
                    pickingPair = false,
                )
            }

            is AlertsUiAction.DirectionPicked -> drafting { copy(direction = action.direction) }

            is AlertsUiAction.ThresholdTyped -> drafting { copy(threshold = action.text) }

            is AlertsUiAction.PauseToggled -> drafting { copy(pauseAfterFire = action.pause) }

            AlertsUiAction.DeleteClicked -> {
                val id = draftValue()?.ruleId

                listing { copy(draft = null) }

                if (id != null) viewModelScope.launch { deleteAlertRule(id) }
            }

            AlertsUiAction.SaveClicked -> save()
        }
    }

    private fun save() {
        val draft = draftValue() ?: return
        val threshold = Rate.parse(canonicalDecimal(draft.threshold)) ?: return

        if (threshold.units <= 0) return

        listing { copy(draft = null) }

        viewModelScope.launch {
            saveAlertRule(
                id = draft.ruleId,
                watchedPairId = draft.watchedPairId,
                direction = draft.direction,
                threshold = threshold,
                pauseAfterFire = draft.pauseAfterFire,
            )
        }
    }

    private fun newDraft(): AlertDraft? {
        val choice = (stateValue as? AlertsUiState.Listing)?.choices?.firstOrNull() ?: return null

        return AlertDraft(
            ruleId = null,
            watchedPairId = choice.id,
            pair = choice.pair,
            provider = choice.provider,
            currentRate = choice.rate,
            direction = AlertDirection.ABOVE,
            threshold = choice.rate?.toPlainString().orEmpty(),
            pauseAfterFire = false,
            pickingPair = false,
        )
    }

    private fun AlertRule.toDraft(): AlertDraft = AlertDraft(
        ruleId = id,
        watchedPairId = watchedPairId,
        pair = pair,
        provider = provider,
        currentRate = choiceOf(watchedPairId)?.rate,
        direction = direction,
        threshold = threshold.toPlainString(),
        pauseAfterFire = pauseAfterFire,
        pickingPair = false,
    )

    private fun choiceOf(watchedPairId: Long): WatchedChoice? =
        (stateValue as? AlertsUiState.Listing)
            ?.choices
            ?.firstOrNull { choice -> choice.id == watchedPairId }

    private fun draftValue(): AlertDraft? = (stateValue as? AlertsUiState.Listing)?.draft

    private fun AlertDraft.refreshed(choices: List<WatchedChoice>): AlertDraft {
        val choice = choices.firstOrNull { choice -> choice.id == watchedPairId } ?: return this

        return copy(pair = choice.pair, provider = choice.provider, currentRate = choice.rate)
    }

    private fun listing(reducer: AlertsUiState.Listing.() -> AlertsUiState.Listing) {
        updateState { (this as? AlertsUiState.Listing)?.reducer() ?: this }
    }

    private fun drafting(reducer: AlertDraft.() -> AlertDraft) {
        listing { copy(draft = draft?.reducer()) }
    }
}
