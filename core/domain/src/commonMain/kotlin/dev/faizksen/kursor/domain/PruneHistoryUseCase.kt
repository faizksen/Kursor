package dev.faizksen.kursor.domain

import dev.faizksen.kursor.data.RatesRepository
import dev.faizksen.kursor.datastore.SettingsStore
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlin.time.Clock

fun interface PruneHistoryUseCase {
    suspend operator fun invoke()
}

internal class PruneHistoryUseCaseImpl(
    private val ratesRepository: RatesRepository,
    private val settingsStore: SettingsStore,
    private val clock: Clock,
): PruneHistoryUseCase {

    override suspend fun invoke() {
        val today = clock.now().toLocalDate(TimeZone.currentSystemDefault())
        val depth = settingsStore.settings.first().historyDepth

        ratesRepository.pruneHistoryBefore(today.minus(DatePeriod(days = depth.days)))
    }
}
