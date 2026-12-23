package dev.faizksen.kursor.data

import dev.faizksen.kursor.database.KursorDatabase
import dev.faizksen.kursor.database.dao.RatesDao
import dev.faizksen.kursor.database.dao.WatchedPairsDao
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.Rate
import dev.faizksen.kursor.model.SourceId
import dev.faizksen.kursor.network.model.RemoteRate
import dev.faizksen.kursor.network.model.RemoteSourceException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class HistoryBackfillTest {

    private lateinit var database: KursorDatabase
    private lateinit var ratesDao: RatesDao
    private lateinit var watchedPairsDao: WatchedPairsDao

    private val clock = object : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(5_000L)
    }

    @BeforeTest
    fun setUp() {
        database = testDatabase()
        ratesDao = database.ratesDao
        watchedPairsDao = database.watchedPairsDao
    }

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun anEmptyHistoryIsAskedForTheWholeWindow() = runTest {
        val source = FakeRatesRemoteSource(rangeResult = Result.success(year()))
        val report = repository(source).ensureHistoryLoaded(
            sourceId = SourceId.FRANKFURTER,
            pair = EUR_PLN,
            provider = NBP,
            from = FROM,
            to = TO,
        )

        assertEquals(1, source.rangeCallCount)
        assertEquals(FROM to TO, source.lastRange)
        assertEquals(1, report.coveredCount)
        assertEquals(3, ratesDao.ratesOf("EUR", "PLN", "NBP").size)
    }

    @Test
    fun aSecondOpeningOfTheSamePairAsksForNothing() = runTest {
        val source = FakeRatesRemoteSource(rangeResult = Result.success(year()))
        val repository = repository(source)

        repository.ensureHistoryLoaded(SourceId.FRANKFURTER, EUR_PLN, NBP, FROM, TO)
        repository.ensureHistoryLoaded(SourceId.FRANKFURTER, EUR_PLN, NBP, FROM, TO)

        assertEquals(1, source.rangeCallCount)
    }

    @Test
    fun onlyTheTailIsAskedForWhenTheHistoryReachesBackFarEnough() = runTest {
        val source = FakeRatesRemoteSource(rangeResult = Result.success(year()))
        val repository = repository(source)

        repository.ensureHistoryLoaded(SourceId.FRANKFURTER, EUR_PLN, NBP, FROM, TO)
        repository.ensureHistoryLoaded(
            sourceId = SourceId.FRANKFURTER,
            pair = EUR_PLN,
            provider = NBP,
            from = FROM,
            to = LocalDate.parse("2026-12-11"),
        )

        assertEquals(2, source.rangeCallCount)
        assertEquals(
            LocalDate.parse("2026-12-04") to LocalDate.parse("2026-12-11"),
            source.lastRange,
        )
    }

    @Test
    fun aWiderPeriodAsksForTheWholeWindowAgain() = runTest {
        val source = FakeRatesRemoteSource(rangeResult = Result.success(year()))
        val repository = repository(source)

        repository.ensureHistoryLoaded(SourceId.FRANKFURTER, EUR_PLN, NBP, FROM, TO)
        repository.ensureHistoryLoaded(
            sourceId = SourceId.FRANKFURTER,
            pair = EUR_PLN,
            provider = NBP,
            from = LocalDate.parse("2025-12-05"),
            to = TO,
        )

        assertEquals(LocalDate.parse("2025-12-05") to TO, source.lastRange)
    }

    @Test
    fun overlappingWindowsDoNotDoubleTheStoredPoints() = runTest {
        val source = FakeRatesRemoteSource(rangeResult = Result.success(year()))
        val repository = repository(source)

        repository.ensureHistoryLoaded(SourceId.FRANKFURTER, EUR_PLN, NBP, FROM, TO)
        repository.ensureHistoryLoaded(
            sourceId = SourceId.FRANKFURTER,
            pair = EUR_PLN,
            provider = NBP,
            from = LocalDate.parse("2025-12-05"),
            to = TO,
        )

        assertEquals(3, ratesDao.ratesOf("EUR", "PLN", "NBP").size)
    }

    @Test
    fun aFailedBackfillIsReportedAndStoresNothing() = runTest {
        val source = FakeRatesRemoteSource(
            rangeResult = Result.failure(RemoteSourceException.NoNetwork(null)),
        )

        val report = repository(source).ensureHistoryLoaded(
            sourceId = SourceId.FRANKFURTER,
            pair = EUR_PLN,
            provider = NBP,
            from = FROM,
            to = TO,
        )

        assertNotNull(report.firstFailure)
        assertEquals(0, report.coveredCount)
        assertTrue(ratesDao.ratesOf("EUR", "PLN", "NBP").isEmpty())
    }

    @Test
    fun anUnknownSourceIsNotAsked() = runTest {
        val source = FakeRatesRemoteSource(rangeResult = Result.success(year()))

        val report = repository(source).ensureHistoryLoaded(
            sourceId = SourceId.CBR,
            pair = EUR_PLN,
            provider = NBP,
            from = FROM,
            to = TO,
        )

        assertEquals(0, source.rangeCallCount)
        assertNotNull(report.firstFailure)
    }

    @Test
    fun theSeriesIsObservedOldestFirstFromTheGivenDate() = runTest {
        val source = FakeRatesRemoteSource(rangeResult = Result.success(year()))
        val repository = repository(source)

        repository.ensureHistoryLoaded(SourceId.FRANKFURTER, EUR_PLN, NBP, FROM, TO)

        val series = repository
            .observeHistory(EUR_PLN, NBP, from = LocalDate.parse("2026-12-01"))
            .first()

        assertEquals(
            listOf(LocalDate.parse("2026-12-01"), LocalDate.parse("2026-12-04")),
            series.map { point -> point.date },
        )
        assertEquals(Rate.parse("4.2718"), series.last().value)
    }

    @Test
    fun pruningKeepsTheSeriesInsideTheKeptDepth() = runTest {
        val source = FakeRatesRemoteSource(rangeResult = Result.success(year()))
        val repository = repository(source)

        repository.ensureHistoryLoaded(SourceId.FRANKFURTER, EUR_PLN, NBP, FROM, TO)
        repository.pruneHistoryBefore(LocalDate.parse("2026-12-01"))

        assertEquals(
            listOf("2026-12-01", "2026-12-04"),
            ratesDao.ratesOf("EUR", "PLN", "NBP").map { rate -> rate.date }.sorted(),
        )
    }

    @Test
    fun aHolidayGapAtTheStartOfTheSeriesIsNotMistakenForMissingHistory() {
        val dates = listOf("2026-12-24", "2027-01-06", "2027-01-07", "2027-01-08")
            .map(LocalDate::parse)

        assertNull(
            missingWindow(
                stored = dates,
                from = LocalDate.parse("2026-12-18"),
                to = LocalDate.parse("2027-01-08"),
            )
        )
    }

    @Test
    fun aSeriesOfOnePointIsAskedForTheWholeWindow() {
        assertEquals(
            LocalDate.parse("2026-11-26") to LocalDate.parse("2026-12-04"),
            missingWindow(
                stored = listOf(LocalDate.parse("2026-12-04")),
                from = LocalDate.parse("2026-11-26"),
                to = LocalDate.parse("2026-12-04"),
            )
        )
    }

    private fun repository(source: FakeRatesRemoteSource) = RatesRepositoryImpl(
        ratesDao = ratesDao,
        watchedPairsDao = watchedPairsDao,
        sources = mapOf(source.id to source),
        clock = clock,
    )

    private fun year() = listOf(
        remote("2026-11-27", "4.3008"),
        remote("2026-12-01", "4.2896"),
        remote("2026-12-04", "4.2718"),
    )

    private fun remote(date: String, value: String) = RemoteRate(
        base = CurrencyCode("EUR"),
        quote = CurrencyCode("PLN"),
        date = LocalDate.parse(date),
        value = Rate.parse(value)!!,
    )

    private companion object {
        val EUR_PLN = CurrencyPair(CurrencyCode("EUR"), CurrencyCode("PLN"))
        val NBP = ProviderKey("NBP")
        val FROM = LocalDate.parse("2026-11-26")
        val TO = LocalDate.parse("2026-12-04")
    }
}
