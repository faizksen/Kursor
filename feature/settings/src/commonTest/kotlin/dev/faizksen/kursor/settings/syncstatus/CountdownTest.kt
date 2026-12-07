package dev.faizksen.kursor.settings.syncstatus

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class CountdownTest {

    private val now = Instant.parse("2026-10-14T09:38:00Z")

    @Test
    fun `a passed moment is imminent`() {
        assertEquals(Countdown.Imminent, countdownIn(Duration.ZERO))
        assertEquals(Countdown.Imminent, countdownIn((-7).minutes))
    }

    @Test
    fun `a started minute is shown as one minute`() {
        assertEquals(Countdown.Minutes(1), countdownIn(1.seconds))
        assertEquals(Countdown.Minutes(1), countdownIn(59.seconds))
    }

    @Test
    fun `an incomplete minute rounds up`() {
        assertEquals(Countdown.Minutes(2), countdownIn(61.seconds))
        assertEquals(Countdown.Minutes(2), countdownIn(120.seconds))
    }

    @Test
    fun `an hour is split into hours and minutes`() {
        assertEquals(Countdown.Hours(1, 0), countdownIn(60.minutes))
        assertEquals(Countdown.Hours(4, 12), countdownIn(252.minutes))
    }

    @Test
    fun `the next change is awaited until the displayed minute drops`() {
        assertEquals(30.seconds, delayIn(90.seconds))
        assertEquals(60.seconds, delayIn(5.minutes))
    }

    @Test
    fun `the shortest delay is a second`() {
        assertEquals(1.seconds, delayIn(1.seconds))
    }

    @Test
    fun `a passed moment is never awaited`() {
        assertNull(delayIn(Duration.ZERO))
        assertNull(delayIn((-3).minutes))
    }

    private fun countdownIn(left: Duration): Countdown = countdownTo(now.plus(left), now)

    private fun delayIn(left: Duration): Duration? =
        delayUntilCountdownChanges(now.plus(left), now)
}
