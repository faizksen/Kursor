package dev.faizksen.kursor.domain

import dev.faizksen.kursor.data.WatchedPairsRepository
import dev.faizksen.kursor.data.model.AddPairResult
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.SyncQueue
import dev.faizksen.kursor.model.SyncTrigger
import dev.faizksen.kursor.model.WatchedPair
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class ChangeProviderUseCaseTest {

    private val calls = mutableListOf<String>()

    private var stored: WatchedPair? = WATCHED

    private var setProviderTo: Pair<Long, ProviderKey>? = null
    private var syncedPair: CurrencyPair? = null

    private val watchedPairsRepository = object : WatchedPairsRepository {
        override suspend fun add(pair: CurrencyPair, provider: ProviderKey): AddPairResult =
            AddPairResult.Added(1)

        override suspend fun withoutProvider(): List<WatchedPair> = emptyList()

        override suspend fun byId(id: Long): WatchedPair? = stored?.takeIf { pair -> pair.id == id }

        override suspend fun setProvider(id: Long, provider: ProviderKey) {
            calls += "setProvider"
            setProviderTo = id to provider
        }

        override suspend fun flipDirection(id: Long) = Unit

        override suspend fun reorder(ids: List<Long>) = Unit

        override suspend fun delete(id: Long): CurrencyPair? = null

        override suspend fun undoDelete(): Boolean = false

        override fun forgetDeleted() = Unit

        override fun observeDeleted(): Flow<CurrencyPair?> = emptyFlow()
    }

    private val syncScheduler = object : SyncScheduler {
        override fun schedulePeriodicSync(plan: SyncPlan) = Unit

        override fun requestImmediateSync() = Unit

        override fun requestPairSync(pair: CurrencyPair) {
            calls += "requestPairSync"
            syncedPair = pair
        }

        override fun requestHistoryBackfill(pair: CurrencyPair, provider: ProviderKey) = Unit

        override fun requestAlertCheck() = Unit

        override fun observeSyncQueue(trigger: SyncTrigger): Flow<SyncQueue> = emptyFlow()
    }

    private val changeProvider = ChangeProviderUseCaseImpl(
        watchedPairsRepository = watchedPairsRepository,
        syncScheduler = syncScheduler,
    )

    @Test
    fun theNewIssuerIsStoredAgainstThatPair() = runTest {
        changeProvider(PAIR_ID, ECB)

        assertEquals(PAIR_ID to ECB, setProviderTo)
    }

    @Test
    fun theRatesOfThatPairAloneAreRequested() = runTest {
        changeProvider(PAIR_ID, ECB)

        assertEquals(EUR_PLN, syncedPair)
    }

    @Test
    fun theIssuerIsStoredBeforeItsRatesAreRequested() = runTest {
        changeProvider(PAIR_ID, ECB)

        assertEquals(listOf("setProvider", "requestPairSync"), calls)
    }

    @Test
    fun aPairThatIsNoLongerWatchedChangesNothing() = runTest {
        stored = null

        changeProvider(PAIR_ID, ECB)

        assertNull(setProviderTo)
        assertNull(syncedPair)
        assertEquals(emptyList(), calls)
    }

    @Test
    fun anotherPairsIdChangesNothing() = runTest {
        changeProvider(PAIR_ID + 1, ECB)

        assertNull(setProviderTo)
        assertNull(syncedPair)
    }

    @Test
    fun askingForTheIssuerItAlreadyHasStillRefreshesTheRates() = runTest {
        changeProvider(PAIR_ID, NBP)

        assertEquals(PAIR_ID to NBP, setProviderTo)
        assertEquals(EUR_PLN, syncedPair)
    }

    private companion object {
        const val PAIR_ID = 7L

        val NBP = ProviderKey("NBP")
        val ECB = ProviderKey("ECB")

        val EUR_PLN = CurrencyPair(CurrencyCode("EUR"), CurrencyCode("PLN"))

        val WATCHED = WatchedPair(
            id = PAIR_ID,
            pair = EUR_PLN,
            provider = NBP,
            position = 0,
            addedAt = Instant.parse("2026-11-01T09:00:00Z"),
        )
    }
}
