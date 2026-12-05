package dev.faizksen.kursor.database

import dev.faizksen.kursor.database.consts.AttemptResultColumn
import kotlin.test.Test
import kotlin.test.assertEquals

class AttemptResultColumnTest {
    private val syncConverters = SyncLogConverters()

    private val attemptResults = listOf(
        AttemptResultColumn.Answered to "answered",
        AttemptResultColumn.Empty to "empty",
        AttemptResultColumn.Failed to "failed",
    )

    @Test
    fun `sync converter knows all of attempt result`() {
        attemptResults.forEach { (column, _) ->
            val restored = syncConverters.toAttemptResultColumn(
                syncConverters.fromAttemptResult(column)
            )
            assertEquals(column, restored, "attempt result $column")
        }
    }

    @Test
    fun `attempt results keep their column values`() {
        attemptResults.forEach { (column, value) ->
            assertEquals(value, syncConverters.fromAttemptResult(column), "attempt result $column")
        }
    }

    @Test
    fun `attempt results have distinct column values`() {
        val values = attemptResults.map { (column, _) -> syncConverters.fromAttemptResult(column) }

        assertEquals(attemptResults.size, values.toSet().size)
    }

    @Test
    fun `Unrecognized value is acceptable`() {
        assertEquals(
            AttemptResultColumn.Unrecognized("whatever"),
            syncConverters.toAttemptResultColumn("whatever"),
        )
    }

    @Test
    fun `Unrecognized value stays the same after rewriting to database`() {
        assertEquals(
            "whatever",
            syncConverters.fromAttemptResult(AttemptResultColumn.Unrecognized("whatever")),
        )
    }

    @Test
    fun `wrong register value in database is Unrecognized`() {
        assertEquals(
            AttemptResultColumn.Unrecognized("Answered"),
            syncConverters.toAttemptResultColumn("Answered"),
        )
    }

    @Test
    fun `an empty column is Unrecognized rather than a missing answer`() {
        assertEquals(
            AttemptResultColumn.Unrecognized(""),
            syncConverters.toAttemptResultColumn(""),
        )
    }
}
