package dev.faizksen.kursor.format

import dev.faizksen.kursor.model.Amount
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.Rate
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSDate
import platform.Foundation.NSDateComponents
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDecimalNumber
import platform.Foundation.NSLocale
import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSNumberFormatterDecimalStyle
import platform.Foundation.NSNumberFormatterRoundHalfUp
import platform.Foundation.NSTimeZone
import platform.Foundation.localizedStringForCurrencyCode
import platform.Foundation.timeZoneForSecondsFromGMT

internal object AppleDateTimePatterns : DateTimePatterns {
    override fun best(skeleton: String, languageTag: String): String =
        NSDateFormatter.dateFormatFromTemplate(
            tmplate = skeleton,
            options = 0uL,
            locale = languageTag.toLocale(),
        ) ?: skeleton
}

internal class AppleDateTimeFormats(
    private val patterns: DateTimePatterns = AppleDateTimePatterns,
) : DateTimeFormats {

    override fun date(date: LocalDate, skeleton: String, languageTag: String): String =
        formatter(languageTag).apply {
            dateFormat = patterns.best(skeleton, languageTag)
        }.stringFromDate(date.atStartOfDay().toNSDate())

    override fun dateTime(
        dateTime: LocalDateTime,
        skeleton: String,
        languageTag: String,
    ): String = formatter(languageTag).apply {
        dateFormat = patterns.best(skeleton, languageTag)
    }.stringFromDate(dateTime.toNSDate())

    override fun shortTime(dateTime: LocalDateTime, languageTag: String): String =
        formatter(languageTag).apply {
            dateFormat = patterns.best(ShortTimeSkeleton, languageTag)
        }.stringFromDate(dateTime.toNSDate())

    private fun formatter(languageTag: String) = NSDateFormatter().apply {
        locale = languageTag.toLocale()
        timeZone = Utc
        calendar = GregorianUtc
    }
}

internal class AppleNumberFormats : NumberFormats {

    override fun rate(
        value: Rate,
        languageTag: String,
        minimumFractionDigits: Int,
        maximumFractionDigits: Int,
    ): String = formatter(languageTag).apply {
        setMinimumFractionDigits(minimumFractionDigits.toULong())
        setMaximumFractionDigits(maximumFractionDigits.toULong())
        roundingMode = NSNumberFormatterRoundHalfUp
    }.stringFromNumber(NSDecimalNumber(string = value.toPlainString())).orEmpty()

    override fun amount(value: Amount, languageTag: String, fractionDigits: Int): String =
        formatter(languageTag).apply {
            setMinimumFractionDigits(fractionDigits.toULong())
            setMaximumFractionDigits(fractionDigits.toULong())
            roundingMode = NSNumberFormatterRoundHalfUp
        }.stringFromNumber(NSDecimalNumber(string = value.toPlainString())).orEmpty()

    override fun decimal(value: Double, languageTag: String, fractionDigits: Int): String =
        formatter(languageTag).apply {
            setMinimumFractionDigits(fractionDigits.toULong())
            setMaximumFractionDigits(fractionDigits.toULong())
        }.stringFromNumber(NSDecimalNumber(double = value)).orEmpty()

    private fun formatter(languageTag: String) = NSNumberFormatter().apply {
        locale = languageTag.toLocale()
        numberStyle = NSNumberFormatterDecimalStyle
    }
}

internal class AppleCurrencyDisplayNames : CurrencyDisplayNames {

    override fun displayName(code: CurrencyCode, languageTag: String): String? =
        languageTag.toLocale()
            .localizedStringForCurrencyCode(code.code)
            ?.takeIf { name -> name != code.code }
}

actual val dateTimeFormats: DateTimeFormats = AppleDateTimeFormats()

actual val numberFormats: NumberFormats = AppleNumberFormats()

actual val currencyDisplayNames: CurrencyDisplayNames = AppleCurrencyDisplayNames()

actual fun dateTimeFormatsUsing(patterns: DateTimePatterns): DateTimeFormats =
    AppleDateTimeFormats(patterns)

private val Utc: NSTimeZone = NSTimeZone.timeZoneForSecondsFromGMT(0)

private val GregorianUtc: NSCalendar = NSCalendar(NSCalendarIdentifierGregorian).apply {
    timeZone = Utc
}

private fun String.toLocale(): NSLocale = NSLocale(localeIdentifier = this)

private fun LocalDate.atStartOfDay(): LocalDateTime = LocalDateTime(this, kotlinx.datetime.LocalTime(0, 0))

private fun LocalDateTime.toNSDate(): NSDate {
    val components = NSDateComponents().apply {
        year = this@toNSDate.year.toLong()
        month = this@toNSDate.monthNumber.toLong()
        day = this@toNSDate.dayOfMonth.toLong()
        hour = this@toNSDate.hour.toLong()
        minute = this@toNSDate.minute.toLong()
        second = this@toNSDate.second.toLong()
        timeZone = Utc
    }

    return requireNotNull(GregorianUtc.dateFromComponents(components))
}
