package dev.faizksen.kursor.domain

import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.SyncInterval
import dev.faizksen.kursor.model.SyncQueue
import dev.faizksen.kursor.model.SyncTrigger
import kotlinx.coroutines.flow.Flow

data class SyncPlan(
    val interval: SyncInterval,
    val wifiOnly: Boolean,
    val sparesBattery: Boolean,
)

interface SyncScheduler {
    fun schedulePeriodicSync(plan: SyncPlan)
    fun requestImmediateSync()
    fun requestPairSync(pair: CurrencyPair)
    fun requestHistoryBackfill(pair: CurrencyPair, provider: ProviderKey)
    fun requestAlertCheck()
    fun observeSyncQueue(trigger: SyncTrigger): Flow<SyncQueue>
}
