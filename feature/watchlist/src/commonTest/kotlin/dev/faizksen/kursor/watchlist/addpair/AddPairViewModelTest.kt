package dev.faizksen.kursor.watchlist.addpair

import app.cash.turbine.test
import dev.faizksen.kursor.domain.AddPairOutcome
import dev.faizksen.kursor.domain.PickableCurrencies
import dev.faizksen.kursor.domain.ProviderCandidates
import dev.faizksen.kursor.model.AppSettings
import dev.faizksen.kursor.model.Currency
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.CurrencyType
import dev.faizksen.kursor.model.Provider
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.PublishCadence
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AddPairViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private var pickable = PickableCurrencies(currencies = CURRENCIES, tooOldToPick = false)
    private var candidates = ProviderCandidates(shortlist = listOf(NBP, ECB), all = listOf(NBP, ECB, HNB))
    private var outcome = AddPairOutcome.ADDED
    private var addedPair: CurrencyPair? = null
    private var addedProvider: ProviderKey? = null
    private var askedFor: CurrencyPair? = null
    private var settings = AppSettings.Default

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = AddPairViewModel(
        pickableCurrencies = { pickable },
        providerCandidates = { pair ->
            askedFor = pair
            candidates
        },
        addWatchedPair = { pair, provider ->
            addedPair = pair
            addedProvider = provider
            outcome
        },
        observeSettings = { flowOf(settings) },
    )

    @Test
    fun theFirstStepOffersEveryFiatCurrency() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        val state = model.picking()
        assertEquals(AddPairStep.BASE, state.step)
        assertEquals(CURRENCIES, state.currencies)
        assertNull(state.base)
    }

    @Test
    fun aCatalogueOlderThanADayBlocksAdding() = runTest(dispatcher) {
        pickable = PickableCurrencies(currencies = emptyList(), tooOldToPick = true)

        val model = viewModel()
        runCurrent()

        assertEquals(AddPairUiState.CatalogueTooOld, model.screenState.value)
    }

    @Test
    fun pickingTheBaseMovesToTheQuoteAndClearsTheQuery() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.QueryChanged("zlo"))
        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        runCurrent()

        val state = model.picking()
        assertEquals(AddPairStep.QUOTE, state.step)
        assertEquals(EUR, state.base)
        assertEquals("", state.query)
    }

    @Test
    fun pickingTheQuoteLoadsTheRankedProvidersForThatPair() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        runCurrent()

        val state = model.picking()
        assertEquals(AddPairStep.PROVIDER, state.step)
        assertEquals(CurrencyPair(base = EUR, quote = PLN), askedFor)
        assertEquals(listOf(NBP, ECB), state.providers)
        assertEquals(3, state.everyProviderCount)
    }

    @Test
    fun theTopRankedProviderIsSelectedWithoutTheUserTouchingAnything() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        runCurrent()

        assertEquals(NBP.key, model.picking().provider)
    }

    @Test
    fun showingEveryProviderNeedsNoFurtherLoad() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        runCurrent()
        askedFor = null
        model.obtainAction(AddPairUiAction.ShowEveryProviderClicked)

        val state = model.picking()
        assertEquals(listOf(NBP, ECB, HNB), state.providers)
        assertTrue(state.showingEveryProvider)
        assertNull(askedFor)
    }

    @Test
    fun backFromTheProviderStepKeepsEveryChoice() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        runCurrent()
        model.obtainAction(AddPairUiAction.BackClicked)

        val state = model.picking()
        assertEquals(AddPairStep.QUOTE, state.step)
        assertEquals(EUR, state.base)
        assertEquals(PLN, state.quote)
        assertEquals(NBP.key, state.provider)
        assertEquals(listOf(NBP, ECB), state.providers)
    }

    @Test
    fun backOnTheFirstStepDoesNothing() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.BackClicked)
        runCurrent()

        assertEquals(AddPairStep.BASE, model.picking().step)
    }

    @Test
    fun theCrossLeavesTheScreenFromTheProviderStep() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        runCurrent()

        model.effect.test {
            model.obtainAction(AddPairUiAction.CloseClicked)
            assertEquals(AddPairUiEffect.Dismissed, awaitItem())
        }
    }

    @Test
    fun aStepWithAValueCanBeJumpedTo() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        runCurrent()
        model.obtainAction(AddPairUiAction.StepClicked(AddPairStep.BASE))

        val state = model.picking()
        assertEquals(AddPairStep.BASE, state.step)
        assertEquals(EUR, state.base)
        assertEquals(PLN, state.quote)
        assertEquals(NBP.key, state.provider)
    }

    @Test
    fun theProviderStepCannotBeReachedWithoutBothCurrencies() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.StepClicked(AddPairStep.PROVIDER))
        model.obtainAction(AddPairUiAction.StepClicked(AddPairStep.QUOTE))
        runCurrent()

        assertEquals(AddPairStep.BASE, model.picking().step)
    }

    @Test
    fun pickingTheSameBaseAgainKeepsTheQuoteAndTheProvider() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        runCurrent()
        model.obtainAction(AddPairUiAction.StepClicked(AddPairStep.BASE))
        askedFor = null
        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        runCurrent()

        val state = model.picking()
        assertEquals(AddPairStep.QUOTE, state.step)
        assertEquals(PLN, state.quote)
        assertEquals(NBP.key, state.provider)
        assertNull(askedFor)
    }

    @Test
    fun aDifferentBaseKeepsTheQuoteAndRanksTheProvidersAgain() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        runCurrent()
        model.obtainAction(AddPairUiAction.StepClicked(AddPairStep.BASE))
        model.obtainAction(AddPairUiAction.CurrencyPicked(USD))
        runCurrent()

        val state = model.picking()
        assertEquals(AddPairStep.QUOTE, state.step)
        assertEquals(USD, state.base)
        assertEquals(PLN, state.quote)
        assertEquals(CurrencyPair(base = USD, quote = PLN), askedFor)
        assertEquals(NBP.key, state.provider)
    }

    @Test
    fun aBaseEqualToTheQuoteDropsTheQuoteAndItsProviders() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        runCurrent()
        model.obtainAction(AddPairUiAction.StepClicked(AddPairStep.BASE))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        runCurrent()

        val state = model.picking()
        assertEquals(AddPairStep.QUOTE, state.step)
        assertEquals(PLN, state.base)
        assertNull(state.quote)
        assertNull(state.provider)
        assertEquals(emptyList<Provider>(), state.providers)
    }

    @Test
    fun aKeptProviderOutsideTheShortlistUnfoldsEveryProvider() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        runCurrent()
        model.obtainAction(AddPairUiAction.ProviderPicked(HNB.key))
        model.obtainAction(AddPairUiAction.StepClicked(AddPairStep.BASE))
        model.obtainAction(AddPairUiAction.CurrencyPicked(USD))
        runCurrent()

        val state = model.picking()
        assertEquals(HNB.key, state.provider)
        assertTrue(state.showingEveryProvider)
        assertEquals(setOf(NBP, ECB, HNB), state.providers.toSet())
    }

    @Test
    fun aKeptProviderStandsFirst() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        runCurrent()
        model.obtainAction(AddPairUiAction.ProviderPicked(HNB.key))
        model.obtainAction(AddPairUiAction.StepClicked(AddPairStep.BASE))
        model.obtainAction(AddPairUiAction.CurrencyPicked(USD))
        runCurrent()

        val state = model.picking()
        assertEquals(listOf(HNB, NBP, ECB), state.providers)
        assertEquals(NBP.key, state.recommended)
    }

    @Test
    fun aRecommendationTakenAsItCameDoesNotFollowTheNextPair() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        runCurrent()
        candidates = ProviderCandidates(shortlist = listOf(ECB), all = listOf(ECB, NBP))
        model.obtainAction(AddPairUiAction.StepClicked(AddPairStep.BASE))
        model.obtainAction(AddPairUiAction.CurrencyPicked(USD))
        runCurrent()

        val state = model.picking()
        assertEquals(ECB.key, state.provider)
        assertEquals(ECB.key, state.recommended)
        assertEquals(listOf(ECB), state.providers)
    }

    @Test
    fun aProviderPickedByHandOutranksTheNewRecommendation() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        runCurrent()
        model.obtainAction(AddPairUiAction.ProviderPicked(ECB.key))
        candidates = ProviderCandidates(shortlist = listOf(NBP), all = listOf(NBP, ECB))
        model.obtainAction(AddPairUiAction.StepClicked(AddPairStep.BASE))
        model.obtainAction(AddPairUiAction.CurrencyPicked(USD))
        runCurrent()

        val state = model.picking()
        assertEquals(ECB.key, state.provider)
        assertEquals(NBP.key, state.recommended)
    }

    @Test
    fun theRecommendationPickedByHandStillCountsAsTheRecommendation() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        runCurrent()
        model.obtainAction(AddPairUiAction.ProviderPicked(NBP.key))
        candidates = ProviderCandidates(shortlist = listOf(ECB), all = listOf(ECB, NBP))
        model.obtainAction(AddPairUiAction.StepClicked(AddPairStep.BASE))
        model.obtainAction(AddPairUiAction.CurrencyPicked(USD))
        runCurrent()

        assertEquals(ECB.key, model.picking().provider)
    }

    @Test
    fun choosingAProviderLeavesTheListWhereItIs() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        runCurrent()
        model.obtainAction(AddPairUiAction.ShowEveryProviderClicked)
        model.obtainAction(AddPairUiAction.ProviderPicked(HNB.key))

        assertEquals(listOf(NBP, ECB, HNB), model.picking().providers)
    }

    @Test
    fun comingBackToTheProviderStepHoistsTheChoice() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        runCurrent()
        model.obtainAction(AddPairUiAction.ShowEveryProviderClicked)
        model.obtainAction(AddPairUiAction.ProviderPicked(HNB.key))
        model.obtainAction(AddPairUiAction.StepClicked(AddPairStep.BASE))
        model.obtainAction(AddPairUiAction.StepClicked(AddPairStep.PROVIDER))

        val state = model.picking()
        assertEquals(AddPairStep.PROVIDER, state.step)
        assertEquals(listOf(HNB, NBP, ECB), state.providers)
    }

    @Test
    fun walkingTheSameCurrenciesAgainHoistsTheChoiceToo() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        runCurrent()
        model.obtainAction(AddPairUiAction.ShowEveryProviderClicked)
        model.obtainAction(AddPairUiAction.ProviderPicked(HNB.key))
        model.obtainAction(AddPairUiAction.StepClicked(AddPairStep.BASE))
        askedFor = null
        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        runCurrent()

        val state = model.picking()
        assertEquals(AddPairStep.PROVIDER, state.step)
        assertEquals(HNB.key, state.provider)
        assertEquals(listOf(HNB, NBP, ECB), state.providers)
        assertNull(askedFor)
    }

    @Test
    fun onlyTheCurrentChoiceStandsAboveTheRecommendation() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        runCurrent()
        model.obtainAction(AddPairUiAction.ShowEveryProviderClicked)
        model.obtainAction(AddPairUiAction.ProviderPicked(HNB.key))
        model.obtainAction(AddPairUiAction.StepClicked(AddPairStep.QUOTE))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        model.obtainAction(AddPairUiAction.ProviderPicked(ECB.key))
        model.obtainAction(AddPairUiAction.StepClicked(AddPairStep.QUOTE))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))

        assertEquals(listOf(ECB, NBP, HNB), model.picking().providers)
    }

    @Test
    fun changingTheChoiceLeavesTheListUntouchedUntilTheStepIsEnteredAgain() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        runCurrent()
        model.obtainAction(AddPairUiAction.ShowEveryProviderClicked)
        model.obtainAction(AddPairUiAction.ProviderPicked(HNB.key))
        model.obtainAction(AddPairUiAction.StepClicked(AddPairStep.QUOTE))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        model.obtainAction(AddPairUiAction.ProviderPicked(ECB.key))

        assertEquals(listOf(HNB, NBP, ECB), model.picking().providers)
    }

    @Test
    fun unfoldingEveryProviderKeepsTheChoiceFirst() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        runCurrent()
        model.obtainAction(AddPairUiAction.ProviderPicked(ECB.key))
        model.obtainAction(AddPairUiAction.StepClicked(AddPairStep.BASE))
        model.obtainAction(AddPairUiAction.StepClicked(AddPairStep.PROVIDER))
        model.obtainAction(AddPairUiAction.ShowEveryProviderClicked)

        assertEquals(listOf(ECB, NBP, HNB), model.picking().providers)
    }

    @Test
    fun aProviderMissingFromTheNewPairFallsBackToTheTopOfTheShortlist() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        runCurrent()
        model.obtainAction(AddPairUiAction.ProviderPicked(HNB.key))
        candidates = ProviderCandidates(shortlist = listOf(ECB), all = listOf(ECB))
        model.obtainAction(AddPairUiAction.StepClicked(AddPairStep.QUOTE))
        model.obtainAction(AddPairUiAction.CurrencyPicked(USD))
        runCurrent()

        val state = model.picking()
        assertEquals(ECB.key, state.provider)
        assertEquals(false, state.showingEveryProvider)
    }

    @Test
    fun confirmingAddsThePairThroughTheChosenProvider() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        runCurrent()
        model.obtainAction(AddPairUiAction.ProviderPicked(ECB.key))

        model.effect.test {
            model.obtainAction(AddPairUiAction.ConfirmClicked)
            runCurrent()
            assertEquals(AddPairUiEffect.Added, awaitItem())
        }

        assertEquals(CurrencyPair(base = EUR, quote = PLN), addedPair)
        assertEquals(ECB.key, addedProvider)
    }

    @Test
    fun confirmingAPairAlreadyWatchedThroughThatProviderSaysSo() = runTest(dispatcher) {
        outcome = AddPairOutcome.ALREADY_WATCHED
        val model = viewModel()
        runCurrent()

        model.obtainAction(AddPairUiAction.CurrencyPicked(EUR))
        model.obtainAction(AddPairUiAction.CurrencyPicked(PLN))
        runCurrent()

        model.effect.test {
            model.obtainAction(AddPairUiAction.ConfirmClicked)
            runCurrent()
            assertEquals(AddPairUiEffect.AlreadyWatched, awaitItem())
        }
    }

    private fun AddPairViewModel.picking(): AddPairUiState.Picking =
        screenState.value as AddPairUiState.Picking

    private companion object {
        val EUR = CurrencyCode("EUR")
        val PLN = CurrencyCode("PLN")
        val USD = CurrencyCode("USD")

        fun fiat(code: String) = Currency(
            code = CurrencyCode(code),
            name = code,
            symbol = code,
            type = CurrencyType.FIAT,
        )

        val CURRENCIES = listOf(fiat("EUR"), fiat("PLN"), fiat("USD"))

        fun provider(key: String, pivot: String, rateType: String?) = Provider(
            key = ProviderKey(key),
            name = key,
            rateType = rateType,
            pivotCurrency = CurrencyCode(pivot),
            cadence = PublishCadence.DAILY,
            latestDate = LocalDate.parse("2026-11-17"),
            dataUrl = null,
        )

        val NBP = provider("NBP", "PLN", "average rate")
        val ECB = provider("ECB", "EUR", "reference rate")
        val HNB = provider("HNB", "EUR", null)
    }
}
