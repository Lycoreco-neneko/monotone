package io.github.lycoreco_neneko.monotone.util

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QueueOrderTest {
    @Test
    fun currentTrackIsFirstAndAllTracksRemain() {
        val original = listOf("a", "b", "c", "d", "e")
        val shuffled = QueueOrder.withCurrentFirst(original, currentIndex = 2, random = Random(42))
        assertEquals(original.size, shuffled.size)
        assertEquals("c", shuffled.first())
        assertEquals(original.toSet(), shuffled.toSet())
        assertEquals(original.size, shuffled.distinct().size)
    }

    @Test
    fun handlesEmptyAndSingleTrackQueues() {
        assertTrue(QueueOrder.withCurrentFirst(emptyList<String>(), 0).isEmpty())
        assertEquals(listOf("only"), QueueOrder.withCurrentFirst(listOf("only"), 0))
    }

    @Test
    fun invalidIndexFallsBackToAValidTrack() {
        val original = listOf("a", "b", "c")
        val result = QueueOrder.withCurrentFirst(original, currentIndex = 99, random = Random(1))
        assertEquals(original.toSet(), result.toSet())
        assertEquals("c", result.first())
    }
}
