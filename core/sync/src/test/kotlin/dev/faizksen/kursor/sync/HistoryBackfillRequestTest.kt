package dev.faizksen.kursor.sync

import androidx.work.Data
import androidx.work.NetworkType
import androidx.work.workDataOf
import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.ProviderKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HistoryBackfillRequestTest {

    @Test
    fun aBackfillCarriesThePairAndItsIssuer() {
        val request = historyBackfillRequest(EUR_PLN, NBP)

        assertEquals("EUR", request.workSpec.input.getString(HistoryBackfillWorker.KEY_BASE))
        assertEquals("PLN", request.workSpec.input.getString(HistoryBackfillWorker.KEY_QUOTE))
        assertEquals("NBP", request.workSpec.input.getString(HistoryBackfillWorker.KEY_PROVIDER))
    }

    @Test
    fun aBackfillWaitsForANetwork() {
        val request = historyBackfillRequest(EUR_PLN, NBP)

        assertEquals(NetworkType.CONNECTED, request.workSpec.constraints.requiredNetworkType)
    }

    @Test
    fun theSamePairFromAnotherIssuerQueuesSeparately() {
        assertEquals("fiat_rates_history_backfill_EUR_PLN_NBP", EUR_PLN.historyWorkName(NBP))
        assertEquals("fiat_rates_history_backfill_EUR_PLN_ECB", EUR_PLN.historyWorkName(ECB))
    }

    @Test
    fun theWorkerReadsThePairAndIssuerBackFromItsInput() {
        val input = workDataOf(
            HistoryBackfillWorker.KEY_BASE to "EUR",
            HistoryBackfillWorker.KEY_QUOTE to "PLN",
            HistoryBackfillWorker.KEY_PROVIDER to "NBP",
        )

        assertEquals(EUR_PLN, input.historyPair())
        assertEquals(NBP, input.historyProvider())
    }

    @Test
    fun aBackfillWithoutAnIssuerIsIgnoredRatherThanGuessed() {
        assertNull(Data.EMPTY.historyProvider())
        assertNull(workDataOf(HistoryBackfillWorker.KEY_PROVIDER to "").historyProvider())
        assertNull(
            workDataOf(
                HistoryBackfillWorker.KEY_BASE to "EUR",
                HistoryBackfillWorker.KEY_PROVIDER to "NBP",
            ).historyPair()
        )
    }

    private companion object {
        val EUR_PLN = CurrencyPair(base = CurrencyCode("EUR"), quote = CurrencyCode("PLN"))
        val NBP = ProviderKey("NBP")
        val ECB = ProviderKey("ECB")
    }
}
