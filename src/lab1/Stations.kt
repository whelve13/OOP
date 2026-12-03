class CarStation(
    val name: String,
    private val queue: Queue<Car>,
    private val fuel: Refuelable,
    private val dining: Dineable?,
    private val stats: Stats,
    private val logger: Logger
) {
    fun canServe(car: Car): Boolean {
        if (!fuel.accepts(car.type)) return false
        if (!car.isDining) return true
        return dining != null && dining.accepts(car.passengers)
    }

    fun isFull(): Boolean = queue.isFull()

    fun addCar(car: Car) {
        queue.enqueue(car)
        logger.trace("Added car % to station %", car.id, name)
    }

    fun serveCars() {
        var count = 0
        while (!queue.isEmpty()) {
            val car = queue.dequeue()
            if (car.isDining && dining != null) {
                dining.serveDinner(car)
            }
            fuel.refuel(car)
            stats.recordServedCar(car)
            count++
        }
        if (count > 0) {
            logger.info("Station % served % cars", name, count)
        }
    }
}

class StationBuilder(
    private val stats: Stats,
    private val builder: Builder
) {
    private val stationLogger = builder.create("Station")
    private val serviceLogger = builder.create("Service")

    fun buildAll(config: Config): List<CarStation> {
        val entries = config.entriesWithPrefix("station.")
        if (entries.isEmpty()) {
            throw ConfigException("No 'station.*' entries found in config")
        }

        val stations = mutableListOf<CarStation>()
        for ((name, rawSpec) in entries) {
            stations.add(buildOne(name, rawSpec))
        }
        return stations
    }

    private fun buildOne(name: String, rawSpec: String): CarStation {
        val parts = rawSpec.trim().split(Regex("\\s+"))
        if (parts.size < 3) {
            throw ConfigException("Station '$name': expected '<fuel> <restaurant> <queue> [capacity]', got '$rawSpec'")
        }

        val fuelStr = parts[0].uppercase()
        val fuel: Refuelable = when (fuelStr) {
            "ELECTRIC" -> ElectricStation(stats, serviceLogger)
            "GAS" -> GasStation(stats, serviceLogger)
            else -> throw ConfigException("Station '$name': unknown fuel type '$fuelStr'")
        }

        val diningStr = parts[1].uppercase()
        val dining: Dineable? = when (diningStr) {
            "PEOPLE" -> PeopleDinner(stats, serviceLogger)
            "ROBOTS" -> RobotDinner(stats, serviceLogger)
            "NONE" -> null
            else -> throw ConfigException("Station '$name': unknown restaurant type '$diningStr'")
        }

        val queueStr = parts[2].lowercase()
        val queue: Queue<Car> = when (queueStr) {
            "circular" -> {
                if (parts.size < 4) {
                    throw ConfigException("Station '$name': circular queue requires a capacity")
                }
                val cap = parts[3].toIntOrNull()
                    ?: throw ConfigException("Station '$name': invalid capacity '${parts[3]}'")
                if (cap <= 0) {
                    throw ConfigException("Station '$name': capacity must be > 0, got $cap")
                }
                CircQueue(cap)
            }
            "linked" -> LinkedQueue()
            "array", "dynamic" -> DynamicArrayQueue()
            else -> throw ConfigException("Station '$name': unknown queue type '$queueStr'")
        }

        stationLogger.info("Station % built (%, %, %)", name, fuelStr, diningStr, queueStr)
        return CarStation(name, queue, fuel, dining, stats, stationLogger)
    }
}

class NoStationException(message: String) : Exception(message)

class Dispatcher(
    private val stations: List<CarStation>,
    private val serveEvery: Int,
    private val logger: Logger
) {
    private var dispatchedSinceServe = 0

    fun dispatch(car: Car) {
        for (station in stations) {
            if (!station.canServe(car)) continue

            if (station.isFull()) {
                logger.warn("Station % is full for car %, trying next one", station.name, car.id)
                continue
            }

            station.addCar(car)
            dispatchedSinceServe++
            if (dispatchedSinceServe >= serveEvery) {
                serveAll()
                dispatchedSinceServe = 0
            }
            return
        }

        throw NoStationException(
            "No available station for car ${car.id} (${car.type}, ${car.passengers}, dining=${car.isDining})"
        )
    }

    fun serveAll() {
        for (station in stations) {
            station.serveCars()
        }
    }
}