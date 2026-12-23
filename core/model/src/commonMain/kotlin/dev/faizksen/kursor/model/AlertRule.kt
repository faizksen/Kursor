package dev.faizksen.kursor.model

import kotlin.time.Instant

enum class AlertDirection {
    ABOVE,
    BELOW,
}

data class AlertRule(
    val id: Long,
    val watchedPairId: Long,
    val pair: CurrencyPair,
    val provider: ProviderKey,
    val direction: AlertDirection,
    val threshold: Rate,
    val enabled: Boolean,
    val pauseAfterFire: Boolean,
    val lastFiredAt: Instant?,
) {
    fun matches(value: Rate): Boolean = when (direction) {
        AlertDirection.ABOVE -> value.units >= threshold.units
        AlertDirection.BELOW -> value.units <= threshold.units
    }
}

data class AlertFire(
    val id: Long,
    val ruleId: Long,
    val pair: CurrencyPair,
    val direction: AlertDirection,
    val threshold: Rate,
    val value: Rate,
    val firedAt: Instant,
)
