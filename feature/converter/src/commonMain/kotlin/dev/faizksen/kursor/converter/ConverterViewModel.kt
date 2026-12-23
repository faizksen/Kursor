package dev.faizksen.kursor.converter

import androidx.lifecycle.viewModelScope
import dev.faizksen.kursor.domain.AddWatchedPairUseCase
import dev.faizksen.kursor.domain.ConversionRate
import dev.faizksen.kursor.domain.ConversionRateUseCase
import dev.faizksen.kursor.domain.ObserveSettingsUseCase
import dev.faizksen.kursor.domain.ObserveWatchlistUseCase
import dev.faizksen.kursor.domain.PickableCurrenciesUseCase
import dev.faizksen.kursor.domain.ProviderCandidates
import dev.faizksen.kursor.domain.ProviderCandidatesUseCase
import dev.faizksen.kursor.domain.RefreshCatalogueUseCase
import dev.faizksen.kursor.model.Amount
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.canonicalDecimal
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.WatchedPairWithRate
import dev.faizksen.kursor.ui.BaseMviViewModel
import dev.faizksen.kursor.ui.displayedPair
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class ConverterViewModel(
    private val pickableCurrencies: PickableCurrenciesUseCase,
    private val refreshCatalogue: RefreshCatalogueUseCase,
    private val providerCandidates: ProviderCandidatesUseCase,
    private val conversionRate: ConversionRateUseCase,
    private val observeWatchlist: ObserveWatchlistUseCase,
    private val addWatchedPair: AddWatchedPairUseCase,
    private val observeSettings: ObserveSettingsUseCase,
): BaseMviViewModel<ConverterUiState, ConverterUiAction, Nothing>(
    ConverterUiState.Loading
) {
    private var candidates: ProviderCandidates = ProviderCandidates(emptyList(), emptyList())
    private var watchlist: List<WatchedPairWithRate> = emptyList()
    private var search: Job? = null

    init {
        viewModelScope.launch {
            refreshCatalogue()

            val pickable = pickableCurrencies()

            if (pickable.tooOldToPick) {
                updateState { ConverterUiState.CatalogueTooOld }
                return@launch
            }

            val pair = startingPair(pickable.currencies.map { currency -> currency.code })

            updateState {
                ConverterUiState.Converting(
                    pair = pair,
                    typed = DefaultTyped,
                    editing = ConverterField.GIVEN,
                    counterpart = null,
                    rate = null,
                    searching = true,
                    trackedId = trackedIdOf(pair),
                    issuers = emptyList(),
                    everyIssuerCount = 0,
                    showingEveryIssuer = false,
                    issuerQuery = "",
                    recommended = null,
                    chosen = null,
                    merits = emptyMap(),
                    currencies = pickable.currencies,
                    currencyQuery = "",
                    sheet = null,
                )
            }

            lookUp(pair, chosen = null)
        }

        observeWatchlist()
            .onEach { pairs ->
                watchlist = pairs
                converting { copy(trackedId = trackedIdOf(pair)) }
            }
            .launchIn(viewModelScope)
    }

    override fun handleActions(action: ConverterUiAction) {
        when (action) {
            is ConverterUiAction.AmountTyped -> converting {
                if (action.field == editing) recounted(typed = action.text) else this
            }

            is ConverterUiAction.FieldFocused -> converting {
                if (action.field == editing) {
                    this
                } else {
                    copy(
                        editing = action.field,
                        typed = counterpart?.toPlainString().orEmpty(),
                    ).recounted()
                }
            }

            is ConverterUiAction.QuickAmountPicked -> converting {
                recounted(typed = action.whole.toString())
            }

            ConverterUiAction.SwapClicked -> converting {
                copy(
                    pair = CurrencyPair(base = pair.quote, quote = pair.base),
                    trackedId = trackedIdOf(CurrencyPair(pair.quote, pair.base)),
                    rate = null,
                    counterpart = null,
                    searching = true,
                    sheet = null,
                )
            }?.also { state -> lookUp(state.pair, chosen = null) }

            is ConverterUiAction.CurrencyFieldClicked -> converting {
                copy(sheet = ConverterSheet.Currencies(action.field), currencyQuery = "")
            }

            is ConverterUiAction.CurrencyPicked -> pickCurrency(action.code)

            is ConverterUiAction.CurrencyQueryChanged -> converting {
                copy(currencyQuery = action.query)
            }

            ConverterUiAction.ChangeIssuerClicked -> converting {
                copy(
                    sheet = ConverterSheet.Issuer,
                    issuerQuery = "",
                    showingEveryIssuer = false,
                    issuers = candidates.shortlist,
                )
            }

            is ConverterUiAction.IssuerPicked -> {
                converting { copy(chosen = action.key, sheet = null, searching = true) }
                    ?.also { state -> lookUp(state.pair, chosen = action.key) }
            }

            is ConverterUiAction.IssuerQueryChanged -> converting {
                copy(issuerQuery = action.query)
            }

            ConverterUiAction.ShowEveryIssuerClicked -> converting {
                copy(showingEveryIssuer = true, issuers = candidates.all)
            }

            ConverterUiAction.SheetDismissed -> converting { copy(sheet = null) }

            ConverterUiAction.TrackClicked -> track()
        }
    }

    private fun pickCurrency(code: CurrencyCode) {
        val state = stateValue as? ConverterUiState.Converting ?: return
        val field = (state.sheet as? ConverterSheet.Currencies)?.field ?: return

        val settled = when (field) {
            ConverterField.GIVEN -> if (code == state.pair.quote) {
                CurrencyPair(base = code, quote = state.pair.base)
            } else {
                CurrencyPair(base = code, quote = state.pair.quote)
            }

            ConverterField.TAKEN -> if (code == state.pair.base) {
                CurrencyPair(base = state.pair.quote, quote = code)
            } else {
                CurrencyPair(base = state.pair.base, quote = code)
            }
        }

        converting {
            copy(
                pair = settled,
                sheet = null,
                rate = null,
                counterpart = null,
                searching = true,
                trackedId = trackedIdOf(settled),
            )
        }

        lookUp(settled, chosen = null)
    }

    private fun track() {
        val state = stateValue as? ConverterUiState.Converting ?: return
        val issuer = state.rate?.issuers?.firstOrNull()?.key ?: return

        viewModelScope.launch { addWatchedPair(state.pair, issuer) }
    }

    private fun lookUp(pair: CurrencyPair, chosen: ProviderKey?) {
        search?.cancel()
        search = viewModelScope.launch {
            candidates = providerCandidates(pair)
            val issuer = chosen ?: watchedIssuerOf(pair)

            converting {
                copy(
                    issuers = if (showingEveryIssuer) candidates.all else candidates.shortlist,
                    everyIssuerCount = candidates.all.size,
                    recommended = candidates.all.firstOrNull()?.key,
                    merits = candidates.merits,
                )
            }

            val found = conversionRate(pair, issuer)

            converting {
                if (this.pair != pair) {
                    this
                } else {
                    copy(
                        rate = found,
                        chosen = found.chosenKey() ?: issuer,
                        searching = false,
                    ).recounted()
                }
            }
        }
    }

    private suspend fun startingPair(known: List<CurrencyCode>): CurrencyPair {
        if (watchlist.isEmpty()) watchlist = observeWatchlist().first()

        val watched = watchlist.firstOrNull()?.watchedPair

        if (watched != null) return watched.displayedPair()

        val preferred = observeSettings().first().baseCurrency
        val base = if (preferred == DefaultQuote) DefaultBase else preferred
        val fallback = CurrencyPair(base = base, quote = DefaultQuote)

        return if (known.containsAll(listOf(base, DefaultQuote))) {
            fallback
        } else {
            known.take(2)
                .takeIf { codes -> codes.size == 2 }
                ?.let { codes -> CurrencyPair(base = codes[0], quote = codes[1]) }
                ?: fallback
        }
    }

    private fun watchedIssuerOf(pair: CurrencyPair): ProviderKey? = watchlist
        .firstOrNull { watched -> watched.watchedPair.displayedPair() == pair }
        ?.watchedPair
        ?.provider

    private fun trackedIdOf(pair: CurrencyPair): Long? = watchlist
        .firstOrNull { watched -> watched.watchedPair.displayedPair() == pair }
        ?.watchedPair
        ?.id

    private fun converting(
        reducer: ConverterUiState.Converting.() -> ConverterUiState.Converting,
    ): ConverterUiState.Converting? {
        updateState { if (this is ConverterUiState.Converting) reducer() else this }

        return stateValue as? ConverterUiState.Converting
    }

    private companion object {
        const val DefaultTyped = "1000"

        val DefaultBase = CurrencyCode("EUR")
        val DefaultQuote = CurrencyCode("USD")
    }
}

internal fun ConverterUiState.Converting.recounted(
    typed: String = this.typed,
): ConverterUiState.Converting {
    val amount = Amount.parse(canonicalDecimal(typed))
    val value = rate?.value

    val counterpart = when {
        amount == null || value == null -> null
        editing == ConverterField.GIVEN -> amount.convertedBy(value)
        else -> value.inverted()?.let { inverted -> amount.convertedBy(inverted) }
    }

    return copy(typed = typed, counterpart = counterpart)
}

private fun ConversionRate?.chosenKey(): ProviderKey? = this
    ?.issuers
    ?.takeIf { issuers -> issuers.size == 1 }
    ?.firstOrNull()
    ?.key
