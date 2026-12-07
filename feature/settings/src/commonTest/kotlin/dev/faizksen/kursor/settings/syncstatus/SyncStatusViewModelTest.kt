package dev.faizksen.kursor.settings.syncstatus

import app.cash.turbine.test
import dev.faizksen.kursor.domain.ObserveSyncLogUseCase
import dev.faizksen.kursor.domain.ObserveSyncQueueUseCase
import dev.faizksen.kursor.domain.RequestManualSyncUseCase
import dev.faizksen.kursor.model.SourceId
import dev.faizksen.kursor.model.SyncQueue
import dev.faizksen.kursor.model.SyncResult
import dev.faizksen.kursor.model.SyncRun
import dev.faizksen.kursor.model.SyncState
import dev.faizksen.kursor.model.SyncTrigger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class SyncStatusViewModelTest {

    private val runs = MutableStateFlow<List<SyncRun>>(emptyList())
    private val periodic = MutableStateFlow(SyncQueue.Idle)
    private val manual = MutableStateFlow(SyncQueue.Idle)
    private var manualSyncCalls = 0
    private var logLimit: Int? = null

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = SyncStatusViewModel(
        requestManualSync = { manualSyncCalls++ },
        observeSyncLog = { limit ->
            logLimit = limit
            runs
        },
        observeSyncQueue = { trigger ->
            when (trigger) {
                SyncTrigger.Periodic -> periodic
                SyncTrigger.Manual, SyncTrigger.PairAdded -> manual
            }
        },
    )

    @Test
    fun `the three sources are collected into content`() = runTest {
        runs.value = listOf(syncRun())
        periodic.value = queue(SyncState.Scheduled, attemptCount = 1)
        manual.value = queue(SyncState.Running, attemptCount = 2)

        assertEquals(SyncStatusUiState.Content(
                periodic = queue(SyncState.Scheduled, attemptCount = 1),
                manual = queue(SyncState.Running, attemptCount = 2),
                runs = listOf(syncRun()),
            ), viewModel().screenState.value)
    }

    @Test
    fun `the periodic and the manual queue do not get mixed up`() = runTest {
        periodic.value = queue(SyncState.Scheduled)
        manual.value = queue(SyncState.Running)

        val state = viewModel().screenState.value as SyncStatusUiState.Content

        assertEquals(SyncState.Scheduled, state.periodic.state)
        assertEquals(SyncState.Running, state.manual.state)
    }

    @Test
    fun `the manual queue alone rebuilds the state`() = runTest {
        viewModel().screenState.test {
            assertEquals(SyncState.Idle, (awaitItem() as SyncStatusUiState.Content).manual.state)

            manual.value = queue(SyncState.Running)

            assertEquals(SyncState.Running, (awaitItem() as SyncStatusUiState.Content).manual.state)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `the periodic queue alone rebuilds the state`() = runTest {
        viewModel().screenState.test {
            assertEquals(SyncState.Idle, (awaitItem() as SyncStatusUiState.Content).periodic.state)

            periodic.value = queue(SyncState.Scheduled)

            assertEquals(SyncState.Scheduled, (awaitItem() as SyncStatusUiState.Content).periodic.state)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `the log alone rebuilds the state`() = runTest {
        viewModel().screenState.test {
            assertTrue((awaitItem() as SyncStatusUiState.Content).runs.isEmpty())

            runs.value = listOf(syncRun())

            assertEquals(
                listOf(syncRun()),
                (awaitItem() as SyncStatusUiState.Content).runs,
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `the log is read in full history depth`() = runTest {
        viewModel()

        assertEquals(50, logLimit)
    }

    @Test
    fun `run sync click reaches the use case`() = runTest {
        viewModel().obtainAction(SyncStatusUiAction.RunSyncClicked)

        assertEquals(1, manualSyncCalls)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `start state is Loading`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val viewModel = viewModel()

        assertEquals(SyncStatusUiState.Loading, viewModel.screenState.value)

        advanceUntilIdle()

        assertIs<SyncStatusUiState.Content>(viewModel.screenState.value)
    }

    private fun queue(state: SyncState, attemptCount: Int = 0) =
        SyncQueue(state = state, nextRunAt = null, attemptCount = attemptCount)

    private fun syncRun(attempt: Int = 1) = SyncRun(
        id = 1,
        sourceId = SourceId.FRANKFURTER,
        trigger = SyncTrigger.Manual,
        startedAt = Instant.parse("2026-10-13T10:00:00Z"),
        finishedAt = Instant.parse("2026-10-13T10:00:02Z"),
        result = SyncResult.Success,
        errorKind = null,
        updatedCount = 4,
        requestedCount = 4,
        attempt = attempt,
    )
}
