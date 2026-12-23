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
import dev.faizksen.kursor.model.AlertMode
import dev.faizksen.kursor.model.AlertRule
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.Rate
import dev.faizksen.kursor.model.canonicalDecimal
import dev.faizksen.kursor.ui.BaseMviViewModel
import dev.faizksen.kursor.ui.displayedPair
import dev.faizksen.kursor.ui.displayedValue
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
) : BaseMviViewModel<AlertsUiState, AlertsUiAction, AlertsUiEffect>(AlertsUiState.Loading) {

    init {
        combine(
            observeAlertRules(),
            observeAlertFires(),
            observeWatchlist(),
        ) { rules, fires, watchlist ->
            val choices = watchlist.map { watched ->
                WatchedChoice(
                    id = watched.watchedPair.id,
                    pair = watched.watchedPair.displayedPair(),
                    provider = watched.watchedPair.provider,
                    rate = watched.displayedValue(),
                    inverted = watched.watchedPair.inverted,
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

        val flipped = rules
            .filter { rule -> choices.flips(rule.watchedPairId) }
            .map { rule -> rule.id }
            .toSet()

        updateState {
            AlertsUiState.Listing(
                rules = rules.map { rule ->
                    rule.toRow(
                        flips = choices.flips(rule.watchedPairId),
                        waiting = choices.waiting(rule.watchedPairId),
                    )
                },
                fires = fires.map { fire -> fire.toRow(fire.ruleId in flipped) },
                choices = choices,
                draft = (this as? AlertsUiState.Listing)?.draft?.refreshed(choices),
            )
        }
    }

    override fun handleActions(action: AlertsUiAction) {
        when (action) {
            AlertsUiAction.NewRuleClicked -> listing { copy(draft = newDraft()) }

            is AlertsUiAction.RuleClicked -> listing {
                val row = rules.firstOrNull { row -> row.id == action.id } ?: return@listing this
                val choice = choices.firstOrNull { choice -> choice.id == row.watchedPairId }

                copy(draft = row.toDraft(choice))
            }

            is AlertsUiAction.RuleToggled -> {
                if (action.enabled) sendEffect(AlertsUiEffect.RuleArmed)

                viewModelScope.launch {
                    setAlertEnabled(id = action.id, enabled = action.enabled)
                }
            }

            AlertsUiAction.SheetDismissed -> listing { copy(draft = null) }

            AlertsUiAction.PairRowClicked -> drafting { copy(pickingPair = true) }

            is AlertsUiAction.PairPicked -> drafting {
                val choice = choiceOf(action.watchedPairId) ?: return@drafting this

                copy(
                    watchedPairId = choice.id,
                    pair = choice.pair,
                    provider = choice.provider,
                    inverted = choice.inverted,
                    currentRate = choice.rate,
                    pickingPair = false,
                )
            }

            is AlertsUiAction.DirectionPicked -> drafting { copy(direction = action.direction) }

            is AlertsUiAction.ThresholdTyped -> drafting { copy(threshold = action.text) }

            is AlertsUiAction.ModePicked -> drafting { copy(mode = action.mode) }

            is AlertsUiAction.EnabledToggled -> drafting { copy(enabled = action.enabled) }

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
        val typed = Rate.parse(canonicalDecimal(draft.threshold)) ?: return

        if (typed.units <= 0) return

        val threshold = if (draft.inverted) typed.inverted() ?: return else typed
        val direction = if (draft.inverted) draft.direction.flipped() else draft.direction

        listing { copy(draft = null) }

        if (draft.enabled) sendEffect(AlertsUiEffect.RuleArmed)

        viewModelScope.launch {
            saveAlertRule(
                id = draft.ruleId,
                watchedPairId = draft.watchedPairId,
                direction = direction,
                threshold = threshold,
                mode = draft.mode,
                enabled = draft.enabled,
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
            inverted = choice.inverted,
            currentRate = choice.rate,
            direction = AlertDirection.ABOVE,
            threshold = choice.rate?.toPlainString().orEmpty(),
            mode = AlertMode.ONCE,
            enabled = true,
            pickingPair = false,
        )
    }

    private fun AlertRule.toRow(flips: Boolean, waiting: Boolean): AlertRow = AlertRow(
        id = id,
        watchedPairId = watchedPairId,
        pair = if (flips) pair.flipped() else pair,
        provider = provider,
        direction = if (flips) direction.flipped() else direction,
        threshold = (if (flips) threshold.inverted() else threshold) ?: threshold,
        enabled = enabled,
        mode = mode,
        lastFiredAt = lastFiredAt,
        waiting = waiting,
    )

    private fun AlertFire.toRow(flips: Boolean): FireRow = FireRow(
        id = id,
        pair = if (flips) pair.flipped() else pair,
        direction = if (flips) direction.flipped() else direction,
        threshold = (if (flips) threshold.inverted() else threshold) ?: threshold,
        value = (if (flips) value.inverted() else value) ?: value,
        firedAt = firedAt,
    )

    private fun AlertRow.toDraft(choice: WatchedChoice?): AlertDraft = AlertDraft(
        ruleId = id,
        watchedPairId = watchedPairId,
        pair = pair,
        provider = provider,
        inverted = choice?.inverted == true,
        currentRate = choice?.rate,
        direction = direction,
        threshold = threshold.toPlainString(),
        mode = mode,
        enabled = enabled,
        pickingPair = false,
    )

    private fun List<WatchedChoice>.flips(watchedPairId: Long): Boolean =
        firstOrNull { choice -> choice.id == watchedPairId }?.inverted == true

    private fun List<WatchedChoice>.waiting(watchedPairId: Long): Boolean =
        firstOrNull { choice -> choice.id == watchedPairId }?.rate == null

    private fun choiceOf(watchedPairId: Long): WatchedChoice? =
        (stateValue as? AlertsUiState.Listing)
            ?.choices
            ?.firstOrNull { choice -> choice.id == watchedPairId }

    private fun draftValue(): AlertDraft? = (stateValue as? AlertsUiState.Listing)?.draft

    private fun AlertDraft.refreshed(choices: List<WatchedChoice>): AlertDraft {
        val choice = choices.firstOrNull { choice -> choice.id == watchedPairId } ?: return this

        return copy(
            pair = choice.pair,
            provider = choice.provider,
            inverted = choice.inverted,
            currentRate = choice.rate,
        )
    }

    private fun listing(reducer: AlertsUiState.Listing.() -> AlertsUiState.Listing) {
        updateState { (this as? AlertsUiState.Listing)?.reducer() ?: this }
    }

    private fun drafting(reducer: AlertDraft.() -> AlertDraft) {
        listing { copy(draft = draft?.reducer()) }
    }
}

private fun CurrencyPair.flipped(): CurrencyPair = CurrencyPair(base = quote, quote = base)
