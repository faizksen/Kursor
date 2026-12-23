package dev.faizksen.kursor.domain

import dev.faizksen.kursor.data.AlertsRepository
import dev.faizksen.kursor.data.RatesRepository
import dev.faizksen.kursor.model.AlertDirection
import dev.faizksen.kursor.model.AlertFire
import dev.faizksen.kursor.model.AlertMode
import dev.faizksen.kursor.model.AlertRule
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.Rate
import dev.faizksen.kursor.model.RatePoint
import dev.faizksen.kursor.model.SourceId
import dev.faizksen.kursor.model.SyncReport
import dev.faizksen.kursor.model.WatchedPair
import dev.faizksen.kursor.model.WatchedPairWithRate
import dev.faizksen.kursor.model.WidgetSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private val EUR = CurrencyCode("EUR")
private val PLN = CurrencyCode("PLN")
private val NBP = ProviderKey("NBP")
private val Now = Instant.fromEpochMilliseconds(1_700_000_000_000)

class CheckAlertsUseCaseTest {

    private var rules: List<AlertRule> = emptyList()
    private var watchlist: List<WatchedPairWithRate> = emptyList()
    private var recorded: List<Pair<Long, Rate>> = emptyList()

    private val alertsRepository = object : AlertsRepository {
        override fun observeRules(): Flow<List<AlertRule>> = error("not used")

        override fun observeFires(limit: Int): Flow<List<AlertFire>> = error("not used")

        override suspend fun enabledRules(): List<AlertRule> = rules

        override suspend fun save(
            id: Long?,
            watchedPairId: Long,
            direction: AlertDirection,
            threshold: Rate,
            mode: AlertMode,
            enabled: Boolean,
        ): Long = error("not used")

        override suspend fun setEnabled(id: Long, enabled: Boolean) = error("not used")

        override suspend fun delete(id: Long) = error("not used")

        override suspend fun recordFire(rule: AlertRule, value: Rate, firedAt: Instant) {
            recorded = recorded + (rule.id to value)
        }
    }

    private val ratesRepository = object : RatesRepository {
        override fun observeWatchlist(): Flow<List<WatchedPairWithRate>> = flowOf(watchlist)

        override fun observeWatchedPair(id: Long): Flow<WatchedPairWithRate?> = error("not used")

        override suspend fun refresh(sourceId: SourceId, only: CurrencyPair?): SyncReport =
            error("not used")

        override fun observeHistory(
            pair: CurrencyPair,
            provider: ProviderKey,
            from: LocalDate,
        ): Flow<List<RatePoint>> = error("not used")

        override suspend fun ensureHistoryLoaded(
            sourceId: SourceId,
            pair: CurrencyPair,
            provider: ProviderKey,
            from: LocalDate,
            to: LocalDate,
        ): SyncReport = error("not used")

        override suspend fun forgetRates() = error("not used")

        override suspend fun pruneHistoryBefore(date: LocalDate) = error("not used")

        override suspend fun peekRate(
            sourceId: SourceId,
            pair: CurrencyPair,
            provider: ProviderKey,
        ): RatePoint? = error("not used")

        override suspend fun widgetSnapshot(limit: Int): WidgetSnapshot = error("not used")
    }

    private fun useCase(now: Instant = Now) = CheckAlertsUseCaseImpl(
        alertsRepository = alertsRepository,
        ratesRepository = ratesRepository,
        clock = object : Clock {
            override fun now(): Instant = now
        },
    )

    private fun rule(
        id: Long = 1,
        direction: AlertDirection = AlertDirection.ABOVE,
        threshold: String = "4.3",
        mode: AlertMode = AlertMode.REPEAT,
        lastFiredAt: Instant? = null,
    ) = AlertRule(
        id = id,
        watchedPairId = id,
        pair = CurrencyPair(EUR, PLN),
        provider = NBP,
        direction = direction,
        threshold = checkNotNull(Rate.parse(threshold)),
        enabled = true,
        mode = mode,
        lastFiredAt = lastFiredAt,
    )

    private fun watched(id: Long = 1, value: String?) = WatchedPairWithRate(
        watchedPair = WatchedPair(
            id = id,
            pair = CurrencyPair(EUR, PLN),
            provider = NBP,
            position = 0,
            addedAt = Now,
        ),
        rate = value?.let { text ->
            RatePoint(
                date = LocalDate(2026, 12, 23),
                value = checkNotNull(Rate.parse(text)),
                sourceId = SourceId.FRANKFURTER,
                provider = NBP,
            )
        },
    )

    @Test
    fun `a rate above the threshold fires`() = runTest {
        rules = listOf(rule())
        watchlist = listOf(watched(value = "4.3125"))

        val fires = useCase().invoke()

        assertEquals(1, fires.size)
        assertEquals(checkNotNull(Rate.parse("4.3125")), fires.single().fire.value)
        assertEquals(listOf(1L to checkNotNull(Rate.parse("4.3125"))), recorded)
    }

    @Test
    fun `a rate under the threshold stays quiet`() = runTest {
        rules = listOf(rule())
        watchlist = listOf(watched(value = "4.2718"))

        assertTrue(useCase().invoke().isEmpty())
        assertTrue(recorded.isEmpty())
    }

    @Test
    fun `the threshold itself counts as reached`() = runTest {
        rules = listOf(rule(threshold = "4.3"))
        watchlist = listOf(watched(value = "4.3"))

        assertEquals(1, useCase().invoke().size)
    }

    @Test
    fun `a rule below fires when the rate drops`() = runTest {
        rules = listOf(rule(direction = AlertDirection.BELOW, threshold = "90"))
        watchlist = listOf(watched(value = "89.4"))

        assertEquals(1, useCase().invoke().size)
    }

    @Test
    fun `a rule that fired within the hour stays silent`() = runTest {
        rules = listOf(rule(lastFiredAt = Now - 30.minutes))
        watchlist = listOf(watched(value = "4.5"))

        assertTrue(useCase().invoke().isEmpty())
        assertTrue(recorded.isEmpty())
    }

    @Test
    fun `a rule that fired long ago fires again`() = runTest {
        rules = listOf(rule(lastFiredAt = Now - 90.minutes))
        watchlist = listOf(watched(value = "4.5"))

        assertEquals(1, useCase().invoke().size)
    }

    @Test
    fun `a pair without a rate is skipped`() = runTest {
        rules = listOf(rule())
        watchlist = listOf(watched(value = null))

        assertTrue(useCase().invoke().isEmpty())
    }

    @Test
    fun `nothing happens without rules`() = runTest {
        rules = emptyList()
        watchlist = listOf(watched(value = "4.5"))

        assertTrue(useCase().invoke().isEmpty())
    }

    @Test
    fun `a paused rule stays quiet for a day`() = runTest {
        rules = listOf(
            rule(mode = AlertMode.PAUSE, lastFiredAt = Now - 3.hours),
        )
        watchlist = listOf(watched(value = "4.3125"))

        assertTrue(useCase().invoke().isEmpty())
    }

    @Test
    fun `a paused rule speaks up after a day`() = runTest {
        rules = listOf(
            rule(mode = AlertMode.PAUSE, lastFiredAt = Now - 25.hours),
        )
        watchlist = listOf(watched(value = "4.3125"))

        assertEquals(1, useCase().invoke().size)
    }

    @Test
    fun `a rule that fires once says it was switched off`() = runTest {
        rules = listOf(rule(mode = AlertMode.ONCE))
        watchlist = listOf(watched(value = "4.3125"))

        assertTrue(useCase().invoke().single().switchedOff)
    }
}
