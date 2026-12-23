package dev.faizksen.kursor.data

import dev.faizksen.kursor.data.mappers.toColumn
import dev.faizksen.kursor.data.mappers.toSourceId
import dev.faizksen.kursor.model.PermanentKind
import dev.faizksen.kursor.model.ProviderAttempt
import dev.faizksen.kursor.model.SyncErrorKind
import dev.faizksen.kursor.model.SyncReport
import dev.faizksen.kursor.model.toSyncErrorKind
import dev.faizksen.kursor.model.SyncOutcome
import dev.faizksen.kursor.database.dao.RatesDao
import dev.faizksen.kursor.database.dao.WatchedPairsDao
import dev.faizksen.kursor.database.entities.RateEntity
import dev.faizksen.kursor.database.entities.WatchedPairEntity
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.Rate
import dev.faizksen.kursor.model.RatePoint
import dev.faizksen.kursor.model.SourceId
import dev.faizksen.kursor.model.WatchedPair
import dev.faizksen.kursor.model.WatchedPairWithRate
import dev.faizksen.kursor.model.WidgetRate
import dev.faizksen.kursor.model.WidgetSnapshot
import dev.faizksen.kursor.network.RatesRemoteSource
import dev.faizksen.kursor.network.model.RemoteRate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlin.time.Clock
import kotlin.time.Instant

interface RatesRepository {
    fun observeWatchlist(): Flow<List<WatchedPairWithRate>>
    fun observeWatchedPair(id: Long): Flow<WatchedPairWithRate?>
    suspend fun refresh(sourceId: SourceId, only: CurrencyPair? = null): SyncReport
    fun observeHistory(
        pair: CurrencyPair,
        provider: ProviderKey,
        from: LocalDate,
    ): Flow<List<RatePoint>>
    suspend fun ensureHistoryLoaded(
        sourceId: SourceId,
        pair: CurrencyPair,
        provider: ProviderKey,
        from: LocalDate,
        to: LocalDate,
    ): SyncReport
    suspend fun pruneHistoryBefore(date: LocalDate)

    suspend fun forgetRates()
    suspend fun peekRate(
        sourceId: SourceId,
        pair: CurrencyPair,
        provider: ProviderKey,
    ): RatePoint?
    suspend fun widgetSnapshot(limit: Int): WidgetSnapshot
}

internal class RatesRepositoryImpl(
    private val ratesDao: RatesDao,
    private val watchedPairsDao: WatchedPairsDao,
    private val sources: Map<SourceId, RatesRemoteSource>,
    private val clock: Clock
): RatesRepository {

    override suspend fun widgetSnapshot(limit: Int): WidgetSnapshot {
        val pairs = watchedPairsDao.getAll().sortedBy { pair -> pair.position }.take(limit)

        if (pairs.isEmpty()) return WidgetSnapshot.Empty

        val recent = ratesDao.twoLatestPerPair()
        val rates = pairs.mapNotNull { pair -> pair.toWidgetRate(recent) }

        return WidgetSnapshot(
            rates = rates,
            updatedAt = rates.maxOfOrNull { rate -> rate.fetchedAt },
        )
    }

    override fun observeWatchlist(): Flow<List<WatchedPairWithRate>> =
        combine(
            watchedPairsDao.observeAll(),
            ratesDao.observeLatestRates()
        ) { pairs, rates ->
            pairs.map { pair ->
                WatchedPairWithRate(
                    watchedPair = pair.toWatchedPair(),
                    rate = rates
                        .filter { rate -> rate.describes(pair) }
                        .firstNotNullOfOrNull { rate -> rate.toRatePoint() }
                )
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeWatchedPair(id: Long): Flow<WatchedPairWithRate?> = watchedPairsDao
        .observeById(id)
        .flatMapLatest { pair ->
            if (pair == null) {
                flowOf(null)
            } else {
                ratesDao
                    .observeLatestRateOf(
                        base = pair.base,
                        quote = pair.quote,
                        provider = pair.provider,
                    )
                    .map { rate ->
                        WatchedPairWithRate(
                            watchedPair = pair.toWatchedPair(),
                            rate = rate?.toRatePoint(),
                        )
                    }
            }
        }

    override fun observeHistory(
        pair: CurrencyPair,
        provider: ProviderKey,
        from: LocalDate,
    ): Flow<List<RatePoint>> = ratesDao
        .observeHistory(
            base = pair.base.code,
            quote = pair.quote.code,
            provider = provider.key,
            from = from.toString(),
        )
        .map { rates -> rates.mapNotNull { rate -> rate.toRatePoint() } }

    override suspend fun ensureHistoryLoaded(
        sourceId: SourceId,
        pair: CurrencyPair,
        provider: ProviderKey,
        from: LocalDate,
        to: LocalDate,
    ): SyncReport {
        val source = sources[sourceId]
            ?: return SyncReport(
                attempts = emptyList(),
                firstFailure = SyncOutcome.Permanent(PermanentKind.UnknownSource),
            )

        val stored = ratesDao
            .ratesOf(pair.base.code, pair.quote.code, provider.key)
            .map { rate -> LocalDate.parse(rate.date) }
        val window = missingWindow(stored, from, to)
            ?: return SyncReport(attempts = emptyList())

        val failures = mutableMapOf<SyncErrorKind, SyncOutcome>()
        val attempt = attempt(provider, listOf(pair), failures) {
            val fetchedAt = clock.now().toEpochMilliseconds()
            val returned = source.range(provider, listOf(pair), window.first, window.second)

            ratesDao.upsertAll(
                returned.map { remote -> remote.toRateEntity(sourceId, provider, fetchedAt) }
            )

            if (returned.isEmpty()) 0 else 1
        }

        return SyncReport(
            attempts = listOf(attempt),
            firstFailure = attempt.errorKind?.let { kind -> failures[kind] },
        )
    }

    override suspend fun peekRate(
        sourceId: SourceId,
        pair: CurrencyPair,
        provider: ProviderKey,
    ): RatePoint? {
        val stored = ratesDao.latestRateOf(pair.base.code, pair.quote.code, provider.key)
            ?.toRatePoint()

        if (stored != null) return stored

        val reversed = ratesDao.latestRateOf(pair.quote.code, pair.base.code, provider.key)
            ?.toRatePoint()
        val inverted = reversed?.value?.inverted()

        if (reversed != null && inverted != null) return reversed.copy(value = inverted)

        val source = sources[sourceId] ?: return null

        return try {
            source.latest(provider, listOf(pair))
                .firstOrNull { remote -> remote.base == pair.base && remote.quote == pair.quote }
                ?.let { remote ->
                    RatePoint(
                        date = remote.date,
                        value = remote.value,
                        sourceId = sourceId,
                        provider = provider,
                    )
                }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            null
        }
    }

    override suspend fun forgetRates() {
        ratesDao.deleteAllRates()
    }

    override suspend fun pruneHistoryBefore(date: LocalDate) {
        ratesDao.deleteRatesOlderThan(date.toString())
    }

    override suspend fun refresh(sourceId: SourceId, only: CurrencyPair?): SyncReport {
        val watched = watchedPairsDao.getAll().map { entity -> entity.toWatchedPair() }
        val selected = if (only == null) watched else watched.filter { it.pair == only }
        val source = sources[sourceId]
            ?: return SyncReport(
                attempts = emptyList(),
                firstFailure = SyncOutcome.Permanent(PermanentKind.UnknownSource),
            )

        val failures = mutableMapOf<SyncErrorKind, SyncOutcome>()
        val attempts = selected
            .groupBy({ it.provider }, { it.pair })
            .map { (provider, pairs) ->
                attempt(provider, pairs, failures) { fetch(source, sourceId, provider, pairs) }
            }

        return SyncReport(
            attempts = attempts,
            firstFailure = attempts
                .firstNotNullOfOrNull { attempt -> attempt.errorKind }
                ?.let { kind -> failures[kind] },
        )
    }

    private suspend fun attempt(
        provider: ProviderKey?,
        pairs: List<CurrencyPair>,
        failures: MutableMap<SyncErrorKind, SyncOutcome>,
        fetch: suspend () -> Int,
    ): ProviderAttempt {
        val startedAt = clock.now()

        return try {
            val covered = fetch()

            ProviderAttempt(
                provider = provider,
                requestedCount = pairs.size,
                coveredCount = covered,
                errorKind = null,
                startedAt = startedAt,
                finishedAt = clock.now(),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            val outcome = e.toSyncOutcome()
            val kind = outcome.toSyncErrorKind() ?: SyncErrorKind.Unknown
            failures[kind] = outcome

            ProviderAttempt(
                provider = provider,
                requestedCount = pairs.size,
                coveredCount = 0,
                errorKind = kind,
                startedAt = startedAt,
                finishedAt = clock.now(),
            )
        }
    }

    private suspend fun fetch(
        source: RatesRemoteSource,
        sourceId: SourceId,
        provider: ProviderKey?,
        pairs: List<CurrencyPair>,
    ): Int {
        val fetchedAt = clock.now().toEpochMilliseconds()
        val returned = source.latest(provider, pairs)

        ratesDao.upsertAll(
            returned.map { remote -> remote.toRateEntity(sourceId, provider, fetchedAt) }
        )

        return pairs.count { pair ->
            returned.any { remote -> remote.base == pair.base && remote.quote == pair.quote }
        }
    }

}

internal fun missingWindow(
    stored: List<LocalDate>,
    from: LocalDate,
    to: LocalDate,
): Pair<LocalDate, LocalDate>? {
    val dates = stored.sorted()
    val earliest = dates.firstOrNull() ?: return from to to
    val latest = dates.last()
    val widestGap = dates
        .zipWithNext { earlier, later -> earlier.daysUntil(later) }
        .maxOrNull()
        ?: 0

    return when {
        from.daysUntil(earliest) > widestGap -> from to to
        latest >= to -> null
        else -> latest to to
    }
}

internal fun RateEntity.describes(pair: WatchedPairEntity): Boolean =
    base == pair.base && quote == pair.quote && provider == pair.provider

internal fun RateEntity.toRatePoint(): RatePoint? {
    val source = sourceId.toSourceId() ?: return null
    val parsed = Rate.parse(value) ?: return null

    return RatePoint(
        date = LocalDate.parse(date),
        value = parsed,
        sourceId = source,
        provider = provider.toProviderKey()
    )
}

internal fun RemoteRate.toRateEntity(
    sourceId: SourceId,
    provider: ProviderKey?,
    fetchedAt: Long,
) = RateEntity(
    base = base.code,
    quote = quote.code,
    date = date.toString(),
    sourceId = sourceId.toColumn(),
    provider = provider.toColumn(),
    value = value.toPlainString(),
    fetchedAt = fetchedAt
)

internal fun WatchedPairEntity.toWatchedPair() = WatchedPair(
    id = id,
    pair = CurrencyPair(
        base = CurrencyCode(base),
        quote = CurrencyCode(quote),
    ),
    provider = provider.toProviderKey(),
    position = position,
    addedAt = Instant.fromEpochMilliseconds(addedAt),
    inverted = inverted,
)

private fun WatchedPairEntity.toWidgetRate(recent: List<RateEntity>): WidgetRate? {
    val points = recent.filter { rate ->
        rate.base == base && rate.quote == quote && rate.provider == provider
    }
    val latest = points.firstOrNull() ?: return null
    val value = Rate.parse(latest.value) ?: return null
    val before = points.getOrNull(1)?.let { point -> Rate.parse(point.value) }
    val shown = if (inverted) value.inverted() ?: return null else value
    val shownBefore = if (inverted) before?.inverted() else before

    return WidgetRate(
        watchedPairId = id,
        pair = if (inverted) {
            CurrencyPair(base = CurrencyCode(quote), quote = CurrencyCode(base))
        } else {
            CurrencyPair(base = CurrencyCode(base), quote = CurrencyCode(quote))
        },
        value = shown,
        deltaPercent = shownBefore?.percentFrom(shown),
        fetchedAt = Instant.fromEpochMilliseconds(latest.fetchedAt),
    )
}

private fun Rate.percentFrom(now: Rate): Double? {
    if (units <= 0) return null

    return (now.units - units) * PercentScale / units
}

private const val PercentScale = 100.0

internal fun String.toProviderKey(): ProviderKey? = takeIf { it.isNotBlank() }?.let(::ProviderKey)

internal fun ProviderKey?.toColumn(): String = this?.key.orEmpty()