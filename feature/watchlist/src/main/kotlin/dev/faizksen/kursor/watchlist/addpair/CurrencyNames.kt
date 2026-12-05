package dev.faizksen.kursor.watchlist.addpair

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLocale
import dev.faizksen.kursor.format.currencyDisplayNames
import dev.faizksen.kursor.model.Currency

internal fun interface CurrencyNamer {
    operator fun invoke(currency: Currency): String
}

@Composable
internal fun rememberCurrencyNamer(): CurrencyNamer {
    val languageTag = LocalLocale.current.toLanguageTag()

    return remember(languageTag) {
        val resolved = mutableMapOf<String, String>()

        CurrencyNamer { currency ->
            resolved.getOrPut(currency.code.code) {
                currencyDisplayNames.displayName(currency.code, languageTag) ?: currency.name
            }
        }
    }
}
