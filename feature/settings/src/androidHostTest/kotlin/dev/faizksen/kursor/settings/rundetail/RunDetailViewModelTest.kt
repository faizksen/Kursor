package dev.faizksen.kursor.settings.rundetail

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import dev.faizksen.kursor.model.ProviderAttempt
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.SourceId
import dev.faizksen.kursor.model.SyncErrorKind
import dev.faizksen.kursor.model.SyncResult
import dev.faizksen.kursor.model.SyncRun
import dev.faizksen.kursor.model.SyncTrigger
import dev.faizksen.kursor.testing.MainDispatcherRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class RunDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val run = MutableStateFlow<SyncRun?>(RUN)
    private val attempts = MutableStateFlow<List<ProviderAttempt>>(emptyList())
    private val askedFor = mutableListOf<Long>()

    @Test
    fun `the run arrives with every issuer it asked`() = runTest {
        attempts.value = listOf(attempt(NBP), attempt(ECB))

        assertThat(viewModel().screenState.value).isEqualTo(
            RunDetailUiState.Content(run = RUN, attempts = listOf(attempt(NBP), attempt(ECB)))
        )
    }

    @Test
    fun `a run recorded before attempts were kept shows none`() = runTest {
        assertThat(viewModel().screenState.value)
            .isEqualTo(RunDetailUiState.Content(run = RUN, attempts = emptyList()))
    }

    @Test
    fun `a run pruned while the screen was open turns it into a dead end`() = runTest {
        val viewModel = viewModel()

        viewModel.screenState.test {
            assertThat(awaitItem()).isInstanceOf(RunDetailUiState.Content::class.java)

            run.value = null

            assertThat(awaitItem()).isEqualTo(RunDetailUiState.Gone)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `an attempt recorded after the screen opened reaches it`() = runTest {
        val viewModel = viewModel()

        viewModel.screenState.test {
            assertThat((awaitItem() as RunDetailUiState.Content).attempts).isEmpty()

            attempts.value = listOf(attempt(NBP))

            assertThat((awaitItem() as RunDetailUiState.Content).attempts)
                .containsExactly(attempt(NBP))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a run that changes while the screen is open reaches it`() = runTest {
        val viewModel = viewModel()

        viewModel.screenState.test {
            skipItems(1)

            run.value = RUN.copy(result = SyncResult.Failed, errorKind = SyncErrorKind.Timeout)

            assertThat((awaitItem() as RunDetailUiState.Content).run.result)
                .isEqualTo(SyncResult.Failed)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `the run and its attempts are read for the same id`() = runTest {
        viewModel()

        assertThat(askedFor).containsExactly(RUN_ID, RUN_ID)
    }

    @Test
    fun `an unknown run is a dead end from the start`() = runTest {
        run.value = null

        assertThat(viewModel().screenState.value).isEqualTo(RunDetailUiState.Gone)
    }

    @Test
    fun `a failed issuer keeps its reason on the screen`() = runTest {
        attempts.value = listOf(attempt(NBP, errorKind = SyncErrorKind.RateLimited))

        val state = viewModel().screenState.value as RunDetailUiState.Content

        assertThat(state.attempts.single().errorKind).isEqualTo(SyncErrorKind.RateLimited)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `start state is Loading`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val viewModel = viewModel()

        assertThat(viewModel.screenState.value).isEqualTo(RunDetailUiState.Loading)

        advanceUntilIdle()

        assertThat(viewModel.screenState.value).isInstanceOf(RunDetailUiState.Content::class.java)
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
