package dev.faizksen.kursor.watchlist

import dev.faizksen.kursor.format.ShortTimeSkeleton
import dev.faizksen.kursor.format.dateTimeFormatsUsing
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class FormatShortDateTimeTest {

    private val zone = TimeZone.of("Europe/Moscow")
    private val languageTag = "ru"
    private val formats = dateTimeFormatsUsing { skeleton, _ ->
        if (skeleton == ShortTimeSkeleton) "HH:mm" else skeleton
    }

    @Test
    fun `shows time when instant is today`() {
        val text = formatShortDateTime(
            instant = Instant.parse("2026-09-20T06:12:00Z"),
            zone = zone,
            languageTag = languageTag,
            today = LocalDate(2026, 9, 20),
            formats = formats,
        )

        assertEquals("09:12", text)
    }

    @Test
    fun `shows date when instant is not today`() {
        val text = formatShortDateTime(
            instant = Instant.parse("2026-09-19T06:12:00Z"),
            zone = zone,
            languageTag = languageTag,
            today = LocalDate(2026, 9, 20),
            formats = formats,
        )

        assertEquals("19 сент.", text)
    }

    @Test
    fun `uses user timezone when deciding what day it is`() {
        val text = formatShortDateTime(
            instant = Instant.parse("2026-09-19T22:30:00Z"),
            zone = TimeZone.of("Asia/Vladivostok"),
            languageTag = languageTag,
            today = LocalDate(2026, 9, 20),
            formats = formats,
        )

        assertEquals("08:30", text)
    }
}
