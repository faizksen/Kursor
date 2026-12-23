package dev.faizksen.kursor.watchlist.pairdetail

import dev.faizksen.kursor.domain.breaksTheLine
import dev.faizksen.kursor.model.PairHistory
import dev.faizksen.kursor.model.PublishCadence
import dev.faizksen.kursor.model.RatePoint
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.pow

internal data class ChartPoint(
    val point: RatePoint,
    val x: Float,
    val y: Float,
    val afterGap: Boolean,
)

internal data class ChartGridLine(
    val y: Float,
    val value: Double,
    val fractionDigits: Int,
)

internal data class ChartShape(
    val points: List<ChartPoint>,
    val gridLines: List<ChartGridLine>,
    val tailStart: Float?,
)

internal fun chartShapeOf(
    history: PairHistory,
    cadence: PublishCadence,
    today: LocalDate,
    quiet: Boolean,
): ChartShape? {
    val points = history.points
    if (points.size < 2) return null

    val windowStart = today.minus(DatePeriod(days = history.period.days))
    val left = if (history.shortened) points.first().date else windowStart
    val span = (today.toEpochDays() - left.toEpochDays()).toFloat()

    val values = points.map { point -> point.value.toDouble() }
    val lowest = values.min()
    val highest = values.max()
    val padding = (highest - lowest) * WindowPadding
    val bottom = lowest - (if (padding > 0.0) padding else highest * FlatWindowPadding)
    val top = highest + (if (padding > 0.0) padding else highest * FlatWindowPadding)

    fun xOf(date: LocalDate): Float =
        if (span <= 0f) MiddleOfTheChart
        else ((date.toEpochDays() - left.toEpochDays()) / span).coerceIn(0f, 1f)

    fun yOf(value: Double): Float =
        if (top == bottom) MiddleOfTheChart
        else (1.0 - (value - bottom) / (top - bottom)).toFloat()

    val placed = points.mapIndexed { index, point ->
        ChartPoint(
            point = point,
            x = xOf(point.date),
            y = yOf(point.value.toDouble()),
            afterGap = index > 0 &&
                cadence.breaksTheLine(points[index - 1].date, point.date),
        )
    }

    val step = niceGridStep(bottom, top)
    val digits = step?.let { gridFractionDigits(it) } ?: 0
    val lines = if (step == null) {
        emptyList()
    } else {
        var line = ceil(bottom / step - GridTolerance)
        buildList {
            while (line * step <= top + GridTolerance) {
                val value = line * step
                add(ChartGridLine(y = yOf(value), value = value, fractionDigits = digits))
                line += 1
            }
        }
    }

    return ChartShape(
        points = placed,
        gridLines = lines,
        tailStart = if (quiet) placed.last().x else null,
    )
}

internal fun niceGridStep(bottom: Double, top: Double): Double? {
    var best = NoStep

    for (exponent in MinimumExponent..MaximumExponent) {
        for (multiple in StepMultiples) {
            val step = multiple * TenBase.pow(exponent)
            val lines = floor(top / step + GridTolerance) -
                ceil(bottom / step - GridTolerance) + 1

            if (lines >= MinimumGridLines && lines <= MaximumGridLines && step > best) {
                best = step
            }
        }
    }

    return if (best == NoStep) null else best
}

internal fun gridFractionDigits(step: Double): Int {
    for (digits in 0..MaximumGridFractionDigits) {
        val scaled = step * TenBase.pow(digits)
        if (abs(scaled - scaled.toLong()) < GridTolerance) return digits
    }

    return MaximumGridFractionDigits
}

private const val WindowPadding = 0.12
private const val FlatWindowPadding = 0.002
private const val MiddleOfTheChart = 0.5f
private const val GridTolerance = 1e-9
private const val TenBase = 10.0
private const val MinimumExponent = -8
private const val MaximumExponent = 4
private const val MinimumGridLines = 3
private const val MaximumGridLines = 5
private const val MaximumGridFractionDigits = 6
private const val NoStep = 0.0
private val StepMultiples = listOf(1.0, 2.0, 2.5, 5.0)
