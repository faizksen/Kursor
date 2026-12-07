package dev.faizksen.kursor.watchlist.changeprovider

import app.cash.turbine.test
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
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ChangeProviderViewModelTest {

    private val stored = MutableStateFlow<WatchedPair?>(WATCHED)
    private var candidates = ProviderCandidates(shortlist = listOf(NBP, ECB), all = EVERY_PROVIDER)
    private var candidatesAsked = 0
    private var changedTo: Pair<Long, ProviderKey>? = null

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the screen waits before it offers a choice`() = runTest {
        viewModel().screenState.test {
            assertEquals(ChangeProviderUiState.Loading, awaitItem())
        }
    }

    @Test
    fun `a pair that is already gone turns the screen into a dead end`() = runTest {
        stored.value = null

        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(ChangeProviderUiState.Gone, viewModel.screenState.value)
    }

    @Test
    fun `the pair arrives with its issuer already picked`() = runTest {
        val state = picking()

        assertEquals(EUR_PLN, state.pair)
        assertEquals(NBP.key, state.current)
        assertEquals(NBP.key, state.selected)
    }

    @Test
    fun `a pair without an issuer arrives with nothing picked`() = runTest {
        stored.value = WATCHED.copy(provider = null)

        val state = picking()

        assertNull(state.current)
        assertNull(state.selected)
    }

    @Test
    fun `only the shortlist is offered at first with the full count beside it`() = runTest {
        val state = picking()

        assertEquals(listOf(NBP, ECB), state.providers)
        assertEquals(EVERY_PROVIDER.size, state.everyProviderCount)
        assertFalse(state.showingEveryProvider)
    }

    @Test
    fun `picking an issuer moves the selection without touching the current one`() = runTest {
        val viewModel = loaded()

        viewModel.obtainAction(ChangeProviderUiAction.ProviderPicked(ECB.key))

        val state = viewModel.screenState.value as ChangeProviderUiState.Picking
        assertEquals(ECB.key, state.selected)
        assertEquals(NBP.key, state.current)
    }

    @Test
    fun `showing every issuer swaps the list in place`() = runTest {
        val viewModel = loaded()

        viewModel.obtainAction(ChangeProviderUiAction.ShowEveryProviderClicked)

        val state = viewModel.screenState.value as ChangeProviderUiState.Picking
        assertEquals(EVERY_PROVIDER, state.providers)
        assertTrue(state.showingEveryProvider)
    }

    @Test
    fun `showing every issuer asks for nothing new`() = runTest {
        val viewModel = loaded()

        viewModel.obtainAction(ChangeProviderUiAction.ShowEveryProviderClicked)
        advanceUntilIdle()

        assertEquals(1, candidatesAsked)
    }

    @Test
    fun `showing every issuer keeps the selection`() = runTest {
        val viewModel = loaded()

        viewModel.obtainAction(ChangeProviderUiAction.ProviderPicked(CBR.key))
        viewModel.obtainAction(ChangeProviderUiAction.ShowEveryProviderClicked)

        val state = viewModel.screenState.value as ChangeProviderUiState.Picking
        assertEquals(CBR.key, state.selected)
    }

    @Test
    fun `confirming sends the picked issuer against that pair`() = runTest {
        val viewModel = loaded()

        viewModel.obtainAction(ChangeProviderUiAction.ProviderPicked(ECB.key))
        viewModel.obtainAction(ChangeProviderUiAction.ConfirmClicked)
        advanceUntilIdle()

        assertEquals(PAIR_ID to ECB.key, changedTo)
    }

    @Test
    fun `confirming without picking anything keeps the issuer the pair came with`() = runTest {
        val viewModel = loaded()

        viewModel.obtainAction(ChangeProviderUiAction.ConfirmClicked)
        advanceUntilIdle()

        assertEquals(PAIR_ID to NBP.key, changedTo)
    }

    @Test
    fun `confirming asks the screen to close`() = runTest {
        val viewModel = loaded()

        viewModel.effect.test {
            viewModel.obtainAction(ChangeProviderUiAction.ConfirmClicked)
            advanceUntilIdle()

            assertEquals(ChangeProviderUiEffect.Changed, awaitItem())
        }
    }

    @Test
    fun `confirming before the pair loaded does nothing`() = runTest {
        val viewModel = viewModel()

        viewModel.obtainAction(ChangeProviderUiAction.ConfirmClicked)
        advanceUntilIdle()

        assertNull(changedTo)
    }

    @Test
    fun `confirming on a pair without an issuer does nothing`() = runTest {
        stored.value = WATCHED.copy(provider = null)
        val viewModel = loaded()

        viewModel.obtainAction(ChangeProviderUiAction.ConfirmClicked)
        advanceUntilIdle()

        assertNull(changedTo)
    }

    @Test
    fun `picking before the pair loaded leaves the screen loading`() = runTest {
        val viewModel = viewModel()

        viewModel.obtainAction(ChangeProviderUiAction.ProviderPicked(ECB.key))

        assertEquals(ChangeProviderUiState.Loading, viewModel.screenState.value)
    }

    @Test
    fun `a pair that is gone cannot be given a new issuer`() = runTest {
        stored.value = null
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.obtainAction(ChangeProviderUiAction.ProviderPicked(ECB.key))
        viewModel.obtainAction(ChangeProviderUiAction.ConfirmClicked)
        advanceUntilIdle()

        assertEquals(ChangeProviderUiState.Gone, viewModel.screenState.value)
        assertNull(changedTo)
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

        assertIs<ChangeProviderUiState.Picking>(viewModel.screenState.value)
        assertEquals(EUR_PLN, askedFor)
    }

    @Test
    fun `an issuer outside the shortlist still opens at the top of it`() = runTest {
        stored.value = WATCHED.copy(provider = CBR.key)

        val state = picking()

        assertEquals(listOf(CBR, NBP, ECB), state.providers)
        assertTrue(state.currentIsOffered)
    }

    @Test
    fun `unfolding the full list keeps the current issuer at the top`() = runTest {
        stored.value = WATCHED.copy(provider = CBR.key)
        val viewModel = loaded()

        viewModel.obtainAction(ChangeProviderUiAction.ShowEveryProviderClicked)

        val state = viewModel.screenState.value as ChangeProviderUiState.Picking
        assertEquals(listOf(CBR, NBP, ECB), state.providers)
    }

    @Test
    fun `an issuer that no longer covers the pair is named but not offered`() = runTest {
        stored.value = WATCHED.copy(provider = ProviderKey("SNB"))

        val state = picking()

        assertFalse(state.currentIsOffered)
        assertEquals(ProviderKey("SNB"), state.current)
        assertEquals(listOf(NBP, ECB), state.providers)
    }

    @Test
    fun `the issuer the pair came with counts as offered`() = runTest {
        assertTrue(picking().currentIsOffered)
    }

    @Test
    fun `a pair without an issuer has none to name`() = runTest {
        stored.value = WATCHED.copy(provider = null)

        assertFalse(picking().currentIsOffered)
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
