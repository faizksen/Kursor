package dev.faizksen.kursor.domain

import dev.faizksen.kursor.data.RatesRepository
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.HistoryPeriod
import dev.faizksen.kursor.model.PairHistory
import dev.faizksen.kursor.model.ProviderKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlin.time.Clock

fun interface ObservePairHistoryUseCase {
    operator fun invoke(
        pair: CurrencyPair,
        provider: ProviderKey,
        period: HistoryPeriod,
        inverted: Boolean,
    ): Flow<PairHistory>
}

internal class ObservePairHistoryUseCaseImpl(
    private val ratesRepository: RatesRepository,
    private val clock: Clock,
): ObservePairHistoryUseCase {

    override fun invoke(
        pair: CurrencyPair,
        provider: ProviderKey,
        period: HistoryPeriod,
        inverted: Boolean,
    ): Flow<PairHistory> {
        val today = clock.now().toLocalDate(TimeZone.currentSystemDefault())
        val from = today.minus(DatePeriod(days = HistoryPeriod.YEAR.days))

        return ratesRepository
            .observeHistory(pair, provider, from)
            .map { points -> historyOf(points.displayedAs(inverted), period, today) }
    }
}
