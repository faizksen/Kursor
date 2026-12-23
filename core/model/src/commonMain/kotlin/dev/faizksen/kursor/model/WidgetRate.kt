package dev.faizksen.kursor.model

import kotlin.time.Instant

data class WidgetRate(
    val watchedPairId: Long,
    val pair: CurrencyPair,
    val value: Rate,
    val deltaPercent: Double?,
    val fetchedAt: Instant,
)

data class WidgetSnapshot(
    val rates: List<WidgetRate>,
    val updatedAt: Instant?,
) {
    companion object {
        val Empty = WidgetSnapshot(rates = emptyList(), updatedAt = null)
    }
}
