package dev.faizksen.kursor.domain

import dev.faizksen.kursor.data.CatalogueRepository
import dev.faizksen.kursor.data.RatesRepository
import dev.faizksen.kursor.model.Provider
import dev.faizksen.kursor.model.PublishCadence
import dev.faizksen.kursor.model.WatchedPairDetail
import dev.faizksen.kursor.model.WatchedPairWithRate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

fun interface ObservePairDetailUseCase {
    operator fun invoke(id: Long): Flow<WatchedPairDetail?>
}

internal class ObservePairDetailUseCaseImpl(
    private val ratesRepository: RatesRepository,
    private val catalogueRepository: CatalogueRepository,
    private val clock: Clock,
): ObservePairDetailUseCase {

    override fun invoke(id: Long): Flow<WatchedPairDetail?> = ratesRepository
        .observeWatchedPair(id)
        .map { watched ->
            if (watched == null) {
                null
            } else {
                val provider = watched.issuer()

                WatchedPairDetail(
                    watched = watched.markQuiet(provider),
                    provider = provider,
                )
            }
        }

    private suspend fun WatchedPairWithRate.issuer(): Provider? = watchedPair.provider
        ?.let { key -> catalogueRepository.providers(listOf(key)).firstOrNull() }

    private fun WatchedPairWithRate.markQuiet(provider: Provider?): WatchedPairWithRate {
        val zone = TimeZone.currentSystemDefault()

        return copy(
            quiet = hasGoneQuiet(
                latestRate = rate?.date,
                addedAt = watchedPair.addedAt.toLocalDate(zone),
                cadence = provider?.cadence ?: PublishCadence.UNKNOWN,
                today = clock.now().toLocalDate(zone),
            )
        )
    }
}
