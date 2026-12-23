package dev.faizksen.kursor.watchlist

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLocale
import dev.faizksen.kursor.format.numberFormats
import dev.faizksen.kursor.model.Rate

private const val MinimumFractionDigits = 2
private const val MaximumFractionDigits = 5

@Composable
internal fun rememberRateValueText(value: Rate): String {
    val languageTag = LocalLocale.current.toLanguageTag()

    return remember(value, languageTag) {
        numberFormats.rate(
            value = value,
            languageTag = languageTag,
            minimumFractionDigits = MinimumFractionDigits,
            maximumFractionDigits = MaximumFractionDigits,
        )
    }
}
