package dev.faizksen.kursor.settings.rundetail

import app.cash.turbine.test
import dev.faizksen.kursor.model.ProviderAttempt
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.SourceId
import dev.faizksen.kursor.model.SyncErrorKind
import dev.faizksen.kursor.model.SyncResult
import dev.faizksen.kursor.model.SyncRun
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
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class RunDetailViewModelTest {

    private val run = MutableStateFlow<SyncRun?>(RUN)
    private val attempts = MutableStateFlow<List<ProviderAttempt>>(emptyList())
    private val askedFor = mutableListOf<Long>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the run arrives with every issuer it asked`() = runTest {
        attempts.value = listOf(attempt(NBP), attempt(ECB))

        assertEquals(RunDetailUiState.Content(run = RUN, attempts = listOf(attempt(NBP), attempt(ECB))), viewModel().screenState.value)
    }

    @Test
    fun `a run recorded before attempts were kept shows none`() = runTest {
        assertEquals(RunDetailUiState.Content(run = RUN, attempts = emptyList()), viewModel().screenState.value)
    }

    @Test
    fun `a run pruned while the screen was open turns it into a dead end`() = runTest {
        val viewModel = viewModel()

        viewModel.screenState.test {
            assertIs<RunDetailUiState.Content>(awaitItem())

            run.value = null

            assertEquals(RunDetailUiState.Gone, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `an attempt recorded after the screen opened reaches it`() = runTest {
        val viewModel = viewModel()

        viewModel.screenState.test {
            assertTrue((awaitItem() as RunDetailUiState.Content).attempts.isEmpty())

            attempts.value = listOf(attempt(NBP))

            assertEquals(
                listOf(attempt(NBP)),
                (awaitItem() as RunDetailUiState.Content).attempts,
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a run that changes while the screen is open reaches it`() = runTest {
        val viewModel = viewModel()

        viewModel.screenState.test {
            skipItems(1)

            run.value = RUN.copy(result = SyncResult.Failed, errorKind = SyncErrorKind.Timeout)

            assertEquals(SyncResult.Failed, (awaitItem() as RunDetailUiState.Content).run.result)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `the run and its attempts are read for the same id`() = runTest {
        viewModel()

        assertEquals(listOf(RUN_ID, RUN_ID), askedFor)
    }

    @Test
    fun `an unknown run is a dead end from the start`() = runTest {
        run.value = null

        assertEquals(RunDetailUiState.Gone, viewModel().screenState.value)
    }

    @Test
    fun `a failed issuer keeps its reason on the screen`() = runTest {
        attempts.value = listOf(attempt(NBP, errorKind = SyncErrorKind.RateLimited))

        val state = viewModel().screenState.value as RunDetailUiState.Content

        assertEquals(SyncErrorKind.RateLimited, state.attempts.single().errorKind)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `start state is Loading`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val viewModel = viewModel()

        assertEquals(RunDetailUiState.Loading, viewModel.screenState.value)

        advanceUntilIdle()

        assertIs<RunDetailUiState.Content>(viewModel.screenState.value)
    }

    private fun viewModel() = RunDetailViewModel(
        runId = RUN_ID,
        observeRun = { id ->
            askedFor += id
            run
        },
        observeRunAttempts = { id ->
            askedFor += id
            attempts
        },
    )

    private fun attempt(
        provider: ProviderKey,
        errorKind: SyncErrorKind? = null,
    ) = ProviderAttempt(
        provider = provider,
        requestedCount = 1,
        coveredCount = if (errorKind == null) 1 else 0,
        errorKind = errorKind,
        startedAt = START,
        finishedAt = START + 1.seconds,
    )

    private companion object {
        const val RUN_ID = 3L

        val NBP = ProviderKey("NBP")
        val ECB = ProviderKey("ECB")

        val START = Instant.parse("2026-11-18T12:00:00Z")

        val RUN = SyncRun(
            id = RUN_ID,
            sourceId = SourceId.FRANKFURTER,
            trigger = SyncTrigger.Periodic,
            startedAt = START,
            finishedAt = START + 2.seconds,
            result = SyncResult.Success,
            errorKind = null,
            updatedCount = 4,
            requestedCount = 5,
            attempt = 1,
        )
    }
}
