package dev.faizksen.kursor.data

import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.SourceId
import dev.faizksen.kursor.network.RatesRemoteSource
import dev.faizksen.kursor.network.model.RemoteRate
import kotlinx.datetime.LocalDate

class FakeRatesRemoteSource(
    override val id: SourceId = SourceId.FRANKFURTER,
    private val result: Result<List<RemoteRate>> = Result.success(emptyList()),
    private val perProvider: Map<ProviderKey?, Result<List<RemoteRate>>> = emptyMap(),
    private val rangeResult: Result<List<RemoteRate>>? = null,
) : RatesRemoteSource {

    var callCount: Int = 0
        private set

    var lastRequestedPairs: List<CurrencyPair>? = null
        private set

    val askedProviders: MutableList<ProviderKey?> = mutableListOf()

    var rangeCallCount: Int = 0
        private set

    var lastRange: Pair<LocalDate, LocalDate>? = null
        private set

    override suspend fun latest(
        provider: ProviderKey?,
        pairs: List<CurrencyPair>,
    ): List<RemoteRate> {
        callCount++
        lastRequestedPairs = pairs
        askedProviders += provider

        return (perProvider[provider] ?: result).getOrThrow()
    }

    override suspend fun range(
        provider: ProviderKey?,
        pairs: List<CurrencyPair>,
        from: LocalDate,
        to: LocalDate,
    ): List<RemoteRate> {
        rangeCallCount++
        lastRange = from to to
        lastRequestedPairs = pairs
        askedProviders += provider

        return (rangeResult ?: perProvider[provider] ?: result).getOrThrow()
    }
}
