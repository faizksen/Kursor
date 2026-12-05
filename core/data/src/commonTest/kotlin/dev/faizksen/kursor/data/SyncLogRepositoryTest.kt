package dev.faizksen.kursor.data

import dev.faizksen.kursor.database.KursorDatabase
import dev.faizksen.kursor.model.AttemptResult
import dev.faizksen.kursor.model.ProviderAttempt
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.SourceId
import dev.faizksen.kursor.model.SyncErrorKind
import dev.faizksen.kursor.model.SyncResult
import dev.faizksen.kursor.model.SyncRun
import dev.faizksen.kursor.model.SyncTrigger
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class SyncLogRepositoryTest {

    private lateinit var database: KursorDatabase
    private lateinit var repository: SyncLogRepository

    @BeforeTest
    fun setUp() {
        database = testDatabase()
        repository = SyncLogRepositoryImpl(
            syncLogDao = database.syncLogDao,
            syncAttemptDao = database.syncAttemptDao,
        )
    }

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun aRecordedRunComesBackWithTheIdItWasGiven() = runTest {
        val id = repository.record(run())

        assertTrue(id > 0)
        assertEquals(id, assertNotNull(repository.observeRun(id).first()).id)
    }

    @Test
    fun aRecordedRunKeepsEverythingItWasTold() = runTest {
        val recorded = run(
            result = SyncResult.Failed,
            errorKind = SyncErrorKind.RateLimited,
            updatedCount = null,
        )

        val id = repository.record(recorded)

        assertEquals(recorded.copy(id = id), repository.observeRun(id).first())
    }

    @Test
    fun aRunWithoutAttemptsWritesNoAttemptRows() = runTest {
        repository.record(run())

        assertEquals(0, database.syncAttemptDao.count())
    }

    @Test
    fun aRunWithAttemptsWritesOneRowPerIssuer() = runTest {
        repository.record(run(), listOf(attempt(NBP), attempt(ECB)))

        assertEquals(2, database.syncAttemptDao.count())
    }

    @Test
    fun theAttemptsComeBackAgainstTheirOwnRun() = runTest {
        val id = repository.record(
            run(),
            listOf(attempt(NBP), attempt(ECB, startedAt = START + 1.seconds)),
        )
        val other = repository.record(run(), listOf(attempt(CBR)))

        assertEquals(
            listOf(NBP, ECB),
            repository.observeAttempts(id).first().map { attempt -> attempt.provider },
        )
        assertEquals(
            listOf(CBR),
            repository.observeAttempts(other).first().map { attempt -> attempt.provider },
        )
    }

    @Test
    fun anAttemptCarriesItsOwnRunId() = runTest {
        val id = repository.record(run(), listOf(attempt(NBP)))

        assertEquals(id, repository.observeAttempts(id).first().single().runId)
    }

    @Test
    fun anAttemptThatFailedComesBackAsFailed() = runTest {
        val id = repository.record(
            run(),
            listOf(attempt(NBP, errorKind = SyncErrorKind.Timeout)),
        )

        val stored = repository.observeAttempts(id).first().single()

        assertEquals(AttemptResult.Failed, stored.result)
        assertEquals(SyncErrorKind.Timeout, stored.errorKind)
    }

    @Test
    fun anIssuerThatAnsweredWithNothingComesBackAsEmpty() = runTest {
        val id = repository.record(run(), listOf(attempt(NBP, coveredCount = 0)))

        assertEquals(AttemptResult.Empty, repository.observeAttempts(id).first().single().result)
    }

    @Test
    fun anIssuerThatAnsweredComesBackAsAnswered() = runTest {
        val id = repository.record(run(), listOf(attempt(NBP)))

        assertEquals(AttemptResult.Answered, repository.observeAttempts(id).first().single().result)
    }

    @Test
    fun anUnknownRunHasNoAttempts() = runTest {
        repository.record(run(), listOf(attempt(NBP)))

        assertEquals(emptyList(), repository.observeAttempts(404).first())
    }

    @Test
    fun anUnknownRunIsNotThere() = runTest {
        assertNull(repository.observeRun(404).first())
    }

    @Test
    fun theRecentRunsComeNewestFirstAndNoMoreThanAsked() = runTest {
        repository.record(run(finishedAt = START + 1.seconds))
        repository.record(run(finishedAt = START + 3.seconds))
        repository.record(run(finishedAt = START + 2.seconds))

        assertEquals(
            listOf(START + 3.seconds, START + 2.seconds),
            repository.observeRecent(limit = 2).first().map { run -> run.finishedAt },
        )
    }

    @Test
    fun theLastSuccessIgnoresRunsThatFailed() = runTest {
        repository.record(run(result = SyncResult.Success, finishedAt = START + 1.seconds))
        repository.record(
            run(
                result = SyncResult.Failed,
                errorKind = SyncErrorKind.Timeout,
                finishedAt = START + 2.seconds,
            )
        )

        assertEquals(START + 1.seconds, assertNotNull(repository.observeLastSuccess().first()).finishedAt)
    }

    @Test
    fun aLogWithoutASuccessHasNoLastSuccess() = runTest {
        repository.record(run(result = SyncResult.Retry, errorKind = SyncErrorKind.NoNetwork))

        assertNull(repository.observeLastSuccess().first())
    }

    @Test
    fun pruningRemovesOnlyTheRunsThatFinishedEarlier() = runTest {
        repository.record(run(finishedAt = START - 40.days))
        val kept = repository.record(run(finishedAt = START))

        repository.deleteOlderThan(START - 30.days)

        assertEquals(
            listOf(kept),
            repository.observeRecent(limit = 50).first().map { run -> run.id },
        )
    }

    @Test
    fun pruningARunTakesItsAttemptsWithIt() = runTest {
        val old = repository.record(run(finishedAt = START - 40.days), listOf(attempt(NBP)))

        repository.deleteOlderThan(START - 30.days)

        assertEquals(0, database.syncAttemptDao.count())
        assertEquals(emptyList(), repository.observeAttempts(old).first())
    }

    private fun run(
        result: SyncResult = SyncResult.Success,
        errorKind: SyncErrorKind? = null,
        updatedCount: Int? = 4,
        finishedAt: Instant = START,
    ) = SyncRun(
        sourceId = SourceId.FRANKFURTER,
        trigger = SyncTrigger.Periodic,
        startedAt = finishedAt - 2.seconds,
        finishedAt = finishedAt,
        result = result,
        errorKind = errorKind,
        updatedCount = updatedCount,
        requestedCount = 5,
        attempt = 1,
    )

    private fun attempt(
        provider: ProviderKey,
        errorKind: SyncErrorKind? = null,
        coveredCount: Int = 1,
        startedAt: Instant = START,
    ) = ProviderAttempt(
        provider = provider,
        requestedCount = 1,
        coveredCount = if (errorKind == null) coveredCount else 0,
        errorKind = errorKind,
        startedAt = startedAt,
        finishedAt = startedAt + 1.seconds,
    )

    private companion object {
        val START = Instant.parse("2026-11-18T12:00:00Z")

        val NBP = ProviderKey("NBP")
        val ECB = ProviderKey("ECB")
        val CBR = ProviderKey("CBR")
    }
}
