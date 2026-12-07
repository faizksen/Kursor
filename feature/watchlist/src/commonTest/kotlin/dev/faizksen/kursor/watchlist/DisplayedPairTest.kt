package dev.faizksen.kursor.watchlist

import dev.faizksen.kursor.model.CurrencyCode
import dev.faizksen.kursor.model.CurrencyPair
import dev.faizksen.kursor.model.ProviderKey
import dev.faizksen.kursor.model.Rate
import dev.faizksen.kursor.model.RatePoint
import dev.faizksen.kursor.model.SourceId
import dev.faizksen.kursor.model.WatchedPair
import dev.faizksen.kursor.model.WatchedPairWithRate
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class DisplayedPairTest {

    @Test
    fun `a pair left alone reads the way the issuer publishes it`() {
        val watched = watched(inverted = false)

        assertEquals(CurrencyPair(CurrencyCode("PHP"), CurrencyCode("USD")), watched.watchedPair.displayedPair())
        assertEquals(Rate.parse("0.0157"), watched.displayedValue())
    }

    @Test
    fun `a flipped pair swaps both the label and the number`() {
        val watched = watched(inverted = true)

        assertEquals(CurrencyPair(CurrencyCode("USD"), CurrencyCode("PHP")), watched.watchedPair.displayedPair())
        assertEquals("63.69426752", watched.displayedValue()?.toPlainString())
    }

    @Test
    fun `a flipped pair with no rate yet still shows no number`() {
        assertNull(watched(inverted = true, value = null).displayedValue())
    }

    @Test
    fun `the stored pair is untouched by how it is shown`() {
        val watched = watched(inverted = true)

        assertEquals(CurrencyPair(CurrencyCode("PHP"), CurrencyCode("USD")), watched.watchedPair.pair)
        assertEquals(Rate.parse("0.0157"), watched.rate?.value)
    }

    private fun watched(inverted: Boolean, value: String? = "0.0157") = WatchedPairWithRate(
        watchedPair = WatchedPair(
            id = 1,
            pair = CurrencyPair(CurrencyCode("PHP"), CurrencyCode("USD")),
            provider = ProviderKey("IMF"),
            position = 0,
            addedAt = Instant.parse("2026-11-18T08:00:00Z"),
            inverted = inverted,
        ),
        rate = value?.let {
            RatePoint(
                date = LocalDate.parse("2026-11-17"),
                value = Rate.parse(it)!!,
                sourceId = SourceId.FRANKFURTER,
                provider = ProviderKey("IMF"),
            )
        },
    )
}
