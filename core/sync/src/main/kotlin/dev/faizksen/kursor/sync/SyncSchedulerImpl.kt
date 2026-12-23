package dev.faizksen.kursor.sync

import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import dev.faizksen.kursor.domain.SyncPlan
import dev.faizksen.kursor.domain.SyncScheduler
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.SyncQueue
import dev.faizksen.kursor.model.SyncState
import dev.faizksen.kursor.model.SyncTrigger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit
import kotlin.time.Instant

class SyncSchedulerImpl(
    private val workManager: WorkManager,
) : SyncScheduler {

    companion object {
        private const val FIAT_PERIODIC_SYNC_NAME = "fiat_rates_periodic_sync"
        private const val FIAT_IMMEDIATE_SYNC_NAME = "fiat_rates_immediate_sync"
        private const val ALERT_CHECK_NAME = "alert_check"
    }

    override fun schedulePeriodicSync(plan: SyncPlan) {
        workManager.enqueueUniquePeriodicWork(
            FIAT_PERIODIC_SYNC_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            periodicSyncRequest(plan),
        )
    }

    override fun requestImmediateSync() {
        workManager.enqueueUniqueWork(
            uniqueWorkName = FIAT_IMMEDIATE_SYNC_NAME,
            existingWorkPolicy = ExistingWorkPolicy.KEEP,
            request = immediateSyncRequest(),
        )
    }

    override fun requestPairSync(pair: CurrencyPair) {
        workManager.enqueueUniqueWork(
            uniqueWorkName = pair.uniqueWorkName(),
            existingWorkPolicy = ExistingWorkPolicy.REPLACE,
            request = pairSyncRequest(pair),
        )
    }

    override fun requestHistoryBackfill(pair: CurrencyPair, provider: ProviderKey) {
        workManager.enqueueUniqueWork(
            uniqueWorkName = pair.historyWorkName(provider),
            existingWorkPolicy = ExistingWorkPolicy.KEEP,
            request = historyBackfillRequest(pair, provider),
        )
    }

    override fun requestAlertCheck() {
        workManager.enqueueUniqueWork(
            uniqueWorkName = ALERT_CHECK_NAME,
            existingWorkPolicy = ExistingWorkPolicy.REPLACE,
            request = alertCheckRequest(),
        )
    }

    override fun observeSyncQueue(trigger: SyncTrigger): Flow<SyncQueue> =
        workManager.getWorkInfosForUniqueWorkFlow(trigger.uniqueWorkName())
            .map { infos -> infos.firstOrNull().toSyncQueue() }
            .distinctUntilChanged()

    private fun SyncTrigger.uniqueWorkName(): String = when (this) {
        SyncTrigger.Periodic -> FIAT_PERIODIC_SYNC_NAME
        SyncTrigger.Manual, SyncTrigger.PairAdded -> FIAT_IMMEDIATE_SYNC_NAME
    }
}

internal fun periodicSyncRequest(plan: SyncPlan): PeriodicWorkRequest =
    PeriodicWorkRequestBuilder<FiatRatesSyncWorker>(
        repeatInterval = plan.interval.hours.toLong(), repeatIntervalTimeUnit = TimeUnit.HOURS,
        flexTimeInterval = SYNC_FLEX_HOURS, flexTimeIntervalUnit = TimeUnit.HOURS,
    ).setInputData(
        triggerData(SyncTrigger.Periodic)
    ).setConstraints(
        Constraints.Builder()
            .setRequiredNetworkType(
                if (plan.wifiOnly) NetworkType.UNMETERED else NetworkType.NOT_ROAMING
            )
            .setRequiresBatteryNotLow(plan.sparesBattery)
            .build()
    ).setBackoffCriteria(
        backoffPolicy = BackoffPolicy.EXPONENTIAL,
        backoffDelay = SYNC_BACKOFF_SECONDS,
        timeUnit = TimeUnit.SECONDS,
    ).build()

internal fun immediateSyncRequest(): OneTimeWorkRequest =
    OneTimeWorkRequestBuilder<FiatRatesSyncWorker>()
        .setInputData(triggerData(SyncTrigger.Manual))
        .build()

internal fun pairSyncRequest(pair: CurrencyPair): OneTimeWorkRequest =
    OneTimeWorkRequestBuilder<FiatRatesSyncWorker>()
        .setInputData(
            workDataOf(
                FiatRatesSyncWorker.KEY_TRIGGER to SyncTrigger.PairAdded.name,
                FiatRatesSyncWorker.KEY_BASE to pair.base.code,
                FiatRatesSyncWorker.KEY_QUOTE to pair.quote.code,
            )
        )
        .setConstraints(
            Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
        )
        .build()

internal fun alertCheckRequest(): OneTimeWorkRequest =
    OneTimeWorkRequestBuilder<AlertCheckWorker>()
        .setBackoffCriteria(
            backoffPolicy = BackoffPolicy.EXPONENTIAL,
            backoffDelay = SYNC_BACKOFF_SECONDS,
            timeUnit = TimeUnit.SECONDS,
        )
        .build()

internal fun historyBackfillRequest(pair: CurrencyPair, provider: ProviderKey): OneTimeWorkRequest =
    OneTimeWorkRequestBuilder<HistoryBackfillWorker>()
        .setInputData(
            workDataOf(
                HistoryBackfillWorker.KEY_BASE to pair.base.code,
                HistoryBackfillWorker.KEY_QUOTE to pair.quote.code,
                HistoryBackfillWorker.KEY_PROVIDER to provider.key,
            )
        )
        .setConstraints(
            Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
        )
        .setBackoffCriteria(
            backoffPolicy = BackoffPolicy.EXPONENTIAL,
            backoffDelay = SYNC_BACKOFF_SECONDS,
            timeUnit = TimeUnit.SECONDS,
        )
        .build()

internal fun CurrencyPair.historyWorkName(provider: ProviderKey): String =
    HISTORY_BACKFILL_PREFIX + base.code + "_" + quote.code + "_" + provider.key

internal const val HISTORY_BACKFILL_PREFIX = "fiat_rates_history_backfill_"

internal fun CurrencyPair.uniqueWorkName(): String =
    FIAT_PAIR_SYNC_PREFIX + base.code + "_" + quote.code

internal const val FIAT_PAIR_SYNC_PREFIX = "fiat_rates_pair_sync_"

private fun triggerData(trigger: SyncTrigger) =
    workDataOf(FiatRatesSyncWorker.KEY_TRIGGER to trigger.name)

internal const val SYNC_FLEX_HOURS = 1L
internal const val SYNC_BACKOFF_SECONDS = 30L

internal fun WorkInfo?.toSyncQueue(): SyncQueue = if (this == null) {
    SyncQueue.Idle
} else {
    SyncQueue(
        state = toSyncState(),
        nextRunAt = nextRunAt(),
        attemptCount = runAttemptCount,
    )
}

private fun WorkInfo.nextRunAt(): Instant? = nextScheduleTimeMillis
    .takeIf { state == WorkInfo.State.ENQUEUED && it != Long.MAX_VALUE }
    ?.let { Instant.fromEpochMilliseconds(it) }

private fun WorkInfo?.toSyncState(): SyncState = when (this?.state) {
    WorkInfo.State.RUNNING -> SyncState.Running
    WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> SyncState.Scheduled
    WorkInfo.State.SUCCEEDED -> SyncState.Succeeded
    WorkInfo.State.FAILED -> SyncState.Failed
    else -> SyncState.Idle
}
