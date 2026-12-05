package dev.faizksen.kursor.watchlist.changeprovider

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import dev.faizksen.kursor.domain.ProviderCandidates
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.Provider
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.PublishCadence
import dev.faizksen.kursor.model.WatchedPair
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ChangeProviderViewModelTest {

    private val stored = MutableStateFlow<WatchedPair?>(WATCHED)
    private var candidates = ProviderCandidates(shortlist = listOf(NBP, ECB), all = EVERY_PROVIDER)
    private var candidatesAsked = 0
    private var changedTo: Pair<Long, ProviderKey>? = null

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the screen waits before it offers a choice`() = runTest {
        viewModel().screenState.test {
            assertThat(awaitItem()).isEqualTo(ChangeProviderUiState.Loading)
        }
    }

    @Test
    fun `a pair that is already gone turns the screen into a dead end`() = runTest {
        stored.value = null

        val viewModel = viewModel()
        advanceUntilIdle()

        assertThat(viewModel.screenState.value).isEqualTo(ChangeProviderUiState.Gone)
    }

    @Test
    fun `the pair arrives with its issuer already picked`() = runTest {
        val state = picking()

        assertThat(state.pair).isEqualTo(EUR_PLN)
        assertThat(state.current).isEqualTo(NBP.key)
        assertThat(state.selected).isEqualTo(NBP.key)
    }

    @Test
    fun `a pair without an issuer arrives with nothing picked`() = runTest {
        stored.value = WATCHED.copy(provider = null)

        val state = picking()

        assertThat(state.current).isNull()
        assertThat(state.selected).isNull()
    }

    @Test
    fun `only the shortlist is offered at first, with the full count beside it`() = runTest {
        val state = picking()

        assertThat(state.providers).containsExactly(NBP, ECB).inOrder()
        assertThat(state.everyProviderCount).isEqualTo(EVERY_PROVIDER.size)
        assertThat(state.showingEveryProvider).isFalse()
    }

    @Test
    fun `picking an issuer moves the selection without touching the current one`() = runTest {
        val viewModel = loaded()

        viewModel.obtainAction(ChangeProviderUiAction.ProviderPicked(ECB.key))

        val state = viewModel.screenState.value as ChangeProviderUiState.Picking
        assertThat(state.selected).isEqualTo(ECB.key)
        assertThat(state.current).isEqualTo(NBP.key)
    }

    @Test
    fun `showing every issuer swaps the list in place`() = runTest {
        val viewModel = loaded()

        viewModel.obtainAction(ChangeProviderUiAction.ShowEveryProviderClicked)

        val state = viewModel.screenState.value as ChangeProviderUiState.Picking
        assertThat(state.providers).isEqualTo(EVERY_PROVIDER)
        assertThat(state.showingEveryProvider).isTrue()
    }

    @Test
    fun `showing every issuer asks for nothing new`() = runTest {
        val viewModel = loaded()

        viewModel.obtainAction(ChangeProviderUiAction.ShowEveryProviderClicked)
        advanceUntilIdle()

        assertThat(candidatesAsked).isEqualTo(1)
    }

    @Test
    fun `showing every issuer keeps the selection`() = runTest {
        val viewModel = loaded()

        viewModel.obtainAction(ChangeProviderUiAction.ProviderPicked(CBR.key))
        viewModel.obtainAction(ChangeProviderUiAction.ShowEveryProviderClicked)

        val state = viewModel.screenState.value as ChangeProviderUiState.Picking
        assertThat(state.selected).isEqualTo(CBR.key)
    }

    @Test
    fun `confirming sends the picked issuer against that pair`() = runTest {
        val viewModel = loaded()

        viewModel.obtainAction(ChangeProviderUiAction.ProviderPicked(ECB.key))
        viewModel.obtainAction(ChangeProviderUiAction.ConfirmClicked)
        advanceUntilIdle()

        assertThat(changedTo).isEqualTo(PAIR_ID to ECB.key)
    }

    @Test
    fun `confirming without picking anything keeps the issuer the pair came with`() = runTest {
        val viewModel = loaded()

        viewModel.obtainAction(ChangeProviderUiAction.ConfirmClicked)
        advanceUntilIdle()

        assertThat(changedTo).isEqualTo(PAIR_ID to NBP.key)
    }

    @Test
    fun `confirming asks the screen to close`() = runTest {
        val viewModel = loaded()

        viewModel.effect.test {
            viewModel.obtainAction(ChangeProviderUiAction.ConfirmClicked)
            advanceUntilIdle()

            assertThat(awaitItem()).isEqualTo(ChangeProviderUiEffect.Changed)
        }
    }

    @Test
    fun `confirming before the pair loaded does nothing`() = runTest {
        val viewModel = viewModel()

        viewModel.obtainAction(ChangeProviderUiAction.ConfirmClicked)
        advanceUntilIdle()

        assertThat(changedTo).isNull()
    }

    @Test
    fun `confirming on a pair without an issuer does nothing`() = runTest {
        stored.value = WATCHED.copy(provider = null)
        val viewModel = loaded()

        viewModel.obtainAction(ChangeProviderUiAction.ConfirmClicked)
        advanceUntilIdle()

        assertThat(changedTo).isNull()
    }

    @Test
    fun `picking before the pair loaded leaves the screen loading`() = runTest {
        val viewModel = viewModel()

        viewModel.obtainAction(ChangeProviderUiAction.ProviderPicked(ECB.key))

        assertThat(viewModel.screenState.value).isEqualTo(ChangeProviderUiState.Loading)
    }

    @Test
    fun `a pair that is gone cannot be given a new issuer`() = runTest {
        stored.value = null
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.obtainAction(ChangeProviderUiAction.ProviderPicked(ECB.key))
        viewModel.obtainAction(ChangeProviderUiAction.ConfirmClicked)
        advanceUntilIdle()

        assertThat(viewModel.screenState.value).isEqualTo(ChangeProviderUiState.Gone)
        assertThat(changedTo).isNull()
    }

    @Test
    fun `the issuers offered are the ones for that pair`() = runTest {
        var askedFor: CurrencyPair? = null
        candidates = ProviderCandidates(shortlist = listOf(NBP), all = listOf(NBP))

        val viewModel = ChangeProviderViewModel(
            pairId = PAIR_ID,
            watchedPair = { id -> stored.value?.takeIf { pair -> pair.id == id } },
            providerCandidates = { pair ->
                askedFor = pair
                candidates
            },
            changeProvider = { _, _ -> },
        )
        advanceUntilIdle()

        assertThat(viewModel.screenState.value).isInstanceOf(ChangeProviderUiState.Picking::class.java)
        assertThat(askedFor).isEqualTo(EUR_PLN)
    }

    private fun TestScope.loaded(): ChangeProviderViewModel {
        val viewModel = viewModel()
        advanceUntilIdle()
        return viewModel
    }

    private fun TestScope.picking(): ChangeProviderUiState.Picking =
        loaded().screenState.value as ChangeProviderUiState.Picking

    private fun viewModel() = ChangeProviderViewModel(
        pairId = PAIR_ID,
        watchedPair = { id -> stored.value?.takeIf { pair -> pair.id == id } },
        providerCandidates = {
            candidatesAsked++
            candidates
        },
        changeProvider = { id, provider -> changedTo = id to provider },
    )

    private companion object {
        const val PAIR_ID = 7L

        val EUR_PLN = CurrencyPair(CurrencyCode("EUR"), CurrencyCode("PLN"))

        val NBP = Provider(
            key = ProviderKey("NBP"),
            name = "Narodowy Bank Polski",
            rateType = "average rate",
            pivotCurrency = CurrencyCode("PLN"),
            cadence = PublishCadence.DAILY,
            latestDate = LocalDate.parse("2026-11-17"),
            dataUrl = null,
        )

        val ECB = NBP.copy(
            key = ProviderKey("ECB"),
            name = "European Central Bank",
            pivotCurrency = CurrencyCode("EUR"),
        )

        val CBR = NBP.copy(
            key = ProviderKey("CBR"),
            name = "Central Bank of Russia",
            pivotCurrency = CurrencyCode("RUB"),
        )

        val EVERY_PROVIDER = listOf(NBP, ECB, CBR)

        val WATCHED = WatchedPair(
            id = PAIR_ID,
            pair = EUR_PLN,
            provider = NBP.key,
            position = 0,
            addedAt = Instant.parse("2026-11-01T09:00:00Z"),
        )
    }
}
