package dev.faizksen.kursor.alerts

import dev.faizksen.kursor.model.AlertDirection
import dev.faizksen.kursor.model.AlertMode
import dev.faizksen.kursor.model.AlertFire
import dev.faizksen.kursor.model.AlertRule
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.Rate
import dev.faizksen.kursor.model.WatchedPair
import dev.faizksen.kursor.model.WatchedPairWithRate
import dev.faizksen.kursor.model.RatePoint
import dev.faizksen.kursor.model.SourceId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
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

private val EUR = CurrencyCode("EUR")
private val PLN = CurrencyCode("PLN")
private val USD = CurrencyCode("USD")
private val NBP = ProviderKey("NBP")
private val ECB = ProviderKey("ECB")
private val Noon = Instant.fromEpochMilliseconds(1_700_000_000_000)

class AlertsViewModelTest {

    private val rules = MutableStateFlow<List<AlertRule>>(emptyList())
    private val fires = MutableStateFlow<List<AlertFire>>(emptyList())
    private val watchlist = MutableStateFlow<List<WatchedPairWithRate>>(emptyList())
    private var saved: List<Saved> = emptyList()
    private var toggled: List<Pair<Long, Boolean>> = emptyList()
    private var deleted: List<Long> = emptyList()

    private data class Saved(
        val id: Long?,
        val watchedPairId: Long,
        val direction: AlertDirection,
        val threshold: Rate,
        val mode: AlertMode,
        val enabled: Boolean,
    )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = AlertsViewModel(
        observeAlertRules = { rules },
        observeAlertFires = { fires },
        observeWatchlist = { watchlist },
        saveAlertRule = { id, watchedPairId, direction, threshold, mode, enabled ->
            saved = saved + Saved(id, watchedPairId, direction, threshold, mode, enabled)
            id ?: 7L
        },
        setAlertEnabled = { id, enabled -> toggled = toggled + (id to enabled) },
        deleteAlertRule = { id -> deleted = deleted + id },
    )

    private fun TestScope.listing(): AlertsViewModel {
        val viewModel = viewModel()
        runCurrent()
        return viewModel
    }

    private fun AlertsViewModel.state(): AlertsUiState.Listing =
        screenState.value as AlertsUiState.Listing

    private fun watched(
        id: Long,
        pair: CurrencyPair,
        provider: ProviderKey,
        rate: String?,
        inverted: Boolean = false,
    ) =
        WatchedPairWithRate(
            watchedPair = WatchedPair(
                id = id,
                pair = pair,
                provider = provider,
                position = 0,
                addedAt = Noon,
                inverted = inverted,
            ),
            rate = rate?.let { text ->
                RatePoint(
                    date = LocalDate(2026, 12, 23),
                    value = checkNotNull(Rate.parse(text)),
                    sourceId = SourceId.FRANKFURTER,
                    provider = provider,
                )
            },
        )

    private fun rule(
        id: Long = 1,
        watchedPairId: Long = 1,
        direction: AlertDirection = AlertDirection.ABOVE,
        threshold: String = "4.3",
        enabled: Boolean = true,
        mode: AlertMode = AlertMode.REPEAT,
    ) = AlertRule(
        id = id,
        watchedPairId = watchedPairId,
        pair = CurrencyPair(EUR, PLN),
        provider = NBP,
        direction = direction,
        threshold = checkNotNull(Rate.parse(threshold)),
        enabled = enabled,
        mode = mode,
        lastFiredAt = null,
    )

    @Test
    fun `without watched pairs there is nothing to alert on`() = runTest {
        val viewModel = listing()

        assertEquals(AlertsUiState.NothingWatched, viewModel.screenState.value)
    }

    @Test
    fun `a new rule starts on the first watched pair at its current rate`() = runTest {
        watchlist.value = listOf(watched(1, CurrencyPair(EUR, PLN), NBP, "4.2718"))

        val viewModel = listing()
        viewModel.obtainAction(AlertsUiAction.NewRuleClicked)

        val draft = checkNotNull(viewModel.state().draft)

        assertNull(draft.ruleId)
        assertEquals(1L, draft.watchedPairId)
        assertEquals(AlertDirection.ABOVE, draft.direction)
        assertEquals("4.2718", draft.threshold)
    }

    @Test
    fun `a typed threshold is saved against the chosen pair`() = runTest {
        watchlist.value = listOf(
            watched(1, CurrencyPair(EUR, PLN), NBP, "4.2718"),
            watched(2, CurrencyPair(EUR, USD), ECB, "1.07"),
        )

        val viewModel = listing()
        viewModel.obtainAction(AlertsUiAction.NewRuleClicked)
        viewModel.obtainAction(AlertsUiAction.PairPicked(2))
        viewModel.obtainAction(AlertsUiAction.DirectionPicked(AlertDirection.BELOW))
        viewModel.obtainAction(AlertsUiAction.ThresholdTyped("1,05"))
        viewModel.obtainAction(AlertsUiAction.ModePicked(AlertMode.ONCE))
        viewModel.obtainAction(AlertsUiAction.SaveClicked)
        runCurrent()

        assertEquals(
            listOf(
                Saved(
                    id = null,
                    watchedPairId = 2,
                    direction = AlertDirection.BELOW,
                    threshold = checkNotNull(Rate.parse("1.05")),
                    mode = AlertMode.ONCE,
                    enabled = true,
                )
            ),
            saved,
        )
        assertNull(viewModel.state().draft)
    }

    @Test
    fun `an empty threshold cannot be saved`() = runTest {
        watchlist.value = listOf(watched(1, CurrencyPair(EUR, PLN), NBP, "4.2718"))

        val viewModel = listing()
        viewModel.obtainAction(AlertsUiAction.NewRuleClicked)
        viewModel.obtainAction(AlertsUiAction.ThresholdTyped(""))

        assertTrue(checkNotNull(viewModel.state().draft).savable.not())

        viewModel.obtainAction(AlertsUiAction.SaveClicked)
        runCurrent()

        assertTrue(saved.isEmpty())
    }

    @Test
    fun `tapping a rule opens it for editing`() = runTest {
        watchlist.value = listOf(watched(1, CurrencyPair(EUR, PLN), NBP, "4.2718"))
        rules.value = listOf(rule(id = 5, threshold = "4.5", mode = AlertMode.ONCE))

        val viewModel = listing()
        viewModel.obtainAction(AlertsUiAction.RuleClicked(5))

        val draft = checkNotNull(viewModel.state().draft)

        assertEquals(5L, draft.ruleId)
        assertEquals("4.5", draft.threshold)
        assertEquals(AlertMode.ONCE, draft.mode)
        assertEquals(checkNotNull(Rate.parse("4.2718")), draft.currentRate)
    }

    @Test
    fun `editing keeps the rule id`() = runTest {
        watchlist.value = listOf(watched(1, CurrencyPair(EUR, PLN), NBP, "4.2718"))
        rules.value = listOf(rule(id = 5))

        val viewModel = listing()
        viewModel.obtainAction(AlertsUiAction.RuleClicked(5))
        viewModel.obtainAction(AlertsUiAction.ThresholdTyped("4.9"))
        viewModel.obtainAction(AlertsUiAction.SaveClicked)
        runCurrent()

        assertEquals(5L, saved.single().id)
    }

    @Test
    fun `a switch turns a rule off`() = runTest {
        watchlist.value = listOf(watched(1, CurrencyPair(EUR, PLN), NBP, "4.2718"))
        rules.value = listOf(rule(id = 5))

        val viewModel = listing()
        viewModel.obtainAction(AlertsUiAction.RuleToggled(id = 5, enabled = false))
        runCurrent()

        assertEquals(listOf(5L to false), toggled)
    }

    @Test
    fun `deleting closes the sheet and drops the rule`() = runTest {
        watchlist.value = listOf(watched(1, CurrencyPair(EUR, PLN), NBP, "4.2718"))
        rules.value = listOf(rule(id = 5))

        val viewModel = listing()
        viewModel.obtainAction(AlertsUiAction.RuleClicked(5))
        viewModel.obtainAction(AlertsUiAction.DeleteClicked)
        runCurrent()

        assertEquals(listOf(5L), deleted)
        assertNull(viewModel.state().draft)
    }

    @Test
    fun `a fresh rate reaches an open draft`() = runTest {
        watchlist.value = listOf(watched(1, CurrencyPair(EUR, PLN), NBP, "4.2718"))

        val viewModel = listing()
        viewModel.obtainAction(AlertsUiAction.NewRuleClicked)

        watchlist.value = listOf(watched(1, CurrencyPair(EUR, PLN), NBP, "4.3001"))
        runCurrent()

        assertEquals(
            checkNotNull(Rate.parse("4.3001")),
            checkNotNull(viewModel.state().draft).currentRate,
        )
    }

    @Test
    fun `a flipped pair is shown the way the watchlist shows it`() = runTest {
        watchlist.value = listOf(
            watched(1, CurrencyPair(EUR, PLN), NBP, "4.0", inverted = true),
        )
        rules.value = listOf(rule(id = 5, threshold = "4.0"))

        val viewModel = listing()
        val row = viewModel.state().rules.single()

        assertEquals(CurrencyPair(PLN, EUR), row.pair)
        assertEquals(AlertDirection.BELOW, row.direction)
        assertEquals(checkNotNull(Rate.parse("0.25")), row.threshold)
    }

    @Test
    fun `a threshold typed on a flipped pair is stored the stored way`() = runTest {
        watchlist.value = listOf(
            watched(1, CurrencyPair(EUR, PLN), NBP, "4.0", inverted = true),
        )

        val viewModel = listing()
        viewModel.obtainAction(AlertsUiAction.NewRuleClicked)

        val draft = checkNotNull(viewModel.state().draft)

        assertEquals(CurrencyPair(PLN, EUR), draft.pair)
        assertEquals("0.25", draft.threshold)

        viewModel.obtainAction(AlertsUiAction.ThresholdTyped("0.2"))
        viewModel.obtainAction(AlertsUiAction.SaveClicked)
        runCurrent()

        val saved = saved.single()

        assertEquals(AlertDirection.BELOW, saved.direction)
        assertEquals(checkNotNull(Rate.parse("5.0")), saved.threshold)
    }

    @Test
    fun `a flipped rule opens with what it shows`() = runTest {
        watchlist.value = listOf(
            watched(1, CurrencyPair(EUR, PLN), NBP, "4.0", inverted = true),
        )
        rules.value = listOf(rule(id = 5, threshold = "5.0", direction = AlertDirection.BELOW))

        val viewModel = listing()
        viewModel.obtainAction(AlertsUiAction.RuleClicked(5))

        val draft = checkNotNull(viewModel.state().draft)

        assertEquals("0.2", draft.threshold)
        assertEquals(AlertDirection.ABOVE, draft.direction)
        assertEquals(checkNotNull(Rate.parse("0.25")), draft.currentRate)
    }

    @Test
    fun `saving a live rule asks about notifications`() = runTest {
        watchlist.value = listOf(watched(1, CurrencyPair(EUR, PLN), NBP, "4.2718"))

        val viewModel = listing()
        val seen = mutableListOf<AlertsUiEffect>()
        val watcher = launch { viewModel.effect.toList(seen) }

        viewModel.obtainAction(AlertsUiAction.NewRuleClicked)
        viewModel.obtainAction(AlertsUiAction.SaveClicked)
        runCurrent()

        assertEquals(listOf<AlertsUiEffect>(AlertsUiEffect.RuleArmed), seen)

        watcher.cancel()
    }

    @Test
    fun `switching a rule off asks nothing`() = runTest {
        watchlist.value = listOf(watched(1, CurrencyPair(EUR, PLN), NBP, "4.2718"))
        rules.value = listOf(rule(id = 5))

        val viewModel = listing()
        val seen = mutableListOf<AlertsUiEffect>()
        val watcher = launch { viewModel.effect.toList(seen) }

        viewModel.obtainAction(AlertsUiAction.RuleToggled(id = 5, enabled = false))
        runCurrent()

        assertTrue(seen.isEmpty())

        viewModel.obtainAction(AlertsUiAction.RuleToggled(id = 5, enabled = true))
        runCurrent()

        assertEquals(listOf<AlertsUiEffect>(AlertsUiEffect.RuleArmed), seen)

        watcher.cancel()
    }
}
