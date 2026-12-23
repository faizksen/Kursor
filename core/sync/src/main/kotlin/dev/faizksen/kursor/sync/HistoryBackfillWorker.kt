package dev.faizksen.kursor.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import dev.faizksen.kursor.domain.BackfillHistoryUseCase
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.ProviderKey

class HistoryBackfillWorker(
    appContext: Context,
    params: WorkerParameters,
    private val backfillHistory: BackfillHistoryUseCase,
): CoroutineWorker(appContext, params) {

    companion object {
        const val KEY_BASE = "history_base"
        const val KEY_QUOTE = "history_quote"
        const val KEY_PROVIDER = "history_provider"
    }

    override suspend fun doWork(): Result {
        val pair = inputData.historyPair() ?: return Result.failure()
        val provider = inputData.historyProvider() ?: return Result.failure()
        val canRetry = runAttemptCount + 1 < MAX_SYNC_ATTEMPTS

        return backfillHistory(pair, provider).toWorkerResult(canRetry)
    }
}

internal fun Data.historyPair(): CurrencyPair? {
    val base = getString(HistoryBackfillWorker.KEY_BASE)?.takeIf { it.isNotBlank() } ?: return null
    val quote = getString(HistoryBackfillWorker.KEY_QUOTE)?.takeIf { it.isNotBlank() } ?: return null

    return CurrencyPair(base = CurrencyCode(base), quote = CurrencyCode(quote))
}

internal fun Data.historyProvider(): ProviderKey? =
    getString(HistoryBackfillWorker.KEY_PROVIDER)
        ?.takeIf { key -> key.isNotBlank() }
        ?.let { key -> ProviderKey(key) }
