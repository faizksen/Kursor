package dev.faizksen.kursor.domain

import dev.faizksen.kursor.data.CatalogueRepository
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.Provider
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.ProviderMerit

data class ProviderCandidates(
    val shortlist: List<Provider>,
    val all: List<Provider>,
    val merits: Map<ProviderKey, ProviderMerit> = emptyMap(),
)

fun interface ProviderCandidatesUseCase {
    suspend operator fun invoke(pair: CurrencyPair): ProviderCandidates
}

internal class ProviderCandidatesUseCaseImpl(
    private val catalogueRepository: CatalogueRepository,
): ProviderCandidatesUseCase {

    override suspend fun invoke(pair: CurrencyPair): ProviderCandidates {
        val ranked = catalogueRepository.providersFor(pair).rankFor(pair)

        return ProviderCandidates(
            shortlist = ranked.topWithIssuers(pair, PROVIDER_SHORTLIST),
            all = ranked,
            merits = ranked.mapNotNull { provider ->
                provider.meritFor(pair)?.let { merit -> provider.key to merit }
            }.toMap(),
        )
    }
}
