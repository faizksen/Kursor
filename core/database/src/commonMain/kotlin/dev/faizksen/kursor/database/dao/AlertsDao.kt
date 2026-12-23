package dev.faizksen.kursor.database.dao

import androidx.room3.Dao
import androidx.room3.Embedded
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import dev.faizksen.kursor.database.entities.AlertFireEntity
import dev.faizksen.kursor.database.entities.AlertRuleEntity
import dev.faizksen.kursor.database.entities.WatchedPairEntity
import kotlinx.coroutines.flow.Flow

data class AlertRuleWithPair(
    @Embedded val rule: AlertRuleEntity,
    @Embedded(prefix = "pair_") val pair: WatchedPairEntity,
)

@Dao
interface AlertsDao {
    @Query("""
        SELECT
            alert_rule.*,
            watched_pair.id AS pair_id,
            watched_pair.base AS pair_base,
            watched_pair.quote AS pair_quote,
            watched_pair.provider AS pair_provider,
            watched_pair.position AS pair_position,
            watched_pair.addedAt AS pair_addedAt,
            watched_pair.inverted AS pair_inverted
        FROM alert_rule
        JOIN watched_pair ON watched_pair.id = alert_rule.watchedPairId
        ORDER BY alert_rule.id ASC
    """)
    fun observeRules(): Flow<List<AlertRuleWithPair>>

    @Query("""
        SELECT
            alert_rule.*,
            watched_pair.id AS pair_id,
            watched_pair.base AS pair_base,
            watched_pair.quote AS pair_quote,
            watched_pair.provider AS pair_provider,
            watched_pair.position AS pair_position,
            watched_pair.addedAt AS pair_addedAt,
            watched_pair.inverted AS pair_inverted
        FROM alert_rule
        JOIN watched_pair ON watched_pair.id = alert_rule.watchedPairId
        WHERE alert_rule.enabled = 1
    """)
    suspend fun enabledRules(): List<AlertRuleWithPair>

    @Insert
    suspend fun insertRule(rule: AlertRuleEntity): Long

    @Update
    suspend fun updateRule(rule: AlertRuleEntity)

    @Query("""
        UPDATE alert_rule SET enabled = :enabled WHERE id = :id
    """)
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("""
        UPDATE alert_rule SET lastFiredAt = :firedAt WHERE id = :id
    """)
    suspend fun markFired(id: Long, firedAt: Long)

    @Query("""
        DELETE FROM alert_rule WHERE id = :id
    """)
    suspend fun deleteRule(id: Long)

    @Query("""
        SELECT * FROM alert_fire ORDER BY firedAt DESC LIMIT :limit
    """)
    fun observeFires(limit: Int): Flow<List<AlertFireEntity>>

    @Insert
    suspend fun insertFire(fire: AlertFireEntity): Long
}
