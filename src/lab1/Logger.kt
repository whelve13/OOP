enum class LogLevel {
    TRACE, INFO, WARN, ERROR
}

class Logger(
    val name: String,
    private val formatter: Formatter,
    private val sink: Output
) {
    companion object {
        var level: LogLevel = LogLevel.INFO
    }
    fun log(msgLevel: LogLevel, message: String, vararg args: Any?) {
        // first check level
        if (msgLevel >= level) {
            val formattedLine = formatter.format(msgLevel, name, message, *args)
            sink.write(formattedLine)
        }
    }
    fun trace(message: String, vararg args: Any?) = log(LogLevel.TRACE, message, *args)
    fun info(message: String, vararg args: Any?) = log(LogLevel.INFO, message, *args)
    fun warn(message: String, vararg args: Any?) = log(LogLevel.WARN, message, *args)
    fun error(message: String, vararg args: Any?) = log(LogLevel.ERROR, message, *args)
}

class Builder(config: Config) {
    private val formatter: Formatter
    private val sink: Output

    init {
        val warnings = mutableListOf<String>()

        val levelStr = config["log.level"]
        if (levelStr == null) {
            warnings.add("Missing 'log.level', using default INFO")
            Logger.level = LogLevel.INFO
        } else {
            Logger.level = try {
                LogLevel.valueOf(levelStr.uppercase())
            } catch (e: IllegalArgumentException) {
                throw ConfigException("Unknown log.level: '$levelStr'")
            }
        }

        val formatStr = config["log.format"]
        formatter = when (formatStr?.lowercase()) {
            null -> {
                warnings.add("Missing 'log.format', using default pattern")
                PatternFormatter(config.getOr("log.pattern", "[%t] [%l] %n: %m"))
            }
            "pattern" -> {
                val pattern = config["log.pattern"]
                if (pattern == null) {
                    warnings.add("Missing 'log.pattern', using default '[%t] [%l] %n: %m'")
                    PatternFormatter("[%t] [%l] %n: %m")
                } else {
                    PatternFormatter(pattern)
                }
            }
            "json", "structured" -> JsonFormatter()
            else -> throw ConfigException("Unknown log.format: '$formatStr'")
        }

        val sinksStr = config["log.sinks"]
        val sinkNames = if (sinksStr == null) {
            warnings.add("Missing 'log.sinks', using default console")
            listOf("console")
        } else {
            sinksStr.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        }

        if (sinkNames.isEmpty()) {
            throw ConfigException("log.sinks cannot be empty")
        }

        val builtSinks = mutableListOf<Output>()
        for (s in sinkNames) {
            when (s) {
                "console" -> builtSinks.add(Writer())
                "file" -> {
                    val fileName = config["log.file"]
                    val resolvedFile = if (fileName.isNullOrEmpty()) {
                        warnings.add("log.sinks includes 'file' but 'log.file' is missing; defaulting to app.log")
                        "app.log"
                    } else {
                        fileName
                    }
                    builtSinks.add(FileOutput(resolvedFile))
                }
                else -> throw ConfigException("Unknown sink in log.sinks: '$s'")
            }
        }

        sink = if (builtSinks.size == 1) builtSinks[0] else Multi(builtSinks)

        val configLogger = create("Config")
        for (w in warnings) {
            configLogger.warn(w)
        }
    }

    fun create(name: String): Logger = Logger(name, formatter, sink)
}