package dev.faizksen.kursor.domain

import dev.faizksen.kursor.data.AlertsRepository
import dev.faizksen.kursor.data.RatesRepository
import dev.faizksen.kursor.model.AlertDirection
import dev.faizksen.kursor.model.AlertFire
import dev.faizksen.kursor.model.AlertMode
import dev.faizksen.kursor.model.AlertRule
import dev.faizksen.kursor.model.Rate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours

fun interface ObserveAlertRulesUseCase {
    operator fun invoke(): Flow<List<AlertRule>>
}

fun interface ObserveAlertFiresUseCase {
    operator fun invoke(): Flow<List<AlertFire>>
}

fun interface SaveAlertRuleUseCase {
    suspend operator fun invoke(
        id: Long?,
        watchedPairId: Long,
        direction: AlertDirection,
        threshold: Rate,
        mode: AlertMode,
        enabled: Boolean,
    ): Long
}

fun interface SetAlertEnabledUseCase {
    suspend operator fun invoke(id: Long, enabled: Boolean)
}

fun interface DeleteAlertRuleUseCase {
    suspend operator fun invoke(id: Long)
}

data class FiredAlert(
    val fire: AlertFire,
    val switchedOff: Boolean,
)

fun interface CheckAlertsUseCase {
    suspend operator fun invoke(): List<FiredAlert>
}

internal class ObserveAlertRulesUseCaseImpl(
    private val alertsRepository: AlertsRepository,
) : ObserveAlertRulesUseCase {
    override fun invoke(): Flow<List<AlertRule>> = alertsRepository.observeRules()
}

internal class ObserveAlertFiresUseCaseImpl(
    private val alertsRepository: AlertsRepository,
) : ObserveAlertFiresUseCase {
    override fun invoke(): Flow<List<AlertFire>> = alertsRepository.observeFires()
}

internal class SaveAlertRuleUseCaseImpl(
    private val alertsRepository: AlertsRepository,
) : SaveAlertRuleUseCase {
    override suspend fun invoke(
        id: Long?,
        watchedPairId: Long,
        direction: AlertDirection,
        threshold: Rate,
        mode: AlertMode,
        enabled: Boolean,
    ): Long = alertsRepository.save(
        id = id,
        watchedPairId = watchedPairId,
        direction = direction,
        threshold = threshold,
        mode = mode,
        enabled = enabled,
    )
}

internal class SetAlertEnabledUseCaseImpl(
    private val alertsRepository: AlertsRepository,
) : SetAlertEnabledUseCase {
    override suspend fun invoke(id: Long, enabled: Boolean) =
        alertsRepository.setEnabled(id = id, enabled = enabled)
}

internal class DeleteAlertRuleUseCaseImpl(
    private val alertsRepository: AlertsRepository,
) : DeleteAlertRuleUseCase {
    override suspend fun invoke(id: Long) = alertsRepository.delete(id)
}

internal val AlertSilence = 1.hours
internal val AlertPause = 24.hours

internal fun AlertRule.silence(): kotlin.time.Duration =
    if (mode == AlertMode.PAUSE) AlertPause else AlertSilence

internal class CheckAlertsUseCaseImpl(
    private val alertsRepository: AlertsRepository,
    private val ratesRepository: RatesRepository,
    private val clock: Clock,
) : CheckAlertsUseCase {

    override suspend fun invoke(): List<FiredAlert> {
        val rules = alertsRepository.enabledRules()

        if (rules.isEmpty()) return emptyList()

        val now = clock.now()
        val rates = ratesRepository
            .observeWatchlist()
            .first()
            .mapNotNull { watched -> watched.rate?.let { rate -> watched.watchedPair.id to rate } }
            .toMap()

        return rules.mapNotNull { rule ->
            val point = rates[rule.watchedPairId] ?: return@mapNotNull null
            val silent = rule.lastFiredAt?.let { fired -> now - fired < rule.silence() } == true

            if (silent || !rule.matches(point.value)) return@mapNotNull null

            alertsRepository.recordFire(rule = rule, value = point.value, firedAt = now)

            FiredAlert(
                fire = AlertFire(
                    id = 0,
                    ruleId = rule.id,
                    pair = rule.pair,
                    direction = rule.direction,
                    threshold = rule.threshold,
                    value = point.value,
                    firedAt = now,
                ),
                switchedOff = rule.mode == AlertMode.ONCE,
            )
        }
    }
}
