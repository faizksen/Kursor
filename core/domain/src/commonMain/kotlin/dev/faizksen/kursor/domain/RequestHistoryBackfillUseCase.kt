package dev.faizksen.kursor.domain

import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.ProviderKey

fun interface RequestHistoryBackfillUseCase {
    operator fun invoke(pair: CurrencyPair, provider: ProviderKey)
}

internal class RequestHistoryBackfillUseCaseImpl(
    private val syncScheduler: SyncScheduler,
): RequestHistoryBackfillUseCase {

    override fun invoke(pair: CurrencyPair, provider: ProviderKey) =
        syncScheduler.requestHistoryBackfill(pair, provider)
}
