package dev.faizksen.kursor.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dev.faizksen.kursor.domain.CheckAlertsUseCase
import kotlinx.coroutines.CancellationException

class AlertCheckWorker(
    appContext: Context,
    params: WorkerParameters,
    private val checkAlerts: CheckAlertsUseCase,
    private val notifier: AlertNotifier,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = try {
        notifier.show(checkAlerts())

        Result.success()
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (failure: Throwable) {
        if (runAttemptCount + 1 < MAX_SYNC_ATTEMPTS) Result.retry() else Result.failure()
    }
}
