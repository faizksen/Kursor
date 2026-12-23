package dev.faizksen.kursor.data

import dev.faizksen.kursor.database.dao.AlertRuleWithPair
import dev.faizksen.kursor.database.dao.AlertsDao
import dev.faizksen.kursor.database.entities.AlertFireEntity
import dev.faizksen.kursor.database.entities.AlertRuleEntity
import dev.faizksen.kursor.model.AlertDirection
import dev.faizksen.kursor.model.AlertFire
import dev.faizksen.kursor.model.AlertMode
import dev.faizksen.kursor.model.AlertRule
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.Rate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

interface AlertsRepository {
    fun observeRules(): Flow<List<AlertRule>>
    fun observeFires(limit: Int = DefaultFireLimit): Flow<List<AlertFire>>
    suspend fun enabledRules(): List<AlertRule>
    suspend fun save(
        id: Long?,
        watchedPairId: Long,
        direction: AlertDirection,
        threshold: Rate,
        mode: AlertMode,
        enabled: Boolean,
    ): Long
    suspend fun setEnabled(id: Long, enabled: Boolean)
    suspend fun delete(id: Long)
    suspend fun recordFire(rule: AlertRule, value: Rate, firedAt: Instant)
}

const val DefaultFireLimit = 50

internal class AlertsRepositoryImpl(
    private val alertsDao: AlertsDao,
) : AlertsRepository {

    override fun observeRules(): Flow<List<AlertRule>> = alertsDao
        .observeRules()
        .map { rows -> rows.map { row -> row.toAlertRule() } }

    override fun observeFires(limit: Int): Flow<List<AlertFire>> = alertsDao
        .observeFires(limit)
        .map { rows -> rows.map { row -> row.toAlertFire() } }

    override suspend fun enabledRules(): List<AlertRule> = alertsDao
        .enabledRules()
        .map { row -> row.toAlertRule() }

    override suspend fun save(
        id: Long?,
        watchedPairId: Long,
        direction: AlertDirection,
        threshold: Rate,
        mode: AlertMode,
        enabled: Boolean,
    ): Long {
        val entity = AlertRuleEntity(
            id = id ?: 0,
            watchedPairId = watchedPairId,
            direction = direction.name,
            threshold = threshold.toPlainString(),
            enabled = enabled,
            mode = mode.name,
            lastFiredAt = null,
        )

        if (id == null) return alertsDao.insertRule(entity)

        alertsDao.updateRule(entity)

        return id
    }

    override suspend fun setEnabled(id: Long, enabled: Boolean) =
        alertsDao.setEnabled(id = id, enabled = enabled)

    override suspend fun delete(id: Long) = alertsDao.deleteRule(id)

    override suspend fun recordFire(rule: AlertRule, value: Rate, firedAt: Instant) {
        alertsDao.insertFire(
            AlertFireEntity(
                ruleId = rule.id,
                base = rule.pair.base.code,
                quote = rule.pair.quote.code,
                direction = rule.direction.name,
                threshold = rule.threshold.toPlainString(),
                value = value.toPlainString(),
                firedAt = firedAt.toEpochMilliseconds(),
            )
        )
        alertsDao.markFired(id = rule.id, firedAt = firedAt.toEpochMilliseconds())

        if (rule.mode == AlertMode.ONCE) alertsDao.setEnabled(id = rule.id, enabled = false)
    }
}

private fun AlertRuleWithPair.toAlertRule(): AlertRule = AlertRule(
    id = rule.id,
    watchedPairId = rule.watchedPairId,
    pair = CurrencyPair(
        base = CurrencyCode(pair.base),
        quote = CurrencyCode(pair.quote),
    ),
    provider = ProviderKey(pair.provider),
    direction = AlertDirection.valueOf(rule.direction),
    threshold = Rate.parse(rule.threshold) ?: Rate(0),
    enabled = rule.enabled,
    mode = runCatching { AlertMode.valueOf(rule.mode) }.getOrDefault(AlertMode.REPEAT),
    lastFiredAt = rule.lastFiredAt?.let(Instant::fromEpochMilliseconds),
)

private fun AlertFireEntity.toAlertFire(): AlertFire = AlertFire(
    id = id,
    ruleId = ruleId,
    pair = CurrencyPair(base = CurrencyCode(base), quote = CurrencyCode(quote)),
    direction = AlertDirection.valueOf(direction),
    threshold = Rate.parse(threshold) ?: Rate(0),
    value = Rate.parse(value) ?: Rate(0),
    firedAt = Instant.fromEpochMilliseconds(firedAt),
)
