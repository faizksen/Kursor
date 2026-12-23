package dev.faizksen.kursor.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLocale
import dev.faizksen.kursor.format.numberFormats
import dev.faizksen.kursor.model.Amount

private const val AmountFractionDigits = 2

@Composable
fun rememberAmountText(value: Amount): String {
    val languageTag = LocalLocale.current.toLanguageTag()

    return remember(value, languageTag) {
        numberFormats.amount(
            value = value,
            languageTag = languageTag,
            fractionDigits = AmountFractionDigits,
        )
    }
}

fun canonicalDecimal(typed: String): String = buildString {
    var separated = false

    for (character in typed) {
        when {
            character in '0'..'9' -> append(character)
            !separated && (character == '.' || character == ',') -> {
                separated = true
                append('.')
            }
        }
    }
}
