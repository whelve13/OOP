class QueueFullException(message: String) : Exception(message)
class QueueEmptyException(message: String) : Exception(message)

interface Queue<T> {
    fun enqueue(item: T)
    fun dequeue(): T
    fun size(): Int
    fun isEmpty(): Boolean
    fun isFull(): Boolean = false
}

class CircQueue<T>(private val capacity: Int) : Queue<T> {
    private val data: Array<Any?> = arrayOfNulls(capacity)
    private var head = 0
    private var tail = 0
    private var count = 0

    init {
        if (capacity <= 0) {
            throw IllegalArgumentException("CircQueue capacity must be > 0, got $capacity")
        }
    }

    override fun enqueue(item: T) {
        if (isFull()) {
            throw QueueFullException("CircQueue is full (capacity $capacity)")
        }
        data[tail] = item
        tail = (tail + 1) % capacity
        count++
    }

    @Suppress("UNCHECKED_CAST")
    override fun dequeue(): T {
        if (isEmpty()) {
            throw QueueEmptyException("CircQueue is empty")
        }
        val item = data[head] as T
        data[head] = null
        head = (head + 1) % capacity
        count--
        return item
    }

    override fun size(): Int = count
    override fun isEmpty(): Boolean = count == 0
    override fun isFull(): Boolean = count == capacity
}

class LinkedQueue<T> : Queue<T> {
    private class Node<T>(val value: T, var next: Node<T>? = null)

    private var head: Node<T>? = null
    private var tail: Node<T>? = null
    private var count = 0

    override fun enqueue(item: T) {
        val node = Node(item)
        if (tail == null) {
            head = node
            tail = node
        } else {
            tail!!.next = node
            tail = node
        }
        count++
    }

    override fun dequeue(): T {
        val currentHead = head ?: throw QueueEmptyException("LinkedQueue is empty")
        head = currentHead.next
        if (head == null) {
            tail = null
        }
        count--
        return currentHead.value
    }

    override fun size(): Int = count
    override fun isEmpty(): Boolean = count == 0
}

class DynamicArrayQueue<T>(initialCapacity: Int = 4) : Queue<T> {
    private var data: Array<Any?> = arrayOfNulls(if (initialCapacity > 0) initialCapacity else 4)
    private var head = 0
    private var tail = 0
    private var count = 0

    private fun grow() {
        val nextData = arrayOfNulls<Any?>(data.size * 2)
        for (i in 0 until count) {
            nextData[i] = data[(head + i) % data.size]
        }
        data = nextData
        head = 0
        tail = count
    }

    override fun enqueue(item: T) {
        if (count == data.size) {
            grow()
        }
        data[tail] = item
        tail = (tail + 1) % data.size
        count++
    }

    @Suppress("UNCHECKED_CAST")
    override fun dequeue(): T {
        if (isEmpty()) {
            throw QueueEmptyException("DynamicArrayQueue is empty")
        }
        val item = data[head] as T
        data[head] = null
        head = (head + 1) % data.size
        count--
        return item
    }

    override fun size(): Int = count
    override fun isEmpty(): Boolean = count == 0
}