class MultiSink(private val sinks: List<Sink>) : Sink {
    override fun write(line: String) {
        for (sink in sinks) {
            sink.write(line)
        }
    }
}