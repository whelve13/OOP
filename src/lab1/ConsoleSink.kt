class ConsoleSink : Sink {
    override fun write(line: String) {
        println(line)
    }
}