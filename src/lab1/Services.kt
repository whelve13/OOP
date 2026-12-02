class Stats {
    var total: Int = 0
    var rejected: Int = 0
    var served: Int = 0
    var unserved: Int = 0

    var electric: Int = 0
    var gas: Int = 0
    var people: Int = 0
    var robots: Int = 0

    var dining: Int = 0
    var notDining: Int = 0
    var diningByPeople: Int = 0
    var diningByRobots: Int = 0

    var consumptionElectric: Int = 0
    var consumptionGas: Int = 0

    fun recordServedCar(car: Car) {
        served++
        when (car.passengers) {
            Passengers.PEOPLE -> people++
            Passengers.ROBOTS -> robots++
        }
        if (car.isDining) {
            dining++
        } else {
            notDining++
        }
    }

    fun toJsonString(): String {
        return """
            |{
            |    "TOTAL": $total, "SERVED": $served, "REJECTED": $rejected, "UNSERVED": $unserved,
            |    "ELECTRIC": $electric, "GAS": $gas, "PEOPLE": $people, "ROBOTS": $robots,
            |    "DINING": $dining, "NOT_DINING": $notDining,
            |    "DINING_BY": {"PEOPLE": $diningByPeople, "ROBOTS": $diningByRobots},
            |    "CONSUMPTION": {"ELECTRIC": $consumptionElectric, "GAS": $consumptionGas}
            |}
        """.trimMargin()
    }
}

interface Refuelable {
    fun accepts(type: CarType): Boolean
    fun refuel(car: Car)
}

interface Dineable {
    fun accepts(passengers: Passengers): Boolean
    fun serveDinner(car: Car)
}

class ElectricStation(
    private val stats: Stats,
    private val logger: Logger
) : Refuelable {
    override fun accepts(type: CarType): Boolean = type == CarType.ELECTRIC

    override fun refuel(car: Car) {
        stats.electric++
        stats.consumptionElectric += car.consumption
        logger.trace("Refueling electric car % (consumption=%)", car.id, car.consumption)
    }
}

class GasStation(
    private val stats: Stats,
    private val logger: Logger
) : Refuelable {
    override fun accepts(type: CarType): Boolean = type == CarType.GAS

    override fun refuel(car: Car) {
        stats.gas++
        stats.consumptionGas += car.consumption
        logger.trace("Refueling gas car % (consumption=%)", car.id, car.consumption)
    }
}

class PeopleDinner(
    private val stats: Stats,
    private val logger: Logger
) : Dineable {
    override fun accepts(passengers: Passengers): Boolean = passengers == Passengers.PEOPLE

    override fun serveDinner(car: Car) {
        stats.diningByPeople++
        logger.trace("Serving dinner to people in car %", car.id)
    }
}

class RobotDinner(
    private val stats: Stats,
    private val logger: Logger
) : Dineable {
    override fun accepts(passengers: Passengers): Boolean = passengers == Passengers.ROBOTS

    override fun serveDinner(car: Car) {
        stats.diningByRobots++
        logger.trace("Serving dinner to robots in car %", car.id)
    }
}