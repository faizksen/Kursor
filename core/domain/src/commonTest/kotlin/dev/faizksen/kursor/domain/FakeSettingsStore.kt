package dev.faizksen.kursor.domain

import dev.faizksen.kursor.datastore.SettingsStore
import dev.faizksen.kursor.model.AppSettings
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.HistoryPeriod
import dev.faizksen.kursor.model.SyncInterval
import dev.faizksen.kursor.model.ThemeChoice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal class FakeSettingsStore(
    initial: AppSettings = AppSettings.Default,
) : SettingsStore {

    private val state = MutableStateFlow(initial)

    override val settings: Flow<AppSettings> = state

    val current: AppSettings get() = state.value

    override suspend fun setBaseCurrency(code: CurrencyCode) {
        state.update { settings -> settings.copy(baseCurrency = code) }
    }

    override suspend fun setSyncInterval(interval: SyncInterval) {
        state.update { settings -> settings.copy(syncInterval = interval) }
    }

    override suspend fun setWifiOnly(only: Boolean) {
        state.update { settings -> settings.copy(wifiOnly = only) }
    }

    override suspend fun setSparesBattery(spares: Boolean) {
        state.update { settings -> settings.copy(sparesBattery = spares) }
    }

    override suspend fun setHistoryDepth(depth: HistoryPeriod) {
        state.update { settings -> settings.copy(historyDepth = depth) }
    }

    override suspend fun setTheme(theme: ThemeChoice) {
        state.update { settings -> settings.copy(theme = theme) }
    }
}
