package dev.faizksen.kursor.format

import dev.faizksen.kursor.model.Amount
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.Rate
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

const val ShortTimeSkeleton = "jm"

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

    fun amount(value: Amount, languageTag: String, fractionDigits: Int): String

    fun decimal(value: Double, languageTag: String, fractionDigits: Int): String
}

interface CurrencyDisplayNames {
    fun displayName(code: CurrencyCode, languageTag: String): String?
}

expect val dateTimeFormats: DateTimeFormats

expect val numberFormats: NumberFormats

expect val currencyDisplayNames: CurrencyDisplayNames

expect fun dateTimeFormatsUsing(patterns: DateTimePatterns): DateTimeFormats
