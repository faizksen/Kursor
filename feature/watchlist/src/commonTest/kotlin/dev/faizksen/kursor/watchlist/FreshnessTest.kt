package dev.faizksen.kursor.watchlist

import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class FreshnessTest {

    private val updatedAt = Instant.parse("2026-10-13T10:00:00Z")

    @Test
    fun `first minute is just now`() {
        assertEquals(Freshness.JustNow, freshnessAfter(Duration.ZERO))
        assertEquals(Freshness.JustNow, freshnessAfter(59.seconds))
    }

    @Test
    fun `a full minute is counted in minutes`() {
        assertEquals(Freshness.Minutes(1), freshnessAfter(1.minutes))
        assertEquals(Freshness.Minutes(59), freshnessAfter(59.minutes))
    }

    @Test
    fun `a full hour is counted in hours`() {
        assertEquals(Freshness.Hours(1), freshnessAfter(1.hours))
        assertEquals(Freshness.Hours(11), freshnessAfter(11.hours))
    }

    @Test
    fun `twelve hours switch to absolute time`() {
        assertEquals(Freshness.At(updatedAt), freshnessAfter(12.hours))
        assertEquals(Freshness.At(updatedAt), freshnessAfter(3.days))
    }

    @Test
    fun `clock behind the update is still just now`() {
        assertEquals(Freshness.JustNow, freshnessAfter((-5).minutes))
    }

    @Test
    fun `just now changes at the first minute`() {
        assertEquals(1.minutes, delayAfter(Duration.ZERO))
        assertEquals(15.seconds, delayAfter(45.seconds))
    }

    @Test
    fun `minutes change at the next minute`() {
        assertEquals(1.minutes, delayAfter(1.minutes))
        assertEquals(30.seconds, delayAfter(90.seconds))
    }

    @Test
    fun `the last minute of the hour waits for the hour`() {
        assertEquals(1.minutes, delayAfter(59.minutes))
    }

    @Test
    fun `hours change at the next hour`() {
        assertEquals(1.hours, delayAfter(1.hours))
        assertEquals(30.minutes, delayAfter(90.minutes))
    }

    @Test
    fun `the last hour waits for absolute time`() {
        assertEquals(1.hours, delayAfter(11.hours))
    }

    @Test
    fun `absolute time never changes again`() {
        assertNull(delayAfter(12.hours))
    }

    @Test
    fun `delay is never zero`() {
        val delay = assertNotNull(delayAfter((-5).minutes))

        assertTrue(delay >= 1.seconds)
    }

    private fun freshnessAfter(elapsed: Duration): Freshness =
        freshnessOf(updatedAt = updatedAt, now = updatedAt.plus(elapsed))

    private fun delayAfter(elapsed: Duration): Duration? =
        delayUntilFreshnessChanges(updatedAt = updatedAt, now = updatedAt.plus(elapsed))
}
