package dev.faizksen.kursor.model

import kotlin.jvm.JvmInline
import kotlin.math.absoluteValue

@JvmInline
value class Amount(val units: Long) {

    fun toPlainString(): String {
        val sign = if (units < 0) "-" else ""
        val abs = units.absoluteValue
        val whole = abs / UNITS_PER_WHOLE
        val fraction = (abs % UNITS_PER_WHOLE)
            .toString()
            .padStart(SCALE, '0')
            .trimEnd('0')

        return if (fraction.isEmpty()) "$sign$whole" else "$sign$whole.$fraction"
    }

    fun convertedBy(rate: Rate): Amount? {
        if (units == 0L || rate.units == 0L) return Amount(0)

        val negative = (units < 0) != (rate.units < 0)
        val amount = units.absoluteValue
        val price = rate.units.absoluteValue

        val amountWhole = amount / UNITS_PER_WHOLE
        val amountFraction = amount % UNITS_PER_WHOLE
        val priceWhole = price / UNITS_PER_WHOLE
        val priceFraction = price % UNITS_PER_WHOLE

        val total = sumOrNull(
            productOrNull(productOrNull(amountWhole, priceWhole) ?: return null, UNITS_PER_WHOLE)
                ?: return null,
            productOrNull(amountWhole, priceFraction) ?: return null,
            productOrNull(amountFraction, priceWhole) ?: return null,
            roundedQuotient(
                productOrNull(amountFraction, priceFraction) ?: return null,
                UNITS_PER_WHOLE,
            ),
        ) ?: return null

        return Amount(if (negative) -total else total)
    }

    companion object {
        const val SCALE = 8
        const val UNITS_PER_WHOLE = 100_000_000L
        const val MAX_WHOLE_DIGITS = 10

        val Zero = Amount(0)

        fun parse(text: String): Amount? {
            val trimmed = text.trim()
            if (trimmed.isEmpty()) return null

            val negative = trimmed.startsWith('-')
            val digits = trimmed.removePrefix("-").removePrefix("+")
            val dot = digits.indexOf('.')
            if (dot >= 0 && digits.indexOf('.', dot + 1) >= 0) return null

            val whole = if (dot < 0) digits else digits.substring(0, dot)
            val fraction = if (dot < 0) "" else digits.substring(dot + 1)

            if (!whole.isDecimalDigits() || !fraction.isDecimalDigits()) return null
            if (whole.isEmpty() && fraction.isEmpty()) return null
            if (whole.trimStart('0').length > MAX_WHOLE_DIGITS) return null

            val wholeUnits = whole.ifEmpty { "0" }.toLongOrNull() ?: return null
            val scaled = fraction.padEnd(SCALE + 1, '0')
            val fractionUnits = scaled.take(SCALE).toLong()
            val roundUp = scaled[SCALE] >= '5'

            val total = sumOrNull(
                productOrNull(wholeUnits, UNITS_PER_WHOLE) ?: return null,
                fractionUnits,
                if (roundUp) 1L else 0L,
            ) ?: return null

            return Amount(if (negative) -total else total)
        }

        private fun String.isDecimalDigits(): Boolean = all { it in '0'..'9' }

        private fun productOrNull(left: Long, right: Long): Long? {
            if (left == 0L || right == 0L) return 0
            if (left > Long.MAX_VALUE / right) return null

            return left * right
        }

        private fun sumOrNull(vararg parts: Long): Long? {
            var total = 0L

            for (part in parts) {
                if (part > Long.MAX_VALUE - total) return null
                total += part
            }

            return total
        }

        private fun roundedQuotient(value: Long, divisor: Long): Long {
            val quotient = value / divisor

            return if (value % divisor * 2 >= divisor) quotient + 1 else quotient
        }
    }
}
