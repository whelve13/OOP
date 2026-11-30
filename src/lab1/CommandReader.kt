import java.io.File
import java.io.IOException

class CommandReader(private val logger: Logger) {
    fun readLines(filePath: String): List<String>? {
        val file = File(filePath)
        if (!file.exists() || !file.isFile) {
            logger.error("Command file not found or is not a valid file: %", filePath)
            return null
        }
        return try {
            val lines = file.readLines()
            logger.trace("Successfully read % lines from %", lines.size, filePath)
            lines
        } catch (e: IOException) {
            logger.error("Failed to read file %: %", filePath, e.message ?: "unknown I/O error")
            null
        }
    }
}