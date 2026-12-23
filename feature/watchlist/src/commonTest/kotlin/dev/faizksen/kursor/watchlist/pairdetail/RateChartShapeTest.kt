package dev.faizksen.kursor.watchlist.pairdetail

import dev.faizksen.kursor.model.HistoryPeriod
import dev.faizksen.kursor.model.PairHistory
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.PublishCadence
import dev.faizksen.kursor.model.Rate
import dev.faizksen.kursor.model.RatePoint
import dev.faizksen.kursor.model.SourceId
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RateChartShapeTest {

    @Test
    fun `a single point draws no line`() {
        val shape = chartShapeOf(
            history = history(points = listOf(point("2026-12-11", "4.25"))),
            cadence = PublishCadence.DAILY,
            today = TODAY,
            quiet = false,
        )

        assertNull(shape)
    }

    @Test
    fun `the weekend is no gap for an issuer publishing on workdays`() {
        val shape = chartShapeOf(
            history = history(
                points = listOf(
                    point("2026-12-11", "4.25"),
                    point("2026-12-14", "4.26"),
                ),
            ),
            cadence = PublishCadence.DAILY,
            today = TODAY,
            quiet = false,
        )

        assertNotNull(shape)
        assertFalse(shape.points.last().afterGap)
    }

    @Test
    fun `a holiday week breaks the line of an issuer publishing on workdays`() {
        val shape = chartShapeOf(
            history = history(
                points = listOf(
                    point("2026-12-04", "4.25"),
                    point("2026-12-14", "4.26"),
                ),
            ),
            cadence = PublishCadence.DAILY,
            today = TODAY,
            quiet = false,
        )

        assertNotNull(shape)
        assertTrue(shape.points.last().afterGap)
    }

    @Test
    fun `a weekly issuer keeps its line over the same ten days`() {
        val shape = chartShapeOf(
            history = history(
                points = listOf(
                    point("2026-12-04", "4.25"),
                    point("2026-12-14", "4.26"),
                ),
            ),
            cadence = PublishCadence.WEEKLY,
            today = TODAY,
            quiet = false,
        )

        assertNotNull(shape)
        assertFalse(shape.points.last().afterGap)
    }

    @Test
    fun `the last point sits at the right edge when it is dated today`() {
        val shape = chartShapeOf(
            history = history(
                points = listOf(
                    point("2026-11-23", "4.25"),
                    point(TODAY.toString(), "4.26"),
                ),
            ),
            cadence = PublishCadence.DAILY,
            today = TODAY,
            quiet = false,
        )

        assertNotNull(shape)
        assertEquals(1f, shape.points.last().x)
        assertEquals(0f, shape.points.first().x)
    }

    @Test
    fun `a shortened history starts at its first point`() {
        val shape = chartShapeOf(
            history = history(
                points = listOf(
                    point("2026-12-14", "4.25"),
                    point("2026-12-21", "4.26"),
                ),
                shortened = true,
            ),
            cadence = PublishCadence.DAILY,
            today = TODAY,
            quiet = false,
        )

        assertNotNull(shape)
        assertEquals(0f, shape.points.first().x)
    }

    @Test
    fun `the highest point sits above the lowest one`() {
        val shape = chartShapeOf(
            history = history(
                points = listOf(
                    point("2026-12-11", "4.20"),
                    point("2026-12-14", "4.30"),
                ),
            ),
            cadence = PublishCadence.DAILY,
            today = TODAY,
            quiet = false,
        )

        assertNotNull(shape)
        assertTrue(shape.points.last().y < shape.points.first().y)
        assertTrue(shape.points.all { placed -> placed.y > 0f && placed.y < 1f })
    }

    @Test
    fun `a quiet issuer gets a tail from its last point`() {
        val shape = chartShapeOf(
            history = history(
                points = listOf(
                    point("2026-12-01", "4.20"),
                    point("2026-12-04", "4.30"),
                ),
            ),
            cadence = PublishCadence.DAILY,
            today = TODAY,
            quiet = true,
        )

        assertNotNull(shape)
        assertEquals(shape.points.last().x, shape.tailStart)
    }

    @Test
    fun `a talking issuer gets no tail`() {
        val shape = chartShapeOf(
            history = history(
                points = listOf(
                    point("2026-12-01", "4.20"),
                    point("2026-12-04", "4.30"),
                ),
            ),
            cadence = PublishCadence.DAILY,
            today = TODAY,
            quiet = false,
        )

        assertNotNull(shape)
        assertNull(shape.tailStart)
    }

    @Test
    fun `the grid stands on round values`() {
        val step = niceGridStep(bottom = 4.2287, top = 4.2719)

        assertEquals(0.01, step)
        assertEquals(2, gridFractionDigits(step!!))
    }

    @Test
    fun `the grid keeps three to five lines`() {
        listOf(
            4.2287 to 4.2719,
            0.2301 to 0.2384,
            80.14 to 94.77,
        ).forEach { (bottom, top) ->
            val step = niceGridStep(bottom, top)

            assertNotNull(step, "no step for $bottom..$top")

            val lines = generateSequence(kotlin.math.ceil(bottom / step)) { line -> line + 1 }
                .takeWhile { line -> line * step <= top }
                .count()

            assertTrue(lines in 3..5, "$lines lines for $bottom..$top")
        }
    }

    @Test
    fun `the grid lines of a chart stay inside it`() {
        val shape = chartShapeOf(
            history = history(
                points = listOf(
                    point("2026-12-11", "4.2301"),
                    point("2026-12-14", "4.2588"),
                ),
            ),
            cadence = PublishCadence.DAILY,
            today = TODAY,
            quiet = false,
        )

        assertNotNull(shape)
        assertTrue(shape.gridLines.isNotEmpty())
        assertTrue(shape.gridLines.all { line -> line.y in 0f..1f })
    }

    private fun history(
        points: List<RatePoint>,
        shortened: Boolean = false,
    ) = PairHistory(
        period = HistoryPeriod.MONTH,
        points = points,
        shortened = shortened,
        overPeriod = null,
        sincePreviousPublication = null,
        minimum = points.minByOrNull { point -> point.value.units },
        maximum = points.maxByOrNull { point -> point.value.units },
    )

    private fun point(date: String, value: String) = RatePoint(
        date = LocalDate.parse(date),
        value = Rate.parse(value)!!,
        sourceId = SourceId.FRANKFURTER,
        provider = ProviderKey("NBP"),
    )

    private companion object {
        val TODAY = LocalDate.parse("2026-12-23")
    }
}
