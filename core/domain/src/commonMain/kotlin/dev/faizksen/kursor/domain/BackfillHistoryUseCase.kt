package dev.faizksen.kursor.domain

import dev.faizksen.kursor.data.RatesRepository
import dev.faizksen.kursor.datastore.SettingsStore
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.SourceId
import dev.faizksen.kursor.model.SyncOutcome
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlin.time.Clock

fun interface BackfillHistoryUseCase {
    suspend operator fun invoke(pair: CurrencyPair, provider: ProviderKey): SyncOutcome
}

internal class BackfillHistoryUseCaseImpl(
    private val ratesRepository: RatesRepository,
    private val settingsStore: SettingsStore,
    private val clock: Clock,
): BackfillHistoryUseCase {

    override suspend fun invoke(pair: CurrencyPair, provider: ProviderKey): SyncOutcome {
        val today = clock.now().toLocalDate(TimeZone.currentSystemDefault())
        val depth = settingsStore.settings.first().historyDepth

        return ratesRepository.ensureHistoryLoaded(
            sourceId = SourceId.FRANKFURTER,
            pair = pair,
            provider = provider,
            from = today.minus(DatePeriod(days = depth.days)),
            to = today,
        ).outcome
    }
}
