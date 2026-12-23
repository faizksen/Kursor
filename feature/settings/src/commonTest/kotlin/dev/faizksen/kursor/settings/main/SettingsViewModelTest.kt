package dev.faizksen.kursor.settings.main

import dev.faizksen.kursor.domain.PickableCurrencies
import dev.faizksen.kursor.model.AppSettings
import dev.faizksen.kursor.model.Currency
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.CurrencyType
import dev.faizksen.kursor.model.HistoryPeriod
import dev.faizksen.kursor.model.SyncInterval
import dev.faizksen.kursor.model.ThemeChoice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val settings = MutableStateFlow(AppSettings.Default)

    private var pickedInterval: SyncInterval? = null
    private var pickedDepth: HistoryPeriod? = null
    private var pickedTheme: ThemeChoice? = null
    private var pickedBase: CurrencyCode? = null
    private var wifiOnly: Boolean? = null
    private var sparesBattery: Boolean? = null
    private var forgotten = false
    private var loads = 0

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun theScreenShowsWhatIsStored() = runTest(dispatcher) {
        settings.value = AppSettings.Default.copy(
            syncInterval = SyncInterval.H24,
            theme = ThemeChoice.DARK,
        )

        val model = viewModel()
        runCurrent()

        assertEquals(SyncInterval.H24, model.screenState.value.settings.syncInterval)
        assertEquals(ThemeChoice.DARK, model.screenState.value.settings.theme)
    }

    @Test
    fun pickingAnIntervalStoresIt() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(SettingsUiAction.SyncIntervalPicked(SyncInterval.H12))
        runCurrent()

        assertEquals(SyncInterval.H12, pickedInterval)
    }

    @Test
    fun pickingADepthAndAThemeStoresThemAndClosesTheSheet() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(SettingsUiAction.HistoryDepthPicked(HistoryPeriod.MONTH))
        model.obtainAction(SettingsUiAction.ThemePicked(ThemeChoice.LIGHT))
        runCurrent()

        assertEquals(HistoryPeriod.MONTH, pickedDepth)
        assertEquals(ThemeChoice.LIGHT, pickedTheme)
        assertNull(model.screenState.value.sheet)
    }

    @Test
    fun theCurrencySheetLoadsTheCatalogueOnce() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(SettingsUiAction.SheetOpened(SettingsSheet.BASE_CURRENCY))
        runCurrent()

        assertEquals(SettingsSheet.BASE_CURRENCY, model.screenState.value.sheet)
        assertEquals(1, loads)
        assertEquals(CURRENCIES, model.screenState.value.currencies)

        model.obtainAction(SettingsUiAction.SheetDismissed)
        model.obtainAction(SettingsUiAction.SheetOpened(SettingsSheet.BASE_CURRENCY))
        runCurrent()

        assertEquals(1, loads)
    }

    @Test
    fun pickingACurrencyStoresItAndClosesTheSheet() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(SettingsUiAction.SheetOpened(SettingsSheet.BASE_CURRENCY))
        model.obtainAction(SettingsUiAction.BaseCurrencyPicked(CurrencyCode("PLN")))
        runCurrent()

        assertEquals(CurrencyCode("PLN"), pickedBase)
        assertNull(model.screenState.value.sheet)
    }

    @Test
    fun theSwitchesReachTheStore() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(SettingsUiAction.WifiOnlyToggled(true))
        model.obtainAction(SettingsUiAction.SparesBatteryToggled(false))
        runCurrent()

        assertEquals(true, wifiOnly)
        assertEquals(false, sparesBattery)
    }

    @Test
    fun clearingTheCacheRunsOnceAndClosesTheDialog() = runTest(dispatcher) {
        val model = viewModel()
        runCurrent()

        model.obtainAction(SettingsUiAction.SheetOpened(SettingsSheet.FORGET_RATES))
        model.obtainAction(SettingsUiAction.ForgetConfirmed)
        runCurrent()

        assertTrue(forgotten)
        assertNull(model.screenState.value.sheet)
        assertEquals(false, model.screenState.value.forgetting)
    }

    private fun viewModel() = SettingsViewModel(
        observeSettings = { settings },
        pickableCurrencies = {
            loads += 1
            PickableCurrencies(currencies = CURRENCIES, tooOldToPick = false)
        },
        setBaseCurrency = { code -> pickedBase = code },
        setSyncInterval = { interval -> pickedInterval = interval },
        setWifiOnly = { only -> wifiOnly = only },
        setSparesBattery = { spares -> sparesBattery = spares },
        setHistoryDepth = { depth -> pickedDepth = depth },
        setTheme = { theme -> pickedTheme = theme },
        forgetRates = { forgotten = true },
    )

    private companion object {
        val CURRENCIES = listOf(
            Currency(CurrencyCode("EUR"), "Euro", "€", CurrencyType.FIAT),
            Currency(CurrencyCode("PLN"), "Zloty", "zł", CurrencyType.FIAT),
        )
    }
}
