class Multi(private val sinks: List<Output>) : Output {
    override fun write(line: String) {
        for (sink in sinks) {
            sink.write(line)
        }
    }
}