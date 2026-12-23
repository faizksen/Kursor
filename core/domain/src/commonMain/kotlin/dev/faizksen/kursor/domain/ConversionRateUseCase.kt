package dev.faizksen.kursor.domain

import dev.faizksen.kursor.data.CatalogueRepository
import dev.faizksen.kursor.data.RatesRepository
import dev.faizksen.kursor.datastore.SettingsStore
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.Provider
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.Rate
import dev.faizksen.kursor.model.SourceId
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate

data class ConversionRate(
    val pair: CurrencyPair,
    val value: Rate,
    val date: LocalDate,
    val issuers: List<Provider>,
    val pivot: CurrencyCode?,
)

data class ConversionCandidates(
    val shortlist: List<Provider>,
    val all: List<Provider>,
    val chosen: ProviderKey?,
)

fun interface ConversionRateUseCase {
    suspend operator fun invoke(pair: CurrencyPair, provider: ProviderKey?): ConversionRate?
}

internal class ConversionRateUseCaseImpl(
    private val ratesRepository: RatesRepository,
    private val catalogueRepository: CatalogueRepository,
    private val settingsStore: SettingsStore,
): ConversionRateUseCase {

    override suspend fun invoke(pair: CurrencyPair, provider: ProviderKey?): ConversionRate? {
        if (pair.base == pair.quote) return null

        val direct = catalogueRepository.providersFor(pair).rankFor(pair)
        val chosen = direct.firstOrNull { candidate -> candidate.key == provider }
            ?: direct.firstOrNull()

        if (chosen != null) {
            val point = ratesRepository.peekRate(SourceId.FRANKFURTER, pair, chosen.key)
                ?: return null

            return ConversionRate(
                pair = pair,
                value = point.value,
                date = point.date,
                issuers = listOf(chosen),
                pivot = null,
            )
        }

        return crossed(pair)
    }

    private suspend fun crossed(pair: CurrencyPair): ConversionRate? {
        for (pivot in pivotsFor(pair)) {
            val fromLeg = leg(CurrencyPair(pivot, pair.base)) ?: continue
            val toLeg = leg(CurrencyPair(pivot, pair.quote)) ?: continue
            val value = toLeg.value.dividedBy(fromLeg.value) ?: continue

            return ConversionRate(
                pair = pair,
                value = value,
                date = minOf(fromLeg.date, toLeg.date),
                issuers = listOf(fromLeg.issuer, toLeg.issuer).distinctBy { issuer -> issuer.key },
                pivot = pivot,
            )
        }

        return null
    }

    private suspend fun leg(pair: CurrencyPair): Leg? {
        val issuer = catalogueRepository.providersFor(pair).rankFor(pair).firstOrNull()
            ?: return null
        val point = ratesRepository.peekRate(SourceId.FRANKFURTER, pair, issuer.key) ?: return null

        return Leg(value = point.value, date = point.date, issuer = issuer)
    }

    private suspend fun pivotsFor(pair: CurrencyPair): List<CurrencyCode> = buildList {
        add(settingsStore.settings.first().baseCurrency)
        addAll(pivotsServing(pair.base))
        addAll(pivotsServing(pair.quote))
    }
        .distinct()
        .filter { pivot -> pivot != pair.base && pivot != pair.quote }

    private suspend fun pivotsServing(code: CurrencyCode): List<CurrencyCode> =
        catalogueRepository.providersFor(CurrencyPair(code, code))
            .map { provider -> provider.pivotCurrency }

    private data class Leg(val value: Rate, val date: LocalDate, val issuer: Provider)
}
