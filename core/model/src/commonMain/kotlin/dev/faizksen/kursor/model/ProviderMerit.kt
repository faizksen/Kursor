package dev.faizksen.kursor.model

sealed interface ProviderMerit {
    data class Issuer(val code: CurrencyCode): ProviderMerit

    data object Official: ProviderMerit
}
