package dev.faizksen.kursor.domain

import dev.faizksen.kursor.model.HistoryPeriod
import dev.faizksen.kursor.model.PairHistory
import dev.faizksen.kursor.model.RateChange
import dev.faizksen.kursor.model.RatePoint
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

internal const val ShortHistoryDays = 7

internal fun List<RatePoint>.displayedAs(inverted: Boolean): List<RatePoint> =
    if (!inverted) {
        this
    } else {
        mapNotNull { point ->
            point.value.inverted()?.let { value -> point.copy(value = value) }
        }
    }

internal fun historyOf(
    points: List<RatePoint>,
    period: HistoryPeriod,
    today: LocalDate,
): PairHistory {
    val start = today.minus(DatePeriod(days = period.days))
    val window = points.filter { point -> point.date >= start }

    return PairHistory(
        period = period,
        points = window,
        shortened = window.isNotEmpty() &&
            points.first().date > start.plus(DatePeriod(days = ShortHistoryDays)),
        overPeriod = window.changeAcross(),
        sincePreviousPublication = points.changeAcrossLastTwo(),
        minimum = window.minByOrNull { point -> point.value.units },
        maximum = window.maxByOrNull { point -> point.value.units },
    )
}

private fun List<RatePoint>.changeAcross(): RateChange? =
    if (size < 2) null else RateChange(from = first(), to = last())

private fun List<RatePoint>.changeAcrossLastTwo(): RateChange? =
    if (size < 2) null else RateChange(from = this[lastIndex - 1], to = last())
