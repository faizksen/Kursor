package dev.faizksen.kursor.format

import android.text.format.DateFormat
import dev.faizksen.kursor.model.Amount
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.Rate
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toJavaLocalDateTime
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale

internal object AndroidDateTimePatterns : DateTimePatterns {
    override fun best(skeleton: String, languageTag: String): String =
        DateFormat.getBestDateTimePattern(languageTag.toLocale(), skeleton)
}

internal class JvmDateTimeFormats(
    private val patterns: DateTimePatterns = AndroidDateTimePatterns,
) : DateTimeFormats {

    override fun date(date: LocalDate, skeleton: String, languageTag: String): String =
        formatter(skeleton, languageTag).format(date.toJavaLocalDate())

    override fun dateTime(
        dateTime: LocalDateTime,
        skeleton: String,
        languageTag: String,
    ): String = formatter(skeleton, languageTag).format(dateTime.toJavaLocalDateTime())

    override fun shortTime(dateTime: LocalDateTime, languageTag: String): String =
        formatter(ShortTimeSkeleton, languageTag).format(dateTime.toJavaLocalDateTime())

    private fun formatter(skeleton: String, languageTag: String): DateTimeFormatter =
        DateTimeFormatter.ofPattern(
            patterns.best(skeleton, languageTag),
            languageTag.toLocale(),
        )
}

internal class JvmNumberFormats : NumberFormats {

    override fun rate(
        value: Rate,
        languageTag: String,
        minimumFractionDigits: Int,
        maximumFractionDigits: Int,
    ): String = NumberFormat.getNumberInstance(languageTag.toLocale()).apply {
        this.minimumFractionDigits = minimumFractionDigits
        this.maximumFractionDigits = maximumFractionDigits
        roundingMode = RoundingMode.HALF_UP
    }.format(value.toPlainString().toBigDecimal())

    override fun amount(value: Amount, languageTag: String, fractionDigits: Int): String =
        NumberFormat.getNumberInstance(languageTag.toLocale()).apply {
            minimumFractionDigits = fractionDigits
            maximumFractionDigits = fractionDigits
            roundingMode = RoundingMode.HALF_UP
        }.format(value.toPlainString().toBigDecimal())

    override fun decimal(value: Double, languageTag: String, fractionDigits: Int): String =
        NumberFormat.getNumberInstance(languageTag.toLocale()).apply {
            minimumFractionDigits = fractionDigits
            maximumFractionDigits = fractionDigits
        }.format(value)
}

internal class JvmCurrencyDisplayNames : CurrencyDisplayNames {

    override fun displayName(code: CurrencyCode, languageTag: String): String? = try {
        Currency.getInstance(code.code)
            .getDisplayName(languageTag.toLocale())
            .takeIf { name -> name != code.code }
    } catch (ignored: IllegalArgumentException) {
        null
    }
}

actual val dateTimeFormats: DateTimeFormats = JvmDateTimeFormats()

actual val numberFormats: NumberFormats = JvmNumberFormats()

actual val currencyDisplayNames: CurrencyDisplayNames = JvmCurrencyDisplayNames()

actual fun dateTimeFormatsUsing(patterns: DateTimePatterns): DateTimeFormats =
    JvmDateTimeFormats(patterns)

private fun String.toLocale(): Locale = Locale.forLanguageTag(this)
