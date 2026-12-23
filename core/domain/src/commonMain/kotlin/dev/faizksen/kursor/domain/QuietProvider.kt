package dev.faizksen.kursor.domain

import dev.faizksen.kursor.model.PublishCadence
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

internal fun hasGoneQuiet(
    latestRate: LocalDate?,
    addedAt: LocalDate,
    cadence: PublishCadence,
    today: LocalDate,
): Boolean = (latestRate ?: addedAt) < today.minus(DatePeriod(days = cadence.toleranceDays))

internal fun Instant.toLocalDate(zone: TimeZone): LocalDate = toLocalDateTime(zone).date

private val PublishCadence.toleranceDays: Int
    get() = when (this) {
        PublishCadence.DAILY, PublishCadence.UNKNOWN -> DAILY_TOLERANCE_DAYS
        PublishCadence.WEEKLY -> WEEKLY_TOLERANCE_DAYS
        PublishCadence.MONTHLY -> MONTHLY_TOLERANCE_DAYS
        PublishCadence.QUARTERLY -> QUARTERLY_TOLERANCE_DAYS
    }

private const val DAILY_TOLERANCE_DAYS = 4
private const val WEEKLY_TOLERANCE_DAYS = 9
private const val MONTHLY_TOLERANCE_DAYS = 35
private const val QUARTERLY_TOLERANCE_DAYS = 100

fun PublishCadence.breaksTheLine(from: LocalDate, to: LocalDate): Boolean = when (this) {
    PublishCadence.DAILY, PublishCadence.UNKNOWN -> workdaysBetween(from, to) > DAILY_GAP_WORKDAYS
    PublishCadence.WEEKLY -> from.daysUntil(to) > WEEKLY_GAP_DAYS
    PublishCadence.MONTHLY -> from.daysUntil(to) > MONTHLY_GAP_DAYS
    PublishCadence.QUARTERLY -> from.daysUntil(to) > QUARTERLY_GAP_DAYS
}

internal fun workdaysBetween(from: LocalDate, to: LocalDate): Int {
    var counted = 0
    var day = from

    while (day < to) {
        day = day.plus(DatePeriod(days = 1))
        if (day.dayOfWeek != DayOfWeek.SATURDAY && day.dayOfWeek != DayOfWeek.SUNDAY) {
            counted++
        }
    }

    return counted
}

private const val DAILY_GAP_WORKDAYS = 2
private const val WEEKLY_GAP_DAYS = 14
private const val MONTHLY_GAP_DAYS = 60
private const val QUARTERLY_GAP_DAYS = 182
