package dev.faizksen.kursor.domain

import dev.faizksen.kursor.data.RatesRepository
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlin.time.Clock

fun interface PruneHistoryUseCase {
    suspend operator fun invoke()
}

internal class PruneHistoryUseCaseImpl(
    private val ratesRepository: RatesRepository,
    private val clock: Clock,
): PruneHistoryUseCase {

    override suspend fun invoke() {
        val today = clock.now().toLocalDate(TimeZone.currentSystemDefault())

        ratesRepository.pruneHistoryBefore(today.minus(DatePeriod(days = HISTORY_DEPTH.days)))
    }
}
