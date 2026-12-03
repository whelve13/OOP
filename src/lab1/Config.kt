import java.io.File
import java.io.FileNotFoundException

class ConfigException(message: String) : Exception(message)

class Config(private val values: Map<String, String>) {

    companion object {
        fun load(filePath: String): Config {
            val file = File(filePath)
            if (!file.exists() || !file.isFile) {
                throw FileNotFoundException("Config file missing: $filePath")
            }

            val map = LinkedHashMap<String, String>()
            for ((index, rawLine) in file.readLines().withIndex()) {
                val line = rawLine.trim()
                if (line.isEmpty() || line.startsWith("#")) continue

                val indexed = line.indexOf('=')
                if (indexed == -1) {
                    throw ConfigException("Line ${index + 1}:: expected 'key = value', got '$line'")
                }

                val key = line.substring(0, indexed).trim()
                val value = line.substring(indexed + 1).trim()
                if (key.isEmpty()) {
                    throw ConfigException("Line ${index + 1}:: empty key before '='")
                }
                map[key] = value
            }
            return Config(map)
        }
    }

    operator fun get(key: String): String? = values[key]

    fun getOr(key: String, defaultValue: String): String = values[key] ?: defaultValue

    fun entriesWithPrefix(prefix: String): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        for ((k, v) in values) {
            if (k.startsWith(prefix)) {
                result[k.removePrefix(prefix)] = v
            }
        }
        return result
    }
}