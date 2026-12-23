package dev.faizksen.kursor.settings.main

import androidx.lifecycle.viewModelScope
import dev.faizksen.kursor.domain.ForgetRatesUseCase
import dev.faizksen.kursor.domain.ObserveSettingsUseCase
import dev.faizksen.kursor.domain.PickableCurrenciesUseCase
import dev.faizksen.kursor.domain.SetBaseCurrencyUseCase
import dev.faizksen.kursor.domain.SetHistoryDepthUseCase
import dev.faizksen.kursor.domain.SetSparesBatteryUseCase
import dev.faizksen.kursor.domain.SetSyncIntervalUseCase
import dev.faizksen.kursor.domain.SetThemeUseCase
import dev.faizksen.kursor.domain.SetWifiOnlyUseCase
import dev.faizksen.kursor.ui.BaseMviViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val observeSettings: ObserveSettingsUseCase,
    private val pickableCurrencies: PickableCurrenciesUseCase,
    private val setBaseCurrency: SetBaseCurrencyUseCase,
    private val setSyncInterval: SetSyncIntervalUseCase,
    private val setWifiOnly: SetWifiOnlyUseCase,
    private val setSparesBattery: SetSparesBatteryUseCase,
    private val setHistoryDepth: SetHistoryDepthUseCase,
    private val setTheme: SetThemeUseCase,
    private val forgetRates: ForgetRatesUseCase,
) : BaseMviViewModel<SettingsUiState, SettingsUiAction, Nothing>(SettingsUiState.Initial) {

    init {
        viewModelScope.launch {
            observeSettings().collect { settings ->
                updateState { copy(settings = settings) }
            }
        }
    }

    override fun handleActions(action: SettingsUiAction) {
        when (action) {
            is SettingsUiAction.BaseCurrencyPicked -> {
                updateState { copy(sheet = null, query = "") }
                launchQuietly { setBaseCurrency(action.code) }
            }
            is SettingsUiAction.SyncIntervalPicked -> launchQuietly {
                setSyncInterval(action.interval)
            }
            is SettingsUiAction.WifiOnlyToggled -> launchQuietly { setWifiOnly(action.only) }
            is SettingsUiAction.SparesBatteryToggled -> launchQuietly {
                setSparesBattery(action.spares)
            }
            is SettingsUiAction.HistoryDepthPicked -> {
                updateState { copy(sheet = null) }
                launchQuietly { setHistoryDepth(action.depth) }
            }
            is SettingsUiAction.ThemePicked -> {
                updateState { copy(sheet = null) }
                launchQuietly { setTheme(action.theme) }
            }
            is SettingsUiAction.QueryChanged -> updateState { copy(query = action.query) }
            is SettingsUiAction.SheetOpened -> openSheet(action.sheet)
            SettingsUiAction.SheetDismissed -> updateState { copy(sheet = null, query = "") }
            SettingsUiAction.ForgetConfirmed -> forget()
        }
    }

    private fun openSheet(sheet: SettingsSheet) {
        updateState { copy(sheet = sheet, query = "") }

        if (sheet == SettingsSheet.BASE_CURRENCY && stateValue.currencies.isEmpty()) {
            launchQuietly {
                val pickable = pickableCurrencies()

                updateState { copy(currencies = pickable.currencies) }
            }
        }
    }

    private fun forget() {
        updateState { copy(sheet = null, forgetting = true) }

        viewModelScope.launch {
            try {
                forgetRates()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (ignored: Throwable) {
            }

            updateState { copy(forgetting = false) }
        }
    }

    private fun launchQuietly(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (ignored: Throwable) {
            }
        }
    }
}
