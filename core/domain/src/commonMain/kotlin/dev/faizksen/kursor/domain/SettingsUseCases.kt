package dev.faizksen.kursor.domain

import dev.faizksen.kursor.data.RatesRepository
import dev.faizksen.kursor.datastore.SettingsStore
import dev.faizksen.kursor.model.AppSettings
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.HistoryPeriod
import dev.faizksen.kursor.model.SyncInterval
import dev.faizksen.kursor.model.ThemeChoice
import kotlinx.coroutines.flow.Flow

fun interface ObserveSettingsUseCase {
    operator fun invoke(): Flow<AppSettings>
}

fun interface SetBaseCurrencyUseCase {
    suspend operator fun invoke(code: CurrencyCode)
}

fun interface SetSyncIntervalUseCase {
    suspend operator fun invoke(interval: SyncInterval)
}

fun interface SetWifiOnlyUseCase {
    suspend operator fun invoke(only: Boolean)
}

fun interface SetSparesBatteryUseCase {
    suspend operator fun invoke(spares: Boolean)
}

fun interface SetHistoryDepthUseCase {
    suspend operator fun invoke(depth: HistoryPeriod)
}

fun interface SetThemeUseCase {
    suspend operator fun invoke(theme: ThemeChoice)
}

fun interface ForgetRatesUseCase {
    suspend operator fun invoke()
}

internal class ObserveSettingsUseCaseImpl(
    private val settingsStore: SettingsStore,
): ObserveSettingsUseCase {
    override fun invoke(): Flow<AppSettings> = settingsStore.settings
}

internal class SetBaseCurrencyUseCaseImpl(
    private val settingsStore: SettingsStore,
): SetBaseCurrencyUseCase {
    override suspend fun invoke(code: CurrencyCode) = settingsStore.setBaseCurrency(code)
}

internal class SetSyncIntervalUseCaseImpl(
    private val settingsStore: SettingsStore,
): SetSyncIntervalUseCase {
    override suspend fun invoke(interval: SyncInterval) = settingsStore.setSyncInterval(interval)
}

internal class SetWifiOnlyUseCaseImpl(
    private val settingsStore: SettingsStore,
): SetWifiOnlyUseCase {
    override suspend fun invoke(only: Boolean) = settingsStore.setWifiOnly(only)
}

internal class SetSparesBatteryUseCaseImpl(
    private val settingsStore: SettingsStore,
): SetSparesBatteryUseCase {
    override suspend fun invoke(spares: Boolean) = settingsStore.setSparesBattery(spares)
}

internal class SetHistoryDepthUseCaseImpl(
    private val settingsStore: SettingsStore,
    private val pruneHistory: PruneHistoryUseCase,
): SetHistoryDepthUseCase {
    override suspend fun invoke(depth: HistoryPeriod) {
        settingsStore.setHistoryDepth(depth)
        pruneHistory()
    }
}

internal class SetThemeUseCaseImpl(
    private val settingsStore: SettingsStore,
): SetThemeUseCase {
    override suspend fun invoke(theme: ThemeChoice) = settingsStore.setTheme(theme)
}

internal class ForgetRatesUseCaseImpl(
    private val ratesRepository: RatesRepository,
    private val syncScheduler: SyncScheduler,
): ForgetRatesUseCase {
    override suspend fun invoke() {
        ratesRepository.forgetRates()
        syncScheduler.requestImmediateSync()
    }
}
