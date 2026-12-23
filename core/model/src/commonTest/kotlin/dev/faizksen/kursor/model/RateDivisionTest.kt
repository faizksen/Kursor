package dev.faizksen.kursor.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RateDivisionTest {

    @Test
    fun `one leg is divided by the other`() {
        val eurToRub = Rate.parse("92.4")!!
        val eurToPln = Rate.parse("4.2718")!!

        assertEquals("21.63022613", eurToRub.dividedBy(eurToPln)?.toPlainString())
    }

    @Test
    fun `dividing by one keeps the rate`() {
        val rate = Rate.parse("4.2718")!!

        assertEquals(rate, rate.dividedBy(Rate.parse("1")!!))
    }

    @Test
    fun `dividing by zero gives nothing`() {
        assertNull(Rate.parse("4.2718")!!.dividedBy(Rate(0)))
    }

    @Test
    fun `a rate too large to scale gives nothing`() {
        assertNull(Rate(Long.MAX_VALUE).dividedBy(Rate.parse("2")!!))
    }
}
