package dev.faizksen.kursor.domain.di

import dev.faizksen.kursor.data.di.dataModule
import dev.faizksen.kursor.datastore.di.dataStoreModule
import dev.faizksen.kursor.domain.AddWatchedPairUseCase
import dev.faizksen.kursor.domain.AddWatchedPairUseCaseImpl
import dev.faizksen.kursor.domain.BackfillHistoryUseCase
import dev.faizksen.kursor.domain.BackfillHistoryUseCaseImpl
import dev.faizksen.kursor.domain.ChangeProviderUseCase
import dev.faizksen.kursor.domain.ChangeProviderUseCaseImpl
import dev.faizksen.kursor.domain.CheckAlertsUseCase
import dev.faizksen.kursor.domain.CheckAlertsUseCaseImpl
import dev.faizksen.kursor.domain.ConversionRateUseCase
import dev.faizksen.kursor.domain.ConversionRateUseCaseImpl
import dev.faizksen.kursor.domain.DeleteAlertRuleUseCase
import dev.faizksen.kursor.domain.DeleteAlertRuleUseCaseImpl
import dev.faizksen.kursor.domain.DeletePairUseCase
import dev.faizksen.kursor.domain.DeletePairUseCaseImpl
import dev.faizksen.kursor.domain.FlipPairUseCase
import dev.faizksen.kursor.domain.FlipPairUseCaseImpl
import dev.faizksen.kursor.domain.ForgetDeletedPairUseCase
import dev.faizksen.kursor.domain.ForgetDeletedPairUseCaseImpl
import dev.faizksen.kursor.domain.ForgetRatesUseCase
import dev.faizksen.kursor.domain.ForgetRatesUseCaseImpl
import dev.faizksen.kursor.domain.ObserveAlertFiresUseCase
import dev.faizksen.kursor.domain.ObserveAlertFiresUseCaseImpl
import dev.faizksen.kursor.domain.ObserveAlertRulesUseCase
import dev.faizksen.kursor.domain.ObserveAlertRulesUseCaseImpl
import dev.faizksen.kursor.domain.ObserveDefaultsSeededUseCase
import dev.faizksen.kursor.domain.ObserveDefaultsSeededUseCaseImpl
import dev.faizksen.kursor.domain.ObserveDeletedPairUseCase
import dev.faizksen.kursor.domain.ObserveDeletedPairUseCaseImpl
import dev.faizksen.kursor.domain.ObservePairDetailUseCase
import dev.faizksen.kursor.domain.ObservePairDetailUseCaseImpl
import dev.faizksen.kursor.domain.ObservePairHistoryUseCase
import dev.faizksen.kursor.domain.ObservePairHistoryUseCaseImpl
import dev.faizksen.kursor.domain.ObserveRunAttemptsUseCase
import dev.faizksen.kursor.domain.ObserveRunAttemptsUseCaseImpl
import dev.faizksen.kursor.domain.ObserveRunUseCase
import dev.faizksen.kursor.domain.ObserveRunUseCaseImpl
import dev.faizksen.kursor.domain.ObserveSettingsUseCase
import dev.faizksen.kursor.domain.ObserveSettingsUseCaseImpl
import dev.faizksen.kursor.domain.ObserveSyncLogUseCase
import dev.faizksen.kursor.domain.ObserveSyncLogUseCaseImpl
import dev.faizksen.kursor.domain.ObserveSyncQueueUseCase
import dev.faizksen.kursor.domain.ObserveSyncQueueUseCaseImpl
import dev.faizksen.kursor.domain.ObserveSyncStateUseCase
import dev.faizksen.kursor.domain.ObserveSyncStateUseCaseImpl
import dev.faizksen.kursor.domain.ObserveWatchlistUseCase
import dev.faizksen.kursor.domain.ObserveWatchlistUseCaseImpl
import dev.faizksen.kursor.domain.PickableCurrenciesUseCase
import dev.faizksen.kursor.domain.PickableCurrenciesUseCaseImpl
import dev.faizksen.kursor.domain.ProviderCandidatesUseCase
import dev.faizksen.kursor.domain.ProviderCandidatesUseCaseImpl
import dev.faizksen.kursor.domain.PruneHistoryUseCase
import dev.faizksen.kursor.domain.PruneHistoryUseCaseImpl
import dev.faizksen.kursor.domain.PruneSyncLogUseCase
import dev.faizksen.kursor.domain.PruneSyncLogUseCaseImpl
import dev.faizksen.kursor.domain.RecordSyncRunUseCase
import dev.faizksen.kursor.domain.RefreshCatalogueUseCase
import dev.faizksen.kursor.domain.RefreshCatalogueUseCaseImpl
import dev.faizksen.kursor.domain.RefreshRatesUseCase
import dev.faizksen.kursor.domain.ReorderPairsUseCase
import dev.faizksen.kursor.domain.ReorderPairsUseCaseImpl
import dev.faizksen.kursor.domain.RequestHistoryBackfillUseCase
import dev.faizksen.kursor.domain.RequestHistoryBackfillUseCaseImpl
import dev.faizksen.kursor.domain.RequestManualSyncUseCase
import dev.faizksen.kursor.domain.RequestManualSyncUseCaseImpl
import dev.faizksen.kursor.domain.ResolveMissingProvidersUseCase
import dev.faizksen.kursor.domain.ResolveMissingProvidersUseCaseImpl
import dev.faizksen.kursor.domain.RunSyncUseCase
import dev.faizksen.kursor.domain.SaveAlertRuleUseCase
import dev.faizksen.kursor.domain.SaveAlertRuleUseCaseImpl
import dev.faizksen.kursor.domain.SeedDefaultPairsUseCase
import dev.faizksen.kursor.domain.SeedDefaultPairsUseCaseImpl
import dev.faizksen.kursor.domain.SetAlertEnabledUseCase
import dev.faizksen.kursor.domain.SetAlertEnabledUseCaseImpl
import dev.faizksen.kursor.domain.SetBaseCurrencyUseCase
import dev.faizksen.kursor.domain.SetBaseCurrencyUseCaseImpl
import dev.faizksen.kursor.domain.SetHistoryDepthUseCase
import dev.faizksen.kursor.domain.SetHistoryDepthUseCaseImpl
import dev.faizksen.kursor.domain.SetSparesBatteryUseCase
import dev.faizksen.kursor.domain.SetSparesBatteryUseCaseImpl
import dev.faizksen.kursor.domain.SetSyncIntervalUseCase
import dev.faizksen.kursor.domain.SetSyncIntervalUseCaseImpl
import dev.faizksen.kursor.domain.SetThemeUseCase
import dev.faizksen.kursor.domain.SetThemeUseCaseImpl
import dev.faizksen.kursor.domain.SetWifiOnlyUseCase
import dev.faizksen.kursor.domain.SetWifiOnlyUseCaseImpl
import dev.faizksen.kursor.domain.SyncMissingRatesUseCase
import dev.faizksen.kursor.domain.SyncMissingRatesUseCaseImpl
import dev.faizksen.kursor.domain.UndoDeletedPairUseCase
import dev.faizksen.kursor.domain.UndoDeletedPairUseCaseImpl
import dev.faizksen.kursor.domain.WatchedPairUseCase
import dev.faizksen.kursor.domain.WatchedPairUseCaseImpl
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.bind
import org.koin.dsl.module

val domainModule = module {
    includes(dataModule, dataStoreModule)

    factoryOf(::ObserveWatchlistUseCaseImpl) bind ObserveWatchlistUseCase::class
    factoryOf(::ObserveSyncStateUseCaseImpl) bind ObserveSyncStateUseCase::class
    factoryOf(::ObserveSyncLogUseCaseImpl) bind ObserveSyncLogUseCase::class
    factoryOf(::ObserveSyncQueueUseCaseImpl) bind ObserveSyncQueueUseCase::class
    factoryOf(::ObserveRunUseCaseImpl) bind ObserveRunUseCase::class
    factoryOf(::ObservePairDetailUseCaseImpl) bind ObservePairDetailUseCase::class

    factoryOf(::ObservePairHistoryUseCaseImpl) bind ObservePairHistoryUseCase::class

    factoryOf(::BackfillHistoryUseCaseImpl) bind BackfillHistoryUseCase::class

    factoryOf(::RequestHistoryBackfillUseCaseImpl) bind RequestHistoryBackfillUseCase::class
    factoryOf(::DeletePairUseCaseImpl) bind DeletePairUseCase::class
    factoryOf(::FlipPairUseCaseImpl) bind FlipPairUseCase::class
    factoryOf(::ReorderPairsUseCaseImpl) bind ReorderPairsUseCase::class
    factoryOf(::UndoDeletedPairUseCaseImpl) bind UndoDeletedPairUseCase::class
    factoryOf(::ForgetDeletedPairUseCaseImpl) bind ForgetDeletedPairUseCase::class
    factoryOf(::ObserveDeletedPairUseCaseImpl) bind ObserveDeletedPairUseCase::class
    factoryOf(::ObserveRunAttemptsUseCaseImpl) bind ObserveRunAttemptsUseCase::class
    factoryOf(::RequestManualSyncUseCaseImpl) bind RequestManualSyncUseCase::class
    factoryOf(::RefreshRatesUseCase)
    factoryOf(::RecordSyncRunUseCase)
    factoryOf(::RunSyncUseCase)
    factoryOf(::PruneSyncLogUseCaseImpl) bind PruneSyncLogUseCase::class

    factoryOf(::PruneHistoryUseCaseImpl) bind PruneHistoryUseCase::class

    factoryOf(::ObserveSettingsUseCaseImpl) bind ObserveSettingsUseCase::class
    factoryOf(::SetBaseCurrencyUseCaseImpl) bind SetBaseCurrencyUseCase::class
    factoryOf(::SetSyncIntervalUseCaseImpl) bind SetSyncIntervalUseCase::class
    factoryOf(::SetWifiOnlyUseCaseImpl) bind SetWifiOnlyUseCase::class
    factoryOf(::SetSparesBatteryUseCaseImpl) bind SetSparesBatteryUseCase::class
    factoryOf(::SetHistoryDepthUseCaseImpl) bind SetHistoryDepthUseCase::class
    factoryOf(::SetThemeUseCaseImpl) bind SetThemeUseCase::class
    factoryOf(::ForgetRatesUseCaseImpl) bind ForgetRatesUseCase::class
    factoryOf(::ProviderCandidatesUseCaseImpl) bind ProviderCandidatesUseCase::class
    factoryOf(::ConversionRateUseCaseImpl) bind ConversionRateUseCase::class
    factoryOf(::PickableCurrenciesUseCaseImpl) bind PickableCurrenciesUseCase::class
    factoryOf(::RefreshCatalogueUseCaseImpl) bind RefreshCatalogueUseCase::class
    factoryOf(::AddWatchedPairUseCaseImpl) bind AddWatchedPairUseCase::class
    factoryOf(::WatchedPairUseCaseImpl) bind WatchedPairUseCase::class
    factoryOf(::ChangeProviderUseCaseImpl) bind ChangeProviderUseCase::class
    factoryOf(::SyncMissingRatesUseCaseImpl) bind SyncMissingRatesUseCase::class
    factoryOf(::SeedDefaultPairsUseCaseImpl) bind SeedDefaultPairsUseCase::class
    factoryOf(::ObserveDefaultsSeededUseCaseImpl) bind ObserveDefaultsSeededUseCase::class
    factoryOf(::ResolveMissingProvidersUseCaseImpl) bind ResolveMissingProvidersUseCase::class

    factoryOf(::ObserveAlertRulesUseCaseImpl) bind ObserveAlertRulesUseCase::class
    factoryOf(::ObserveAlertFiresUseCaseImpl) bind ObserveAlertFiresUseCase::class
    factoryOf(::SaveAlertRuleUseCaseImpl) bind SaveAlertRuleUseCase::class
    factoryOf(::SetAlertEnabledUseCaseImpl) bind SetAlertEnabledUseCase::class
    factoryOf(::DeleteAlertRuleUseCaseImpl) bind DeleteAlertRuleUseCase::class
    factoryOf(::CheckAlertsUseCaseImpl) bind CheckAlertsUseCase::class
}
