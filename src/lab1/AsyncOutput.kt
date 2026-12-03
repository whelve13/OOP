import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

class AsyncOutput(private val delegate: Output) : Output, AutoCloseable {
    private val queue = LinkedBlockingQueue<String>()
    @Volatile
    private var running = true

    private val worker = Thread {
        while (running || queue.isNotEmpty()) {
            val line = queue.poll(50, TimeUnit.MILLISECONDS)
            if (line != null) {
                delegate.write(line)
            }
        }
    }

    init {
        worker.start()
    }

    override fun write(line: String) {
        if (running) {
            queue.offer(line)
        }
    }

    override fun close() {
        running = false
        worker.join()
    }
}