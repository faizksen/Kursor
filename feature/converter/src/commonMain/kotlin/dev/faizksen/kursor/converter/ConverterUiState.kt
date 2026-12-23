package dev.faizksen.kursor.converter

import dev.faizksen.kursor.domain.ConversionRate
import dev.faizksen.kursor.model.Amount
import dev.faizksen.kursor.model.Currency
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.Provider
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.ProviderMerit
import dev.faizksen.kursor.ui.UiAction
import dev.faizksen.kursor.ui.UiEffect
import dev.faizksen.kursor.ui.UiState

enum class ConverterField {
    GIVEN,
    TAKEN,
}

sealed interface ConverterSheet {
    data object Issuer : ConverterSheet

    data class Currencies(val field: ConverterField) : ConverterSheet
}

sealed interface ConverterUiState : UiState {
    data object Loading : ConverterUiState

    data object CatalogueTooOld : ConverterUiState

    data class Converting(
        val pair: CurrencyPair,
        val typed: String,
        val editing: ConverterField,
        val counterpart: Amount?,
        val rate: ConversionRate?,
        val searching: Boolean,
        val trackedId: Long?,
        val issuers: List<Provider>,
        val everyIssuerCount: Int,
        val showingEveryIssuer: Boolean,
        val issuerQuery: String,
        val recommended: ProviderKey?,
        val chosen: ProviderKey?,
        val merits: Map<ProviderKey, ProviderMerit>,
        val currencies: List<Currency>,
        val currencyQuery: String,
        val sheet: ConverterSheet?,
    ) : ConverterUiState {

        val given: CurrencyCode get() = pair.base

        val taken: CurrencyCode get() = pair.quote

        val rateMissing: Boolean get() = rate == null && !searching
    }
}

sealed interface ConverterUiAction : UiAction {
    data class AmountTyped(val field: ConverterField, val text: String) : ConverterUiAction
    data class FieldFocused(val field: ConverterField) : ConverterUiAction
    data class QuickAmountPicked(val whole: Long) : ConverterUiAction
    data object SwapClicked : ConverterUiAction
    data class CurrencyFieldClicked(val field: ConverterField) : ConverterUiAction
    data class CurrencyPicked(val code: CurrencyCode) : ConverterUiAction
    data class CurrencyQueryChanged(val query: String) : ConverterUiAction
    data object ChangeIssuerClicked : ConverterUiAction
    data class IssuerPicked(val key: ProviderKey) : ConverterUiAction
    data class IssuerQueryChanged(val query: String) : ConverterUiAction
    data object ShowEveryIssuerClicked : ConverterUiAction
    data object SheetDismissed : ConverterUiAction
    data object TrackClicked : ConverterUiAction
    data object OpenTrackedClicked : ConverterUiAction
}

sealed interface ConverterUiEffect : UiEffect {
    data class OpenPair(val id: Long) : ConverterUiEffect
}
