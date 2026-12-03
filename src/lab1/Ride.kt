import java.io.File
import java.io.FileNotFoundException

enum class CarType {
    ELECTRIC, GAS
}

enum class Passengers {
    PEOPLE, ROBOTS
}

data class Car(
    val id: Int,
    val type: CarType,
    val passengers: Passengers,
    val isDining: Boolean,
    val consumption: Int
)

data class CarReadResult(
    val cars: List<Car>,
    val total: Int,
    val rejected: Int
)

class InvalidCarException(reason: String) : Exception(reason)

interface CarReader {
    fun readCars(filePath: String): CarReadResult
}

private fun validateCar(
    label: String,
    idRaw: String?,
    typeRaw: String?,
    passengersRaw: String?,
    diningRaw: String?,
    consumptionRaw: String?
): Car {
    val id = idRaw?.toIntOrNull()
        ?: throw InvalidCarException("$label: invalid or missing id '$idRaw'")

    if (typeRaw == null || typeRaw == "null") {
        throw InvalidCarException("car $id: missing type")
    }
    val type = try {
        CarType.valueOf(typeRaw.uppercase())
    } catch (e: IllegalArgumentException) {
        throw InvalidCarException("car $id: unknown type $typeRaw")
    }

    if (passengersRaw == null || passengersRaw == "null") {
        throw InvalidCarException("car $id: passengers is null")
    }
    val passengers = try {
        Passengers.valueOf(passengersRaw.uppercase())
    } catch (e: IllegalArgumentException) {
        throw InvalidCarException("car $id: unknown passengers $passengersRaw")
    }

    val isDining = diningRaw?.lowercase()?.toBooleanStrictOrNull()
        ?: throw InvalidCarException("car $id: invalid isDining '$diningRaw'")

    val consumption = consumptionRaw?.toIntOrNull()
        ?: throw InvalidCarException("car $id: consumption '$consumptionRaw' is not a number")

    if (consumption < 0) {
        throw InvalidCarException("car $id: negative consumption $consumption")
    }

    return Car(id, type, passengers, isDining, consumption)
}

class LinesCarReader(private val logger: Logger) : CarReader {
    override fun readCars(filePath: String): CarReadResult {
        val file = File(filePath)
        if (!file.exists() || !file.isFile) {
            throw FileNotFoundException("Car input file not found: $filePath")
        }

        val validCars = mutableListOf<Car>()
        var total = 0
        var rejected = 0

        for ((index, rawLine) in file.readLines().withIndex()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            total++

            try {
                val words = line.split(Regex("\\s+"))
                if (words.size != 5) {
                    throw InvalidCarException("line ${index + 1}: expected 5 fields, got ${words.size}")
                }
                val car = validateCar(
                    "line ${index + 1}",
                    words[0], words[1], words[2], words[3], words[4]
                )
                validCars.add(car)
                logger.trace("Read car % (%, %, dining=%, consumption=%)", car.id, car.type, car.passengers, car.isDining, car.consumption)
            } catch (e: InvalidCarException) {
                rejected++
                logger.error("Car rejected: %", e.message)
            }
        }

        return CarReadResult(validCars, total, rejected)
    }
}

class JsonCarReader(private val logger: Logger) : CarReader {
    override fun readCars(filePath: String): CarReadResult {
        val file = File(filePath)
        if (!file.exists() || !file.isFile) {
            throw FileNotFoundException("Car input file not found: $filePath")
        }

        val text = file.readText()
        val objectMatches = Regex("\\{[^}]*\\}").findAll(text)

        val validCars = mutableListOf<Car>()
        var total = 0
        var rejected = 0

        for ((index, objMatch) in objectMatches.withIndex()) {
            total++
            try {
                val body = objMatch.value.trim().removePrefix("{").removeSuffix("}")
                val fields = mutableMapOf<String, String>()
                for (pair in body.split(",")) {
                    val colon = pair.indexOf(':')
                    if (colon == -1) continue
                    val k = pair.substring(0, colon).trim().removeSurrounding("\"")
                    val v = pair.substring(colon + 1).trim().removeSurrounding("\"")
                    fields[k] = v
                }

                val car = validateCar(
                    "entry ${index + 1}",
                    fields["id"],
                    fields["type"],
                    fields["passengers"],
                    fields["isDining"],
                    fields["consumption"]
                )
                validCars.add(car)
                logger.trace("Read car % (%, %, dining=%, consumption=%)", car.id, car.type, car.passengers, car.isDining, car.consumption)
            } catch (e: InvalidCarException) {
                rejected++
                logger.error("Car rejected: %", e.message)
            }
        }

        return CarReadResult(validCars, total, rejected)
    }
}