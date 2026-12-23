package dev.faizksen.kursor.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AmountTest {

    @Test
    fun `a plain number is read with its fraction`() {
        assertEquals(Amount(1_000_00_000_000), Amount.parse("1000.00"))
        assertEquals(Amount(42_500_000), Amount.parse("0.425"))
        assertEquals(Amount(0), Amount.parse("0"))
    }

    @Test
    fun `a fraction longer than the scale is rounded`() {
        assertEquals(Amount(1), Amount.parse("0.000000005"))
        assertEquals(Amount(0), Amount.parse("0.000000004"))
    }

    @Test
    fun `text that is not a number is refused`() {
        assertNull(Amount.parse(""))
        assertNull(Amount.parse("1,00"))
        assertNull(Amount.parse("1.2.3"))
        assertNull(Amount.parse("12 00"))
        assertNull(Amount.parse("abc"))
    }

    @Test
    fun `an amount too large to hold is refused`() {
        assertNull(Amount.parse("10000000000"))
        assertEquals(Amount(9_999_999_999_00_000_000), Amount.parse("9999999999"))
    }

    @Test
    fun `an amount is converted by a rate`() {
        val thousand = Amount.parse("1000")!!
        val rate = Rate.parse("4.2718")!!

        assertEquals("4271.8", thousand.convertedBy(rate)?.toPlainString())
    }

    @Test
    fun `conversion keeps the fraction of both sides`() {
        val amount = Amount.parse("12.34")!!
        val rate = Rate.parse("0.9423")!!

        assertEquals("11.627982", amount.convertedBy(rate)?.toPlainString())
    }

    @Test
    fun `converting zero gives zero`() {
        assertEquals(Amount.Zero, Amount.Zero.convertedBy(Rate.parse("4.2718")!!))
    }

    @Test
    fun `a conversion that overflows gives nothing`() {
        val huge = Amount.parse("9999999999")!!

        assertNull(huge.convertedBy(Rate.parse("1000")!!))
    }

    @Test
    fun `a plain string drops the trailing zeros`() {
        assertEquals("1000", Amount.parse("1000.00")?.toPlainString())
        assertEquals("0.425", Amount.parse("0.4250")?.toPlainString())
    }
}
