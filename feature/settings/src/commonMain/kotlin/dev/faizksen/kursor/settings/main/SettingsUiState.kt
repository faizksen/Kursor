package dev.faizksen.kursor.settings.main

import dev.faizksen.kursor.model.AppSettings
import dev.faizksen.kursor.model.Currency
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.HistoryPeriod
import dev.faizksen.kursor.model.SyncInterval
import dev.faizksen.kursor.model.ThemeChoice
import dev.faizksen.kursor.ui.UiAction
import dev.faizksen.kursor.ui.UiState

enum class SettingsSheet {
    BASE_CURRENCY,
    HISTORY_DEPTH,
    THEME,
    FORGET_RATES,
}

data class SettingsUiState(
    val settings: AppSettings,
    val currencies: List<Currency>,
    val query: String,
    val sheet: SettingsSheet?,
    val forgetting: Boolean,
) : UiState {
    companion object {
        val Initial = SettingsUiState(
            settings = AppSettings.Default,
            currencies = emptyList(),
            query = "",
            sheet = null,
            forgetting = false,
        )
    }
}

sealed interface SettingsUiAction : UiAction {
    data class BaseCurrencyPicked(val code: CurrencyCode) : SettingsUiAction
    data class SyncIntervalPicked(val interval: SyncInterval) : SettingsUiAction
    data class WifiOnlyToggled(val only: Boolean) : SettingsUiAction
    data class SparesBatteryToggled(val spares: Boolean) : SettingsUiAction
    data class HistoryDepthPicked(val depth: HistoryPeriod) : SettingsUiAction
    data class ThemePicked(val theme: ThemeChoice) : SettingsUiAction
    data class QueryChanged(val query: String) : SettingsUiAction
    data class SheetOpened(val sheet: SettingsSheet) : SettingsUiAction
    data object SheetDismissed : SettingsUiAction
    data object ForgetConfirmed : SettingsUiAction
}
