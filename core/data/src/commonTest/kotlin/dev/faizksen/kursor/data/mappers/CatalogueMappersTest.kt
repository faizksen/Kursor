package dev.faizksen.kursor.data.mappers

import dev.faizksen.kursor.database.consts.CadenceColumn
import dev.faizksen.kursor.database.consts.CurrencyTypeColumn
import dev.faizksen.kursor.database.entities.ProviderCoverageEntity
import dev.faizksen.kursor.model.Currency
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.CurrencyType
import dev.faizksen.kursor.model.Provider
import dev.faizksen.kursor.model.ProviderCoverage
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.PublishCadence
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CatalogueMappersTest {

    @Test
    fun currencySurvivesRoundTrip() {
        val currency = Currency(
            code = CurrencyCode("PLN"),
            name = "Polish Zloty",
            symbol = "zł",
            type = CurrencyType.FIAT,
        )

        assertEquals(currency, currency.toEntity().toCurrency())
    }

    @Test
    fun everyCurrencyTypeSurvivesRoundTrip() {
        CurrencyType.entries.forEach { type ->
            val currency = currency(type)
            assertEquals(currency, currency.toEntity().toCurrency(), "currency type $type")
        }
    }

    @Test
    fun everyCurrencyTypeHasItsOwnColumn() {
        val columns = CurrencyType.entries.map { type -> type.toColumn() }

        assertEquals(CurrencyType.entries.size, columns.toSet().size)
    }

    @Test
    fun aCurrencyTypeTheCatalogueDoesNotKnowIsReadAsOther() {
        assertEquals(
            CurrencyType.OTHER,
            CurrencyTypeColumn.Unrecognized("stablecoin").toCurrencyType(),
        )
    }

    @Test
    fun providerSurvivesRoundTrip() {
        val provider = Provider(
            key = ProviderKey("NBP"),
            name = "Narodowy Bank Polski",
            rateType = "average rate",
            pivotCurrency = CurrencyCode("PLN"),
            cadence = PublishCadence.DAILY,
            latestDate = LocalDate.parse("2026-11-17"),
            dataUrl = "https://nbp.pl",
        )

        assertEquals(provider, provider.toEntity().toProvider())
    }

    @Test
    fun aProviderThatTellsNothingOptionalSurvivesRoundTrip() {
        val provider = provider(PublishCadence.UNKNOWN).copy(
            rateType = null,
            latestDate = null,
            dataUrl = null,
        )

        val restored = provider.toEntity().toProvider()

        assertEquals(provider, restored)
        assertNull(restored.rateType)
        assertNull(restored.latestDate)
        assertNull(restored.dataUrl)
    }

    @Test
    fun aProviderWithoutAPublicationDateKeepsTheColumnEmpty() {
        assertNull(provider(PublishCadence.DAILY).copy(latestDate = null).toEntity().latestDate)
    }

    @Test
    fun aPublicationDateIsStoredAsTextAndReadBackAsADate() {
        val provider = provider(PublishCadence.DAILY).copy(
            latestDate = LocalDate.parse("2026-01-02"),
        )

        assertEquals("2026-01-02", provider.toEntity().latestDate)
        assertEquals(LocalDate.parse("2026-01-02"), provider.toEntity().toProvider().latestDate)
    }

    @Test
    fun everyCadenceSurvivesRoundTrip() {
        PublishCadence.entries.forEach { cadence ->
            val provider = provider(cadence)
            assertEquals(provider, provider.toEntity().toProvider(), "cadence $cadence")
        }
    }

    @Test
    fun everyCadenceHasItsOwnColumn() {
        val columns = PublishCadence.entries.map { cadence -> cadence.toColumn() }

        assertEquals(PublishCadence.entries.size, columns.toSet().size)
    }

    @Test
    fun aCadenceTheCatalogueDoesNotKnowIsReadAsUnknown() {
        assertEquals(
            PublishCadence.UNKNOWN,
            CadenceColumn.Unrecognized("fortnightly").toCadence(),
        )
    }

    @Test
    fun coverageBecomesItsOwnRow() {
        val coverage = ProviderCoverage(
            provider = ProviderKey("NBP"),
            currency = CurrencyCode("PLN"),
        )

        assertEquals(ProviderCoverageEntity(providerKey = "NBP", code = "PLN"), coverage.toEntity())
    }

    private fun currency(type: CurrencyType) = Currency(
        code = CurrencyCode("XAU"),
        name = "Gold",
        symbol = "XAU",
        type = type,
    )

    private fun provider(cadence: PublishCadence) = Provider(
        key = ProviderKey("ECB"),
        name = "European Central Bank",
        rateType = "reference rate",
        pivotCurrency = CurrencyCode("EUR"),
        cadence = cadence,
        latestDate = LocalDate.parse("2026-11-17"),
        dataUrl = "https://ecb.europa.eu",
    )
}
