package dev.faizksen.kursor.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLocale
import dev.faizksen.kursor.format.DateTimeFormats
import dev.faizksen.kursor.format.dateTimeFormats
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import kotlin.time.Instant

const val ShortDateSkeleton = "d MMM"
const val LongDateSkeleton = "d MMMM y"
const val DayMonthSkeleton = "d MMMM"

@Composable
fun rememberShortDateText(date: LocalDate): String {
    val languageTag = LocalLocale.current.toLanguageTag()

    return remember(date, languageTag) {
        dateTimeFormats.date(date, ShortDateSkeleton, languageTag)
    }
}

@Composable
fun rememberLongDateText(date: LocalDate): String {
    val languageTag = LocalLocale.current.toLanguageTag()

    return remember(date, languageTag) {
        dateTimeFormats.date(date, LongDateSkeleton, languageTag)
    }
}

@Composable
fun rememberDayMonthText(date: LocalDate): String {
    val languageTag = LocalLocale.current.toLanguageTag()

    return remember(date, languageTag) {
        dateTimeFormats.date(date, DayMonthSkeleton, languageTag)
    }
}

@Composable
fun rememberShortDateTimeText(
    instant: Instant,
    clock: Clock = Clock.System,
    zone: TimeZone = TimeZone.currentSystemDefault(),
): String {
    val languageTag = LocalLocale.current.toLanguageTag()

    return remember(instant, languageTag, clock, zone) {
        formatShortDateTime(
            instant = instant,
            zone = zone,
            languageTag = languageTag,
            today = clock.todayIn(zone),
            formats = dateTimeFormats,
        )
    }
}

fun formatShortDateTime(
    instant: Instant,
    zone: TimeZone,
    languageTag: String,
    today: LocalDate,
    formats: DateTimeFormats,
): String {
    val dateTime = instant.toLocalDateTime(zone)

    return if (dateTime.date == today) {
        formats.shortTime(dateTime, languageTag)
    } else {
        formats.dateTime(dateTime, ShortDateSkeleton, languageTag)
    }
}
