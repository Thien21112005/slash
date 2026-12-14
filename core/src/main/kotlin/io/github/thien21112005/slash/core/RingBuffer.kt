package io.github.thien21112005.slash.core

/** Fixed-capacity FIFO; pushing when full drops the oldest item. Not thread-safe. */
class RingBuffer<T : Any>(val capacity: Int) {
    init {
        require(capacity > 0) { "RingBuffer capacity must be positive" }
    }

    private val items = arrayOfNulls<Any>(capacity)
    private var start = 0

    var size: Int = 0
        private set

    fun push(item: T) {
        items[(start + size) % capacity] = item
        if (size < capacity) size++ else start = (start + 1) % capacity
    }

    /** Removes items from the oldest end while [predicate] holds. */
    fun dropWhile(predicate: (T) -> Boolean) {
        while (size > 0) {
            @Suppress("UNCHECKED_CAST")
            val oldest = items[start] as T
            if (!predicate(oldest)) return
            items[start] = null
            start = (start + 1) % capacity
            size--
        }
    }

    fun clear() {
        items.fill(null)
        start = 0
        size = 0
    }

    /** Items from oldest to newest. */
    fun toList(): List<T> = List(size) { i ->
        @Suppress("UNCHECKED_CAST")
        items[(start + i) % capacity] as T
    }
}
