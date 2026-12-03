import java.io.File

class FileOutput(private val filePath: String) : Output {
    override fun write(line: String) {
        File(filePath).appendText(line + System.lineSeparator())
    }
}