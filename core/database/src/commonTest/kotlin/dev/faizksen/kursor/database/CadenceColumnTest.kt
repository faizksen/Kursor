package dev.faizksen.kursor.database

import dev.faizksen.kursor.database.consts.CadenceColumn
import kotlin.test.Test
import kotlin.test.assertEquals

class CadenceColumnTest {
    private val catalogueConverters = CatalogueConverters()

    private val cadences = listOf(
        CadenceColumn.Daily to "daily",
        CadenceColumn.Weekly to "weekly",
        CadenceColumn.Monthly to "monthly",
        CadenceColumn.Quarterly to "quarterly",
        CadenceColumn.Unknown to "unknown",
    )

    @Test
    fun `catalogue converter knows all of cadence`() {
        cadences.forEach { (column, _) ->
            val restored = catalogueConverters.toCadenceColumn(
                catalogueConverters.fromCadence(column)
            )
            assertEquals(column, restored, "cadence $column")
        }
    }

    @Test
    fun `cadences keep their column values`() {
        cadences.forEach { (column, value) ->
            assertEquals(value, catalogueConverters.fromCadence(column), "cadence $column")
        }
    }

    @Test
    fun `cadences have distinct column values`() {
        val values = cadences.map { (column, _) -> catalogueConverters.fromCadence(column) }

        assertEquals(cadences.size, values.toSet().size)
    }

    @Test
    fun `an unknown cadence is told apart from an unreadable one`() {
        assertEquals(CadenceColumn.Unknown, catalogueConverters.toCadenceColumn("unknown"))
        assertEquals(
            CadenceColumn.Unrecognized("fortnightly"),
            catalogueConverters.toCadenceColumn("fortnightly"),
        )
    }

    @Test
    fun `Unrecognized value is acceptable`() {
        assertEquals(
            CadenceColumn.Unrecognized("whatever"),
            catalogueConverters.toCadenceColumn("whatever"),
        )
    }

    @Test
    fun `Unrecognized value stays the same after rewriting to database`() {
        assertEquals(
            "whatever",
            catalogueConverters.fromCadence(CadenceColumn.Unrecognized("whatever")),
        )
    }

    @Test
    fun `wrong register value in database is Unrecognized`() {
        assertEquals(
            CadenceColumn.Unrecognized("Daily"),
            catalogueConverters.toCadenceColumn("Daily"),
        )
    }
}
