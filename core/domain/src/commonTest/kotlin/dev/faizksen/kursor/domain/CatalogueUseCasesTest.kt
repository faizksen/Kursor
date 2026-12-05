package dev.faizksen.kursor.domain

import dev.faizksen.kursor.data.CatalogueRepository
import dev.faizksen.kursor.model.Currency
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.CurrencyType
import dev.faizksen.kursor.model.Provider
import dev.faizksen.kursor.model.ProviderKey
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class CatalogueUseCasesTest {

    private var now = NOW

    private val clock = object : Clock {
        override fun now(): Instant = now
    }

    private val catalogue = object : CatalogueRepository {
        var fetchedAt: Instant? = null
        var currencies: List<Currency> = listOf(EUR, PLN)
        var currenciesAsked = 0
        var refreshCalls = 0

        override suspend fun fetchedAt(): Instant? = fetchedAt

        override suspend fun refresh() {
            refreshCalls++
        }

        override suspend fun fiatCurrencies(): List<Currency> {
            currenciesAsked++
            return currencies
        }

        override suspend fun providers(keys: List<ProviderKey>): List<Provider> = emptyList()

        override suspend fun providersFor(pair: CurrencyPair): List<Provider> = emptyList()
    }

    private val pickable = PickableCurrenciesUseCaseImpl(catalogue, clock)
    private val refreshCatalogue = RefreshCatalogueUseCaseImpl(catalogue, clock)

    @Test
    fun aFreshCatalogueServesItsCurrencies() = runTest {
        fetchedAgo(1.hours)

        val result = pickable()

        assertEquals(listOf(EUR, PLN), result.currencies)
        assertFalse(result.tooOldToPick)
    }

    @Test
    fun aCatalogueThatWasNeverFetchedCannotBePickedFrom() = runTest {
        catalogue.fetchedAt = null

        val result = pickable()

        assertTrue(result.tooOldToPick)
        assertEquals(emptyList(), result.currencies)
    }

    @Test
    fun aCatalogueThatWasNeverFetchedIsNotEvenRead() = runTest {
        catalogue.fetchedAt = null

        pickable()

        assertEquals(0, catalogue.currenciesAsked)
    }

    @Test
    fun aCatalogueADayOldCannotBePickedFrom() = runTest {
        fetchedAgo(1.days)

        val result = pickable()

        assertTrue(result.tooOldToPick)
        assertEquals(emptyList(), result.currencies)
    }

    @Test
    fun aCatalogueJustUnderADayOldCanStillBePickedFrom() = runTest {
        fetchedAgo(1.days - 1.seconds)

        val result = pickable()

        assertFalse(result.tooOldToPick)
        assertEquals(listOf(EUR, PLN), result.currencies)
    }

    @Test
    fun aCatalogueTooOldToPickFromIsNotRead() = runTest {
        fetchedAgo(2.days)

        pickable()

        assertEquals(0, catalogue.currenciesAsked)
    }

    @Test
    fun aCatalogueThatWasNeverFetchedIsRefreshed() = runTest {
        catalogue.fetchedAt = null

        refreshCatalogue()

        assertEquals(1, catalogue.refreshCalls)
    }

    @Test
    fun aCatalogueAnHourOldIsRefreshed() = runTest {
        fetchedAgo(1.hours)

        refreshCatalogue()

        assertEquals(1, catalogue.refreshCalls)
    }

    @Test
    fun aCatalogueJustUnderAnHourOldIsLeftAlone() = runTest {
        fetchedAgo(1.hours - 1.seconds)

        refreshCatalogue()

        assertEquals(0, catalogue.refreshCalls)
    }

    @Test
    fun aCatalogueFetchedAMomentAgoIsLeftAlone() = runTest {
        fetchedAgo(5.minutes)

        refreshCatalogue()

        assertEquals(0, catalogue.refreshCalls)
    }

    @Test
    fun theSameCatalogueFallsOutOfDateAsTheClockMovesOn() = runTest {
        fetchedAgo(Duration.ZERO)

        refreshCatalogue()
        assertEquals(0, catalogue.refreshCalls)

        now += 1.hours
        refreshCatalogue()
        assertEquals(1, catalogue.refreshCalls)

        now += 23.hours
        assertTrue(pickable().tooOldToPick)
    }

    private fun fetchedAgo(elapsed: Duration) {
        catalogue.fetchedAt = now - elapsed
    }

    private companion object {
        val NOW = Instant.parse("2026-11-18T12:00:00Z")

        val EUR = Currency(
            code = CurrencyCode("EUR"),
            name = "Euro",
            symbol = "€",
            type = CurrencyType.FIAT,
        )

        val PLN = Currency(
            code = CurrencyCode("PLN"),
            name = "Polish Zloty",
            symbol = "zł",
            type = CurrencyType.FIAT,
        )
    }
}
