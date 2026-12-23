package dev.faizksen.kursor.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.faizksen.kursor.domain.ObserveSettingsUseCase
import dev.faizksen.kursor.domain.RefreshCatalogueUseCase
import dev.faizksen.kursor.domain.ResolveMissingProvidersUseCase
import dev.faizksen.kursor.domain.SeedDefaultPairsUseCase
import dev.faizksen.kursor.domain.SyncMissingRatesUseCase
import dev.faizksen.kursor.domain.SyncPlan
import dev.faizksen.kursor.domain.SyncScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainViewModel(
    private val syncScheduler: SyncScheduler,
    private val refreshCatalogue: RefreshCatalogueUseCase,
    private val resolveMissingProviders: ResolveMissingProvidersUseCase,
    private val seedDefaultPairs: SeedDefaultPairsUseCase,
    private val syncMissingRates: SyncMissingRatesUseCase,
    private val observeSettings: ObserveSettingsUseCase,
): ViewModel() {

    fun scheduleSync() {
        launchIgnoringFailure {
            observeSettings()
                .map { settings ->
                    SyncPlan(
                        interval = settings.syncInterval,
                        wifiOnly = settings.wifiOnly,
                        sparesBattery = settings.sparesBattery,
                    )
                }
                .distinctUntilChanged()
                .collect { plan -> syncScheduler.schedulePeriodicSync(plan) }
        }

        launchIgnoringFailure {
            seedDefaultPairs()
            syncMissingRates()
        }
    }

    fun refreshCatalogue() {
        launchIgnoringFailure {
            refreshCatalogue.invoke()
            resolveMissingProviders()
        }
    }

    private fun launchIgnoringFailure(block: suspend () -> Unit) {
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
