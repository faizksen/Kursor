package dev.faizksen.kursor.watchlist.addpair

import androidx.lifecycle.viewModelScope
import dev.faizksen.kursor.domain.AddPairOutcome
import dev.faizksen.kursor.domain.AddWatchedPairUseCase
import dev.faizksen.kursor.domain.ObserveSettingsUseCase
import dev.faizksen.kursor.domain.PickableCurrenciesUseCase
import dev.faizksen.kursor.domain.ProviderCandidates
import dev.faizksen.kursor.domain.ProviderCandidatesUseCase
import dev.faizksen.kursor.model.Currency
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.Provider
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.ui.BaseMviViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AddPairViewModel(
    private val pickableCurrencies: PickableCurrenciesUseCase,
    private val providerCandidates: ProviderCandidatesUseCase,
    private val addWatchedPair: AddWatchedPairUseCase,
    private val observeSettings: ObserveSettingsUseCase,
): BaseMviViewModel<AddPairUiState, AddPairUiAction, AddPairUiEffect>(AddPairUiState.Loading) {

    private var candidates: ProviderCandidates = ProviderCandidates(emptyList(), emptyList())

    init {
        viewModelScope.launch {
            val pickable = pickableCurrencies()
            val preferred = observeSettings().first().baseCurrency

            updateState {
                if (pickable.tooOldToPick) {
                    AddPairUiState.CatalogueTooOld
                } else {
                    AddPairUiState.Picking(
                        step = AddPairStep.BASE,
                        query = "",
                        currencies = pickable.currencies.preferring(preferred),
                        base = null,
                        quote = null,
                        providers = emptyList(),
                        everyProviderCount = 0,
                        showingEveryProvider = false,
                        provider = null,
                        recommended = null,
                        merits = emptyMap(),
                    )
                }
            }
        }
    }

    override fun handleActions(action: AddPairUiAction) {
        when (action) {
            is AddPairUiAction.QueryChanged -> picking { copy(query = action.query) }
            is AddPairUiAction.CurrencyPicked -> pickCurrency(action.code)
            is AddPairUiAction.ProviderPicked -> picking { copy(provider = action.key) }
            is AddPairUiAction.StepClicked -> jumpTo(action.step)
            AddPairUiAction.ShowEveryProviderClicked -> showEveryProvider()
            AddPairUiAction.BackClicked -> stepBack()
            AddPairUiAction.CloseClicked -> sendEffect(AddPairUiEffect.Dismissed)
            AddPairUiAction.ConfirmClicked -> confirm()
        }
    }

    private fun pickCurrency(code: CurrencyCode) {
        val state = stateValue as? AddPairUiState.Picking ?: return

        when (state.step) {
            AddPairStep.BASE -> pickBase(state, code)
            AddPairStep.QUOTE -> pickQuote(state, code)
            AddPairStep.PROVIDER -> Unit
        }
    }

    private fun pickBase(state: AddPairUiState.Picking, code: CurrencyCode) {
        if (code == state.base) {
            jumpTo(AddPairStep.QUOTE)
            return
        }

        val survivingQuote = state.quote.takeIf { quote -> quote != code }

        if (survivingQuote == null) {
            picking {
                copy(
                    step = AddPairStep.QUOTE,
                    query = "",
                    base = code,
                    quote = null,
                    providers = emptyList(),
                    everyProviderCount = 0,
                    showingEveryProvider = false,
                    provider = null,
                    recommended = null,
                    merits = emptyMap(),
                )
            }
            return
        }

        loadProviders(
            base = code,
            quote = survivingQuote,
            landOn = AddPairStep.QUOTE,
            keeping = state.providerPickedByHand(),
        )
    }

    private fun pickQuote(state: AddPairUiState.Picking, code: CurrencyCode) {
        val base = state.base ?: return

        if (code == state.quote) {
            jumpTo(AddPairStep.PROVIDER)
            return
        }

        loadProviders(
            base = base,
            quote = code,
            landOn = AddPairStep.PROVIDER,
            keeping = state.providerPickedByHand(),
        )
    }

    private fun loadProviders(
        base: CurrencyCode,
        quote: CurrencyCode,
        landOn: AddPairStep,
        keeping: ProviderKey?,
    ) {
        viewModelScope.launch {
            candidates = providerCandidates(CurrencyPair(base = base, quote = quote))

            val kept = keeping?.takeIf { key -> candidates.all.any { it.key == key } }
            val keptOutsideShortlist = kept != null && candidates.shortlist.none { it.key == kept }
            val chosen = kept ?: candidates.shortlist.firstOrNull()?.key
            val offered = if (keptOutsideShortlist) candidates.all else candidates.shortlist

            picking {
                copy(
                    step = landOn,
                    query = "",
                    base = base,
                    quote = quote,
                    providers = offered.withChosenFirst(chosen),
                    everyProviderCount = candidates.all.size,
                    showingEveryProvider = keptOutsideShortlist,
                    provider = chosen,
                    recommended = candidates.all.firstOrNull()?.key,
                    merits = candidates.merits,
                )
            }
        }
    }

    private fun showEveryProvider() {
        picking {
            copy(
                providers = candidates.all.withChosenFirst(provider),
                showingEveryProvider = true,
            )
        }
    }

    private fun jumpTo(step: AddPairStep) {
        val state = stateValue as? AddPairUiState.Picking ?: return
        if (!state.canJumpTo(step)) return

        picking {
            copy(
                step = step,
                query = "",
                providers = if (step == AddPairStep.PROVIDER) {
                    offeredProviders().withChosenFirst(provider)
                } else {
                    providers
                },
            )
        }
    }

    private fun stepBack() {
        val state = stateValue as? AddPairUiState.Picking ?: return

        when (state.step) {
            AddPairStep.BASE -> Unit
            AddPairStep.QUOTE -> jumpTo(AddPairStep.BASE)
            AddPairStep.PROVIDER -> jumpTo(AddPairStep.QUOTE)
        }
    }

    private fun confirm() {
        val state = stateValue as? AddPairUiState.Picking ?: return
        val base = state.base ?: return
        val quote = state.quote ?: return
        val provider = state.provider ?: return

        viewModelScope.launch {
            val outcome = addWatchedPair(CurrencyPair(base = base, quote = quote), provider)

            sendEffect(
                when (outcome) {
                    AddPairOutcome.ADDED -> AddPairUiEffect.Added
                    AddPairOutcome.ALREADY_WATCHED -> AddPairUiEffect.AlreadyWatched
                }
            )
        }
    }

    private fun AddPairUiState.Picking.offeredProviders(): List<Provider> =
        if (showingEveryProvider) candidates.all else candidates.shortlist

    private fun AddPairUiState.Picking.providerPickedByHand(): ProviderKey? =
        provider?.takeIf { key -> key != recommended }

    private fun picking(reducer: AddPairUiState.Picking.() -> AddPairUiState.Picking) {
        updateState { if (this is AddPairUiState.Picking) reducer() else this }
    }

    private fun List<Provider>.withChosenFirst(chosen: ProviderKey?): List<Provider> {
        val index = indexOfFirst { provider -> provider.key == chosen }

        if (index <= 0) return this

        return toMutableList().apply { add(0, removeAt(index)) }
    }
}

private fun List<Currency>.preferring(code: CurrencyCode): List<Currency> {
    val preferred = firstOrNull { currency -> currency.code == code } ?: return this

    return listOf(preferred) + (this - preferred)
}
