package dev.faizksen.kursor.watchlist.addpair

import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.Provider
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.PublishCadence
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class ProviderFilterTest {

    @Test
    fun anEmptyQueryKeepsEverything() {
        assertEquals(listOf("IMF", "ECB", "NBP"), PROVIDERS.matching(query = "").keys())
    }

    @Test
    fun aQueryMatchesTheKey() {
        assertEquals(listOf("IMF"), PROVIDERS.matching(query = "imf").keys())
    }

    @Test
    fun aQueryMatchesTheName() {
        assertEquals(listOf("ECB", "NBP"), PROVIDERS.matching(query = "bank").keys())
    }

    @Test
    fun aQueryIsTrimmedAndCaseIsIgnored() {
        assertEquals(listOf("NBP"), PROVIDERS.matching(query = "  PoLsKi ").keys())
    }

    @Test
    fun aQueryMatchingNothingLeavesNothing() {
        assertEquals(emptyList<String>(), PROVIDERS.matching(query = "zzz").keys())
    }

    @Test
    fun theOrderIsLeftAlone() {
        assertEquals(listOf("ECB", "NBP"), PROVIDERS.matching(query = "an").keys())
    }

    private fun List<Provider>.keys(): List<String> = map { provider -> provider.key.key }

    private companion object {
        fun provider(key: String, name: String) = Provider(
            key = ProviderKey(key),
            name = name,
            rateType = null,
            pivotCurrency = CurrencyCode("EUR"),
            cadence = PublishCadence.DAILY,
            latestDate = LocalDate.parse("2026-12-04"),
            dataUrl = null,
        )

        val PROVIDERS = listOf(
            provider("IMF", "International Monetary Fund"),
            provider("ECB", "European Central Bank"),
            provider("NBP", "Narodowy Bank Polski"),
        )
    }
}
