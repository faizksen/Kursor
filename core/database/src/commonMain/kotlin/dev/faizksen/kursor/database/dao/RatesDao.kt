package dev.faizksen.kursor.database.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import dev.faizksen.kursor.database.consts.SourceIdColumn
import dev.faizksen.kursor.database.entities.RateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RatesDao {

    @Transaction
    suspend fun upsertAll(rates: List<RateEntity>) {
        rates.forEach { rate ->
            upsert(
                base = rate.base,
                quote = rate.quote,
                date = rate.date,
                sourceId = rate.sourceId,
                provider = rate.provider,
                value = rate.value,
                fetchedAt = rate.fetchedAt,
            )
        }
    }

    // Written out instead of @Upsert or @Insert(onConflict = REPLACE), both of which
    // have drawbacks this avoids. REPLACE deletes the conflicting row before inserting,
    // which fires ON DELETE CASCADE: harmless while nothing references `rate`, a silent
    // data loss the day something does. @Upsert does not delete, but Room implements it
    // as insert-then-catch and decides whether the failure was a key conflict by reading
    // the exception message, which is fragile.
    // ON CONFLICT DO UPDATE needs SQLite 3.24; the bundled driver ships 3.50 everywhere,
    // so it is available even on the oldest Android we support, whose own SQLite is 3.22.
    @Query(
        """
        INSERT INTO rate (base, quote, date, sourceId, provider, value, fetchedAt)
        VALUES (:base, :quote, :date, :sourceId, :provider, :value, :fetchedAt)
        ON CONFLICT(base, quote, date, sourceId, provider)
        DO UPDATE SET value = excluded.value, fetchedAt = excluded.fetchedAt
    """
    )
    suspend fun upsert(
        base: String,
        quote: String,
        date: String,
        sourceId: SourceIdColumn,
        provider: String,
        value: String,
        fetchedAt: Long,
    )

    @Query(
        """
        SELECT * FROM rate r
        WHERE r.date = (
            SELECT MAX(date) FROM rate
            WHERE base = r.base AND quote = r.quote
                AND sourceId = r.sourceId AND provider = r.provider
        )
    """
    )
    fun observeLatestRates(): Flow<List<RateEntity>>

    @Query(
        """
        SELECT * FROM rate
        WHERE base = :base AND quote = :quote AND provider = :provider
        ORDER BY date DESC
        LIMIT 1
    """
    )
    fun observeLatestRateOf(base: String, quote: String, provider: String): Flow<RateEntity?>

    @Query(
        """
        SELECT * FROM rate
        WHERE base = :base AND quote = :quote AND provider = :provider
        ORDER BY date DESC
        LIMIT 1
    """
    )
    suspend fun latestRateOf(base: String, quote: String, provider: String): RateEntity?

    @Query(
        """
        SELECT * FROM rate
        WHERE base = :base AND quote = :quote AND provider = :provider
            AND date >= :from
        ORDER BY date
    """
    )
    fun observeHistory(
        base: String,
        quote: String,
        provider: String,
        from: String,
    ): Flow<List<RateEntity>>

    @Query(
        """
        SELECT * FROM rate
        WHERE base = :base AND quote = :quote AND provider = :provider
    """
    )
    suspend fun ratesOf(base: String, quote: String, provider: String): List<RateEntity>

    @Query(
        """
        DELETE FROM rate
        WHERE base = :base AND quote = :quote AND provider = :provider
    """
    )
    suspend fun deleteRatesOf(base: String, quote: String, provider: String)

    @Query(
        """
        SELECT base, quote, date, sourceId, provider, value, fetchedAt FROM (
            SELECT
                base, quote, date, sourceId, provider, value, fetchedAt,
                ROW_NUMBER() OVER (
                    PARTITION BY base, quote, provider ORDER BY date DESC
                ) AS place
            FROM rate
        )
        WHERE place <= 2
        ORDER BY base, quote, provider, date DESC
    """
    )
    suspend fun twoLatestPerPair(): List<RateEntity>

    @Query(
        """
        DELETE FROM rate
        WHERE date < :from
            AND EXISTS (
                SELECT 1 FROM rate newer
                WHERE newer.base = rate.base AND newer.quote = rate.quote
                    AND newer.sourceId = rate.sourceId AND newer.provider = rate.provider
                    AND newer.date > rate.date
            )
    """
    )
    suspend fun deleteRatesOlderThan(from: String)

    @Query("DELETE FROM rate")
    suspend fun deleteAllRates()
}
