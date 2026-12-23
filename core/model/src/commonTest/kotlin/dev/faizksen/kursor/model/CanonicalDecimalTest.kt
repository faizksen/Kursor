package dev.faizksen.kursor.model

import kotlin.test.Test
import kotlin.test.assertEquals

class CanonicalDecimalTest {

    @Test
    fun `a comma becomes a dot`() {
        assertEquals("1000.25", canonicalDecimal("1000,25"))
    }

    @Test
    fun `group separators are dropped`() {
        assertEquals("1000.25", canonicalDecimal("1 000,25"))
        assertEquals("1000.25", canonicalDecimal("1\u00A0000.25"))
    }

    @Test
    fun `only the first separator counts`() {
        assertEquals("1.2534", canonicalDecimal("1,25.34"))
    }

    @Test
    fun `letters and signs are dropped`() {
        assertEquals("12", canonicalDecimal("-12 EUR"))
    }

    @Test
    fun `an empty field stays empty`() {
        assertEquals("", canonicalDecimal(""))
    }
}
