package dev.faizksen.kursor.domain

import dev.faizksen.kursor.data.SyncLogRepository
import dev.faizksen.kursor.model.ProviderAttempt
import dev.faizksen.kursor.model.SyncRun
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class PruneSyncLogUseCaseTest {

    private var now = NOW

    private val clock = object : Clock {
        override fun now(): Instant = now
    }

    private val thresholds = mutableListOf<Instant>()

    private val syncLogRepository = object : SyncLogRepository {
        override suspend fun record(run: SyncRun, attempts: List<ProviderAttempt>): Long = 1

        override fun observeAttempts(runId: Long): Flow<List<ProviderAttempt>> = emptyFlow()

        override fun observeRecent(limit: Int): Flow<List<SyncRun>> = emptyFlow()

        override fun observeLastSuccess(): Flow<SyncRun?> = emptyFlow()

        override fun observeRun(id: Long): Flow<SyncRun?> = emptyFlow()

        override suspend fun deleteOlderThan(threshold: Instant) {
            thresholds += threshold
        }
    }

    private val pruneSyncLog = PruneSyncLogUseCaseImpl(syncLogRepository, clock)

    @Test
    fun theLogIsKeptForThirtyDays() = runTest {
        pruneSyncLog()

        assertEquals(listOf(NOW - 30.days), thresholds)
    }

    @Test
    fun theRetentionIsCountedFromTheMomentOfPruning() = runTest {
        pruneSyncLog()

        now += 7.days
        pruneSyncLog()

        assertEquals(listOf(NOW - 30.days, NOW - 23.days), thresholds)
    }

    private companion object {
        val NOW = Instant.parse("2026-11-18T12:00:00Z")
    }
}
