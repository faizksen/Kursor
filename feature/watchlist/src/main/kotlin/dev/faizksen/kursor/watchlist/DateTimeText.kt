package dev.faizksen.kursor.watchlist

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLocale
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toJavaLocalDateTime
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.time.Clock
import kotlin.time.Instant

@Composable
fun rememberShortDateText(date: LocalDate): String {
    val currentLocale = LocalLocale.current

    return remember(date, currentLocale) {
        val locale = Locale.forLanguageTag(currentLocale.toLanguageTag())
        val pattern = DateFormat.getBestDateTimePattern(locale, "d MMM")

        DateTimeFormatter.ofPattern(pattern, locale).format(date.toJavaLocalDate())
    }
}

@Composable
fun rememberLongDateText(date: LocalDate): String {
    val currentLocale = LocalLocale.current

    return remember(date, currentLocale) {
        val locale = Locale.forLanguageTag(currentLocale.toLanguageTag())
        val pattern = DateFormat.getBestDateTimePattern(locale, "d MMMM y")

        DateTimeFormatter.ofPattern(pattern, locale).format(date.toJavaLocalDate())
    }
}

@Composable
fun rememberShortDateTimeText(
    instant: Instant,
    clock: Clock = Clock.System,
    zone: TimeZone = TimeZone.currentSystemDefault(),
): String {
    val currentLocale = LocalLocale.current

    return remember(instant, currentLocale, clock, zone) {
        val locale = Locale.forLanguageTag(currentLocale.toLanguageTag())

        formatShortDateTime(
            instant = instant,
            zone = zone,
            locale = locale,
            today = clock.todayIn(zone),
            datePattern = DateFormat.getBestDateTimePattern(locale, "d MMM"),
        )
    }
}

internal fun formatShortDateTime(
    instant: Instant,
    zone: TimeZone,
    locale: Locale,
    today: LocalDate,
    datePattern: String,
): String {
    val dateTime = instant.toLocalDateTime(zone)

    val formatter = if (dateTime.date == today) {
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)
    } else {
        DateTimeFormatter.ofPattern(datePattern, locale)
    }

    return formatter.format(dateTime.toJavaLocalDateTime())
}
