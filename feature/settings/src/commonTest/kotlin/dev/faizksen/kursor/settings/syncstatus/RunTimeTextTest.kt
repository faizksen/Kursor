package dev.faizksen.kursor.settings.syncstatus

import dev.faizksen.kursor.format.dateTimeFormatsUsing
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class RunTimeTextTest {

    private val zone = TimeZone.of("Europe/Moscow")
    private val languageTag = "ru"
    private val formats = dateTimeFormatsUsing { skeleton, _ -> skeleton.replace("Hm", "HH:mm") }

    @Test
    fun `shows only time when the run finished today`() {
        val text = formatRunTime(
            instant = Instant.parse("2026-10-14T06:12:00Z"),
            zone = zone,
            languageTag = languageTag,
            today = LocalDate(2026, 10, 14),
            formats = formats,
        )

        assertEquals("09:12", text)
    }

    @Test
    fun `shows the date when the run finished on another day`() {
        val text = formatRunTime(
            instant = Instant.parse("2026-10-13T06:12:00Z"),
            zone = zone,
            languageTag = languageTag,
            today = LocalDate(2026, 10, 14),
            formats = formats,
        )

        assertEquals("13 окт. 09:12", text)
    }

    @Test
    fun `uses user timezone when deciding what day it is`() {
        val text = formatRunTime(
            instant = Instant.parse("2026-10-13T22:30:00Z"),
            zone = TimeZone.of("Asia/Vladivostok"),
            languageTag = languageTag,
            today = LocalDate(2026, 10, 14),
            formats = formats,
        )

        assertEquals("08:30", text)
    }

    @Test
    fun `renders time in the user timezone and not in UTC`() {
        val text = formatRunTime(
            instant = Instant.parse("2026-10-14T06:12:00Z"),
            zone = TimeZone.of("Asia/Vladivostok"),
            languageTag = languageTag,
            today = LocalDate(2026, 10, 14),
            formats = formats,
        )

        assertEquals("16:12", text)
    }
}
