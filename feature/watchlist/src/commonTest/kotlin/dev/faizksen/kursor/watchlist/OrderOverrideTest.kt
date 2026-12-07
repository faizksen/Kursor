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
import kotlin.time.Instant

class OrderOverrideTest {

    private val pairs = listOf(watched(1), watched(2), watched(3))

    @Test
    fun `without a chosen order the list comes through untouched`() {
        assertEquals(pairs, pairs.inOrderOf(null))
    }

    @Test
    fun `the chosen order wins over the stored one`() {
        assertEquals(listOf(3L, 1L, 2L), pairs.inOrderOf(listOf(3L, 1L, 2L)).ids())
    }

    @Test
    fun `a rate that arrives mid drag is not lost`() {
        val refreshed = listOf(watched(1), watched(2, value = "9.9999"), watched(3))

        val shown = refreshed.inOrderOf(listOf(3L, 2L, 1L))

        assertEquals(listOf(3L, 2L, 1L), shown.ids())
        assertEquals(Rate.parse("9.9999"), shown.first { it.watchedPair.id == 2L }.rate?.value)
    }

    @Test
    fun `a pair added during the drag lands at the end rather than vanishing`() {
        val grown = pairs + watched(4)

        assertEquals(listOf(3L, 1L, 2L, 4L), grown.inOrderOf(listOf(3L, 1L, 2L)).ids())
    }

    @Test
    fun `a pair deleted during the drag simply drops out`() {
        val shrunk = listOf(watched(1), watched(3))

        assertEquals(listOf(3L, 1L), shrunk.inOrderOf(listOf(3L, 1L, 2L)).ids())
    }

    private fun List<WatchedPairWithRate>.ids() = map { it.watchedPair.id }

    private fun watched(id: Long, value: String = "1.0") = WatchedPairWithRate(
        watchedPair = WatchedPair(
            id = id,
            pair = CurrencyPair(CurrencyCode("EUR"), CurrencyCode("USD")),
            provider = ProviderKey("ECB"),
            position = id.toInt(),
            addedAt = Instant.parse("2026-11-18T09:00:00Z"),
        ),
        rate = RatePoint(
            date = LocalDate.parse("2026-11-17"),
            value = Rate.parse(value)!!,
            sourceId = SourceId.FRANKFURTER,
            provider = ProviderKey("ECB"),
        ),
    )
}
