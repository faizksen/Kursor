package dev.faizksen.kursor.format

import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.Rate
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

fun interface DateTimePatterns {
    fun best(skeleton: String, languageTag: String): String
}

interface DateTimeFormats {
    fun date(date: LocalDate, skeleton: String, languageTag: String): String
    fun dateTime(dateTime: LocalDateTime, skeleton: String, languageTag: String): String
    fun shortTime(dateTime: LocalDateTime, languageTag: String): String
}

interface NumberFormats {
    fun rate(
        value: Rate,
        languageTag: String,
        minimumFractionDigits: Int,
        maximumFractionDigits: Int,
    ): String

    fun decimal(value: Double, languageTag: String, fractionDigits: Int): String
}

interface CurrencyDisplayNames {
    fun displayName(code: CurrencyCode, languageTag: String): String?
}

val dateTimeFormats: DateTimeFormats = JvmDateTimeFormats()

fun dateTimeFormatsUsing(patterns: DateTimePatterns): DateTimeFormats =
    JvmDateTimeFormats(patterns)
val numberFormats: NumberFormats = JvmNumberFormats()
val currencyDisplayNames: CurrencyDisplayNames = JvmCurrencyDisplayNames()
