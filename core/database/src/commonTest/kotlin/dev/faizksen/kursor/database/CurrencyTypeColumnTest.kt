package dev.faizksen.kursor.database

import dev.faizksen.kursor.database.consts.CurrencyTypeColumn
import kotlin.test.Test
import kotlin.test.assertEquals

class CurrencyTypeColumnTest {
    private val catalogueConverters = CatalogueConverters()

    private val currencyTypes = listOf(
        CurrencyTypeColumn.Fiat to "fiat",
        CurrencyTypeColumn.Crypto to "crypto",
        CurrencyTypeColumn.Metal to "metal",
        CurrencyTypeColumn.Other to "other",
    )

    @Test
    fun `catalogue converter knows all of currency type`() {
        currencyTypes.forEach { (column, _) ->
            val restored = catalogueConverters.toCurrencyTypeColumn(
                catalogueConverters.fromCurrencyType(column)
            )
            assertEquals(column, restored, "currency type $column")
        }
    }

    @Test
    fun `currency types keep their column values`() {
        currencyTypes.forEach { (column, value) ->
            assertEquals(value, catalogueConverters.fromCurrencyType(column), "currency type $column")
        }
    }

    @Test
    fun `currency types have distinct column values`() {
        val values = currencyTypes.map { (column, _) ->
            catalogueConverters.fromCurrencyType(column)
        }

        assertEquals(currencyTypes.size, values.toSet().size)
    }

    @Test
    fun `the fiat column is the one the catalogue query asks for`() {
        assertEquals("fiat", catalogueConverters.fromCurrencyType(CurrencyTypeColumn.Fiat))
    }

    @Test
    fun `an other type is told apart from an unreadable one`() {
        assertEquals(CurrencyTypeColumn.Other, catalogueConverters.toCurrencyTypeColumn("other"))
        assertEquals(
            CurrencyTypeColumn.Unrecognized("stablecoin"),
            catalogueConverters.toCurrencyTypeColumn("stablecoin"),
        )
    }

    @Test
    fun `Unrecognized value is acceptable`() {
        assertEquals(
            CurrencyTypeColumn.Unrecognized("whatever"),
            catalogueConverters.toCurrencyTypeColumn("whatever"),
        )
    }

    @Test
    fun `Unrecognized value stays the same after rewriting to database`() {
        assertEquals(
            "whatever",
            catalogueConverters.fromCurrencyType(CurrencyTypeColumn.Unrecognized("whatever")),
        )
    }

    @Test
    fun `wrong register value in database is Unrecognized`() {
        assertEquals(
            CurrencyTypeColumn.Unrecognized("Fiat"),
            catalogueConverters.toCurrencyTypeColumn("Fiat"),
        )
    }
}
