package dev.faizksen.kursor.settings.syncstatus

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

internal fun formatRunTime(
    instant: Instant,
    zone: TimeZone,
    languageTag: String,
    today: LocalDate,
    formats: DateTimeFormats,
): String {
    val dateTime = instant.toLocalDateTime(zone)
    val skeleton = if (dateTime.date == today) TimeSkeleton else DateTimeSkeleton

    return formats.dateTime(dateTime, skeleton, languageTag)
}

@Composable
internal fun rememberRunTimeText(
    instant: Instant,
    clock: Clock = Clock.System,
): String {
    val languageTag = LocalLocale.current.toLanguageTag()
    val zone = TimeZone.currentSystemDefault()

    return remember(instant, languageTag, clock, zone) {
        formatRunTime(
            instant = instant,
            zone = zone,
            languageTag = languageTag,
            today = clock.todayIn(zone),
            formats = dateTimeFormats,
        )
    }
}
