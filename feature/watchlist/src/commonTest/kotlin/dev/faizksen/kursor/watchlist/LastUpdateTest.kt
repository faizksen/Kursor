package dev.faizksen.kursor.watchlist

import dev.faizksen.kursor.model.SourceId
import dev.faizksen.kursor.model.SyncErrorKind
import dev.faizksen.kursor.model.SyncResult
import dev.faizksen.kursor.model.SyncRun
import dev.faizksen.kursor.model.SyncState
import dev.faizksen.kursor.model.SyncTrigger
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertEquals
import kotlin.time.Instant

class LastUpdateTest {

    private val finishedAt = Instant.parse("2026-10-13T10:00:02Z")

    @Test
    fun `empty log without running work means never updated`() {
        assertEquals(LastUpdate.Empty, lastUpdate(lastRun = null, syncState = SyncState.Idle))
    }

    @Test
    fun `running work shows progress`() {
        assertEquals(LastUpdate.Progress(0), lastUpdate(lastRun = null, syncState = SyncState.Running))
    }

    @Test
    fun `successful run shows when it finished`() {
        val lastRun = syncRun(result = SyncResult.Success)

        assertEquals(LastUpdate.Success(finishedAt, updatedCount = 4, requestedCount = 4, runId = 1), lastUpdate(lastRun, SyncState.Succeeded))
    }

    @Test
    fun `transient failure promises another attempt`() {
        val lastRun = syncRun(result = SyncResult.Retry, errorKind = SyncErrorKind.NoNetwork)

        assertEquals(LastUpdate.Failed(failedAttempts = 2, lastTryAt = finishedAt, willRetry = true), lastUpdate(lastRun, SyncState.Idle))
    }

    @Test
    fun `permanent failure promises nothing`() {
        val lastRun = syncRun(result = SyncResult.Failed, errorKind = SyncErrorKind.ParseError)

        assertEquals(LastUpdate.Failed(failedAttempts = 2, lastTryAt = finishedAt, willRetry = false), lastUpdate(lastRun, SyncState.Failed))
    }

    @Test
    fun `work waiting for a retry keeps showing the failure`() {
        listOf(SyncResult.Retry, SyncResult.Failed).forEach { result ->
            val lastUpdate = lastUpdate(syncRun(result = result), SyncState.Scheduled)

            assertIs<LastUpdate.Failed>(lastUpdate, "result $result")
        }
    }

    @Test
    fun `work scheduled after a successful run shows progress`() {
        val lastRun = syncRun(result = SyncResult.Success)

        assertEquals(LastUpdate.Progress(0), lastUpdate(lastRun, SyncState.Scheduled))
    }

    @Test
    fun `running work wins over the previous failure`() {
        val lastRun = syncRun(result = SyncResult.Retry)

        assertEquals(LastUpdate.Progress(0), lastUpdate(lastRun, SyncState.Running))
    }

    @Test
    fun `attempt number comes from the log`() {
        val lastRun = syncRun(result = SyncResult.Retry, attempt = 7)

        assertEquals(7, (lastUpdate(lastRun, SyncState.Idle) as LastUpdate.Failed).failedAttempts)
    }

    private fun syncRun(
        result: SyncResult,
        errorKind: SyncErrorKind? = null,
        attempt: Int = 2,
        updatedCount: Int? = 4,
        requestedCount: Int? = 4,
    ) = SyncRun(
        id = 1,
        sourceId = SourceId.FRANKFURTER,
        trigger = SyncTrigger.Manual,
        startedAt = Instant.parse("2026-10-13T10:00:00Z"),
        finishedAt = finishedAt,
        result = result,
        errorKind = errorKind,
        updatedCount = updatedCount,
        requestedCount = requestedCount,
        attempt = attempt,
    )
}
