package dev.faizksen.kursor.watchlist

import kotlin.test.Test
import kotlin.test.assertEquals

class PairOrderTest {

    private val ids = listOf(1L, 2L, 3L, 4L)

    @Test
    fun `a card dropped one place down takes that place`() {
        assertEquals(listOf(2L, 1L, 3L, 4L), ids.moved(from = 0, to = 1))
    }

    @Test
    fun `a card dropped one place up takes that place`() {
        assertEquals(listOf(1L, 3L, 2L, 4L), ids.moved(from = 2, to = 1))
    }

    @Test
    fun `a card carried to the far end lands there`() {
        assertEquals(listOf(2L, 3L, 4L, 1L), ids.moved(from = 0, to = 3))
    }

    @Test
    fun `a card carried to the top lands there`() {
        assertEquals(listOf(4L, 1L, 2L, 3L), ids.moved(from = 3, to = 0))
    }

    @Test
    fun `dropping a card where it already is changes nothing`() {
        assertEquals(ids, ids.moved(from = 2, to = 2))
    }

    @Test
    fun `an index off the end changes nothing`() {
        assertEquals(ids, ids.moved(from = -1, to = 2))
        assertEquals(ids, ids.moved(from = 1, to = 9))
    }

    @Test
    fun `the header offset cannot push an index out of the list`() {
        assertEquals(ids, ids.moved(from = 0 - 1, to = 1 - 1))
    }

    @Test
    fun `every card survives the move`() {
        assertEquals(ids.sorted(), ids.moved(from = 1, to = 3).sorted())
    }
}
