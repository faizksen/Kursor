package dev.faizksen.kursor.domain

import dev.faizksen.kursor.data.CatalogueRepository
import dev.faizksen.kursor.data.RatesRepository
import dev.faizksen.kursor.model.Currency
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.Provider
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.PublishCadence
import dev.faizksen.kursor.model.Rate
import dev.faizksen.kursor.model.RatePoint
import dev.faizksen.kursor.model.SourceId
import dev.faizksen.kursor.model.SyncReport
import dev.faizksen.kursor.model.WatchedPairWithRate
import dev.faizksen.kursor.model.WidgetSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class ConversionRateUseCaseTest {

    private var coverage: Map<CurrencyCode, List<Provider>> = emptyMap()
    private var rates: Map<Pair<CurrencyPair, ProviderKey>, RatePoint> = emptyMap()
    private var asked: List<Pair<CurrencyPair, ProviderKey>> = emptyList()

    private val catalogueRepository = object : CatalogueRepository {
        override suspend fun fetchedAt(): Instant? = error("not used")

        override suspend fun refresh() = error("not used")

        override suspend fun fiatCurrencies(): List<Currency> = error("not used")

        override suspend fun providers(keys: List<ProviderKey>): List<Provider> = error("not used")

        override suspend fun providersFor(pair: CurrencyPair): List<Provider> {
            val base = coverage[pair.base].orEmpty()
            val quote = coverage[pair.quote].orEmpty()

            return base.filter { provider -> provider in quote }
        }
    }

    private val ratesRepository = object : RatesRepository {
        override fun observeWatchlist(): Flow<List<WatchedPairWithRate>> = error("not used")

        override fun observeWatchedPair(id: Long): Flow<WatchedPairWithRate?> = error("not used")

        override suspend fun refresh(sourceId: SourceId, only: CurrencyPair?): SyncReport =
            error("not used")

        override fun observeHistory(
            pair: CurrencyPair,
            provider: ProviderKey,
            from: LocalDate,
        ): Flow<List<RatePoint>> = error("not used")

        override suspend fun ensureHistoryLoaded(
            sourceId: SourceId,
            pair: CurrencyPair,
            provider: ProviderKey,
            from: LocalDate,
            to: LocalDate,
        ): SyncReport = error("not used")

        override suspend fun forgetRates() = error("not used")

        override suspend fun pruneHistoryBefore(date: LocalDate) = error("not used")

        override suspend fun peekRate(
            sourceId: SourceId,
            pair: CurrencyPair,
            provider: ProviderKey,
        ): RatePoint? {
            asked = asked + (pair to provider)
            return rates[pair to provider]
        }

        override suspend fun widgetSnapshot(limit: Int): WidgetSnapshot = error("not used")
    }

    private val settingsStore = FakeSettingsStore()

    private val conversionRate: ConversionRateUseCase = ConversionRateUseCaseImpl(
        ratesRepository = ratesRepository,
        catalogueRepository = catalogueRepository,
        settingsStore = settingsStore,
    )

    @Test
    fun `a pair one issuer publishes is taken straight`() = runTest {
        coverage = mapOf(EUR to listOf(ECB, NBP), PLN to listOf(ECB, NBP))
        rates = mapOf((EUR_PLN to NBP.key) to point("4.2718", "2026-12-22"))

        val result = conversionRate(EUR_PLN, null)

        assertEquals("4.2718", result?.value?.toPlainString())
        assertEquals(LocalDate.parse("2026-12-22"), result?.date)
        assertEquals(listOf(NBP.key), result?.issuers?.map { it.key })
        assertNull(result?.pivot)
    }

    @Test
    fun `the chosen issuer wins over the ranking`() = runTest {
        coverage = mapOf(EUR to listOf(ECB, NBP), PLN to listOf(ECB, NBP))
        rates = mapOf((EUR_PLN to ECB.key) to point("4.2700", "2026-12-22"))

        val result = conversionRate(EUR_PLN, ECB.key)

        assertEquals("4.27", result?.value?.toPlainString())
        assertEquals(listOf(ECB.key), result?.issuers?.map { it.key })
    }

    @Test
    fun `a pair nobody publishes is counted through the pivot`() = runTest {
        coverage = mapOf(
            EUR to listOf(ECB, NBP, CBR),
            PLN to listOf(ECB, NBP),
            RUB to listOf(CBR),
        )
        rates = mapOf(
            (CurrencyPair(EUR, PLN) to NBP.key) to point("4.2718", "2026-12-22"),
            (CurrencyPair(EUR, RUB) to CBR.key) to point("92.4", "2026-12-21"),
        )

        val result = conversionRate(PLN_RUB, null)

        assertEquals("21.63022613", result?.value?.toPlainString())
        assertEquals(EUR, result?.pivot)
        assertEquals(setOf(NBP.key, CBR.key), result?.issuers?.map { it.key }?.toSet())
    }

    @Test
    fun `a cross takes the older of the two dates`() = runTest {
        coverage = mapOf(
            EUR to listOf(ECB, NBP, CBR),
            PLN to listOf(ECB, NBP),
            RUB to listOf(CBR),
        )
        rates = mapOf(
            (CurrencyPair(EUR, PLN) to NBP.key) to point("4.2718", "2026-12-22"),
            (CurrencyPair(EUR, RUB) to CBR.key) to point("92.4", "2026-12-19"),
        )

        assertEquals(LocalDate.parse("2026-12-19"), conversionRate(PLN_RUB, null)?.date)
    }

    @Test
    fun `a leg without a rate leaves nothing`() = runTest {
        coverage = mapOf(
            EUR to listOf(ECB, NBP, CBR),
            PLN to listOf(ECB, NBP),
            RUB to listOf(CBR),
        )
        rates = mapOf((CurrencyPair(EUR, PLN) to NBP.key) to point("4.2718", "2026-12-22"))

        assertNull(conversionRate(PLN_RUB, null))
    }

    @Test
    fun `a pair of the same currency is refused`() = runTest {
        assertNull(conversionRate(CurrencyPair(EUR, EUR), null))
        assertEquals(emptyList(), asked)
    }

    @Test
    fun `a pair with no rate anywhere leaves nothing`() = runTest {
        coverage = mapOf(EUR to listOf(ECB, NBP), PLN to listOf(ECB, NBP))

        assertNull(conversionRate(EUR_PLN, null))
    }

    private fun point(value: String, date: String) = RatePoint(
        date = LocalDate.parse(date),
        value = Rate.parse(value)!!,
        sourceId = SourceId.FRANKFURTER,
        provider = null,
    )

    private companion object {
        val EUR = CurrencyCode("EUR")
        val PLN = CurrencyCode("PLN")
        val RUB = CurrencyCode("RUB")

        val EUR_PLN = CurrencyPair(base = EUR, quote = PLN)
        val PLN_RUB = CurrencyPair(base = PLN, quote = RUB)

        val ECB = Provider(
            key = ProviderKey("ECB"),
            name = "European Central Bank",
            rateType = "reference rate",
            pivotCurrency = EUR,
            cadence = PublishCadence.DAILY,
            latestDate = LocalDate.parse("2026-12-22"),
            dataUrl = null,
        )

        val NBP = ECB.copy(
            key = ProviderKey("NBP"),
            name = "Narodowy Bank Polski",
            rateType = "average rate",
            pivotCurrency = PLN,
        )

        val CBR = ECB.copy(
            key = ProviderKey("CBR"),
            name = "Банк России",
            rateType = "official rate",
            pivotCurrency = RUB,
        )
    }
}
