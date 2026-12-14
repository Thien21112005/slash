package io.github.thien21112005.slash.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class RingBufferTest {
    @Test
    fun `rejects non-positive capacity`() {
        assertThrows<IllegalArgumentException> { RingBuffer<Int>(0) }
    }

    @Test
    fun `keeps insertion order`() {
        val buf = RingBuffer<Int>(3)
        buf.push(1)
        buf.push(2)
        assertEquals(listOf(1, 2), buf.toList())
    }

    @Test
    fun `drops the oldest item when full`() {
        val buf = RingBuffer<Int>(3)
        listOf(1, 2, 3, 4, 5).forEach(buf::push)
        assertEquals(3, buf.size)
        assertEquals(listOf(3, 4, 5), buf.toList())
    }

    @Test
    fun `drops old items by predicate for trail aging`() {
        val buf = RingBuffer<Long>(4)
        listOf(10L, 20L, 30L, 40L).forEach(buf::push)
        buf.dropWhile { it < 25L }
        assertEquals(listOf(30L, 40L), buf.toList())
        listOf(50L, 60L, 70L).forEach(buf::push)
        assertEquals(listOf(40L, 50L, 60L, 70L), buf.toList())
    }

    @Test
    fun `clear empties the buffer`() {
        val buf = RingBuffer<Int>(2)
        buf.push(1)
        buf.clear()
        assertEquals(0, buf.size)
        assertEquals(emptyList<Int>(), buf.toList())
    }
}
