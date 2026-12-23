package dev.faizksen.kursor.converter

import dev.faizksen.kursor.domain.AddPairOutcome
import dev.faizksen.kursor.domain.ConversionRate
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
import dev.faizksen.kursor.model.Rate
import dev.faizksen.kursor.model.WatchedPair
import dev.faizksen.kursor.model.WatchedPairWithRate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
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
import kotlin.time.Instant

class ConverterViewModelTest {

    private val watchlist = MutableStateFlow<List<WatchedPairWithRate>>(emptyList())
    private var pickable = PickableCurrencies(
        currencies = listOf(currency("EUR"), currency("USD"), currency("PLN"), currency("CHF")),
        tooOldToPick = false,
    )
    private var rates: Map<Pair<CurrencyPair, ProviderKey?>, ConversionRate> = emptyMap()
    private var askedFor: List<Pair<CurrencyPair, ProviderKey?>> = emptyList()
    private var added: Pair<CurrencyPair, ProviderKey>? = null

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the screen waits for the currency list`() = runTest {
        assertEquals(ConverterUiState.Loading, viewModel().screenState.value)
    }

    @Test
    fun `an old currency list stops the screen`() = runTest {
        pickable = PickableCurrencies(currencies = emptyList(), tooOldToPick = true)

        val viewModel = viewModel()
        runCurrent()

        assertEquals(ConverterUiState.CatalogueTooOld, viewModel.screenState.value)
    }

    @Test
    fun `the first watched pair opens the converter`() = runTest {
        watchlist.value = listOf(watched(CurrencyPair(EUR, PLN)))
        rates = mapOf((CurrencyPair(EUR, PLN) to null) to rate(CurrencyPair(EUR, PLN), "4.2718"))

        val state = converting(viewModel())

        assertEquals(CurrencyPair(EUR, PLN), state.pair)
        assertEquals("4.2718", state.rate?.value?.toPlainString())
    }

    @Test
    fun `a thousand given is counted into the other currency`() = runTest {
        rates = mapOf((CurrencyPair(EUR, USD) to null) to rate(CurrencyPair(EUR, USD), "1.0825"))

        val state = converting(viewModel())

        assertEquals("1000", state.typed)
        assertEquals("1082.5", state.counterpart?.toPlainString())
    }

    @Test
    fun `typing into the taken field counts backwards`() = runTest {
        rates = mapOf((CurrencyPair(EUR, USD) to null) to rate(CurrencyPair(EUR, USD), "1.0825"))

        val viewModel = viewModel()
        converting(viewModel)

        viewModel.obtainAction(ConverterUiAction.FieldFocused(ConverterField.TAKEN))
        viewModel.obtainAction(ConverterUiAction.AmountTyped(ConverterField.TAKEN, "1082.5"))
        runCurrent()

        val state = viewModel.state()

        assertEquals(ConverterField.TAKEN, state.editing)
        assertEquals("1000.00000123", state.counterpart?.toPlainString())
    }

    @Test
    fun `what the idle field shows is not taken as typing`() = runTest {
        rates = mapOf((CurrencyPair(EUR, USD) to null) to rate(CurrencyPair(EUR, USD), "1.0825"))

        val viewModel = viewModel()
        converting(viewModel)

        viewModel.obtainAction(ConverterUiAction.AmountTyped(ConverterField.TAKEN, "1 082,50"))
        runCurrent()

        val state = viewModel.state()

        assertEquals("1000", state.typed)
        assertEquals("1082.5", state.counterpart?.toPlainString())
    }

    @Test
    fun `the issuer of a watched pair is the one the converter asks`() = runTest {
        watchlist.value = listOf(watched(CurrencyPair(EUR, PLN), provider = ECB.key))
        rates = mapOf(
            (CurrencyPair(EUR, PLN) to null) to rate(CurrencyPair(EUR, PLN), "4.2718"),
            (CurrencyPair(EUR, PLN) to ECB.key) to rate(CurrencyPair(EUR, PLN), "4.27"),
        )

        val state = converting(viewModel())

        assertEquals(CurrencyPair(EUR, PLN) to ECB.key, askedFor.last())
        assertEquals("4.27", state.rate?.value?.toPlainString())
    }

    @Test
    fun `a quick amount replaces what was typed`() = runTest {
        rates = mapOf((CurrencyPair(EUR, USD) to null) to rate(CurrencyPair(EUR, USD), "1.0825"))

        val viewModel = viewModel()
        converting(viewModel)

        viewModel.obtainAction(ConverterUiAction.QuickAmountPicked(500))
        runCurrent()

        assertEquals("500", viewModel.state().typed)
        assertEquals("541.25", viewModel.state().counterpart?.toPlainString())
    }

    @Test
    fun `swapping turns the pair around and looks the rate up again`() = runTest {
        rates = mapOf(
            (CurrencyPair(EUR, USD) to null) to rate(CurrencyPair(EUR, USD), "1.0825"),
            (CurrencyPair(USD, EUR) to null) to rate(CurrencyPair(USD, EUR), "0.9238"),
        )

        val viewModel = viewModel()
        converting(viewModel)

        viewModel.obtainAction(ConverterUiAction.SwapClicked)
        runCurrent()

        val state = viewModel.state()

        assertEquals(CurrencyPair(USD, EUR), state.pair)
        assertEquals("0.9238", state.rate?.value?.toPlainString())
    }

    @Test
    fun `picking the currency already on the other side turns the pair around`() = runTest {
        rates = mapOf(
            (CurrencyPair(EUR, USD) to null) to rate(CurrencyPair(EUR, USD), "1.0825"),
            (CurrencyPair(USD, EUR) to null) to rate(CurrencyPair(USD, EUR), "0.9238"),
        )

        val viewModel = viewModel()
        converting(viewModel)

        viewModel.obtainAction(ConverterUiAction.CurrencyFieldClicked(ConverterField.GIVEN))
        viewModel.obtainAction(ConverterUiAction.CurrencyPicked(USD))
        runCurrent()

        assertEquals(CurrencyPair(USD, EUR), viewModel.state().pair)
        assertNull(viewModel.state().sheet)
    }

    @Test
    fun `a chosen issuer is asked for by name`() = runTest {
        rates = mapOf(
            (CurrencyPair(EUR, USD) to null) to rate(CurrencyPair(EUR, USD), "1.0825"),
            (CurrencyPair(EUR, USD) to ECB.key) to rate(CurrencyPair(EUR, USD), "1.08"),
        )

        val viewModel = viewModel()
        converting(viewModel)

        viewModel.obtainAction(ConverterUiAction.IssuerPicked(ECB.key))
        runCurrent()

        assertEquals(CurrencyPair(EUR, USD) to ECB.key, askedFor.last())
        assertEquals("1.08", viewModel.state().rate?.value?.toPlainString())
    }

    @Test
    fun `a pair without a rate says so`() = runTest {
        val state = converting(viewModel())

        assertNull(state.rate)
        assertTrue(state.rateMissing)
        assertNull(state.counterpart)
    }

    @Test
    fun `a pair already on the list is marked and can be opened`() = runTest {
        watchlist.value = listOf(watched(CurrencyPair(EUR, PLN), id = 7))
        rates = mapOf((CurrencyPair(EUR, PLN) to null) to rate(CurrencyPair(EUR, PLN), "4.2718"))

        val viewModel = viewModel()
        val state = converting(viewModel)

        assertEquals(7L, state.trackedId)
    }

    @Test
    fun `a pair on the list is marked even when the list arrived first`() = runTest {
        watchlist.value = listOf(watched(CurrencyPair(EUR, USD), id = 4))
        rates = mapOf((CurrencyPair(EUR, USD) to null) to rate(CurrencyPair(EUR, USD), "1.0825"))

        val viewModel = viewModel()
        runCurrent()
        watchlist.value = watchlist.value

        assertEquals(4L, viewModel.state().trackedId)
    }

    @Test
    fun `tracking adds the pair with the issuer that was shown`() = runTest {
        rates = mapOf((CurrencyPair(EUR, USD) to null) to rate(CurrencyPair(EUR, USD), "1.0825"))

        val viewModel = viewModel()
        converting(viewModel)

        viewModel.obtainAction(ConverterUiAction.TrackClicked)
        runCurrent()

        assertEquals(CurrencyPair(EUR, USD) to NBP.key, added)
    }

    private fun TestScope.converting(viewModel: ConverterViewModel): ConverterUiState.Converting {
        runCurrent()
        return viewModel.state()
    }

    private fun ConverterViewModel.state(): ConverterUiState.Converting =
        screenState.value as ConverterUiState.Converting

    private fun viewModel() = ConverterViewModel(
        pickableCurrencies = { pickable },
        refreshCatalogue = { },
        providerCandidates = { ProviderCandidates(listOf(NBP, ECB), listOf(NBP, ECB, SNB)) },
        conversionRate = { pair, provider ->
            askedFor = askedFor + (pair to provider)
            rates[pair to provider] ?: rates[pair to null]
        },
        observeWatchlist = { watchlist },
        addWatchedPair = { pair, provider ->
            added = pair to provider
            AddPairOutcome.ADDED
        },
        observeSettings = { flowOf(AppSettings.Default) },
    )

    private fun rate(pair: CurrencyPair, value: String) = ConversionRate(
        pair = pair,
        value = Rate.parse(value)!!,
        date = LocalDate.parse("2026-12-22"),
        issuers = listOf(NBP),
        pivot = null,
    )

    private fun watched(
        pair: CurrencyPair,
        id: Long = 1,
        provider: ProviderKey = NBP.key,
    ) = WatchedPairWithRate(
        watchedPair = WatchedPair(
            id = id,
            pair = pair,
            provider = provider,
            position = 0,
            addedAt = Instant.parse("2026-11-18T09:00:00Z"),
            inverted = false,
        ),
        rate = null,
    )

    private companion object {
        val EUR = CurrencyCode("EUR")
        val USD = CurrencyCode("USD")
        val PLN = CurrencyCode("PLN")

        val ECB = Provider(
            key = ProviderKey("ECB"),
            name = "European Central Bank",
            rateType = "reference rate",
            pivotCurrency = EUR,
            cadence = PublishCadence.DAILY,
            latestDate = LocalDate.parse("2026-12-22"),
            dataUrl = null,
        )

        val NBP = ECB.copy(key = ProviderKey("NBP"), name = "Narodowy Bank Polski")
        val SNB = ECB.copy(key = ProviderKey("SNB"), name = "Swiss National Bank")

        fun currency(code: String) = Currency(
            code = CurrencyCode(code),
            name = code,
            symbol = code,
            type = CurrencyType.FIAT,
        )
    }
}
