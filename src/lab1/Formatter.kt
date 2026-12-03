interface Formatter {
    fun format(level: LogLevel, name: String, message: String, vararg args: Any?): String
}

fun interpolateMessage(message: String, args: Array<out Any?>): String {
    if (args.isEmpty() && !message.contains("%%")) {
        return message
    }
    var argIndex = 0
    return Regex("%%|%").replace(message) { match ->
        if (match.value == "%%") {
            "%"
        } else if (argIndex < args.size) {
            args[argIndex++].toString()
        } else {
            "%"
        }
    }
}