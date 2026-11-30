import java.io.File

class FileSink(private val filePath: String) : Sink {
    override fun write(line: String) {
        File(filePath).appendText(line + System.lineSeparator())
    }
}