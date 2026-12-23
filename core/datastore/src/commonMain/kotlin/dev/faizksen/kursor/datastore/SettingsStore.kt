package dev.faizksen.kursor.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.faizksen.kursor.model.AppSettings
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.HistoryPeriod
import dev.faizksen.kursor.model.SyncInterval
import dev.faizksen.kursor.model.ThemeChoice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface SettingsStore {

    val settings: Flow<AppSettings>

    suspend fun setBaseCurrency(code: CurrencyCode)

    suspend fun setSyncInterval(interval: SyncInterval)

    suspend fun setWifiOnly(only: Boolean)

    suspend fun setSparesBattery(spares: Boolean)

    suspend fun setHistoryDepth(depth: HistoryPeriod)

    suspend fun setTheme(theme: ThemeChoice)
}

internal class DataStoreSettingsStore(
    private val preferences: DataStore<Preferences>,
) : SettingsStore {

    override val settings: Flow<AppSettings> =
        preferences.data.map { stored -> stored.toSettings() }

    override suspend fun setBaseCurrency(code: CurrencyCode) {
        preferences.edit { stored -> stored[BaseCurrencyKey] = code.code }
    }

    override suspend fun setSyncInterval(interval: SyncInterval) {
        preferences.edit { stored -> stored[SyncIntervalKey] = interval.name }
    }

    override suspend fun setWifiOnly(only: Boolean) {
        preferences.edit { stored -> stored[WifiOnlyKey] = only }
    }

    override suspend fun setSparesBattery(spares: Boolean) {
        preferences.edit { stored -> stored[SparesBatteryKey] = spares }
    }

    override suspend fun setHistoryDepth(depth: HistoryPeriod) {
        preferences.edit { stored -> stored[HistoryDepthKey] = depth.name }
    }

    override suspend fun setTheme(theme: ThemeChoice) {
        preferences.edit { stored -> stored[ThemeKey] = theme.name }
    }
}

private fun Preferences.toSettings(): AppSettings {
    val fallback = AppSettings.Default

    return AppSettings(
        baseCurrency = this[BaseCurrencyKey]?.let(::CurrencyCode) ?: fallback.baseCurrency,
        syncInterval = named(this[SyncIntervalKey], SyncInterval.entries) ?: fallback.syncInterval,
        wifiOnly = this[WifiOnlyKey] ?: fallback.wifiOnly,
        sparesBattery = this[SparesBatteryKey] ?: fallback.sparesBattery,
        historyDepth = named(this[HistoryDepthKey], HistoryPeriod.entries) ?: fallback.historyDepth,
        theme = named(this[ThemeKey], ThemeChoice.entries) ?: fallback.theme,
    )
}

private fun <T : Enum<T>> named(stored: String?, among: List<T>): T? =
    among.firstOrNull { entry -> entry.name == stored }

private val BaseCurrencyKey = stringPreferencesKey("base_currency")
private val SyncIntervalKey = stringPreferencesKey("sync_interval")
private val WifiOnlyKey = booleanPreferencesKey("wifi_only")
private val SparesBatteryKey = booleanPreferencesKey("spares_battery")
private val HistoryDepthKey = stringPreferencesKey("history_depth")
private val ThemeKey = stringPreferencesKey("theme")
