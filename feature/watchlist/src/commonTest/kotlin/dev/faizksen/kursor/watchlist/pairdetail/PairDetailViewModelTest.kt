package dev.faizksen.kursor.watchlist.pairdetail

import app.cash.turbine.test
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.PairHistory
import dev.faizksen.kursor.model.HistoryPeriod
import dev.faizksen.kursor.model.Provider
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.PublishCadence
import dev.faizksen.kursor.model.Rate
import dev.faizksen.kursor.model.RatePoint
import dev.faizksen.kursor.model.SourceId
import dev.faizksen.kursor.model.WatchedPair
import dev.faizksen.kursor.model.WatchedPairDetail
import dev.faizksen.kursor.model.WatchedPairWithRate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class PairDetailViewModelTest {

    private val detail = MutableStateFlow<WatchedPairDetail?>(null)
    private var deletedId: Long? = null
    private var flippedId: Long? = null

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the screen waits before it claims the pair is missing`() = runTest {
        viewModel().screenState.test {
            assertEquals(PairDetailUiState.Loading, awaitItem())
        }
    }

    @Test
    fun `a watched pair arrives with its issuer`() = runTest {
        detail.value = WatchedPairDetail(watched = watched(), provider = NBP)

        viewModel().screenState.test {
            skipItems(1)

            val state = awaitItem() as PairDetailUiState.Watching

            assertEquals("Narodowy Bank Polski", state.provider?.name)
            assertEquals(CurrencyCode("EUR"), state.watched.watchedPair.pair.base)
        }
    }

    @Test
    fun `deleting the pair elsewhere turns the screen into a dead end`() = runTest {
        detail.value = WatchedPairDetail(watched = watched(), provider = NBP)

        viewModel().screenState.test {
            skipItems(2)

            detail.value = null

            assertEquals(PairDetailUiState.Gone, awaitItem())
        }
    }

    @Test
    fun `a new rate reaches the open screen`() = runTest {
        detail.value = WatchedPairDetail(watched = watched(), provider = NBP)

        viewModel().screenState.test {
            skipItems(2)

            detail.value = WatchedPairDetail(
                watched = watched(value = "4.5000"),
                provider = NBP,
            )

            val state = awaitItem() as PairDetailUiState.Watching

            assertEquals(Rate.parse("4.5000"), state.watched.rate?.value)
        }
    }

    @Test
    fun `deleting from the menu removes the pair that was open`() = runTest {
        detail.value = WatchedPairDetail(watched = watched(), provider = NBP)

        val viewModel = viewModel()

        viewModel.screenState.test { skipItems(2) }
        viewModel.obtainAction(PairDetailUiAction.DeleteClicked)
        runCurrent()

        assertEquals(1L, deletedId)
    }

    @Test
    fun `the screen asks to be closed once the pair is gone`() = runTest {
        detail.value = WatchedPairDetail(watched = watched(), provider = NBP)

        val viewModel = viewModel()

        viewModel.effect.test {
            viewModel.obtainAction(PairDetailUiAction.DeleteClicked)

            assertEquals(PairDetailUiEffect.Deleted, awaitItem())
        }
    }

    @Test
    fun `flipping from the menu reaches the pair that is open`() = runTest {
        detail.value = WatchedPairDetail(watched = watched(), provider = NBP)

        val viewModel = viewModel()

        viewModel.obtainAction(PairDetailUiAction.FlipClicked)
        runCurrent()

        assertEquals(1L, flippedId)
    }

    @Test
    fun `a pair whose issuer went quiet says so on the detail screen too`() = runTest {
        detail.value = WatchedPairDetail(
            watched = watched().copy(quiet = true),
            provider = NBP,
        )

        viewModel().screenState.test {
            skipItems(1)

            assertTrue((awaitItem() as PairDetailUiState.Watching).watched.quiet)
        }
    }


    @Test
    fun `the history of the default period is asked for and the backfill requested once`() = runTest {
        detail.value = WatchedPairDetail(watched = watched(), provider = NBP)

        viewModel().screenState.test {
            skipItems(1)

            val state = awaitItem() as PairDetailUiState.Watching

            assertEquals(HistoryPeriod.MONTH, state.period)
            assertEquals(listOf(HistoryPeriod.MONTH), askedPeriods)
            assertEquals(1, backfilled.size)
            assertEquals(PAIR, backfilled.single().first)
            assertEquals(NBP.key, backfilled.single().second)
        }
    }

    @Test
    fun `picking a period asks the history again without asking for another backfill`() = runTest {
        detail.value = WatchedPairDetail(watched = watched(), provider = NBP)

        val viewModel = viewModel()

        runCurrent()
        viewModel.obtainAction(PairDetailUiAction.PeriodPicked(HistoryPeriod.YEAR))
        runCurrent()

        assertEquals(
            HistoryPeriod.YEAR,
            (viewModel.screenState.value as PairDetailUiState.Watching).period,
        )
        assertEquals(listOf(HistoryPeriod.MONTH, HistoryPeriod.YEAR), askedPeriods)
        assertEquals(1, backfilled.size)
    }

    @Test
    fun `the pair is shown before its history has arrived`() = runTest {
        historyFlow = emptyFlow()
        detail.value = WatchedPairDetail(watched = watched(), provider = NBP)

        val viewModel = viewModel()

        runCurrent()

        val state = viewModel.screenState.value as PairDetailUiState.Watching

        assertEquals(null, state.history)
        assertEquals("4.4032", state.watched.rate?.value?.toPlainString())
    }

    @Test
    fun `a flipped pair asks for an inverted history`() = runTest {
        detail.value = WatchedPairDetail(
            watched = watched().let { pair ->
                pair.copy(watchedPair = pair.watchedPair.copy(inverted = true))
            },
            provider = NBP,
        )

        viewModel().screenState.test {
            skipItems(1)
            awaitItem()
        }

        assertEquals(listOf(true), askedInverted)
    }

    @Test
    fun `a pair without an issuer asks for no history`() = runTest {
        detail.value = WatchedPairDetail(
            watched = watched().let { pair ->
                pair.copy(watchedPair = pair.watchedPair.copy(provider = null))
            },
            provider = null,
        )

        viewModel().screenState.test {
            skipItems(1)

            assertEquals(null, (awaitItem() as PairDetailUiState.Watching).history)
        }

        assertTrue(askedPeriods.isEmpty())
        assertTrue(backfilled.isEmpty())
    }

    private fun viewModel() = PairDetailViewModel(
        pairId = 1,
        observePairDetail = { detail },
        observePairHistory = { _, _, period, inverted ->
            askedPeriods += period
            askedInverted += inverted
            historyFlow
        },
        requestHistoryBackfill = { pair, provider -> backfilled += pair to provider },
        deletePair = { id ->
            deletedId = id
            detail.value = null
            PAIR
        },
        flipPair = { id -> flippedId = id },
    )

    private val history = MutableStateFlow(
        PairHistory(
            period = HistoryPeriod.MONTH,
            points = emptyList(),
            shortened = false,
            overPeriod = null,
            sincePreviousPublication = null,
            minimum = null,
            maximum = null,
        )
    )

    private var historyFlow: Flow<PairHistory> = history

    private val askedPeriods = mutableListOf<HistoryPeriod>()

    private val askedInverted = mutableListOf<Boolean>()

    private val backfilled = mutableListOf<Pair<CurrencyPair, ProviderKey>>()

    private fun watched(value: String = "4.4032") = WatchedPairWithRate(
        watchedPair = WatchedPair(
            id = 1,
            pair = CurrencyPair(CurrencyCode("EUR"), CurrencyCode("PLN")),
            provider = NBP.key,
            position = 0,
            addedAt = Instant.parse("2026-11-01T09:00:00Z"),
        ),
        rate = RatePoint(
            date = LocalDate.parse("2026-11-17"),
            value = Rate.parse(value)!!,
            sourceId = SourceId.FRANKFURTER,
            provider = NBP.key,
        ),
    )

    private companion object {
        val PAIR = CurrencyPair(CurrencyCode("EUR"), CurrencyCode("PLN"))

        val NBP = Provider(
            key = ProviderKey("NBP"),
            name = "Narodowy Bank Polski",
            rateType = "official",
            pivotCurrency = CurrencyCode("PLN"),
            cadence = PublishCadence.DAILY,
            latestDate = LocalDate.parse("2026-11-17"),
            dataUrl = null,
        )
    }
}
