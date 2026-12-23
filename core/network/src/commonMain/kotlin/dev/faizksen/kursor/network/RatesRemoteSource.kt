package dev.faizksen.kursor.network

import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.SourceId
import dev.faizksen.kursor.network.model.RemoteRate
import kotlinx.datetime.LocalDate

interface RatesRemoteSource {
    val id: SourceId
    suspend fun latest(provider: ProviderKey?, pairs: List<CurrencyPair>): List<RemoteRate>
    suspend fun range(
        provider: ProviderKey?,
        pairs: List<CurrencyPair>,
        from: LocalDate,
        to: LocalDate,
    ): List<RemoteRate>
}
