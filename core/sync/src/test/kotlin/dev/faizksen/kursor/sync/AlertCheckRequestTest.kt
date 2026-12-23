package dev.faizksen.kursor.sync

import androidx.work.BackoffPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class AlertCheckRequestTest {

    @Test
    fun `the alert check runs the alert worker`() {
        assertEquals(
            AlertCheckWorker::class.qualifiedName,
            alertCheckRequest().workSpec.workerClassName,
        )
    }

    @Test
    fun `the alert check backs off exponentially from thirty seconds`() {
        val spec = alertCheckRequest().workSpec

        assertEquals(BackoffPolicy.EXPONENTIAL, spec.backoffPolicy)
        assertEquals(TimeUnit.SECONDS.toMillis(30), spec.backoffDelayDuration)
    }

    @Test
    fun `the alert check waits for nothing`() {
        assertTrue(alertCheckRequest().workSpec.constraints.requiredNetworkType.name == "NOT_REQUIRED")
    }
}
