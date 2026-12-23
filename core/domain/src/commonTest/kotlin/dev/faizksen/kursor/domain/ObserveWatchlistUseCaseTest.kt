package dev.faizksen.kursor.domain

import dev.faizksen.kursor.data.CatalogueRepository
import dev.faizksen.kursor.data.RatesRepository
import dev.faizksen.kursor.model.WidgetSnapshot
import dev.faizksen.kursor.model.Currency
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.Provider
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.PublishCadence
import dev.faizksen.kursor.model.Rate
import dev.faizksen.kursor.model.RatePoint
import dev.faizksen.kursor.model.SourceId
import dev.faizksen.kursor.model.SyncReport
import dev.faizksen.kursor.model.WatchedPair
import dev.faizksen.kursor.model.WatchedPairWithRate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class ObserveWatchlistUseCaseTest {

    private val zone = TimeZone.currentSystemDefault()

    private val clock = object : Clock {
        override fun now(): Instant = NOW
    }

    private val today = NOW.toLocalDate(zone)

    private val watchlist = MutableStateFlow<List<WatchedPairWithRate>>(emptyList())

    private val ratesRepository = object : RatesRepository {
        override fun observeWatchlist(): Flow<List<WatchedPairWithRate>> = watchlist

        override fun observeWatchedPair(id: Long): Flow<WatchedPairWithRate?> =
            error("not used")

        override suspend fun refresh(sourceId: SourceId, only: CurrencyPair?): SyncReport =
            SyncReport(attempts = emptyList(), firstFailure = null)
        override fun observeHistory(
            pair: CurrencyPair,
            provider: ProviderKey,
            from: LocalDate,
        ): Flow<List<RatePoint>> = flowOf(emptyList())

        override suspend fun ensureHistoryLoaded(
            sourceId: SourceId,
            pair: CurrencyPair,
            provider: ProviderKey,
            from: LocalDate,
            to: LocalDate,
        ): SyncReport = SyncReport(attempts = emptyList())

        override suspend fun forgetRates() = error("not used")

        override suspend fun pruneHistoryBefore(date: LocalDate) = Unit

        override suspend fun peekRate(
            sourceId: SourceId,
            pair: CurrencyPair,
            provider: ProviderKey,
        ): RatePoint? = error("not used")

        override suspend fun widgetSnapshot(limit: Int): WidgetSnapshot = error("not used")
    }

    private val catalogue = object : CatalogueRepository {
        var known: List<Provider> = listOf(NBP, ECB)
        val askedFor = mutableListOf<List<ProviderKey>>()

        override suspend fun fetchedAt(): Instant? = null
        override suspend fun refresh() = Unit
        override suspend fun fiatCurrencies(): List<Currency> = emptyList()
        override suspend fun providersFor(pair: CurrencyPair): List<Provider> = emptyList()

        override suspend fun providers(keys: List<ProviderKey>): List<Provider> {
            askedFor += keys
            return known.filter { provider -> provider.key in keys }
        }
    }

    private val observeWatchlist = ObserveWatchlistUseCaseImpl(
        ratesRepository = ratesRepository,
        catalogueRepository = catalogue,
        clock = clock,
    )

    @Test
    fun anIssuerThatPublishedTodayIsNotQuiet() = runTest {
        watchlist.value = listOf(watched(NBP.key, ratedOn = today))

        assertFalse(observeWatchlist().first().single().quiet)
    }

    @Test
    fun aDailyIssuerAtTheEdgeOfItsToleranceIsNotQuiet() = runTest {
        watchlist.value = listOf(watched(NBP.key, ratedOn = daysAgo(4)))

        assertFalse(observeWatchlist().first().single().quiet)
    }

    @Test
    fun aDailyIssuerPastItsToleranceHasGoneQuiet() = runTest {
        watchlist.value = listOf(watched(NBP.key, ratedOn = daysAgo(5)))

        assertTrue(observeWatchlist().first().single().quiet)
    }

    @Test
    fun aWeeklyIssuerIsGivenAWiderTolerance() = runTest {
        catalogue.known = listOf(NBP.copy(cadence = PublishCadence.WEEKLY))
        watchlist.value = listOf(watched(NBP.key, ratedOn = daysAgo(5)))

        assertFalse(observeWatchlist().first().single().quiet)
    }

    @Test
    fun aPairWithoutARateIsJudgedByTheDayItWasAdded() = runTest {
        watchlist.value = listOf(watched(NBP.key, ratedOn = null, addedOn = daysAgo(10)))

        assertTrue(observeWatchlist().first().single().quiet)
    }

    @Test
    fun aPairAddedTodayWithoutARateIsNotQuietYet() = runTest {
        watchlist.value = listOf(watched(NBP.key, ratedOn = null, addedOn = today))

        assertFalse(observeWatchlist().first().single().quiet)
    }

    @Test
    fun aPairWithoutAnIssuerIsJudgedAtTheDailyTolerance() = runTest {
        watchlist.value = listOf(
            watched(provider = null, ratedOn = daysAgo(5)),
            watched(provider = null, ratedOn = daysAgo(4)),
        )

        val result = observeWatchlist().first()

        assertTrue(result[0].quiet)
        assertFalse(result[1].quiet)
    }

    @Test
    fun aPairWithoutAnIssuerAsksTheCatalogueNothing() = runTest {
        watchlist.value = listOf(watched(provider = null, ratedOn = today))

        observeWatchlist().first()

        assertEquals(emptyList(), catalogue.askedFor)
    }

    @Test
    fun anEmptyWatchlistAsksTheCatalogueNothing() = runTest {
        watchlist.value = emptyList()

        assertEquals(emptyList(), observeWatchlist().first())
        assertEquals(emptyList(), catalogue.askedFor)
    }

    @Test
    fun anIssuerMissingFromTheCatalogueIsJudgedAtTheDailyTolerance() = runTest {
        catalogue.known = emptyList()
        watchlist.value = listOf(watched(NBP.key, ratedOn = daysAgo(5)))

        assertTrue(observeWatchlist().first().single().quiet)
    }

    @Test
    fun theCatalogueIsAskedOncePerIssuerNoMatterHowManyPairsUseIt() = runTest {
        watchlist.value = listOf(
            watched(NBP.key, ratedOn = today),
            watched(NBP.key, ratedOn = today),
            watched(ECB.key, ratedOn = today),
        )

        observeWatchlist().first()

        assertEquals(listOf(listOf(NBP.key, ECB.key)), catalogue.askedFor)
    }

    @Test
    fun everyPairSurvivesWithItsRateUntouched() = runTest {
        val pairs = listOf(watched(NBP.key, ratedOn = today), watched(ECB.key, ratedOn = today))
        watchlist.value = pairs

        val result = observeWatchlist().first()

        assertEquals(pairs.map { pair -> pair.watchedPair }, result.map { pair -> pair.watchedPair })
        assertEquals(pairs.map { pair -> pair.rate }, result.map { pair -> pair.rate })
    }

    @Test
    fun aNewWatchlistIsJudgedAgain() = runTest {
        watchlist.value = listOf(watched(NBP.key, ratedOn = today))
        assertFalse(observeWatchlist().first().single().quiet)

        watchlist.value = listOf(watched(NBP.key, ratedOn = daysAgo(5)))
        assertTrue(observeWatchlist().first().single().quiet)
    }

    private fun daysAgo(days: Int): LocalDate = today.minus(DatePeriod(days = days))

    private fun watched(
        provider: ProviderKey?,
        ratedOn: LocalDate?,
        addedOn: LocalDate = today,
    ) = WatchedPairWithRate(
        watchedPair = WatchedPair(
            id = 1,
            pair = CurrencyPair(CurrencyCode("EUR"), CurrencyCode("PLN")),
            provider = provider,
            position = 0,
            addedAt = addedOn.atStartOfDayIn(zone) + 1.hours,
        ),
        rate = ratedOn?.let { date ->
            RatePoint(
                date = date,
                value = Rate.parse("4.2718")!!,
                sourceId = SourceId.FRANKFURTER,
                provider = provider,
            )
        },
    )

    private companion object {
        val NOW = Instant.parse("2026-11-18T12:00:00Z")

        val NBP = Provider(
            key = ProviderKey("NBP"),
            name = "Narodowy Bank Polski",
            rateType = "average rate",
            pivotCurrency = CurrencyCode("PLN"),
            cadence = PublishCadence.DAILY,
            latestDate = null,
            dataUrl = null,
        )

        val ECB = NBP.copy(
            key = ProviderKey("ECB"),
            name = "European Central Bank",
            pivotCurrency = CurrencyCode("EUR"),
        )
    }
}
