package dev.faizksen.kursor.sync

import androidx.work.BackoffPolicy
import androidx.work.NetworkType
import dev.faizksen.kursor.domain.SyncPlan
import dev.faizksen.kursor.model.AppSettings
import dev.faizksen.kursor.model.SyncInterval
import dev.faizksen.kursor.model.SyncTrigger
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.TimeUnit

class SyncRequestTest {

    private val defaultPlan = SyncPlan(
        interval = AppSettings.Default.syncInterval,
        wifiOnly = AppSettings.Default.wifiOnly,
        sparesBattery = AppSettings.Default.sparesBattery,
    )

    @Test
    fun `the periodic sync runs every six hours with an hour of slack`() {
        val spec = periodicSyncRequest(defaultPlan).workSpec

        assertEquals(TimeUnit.HOURS.toMillis(6), spec.intervalDuration)
        assertEquals(TimeUnit.HOURS.toMillis(1), spec.flexDuration)
    }

    @Test
    fun `the periodic sync stays off roaming networks`() {
        assertEquals(
            NetworkType.NOT_ROAMING,
            periodicSyncRequest(defaultPlan).workSpec.constraints.requiredNetworkType,
        )
    }

    @Test
    fun `the periodic sync backs off exponentially from thirty seconds`() {
        val spec = periodicSyncRequest(defaultPlan).workSpec

        assertEquals(BackoffPolicy.EXPONENTIAL, spec.backoffPolicy)
        assertEquals(TimeUnit.SECONDS.toMillis(30), spec.backoffDelayDuration)
    }

    @Test
    fun `the periodic sync tells the worker it was not asked for`() {
        assertEquals(
            SyncTrigger.Periodic,
            periodicSyncRequest(defaultPlan).workSpec.input.syncTrigger(),
        )
    }

    @Test
    fun `an immediate sync tells the worker a person asked for it`() {
        assertEquals(
            SyncTrigger.Manual,
            immediateSyncRequest().workSpec.input.syncTrigger(),
        )
    }

    @Test
    fun `an immediate sync waits for nothing`() {
        val spec = immediateSyncRequest().workSpec

        assertEquals(0L, spec.initialDelay)
        assertEquals(NetworkType.NOT_REQUIRED, spec.constraints.requiredNetworkType)
    }

    @Test
    fun `both requests target the sync worker`() {
        assertEquals(
            FiatRatesSyncWorker::class.java.name,
            periodicSyncRequest(defaultPlan).workSpec.workerClassName,
        )
        assertEquals(
            FiatRatesSyncWorker::class.java.name,
            immediateSyncRequest().workSpec.workerClassName,
        )
    }

    @Test
    fun `a chosen interval reaches the periodic sync`() {
        val spec = periodicSyncRequest(defaultPlan.copy(interval = SyncInterval.H24)).workSpec

        assertEquals(TimeUnit.HOURS.toMillis(24), spec.intervalDuration)
    }

    @Test
    fun `asking for Wi-Fi only keeps the periodic sync off mobile data`() {
        val spec = periodicSyncRequest(defaultPlan.copy(wifiOnly = true)).workSpec

        assertEquals(NetworkType.UNMETERED, spec.constraints.requiredNetworkType)
    }

    @Test
    fun `sparing the battery holds the periodic sync back when the charge is low`() {
        assertEquals(
            true,
            periodicSyncRequest(defaultPlan.copy(sparesBattery = true))
                .workSpec.constraints.requiresBatteryNotLow(),
        )
        assertEquals(
            false,
            periodicSyncRequest(defaultPlan.copy(sparesBattery = false))
                .workSpec.constraints.requiresBatteryNotLow(),
        )
    }
}
