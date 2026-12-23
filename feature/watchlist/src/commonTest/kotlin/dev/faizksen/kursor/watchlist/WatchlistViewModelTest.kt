package dev.faizksen.kursor.watchlist

import app.cash.turbine.test
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.Rate
import dev.faizksen.kursor.model.RatePoint
import dev.faizksen.kursor.model.SourceId
import dev.faizksen.kursor.model.SyncRun
import dev.faizksen.kursor.model.SyncState
import dev.faizksen.kursor.model.WatchedPair
import dev.faizksen.kursor.model.WatchedPairWithRate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class WatchlistViewModelTest {

    private val pairs = MutableStateFlow<List<WatchedPairWithRate>>(emptyList())
    private val runs = MutableStateFlow<List<SyncRun>>(emptyList())
    private val syncState = MutableStateFlow(SyncState.Idle)
    private var manualSyncCalls = 0
    private var logLimit: Int? = null
    private val seeded = MutableStateFlow(true)
    private val deleted = MutableStateFlow<CurrencyPair?>(null)
    private var undoCalls = 0
    private var forgetCalls = 0
    private var reordered: List<Long>? = null

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `a deleted pair is offered back until something decides`() = runTest {
        deleted.value = CurrencyPair(CurrencyCode("EUR"), CurrencyCode("PLN"))

        viewModel().deletedPair.test {
            assertEquals(CurrencyCode("PLN"), awaitItem()?.quote)
        }
    }

    @Test
    fun `tapping undo restores the pair`() = runTest {
        val viewModel = viewModel()

        viewModel.obtainAction(WatchlistUiAction.UndoDeleteClicked)
        runCurrent()

        assertEquals(1, undoCalls)
    }

    @Test
    fun `letting the snackbar go makes the deletion final`() = runTest {
        val viewModel = viewModel()

        viewModel.obtainAction(WatchlistUiAction.DeleteNoticeDismissed)

        assertEquals(1, forgetCalls)
        assertEquals(0, undoCalls)
    }

    private fun viewModel() = WatchlistViewModel(
        watchlistUseCase = { pairs },
        requestManualSync = { manualSyncCalls++ },
        reorderPairs = { ids -> reordered = ids },
        undoDeletedPair = {
            undoCalls++
            true
        },
        forgetDeletedPair = { forgetCalls++ },
        observeDeletedPair = { deleted },
        observeSyncState = { syncState },
        observeSyncLog = { limit ->
            logLimit = limit
            runs
        },
        observeDefaultsSeeded = { seeded },
    )

    private fun watchedPair(id: Long = 1, base: String = "EUR", quote: String = "RUB") =
        WatchedPairWithRate(
            watchedPair = WatchedPair(
                id = id,
                pair = CurrencyPair(CurrencyCode(base), CurrencyCode(quote)),
                provider = ProviderKey("CBR"),
                position = 0,
                addedAt = Instant.parse("2026-10-13T10:00:00Z"),
            ),
            rate = RatePoint(
                date = LocalDate(2026, 10, 13),
                value = Rate.parse("95.42")!!,
                sourceId = SourceId.FRANKFURTER,
                provider = ProviderKey("CBR")
            )
        )

    @Test
    fun `pairs in watchlist produce results`() = runTest {
        pairs.value = listOf(watchedPair())

        viewModel().screenState.test {
            assertEquals(
                WatchlistUiState.Results(
                    lastUpdate = LastUpdate.Empty,
                    pairs = listOf(watchedPair()),
                ),
                awaitItem(),
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `empty pairs in watchlist produce Empty`() = runTest {
        assertEquals(WatchlistUiState.Empty, viewModel().screenState.value)
    }

    @Test
    fun `an empty watchlist before seeding is still loading`() = runTest {
        seeded.value = false

        viewModel().screenState.test {
            assertEquals(WatchlistUiState.Loading, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `an empty watchlist after seeding is empty on purpose`() = runTest {
        seeded.value = true

        viewModel().screenState.test {
            assertEquals(WatchlistUiState.Empty, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `refresh click increase manualSyncCalls`() = runTest {
        val viewModel = viewModel()
        viewModel.obtainAction(WatchlistUiAction.RefreshClicked)
        assertEquals(1, manualSyncCalls)
    }

    @Test
    fun `view model request only last run`() = runTest {
        viewModel()
        assertEquals(1, logLimit)
    }

    @Test
    fun `emit pairs produce Results`() = runTest {
        viewModel().screenState.test {
            assertEquals(WatchlistUiState.Empty, awaitItem())
            pairs.value = listOf(watchedPair())
            assertEquals(
                WatchlistUiState.Results(
                    lastUpdate = LastUpdate.Empty,
                    pairs = listOf(watchedPair()),
                ),
                awaitItem(),
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `syncState emit change only lastUpdate`() = runTest {
        pairs.value = listOf(watchedPair())

        viewModel().screenState.test {
            assertEquals(
                WatchlistUiState.Results(
                    lastUpdate = LastUpdate.Empty,
                    pairs = listOf(watchedPair()),
                ),
                awaitItem(),
            )
            syncState.value = SyncState.Running
            assertEquals(
                WatchlistUiState.Results(
                    lastUpdate = LastUpdate.Progress(0),
                    pairs = listOf(watchedPair()),
                ),
                awaitItem(),
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `start state is Loading`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val viewModel = viewModel()
        assertEquals(WatchlistUiState.Loading, viewModel.screenState.value)
        advanceUntilIdle()
        assertEquals(WatchlistUiState.Empty, viewModel.screenState.value)
    }
}
