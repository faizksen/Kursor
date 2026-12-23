package dev.faizksen.kursor.domain

import dev.faizksen.kursor.model.HistoryPeriod
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.Rate
import dev.faizksen.kursor.model.RatePoint
import dev.faizksen.kursor.model.SourceId
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PairHistoryWindowTest {

    @Test
    fun thePeriodCutsTheSeriesAndKeepsTheOrder() {
        val history = historyOf(series(), HistoryPeriod.MONTH, TODAY)

        assertEquals(
            listOf("2026-11-13", "2026-11-27", "2026-12-01", "2026-12-04"),
            history.points.map { point -> point.date.toString() },
        )
    }

    @Test
    fun theChangeOverThePeriodRunsFromItsFirstPointToItsLast() {
        val change = historyOf(series(), HistoryPeriod.MONTH, TODAY).overPeriod

        assertEquals(LocalDate.parse("2026-11-13"), change?.from?.date)
        assertEquals(LocalDate.parse("2026-12-04"), change?.to?.date)
    }

    @Test
    fun theChangeSincePreviousPublicationIgnoresThePeriod() {
        val month = historyOf(series(), HistoryPeriod.MONTH, TODAY).sincePreviousPublication
        val year = historyOf(series(), HistoryPeriod.YEAR, TODAY).sincePreviousPublication

        assertEquals(LocalDate.parse("2026-12-01"), month?.from?.date)
        assertEquals(LocalDate.parse("2026-12-04"), month?.to?.date)
        assertEquals(month, year)
    }

    @Test
    fun theChangeIsMeasuredInBothUnitsAndPercent() {
        val change = historyOf(series(), HistoryPeriod.MONTH, TODAY).sincePreviousPublication!!

        assertEquals(Rate.parse("-0.0178"), change.absolute)
        assertEquals(-0.41, change.percent, 0.01)
    }

    @Test
    fun theMinimumAndMaximumAreTakenInsideThePeriod() {
        val month = historyOf(series(), HistoryPeriod.MONTH, TODAY)
        val year = historyOf(series(), HistoryPeriod.YEAR, TODAY)

        assertEquals(LocalDate.parse("2026-12-04"), month.minimum?.date)
        assertEquals(LocalDate.parse("2026-11-27"), month.maximum?.date)
        assertEquals(LocalDate.parse("2026-01-08"), year.minimum?.date)
    }

    @Test
    fun aSeriesThatStartsInsideThePeriodIsMarkedShortened() {
        val short = historyOf(
            points = listOf(point("2026-11-27", "4.3008"), point("2026-12-04", "4.2718")),
            period = HistoryPeriod.YEAR,
            today = TODAY,
        )

        assertTrue(short.shortened)
        assertFalse(historyOf(series(), HistoryPeriod.MONTH, TODAY).shortened)
    }

    @Test
    fun aSingleStoredPublicationLeavesNothingToDraw() {
        val history = historyOf(listOf(point("2026-12-04", "4.2718")), HistoryPeriod.MONTH, TODAY)

        assertFalse(history.hasLine)
        assertNull(history.overPeriod)
        assertNull(history.sincePreviousPublication)
        assertEquals(LocalDate.parse("2026-12-04"), history.minimum?.date)
    }

    @Test
    fun anEmptyHistoryLeavesEveryFigureUnset() {
        val history = historyOf(emptyList(), HistoryPeriod.MONTH, TODAY)

        assertFalse(history.hasLine)
        assertFalse(history.shortened)
        assertNull(history.minimum)
        assertNull(history.maximum)
    }

    @Test
    fun aRateDatedAheadOfTodayStaysInThePeriod() {
        val history = historyOf(
            points = series() + point("2026-12-06", "4.2800"),
            period = HistoryPeriod.MONTH,
            today = TODAY,
        )

        assertEquals(LocalDate.parse("2026-12-06"), history.points.last().date)
        assertEquals(LocalDate.parse("2026-12-06"), history.sincePreviousPublication?.to?.date)
    }

    private fun series() = listOf(
        point("2026-01-08", "4.1444"),
        point("2026-09-02", "4.2584"),
        point("2026-11-13", "4.2748"),
        point("2026-11-27", "4.3008"),
        point("2026-12-01", "4.2896"),
        point("2026-12-04", "4.2718"),
    )

    private fun point(date: String, value: String) = RatePoint(
        date = LocalDate.parse(date),
        value = Rate.parse(value)!!,
        sourceId = SourceId.FRANKFURTER,
        provider = ProviderKey("NBP"),
    )

    private companion object {
        val TODAY = LocalDate.parse("2026-12-05")
    }
}
