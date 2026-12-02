import java.io.FileNotFoundException

fun findManager(name: String, managers: List<DisplayManager>): DisplayManager? {
    for (m in managers) {
        if (m.name == name) return m
    }
    return null
}

fun findDisplay(model: String, displays: List<Display>): Display? {
    for (d in displays) {
        if (d.model == model) return d
    }
    return null
}

fun parseCommand(
    lineNumber: Int,
    line: String,
    managers: MutableList<DisplayManager>,
    displays: MutableList<Display>,
    parserLogger: Logger,
    displayLogger: Logger,
    managerLogger: Logger
) {
    val trimmed = line.trim()
    if (trimmed.isEmpty() || trimmed.startsWith("#")) {
        return
    }

    val words = trimmed.split(Regex("\\s+"))
    val command = words[0]

    when (command) {
        "MANAGER" -> {
            if (words.size != 2) {
                parserLogger.error("Line %: Manager expects 1 argument (<name>), got %", lineNumber, words.size - 1)
                return
            }
            val name = words[1]
            if (findManager(name, managers) != null) {
                parserLogger.warn("Line %: Manager % already exists; skipping", lineNumber, name)
                return
            }
            managers.add(DisplayManager(name, managerLogger))
        }

        "DISPLAY" -> {
            if (words.size != 5) {
                parserLogger.error("Line %: Display expects 4 arguments (<model> <w> <h> <ppi>), got %", lineNumber, words.size - 1)
                return
            }
            val model = words[1]
            val width = words[2].toIntOrNull()
            val height = words[3].toIntOrNull()
            val ppi = words[4].toFloatOrNull()

            if (width == null || height == null || ppi == null || width <= 0 || height <= 0 || ppi <= 0f) {
                parserLogger.error("Line %: Invalid numeric dimensions/ppi for DISPLAY %", lineNumber, model)
                return
            }
            if (findDisplay(model, displays) != null) {
                parserLogger.warn("Line %: Display % already exists; skipping", lineNumber, model)
                return
            }
            displays.add(Display(model, width, height, ppi, displayLogger))
        }

        "ASSIGN" -> {
            if (words.size != 3) {
                parserLogger.error("Line %: ASSIGN expects 2 arguments (<model> <manager>), got %", lineNumber, words.size - 1)
                return
            }
            val model = words[1]
            val managerName = words[2]

            val display = findDisplay(model, displays)
            if (display == null) {
                parserLogger.error("Line %: Unknown display '%' in ASSIGN", lineNumber, model)
                return
            }
            val manager = findManager(managerName, managers)
            if (manager == null) {
                parserLogger.error("Line %: Unknown manager '%' in ASSIGN", lineNumber, managerName)
                return
            }
            manager.assignDisplay(display)
        }

        "COMPARE" -> {
            if (words.size != 3) {
                parserLogger.error("Line %: COMPARE expects 2 arguments (<model1> <model2>), got %", lineNumber, words.size - 1)
                return
            }
            val d1 = findDisplay(words[1], displays)
            val d2 = findDisplay(words[2], displays)
            if (d1 == null) {
                parserLogger.error("Line %: Unknown display '%' in COMPARE", lineNumber, words[1])
                return
            }
            if (d2 == null) {
                parserLogger.error("Line %: Unknown display '%' in COMPARE", lineNumber, words[2])
                return
            }
            d1.compareWithMonitor(d2)
        }

        "ASSIST" -> {
            if (words.size != 2) {
                parserLogger.error("Line %: ASSIST expects 1 argument (<manager>), got %", lineNumber, words.size - 1)
                return
            }
            val manager = findManager(words[1], managers)
            if (manager == null) {
                parserLogger.error("Line %: Unknown manager '%' in ASSIST", lineNumber, words[1])
                return
            }
            manager.assist()
        }

        "BUY" -> {
            if (words.size != 3) {
                parserLogger.error("Line %: BUY expects 2 arguments (<model> <manager>), got %", lineNumber, words.size - 1)
                return
            }
            val display = findDisplay(words[1], displays)
            val manager = findManager(words[2], managers)
            if (display == null) {
                parserLogger.error("Line %: Unknown display '%' in BUY", lineNumber, words[1])
                return
            }
            if (manager == null) {
                parserLogger.error("Line %: Unknown manager '%' in BUY", lineNumber, words[2])
                return
            }
            manager.buyDisplay(display)
        }

        else -> {
            parserLogger.error("Line %: Unknown command '%'", lineNumber, command)
        }
    }
}

fun test() {
    val q1: Queue<Int> = CircQueue(2)
    q1.enqueue(10)
    q1.enqueue(20)
    println("Circular full: ${q1.isFull()}, dequeue: ${q1.dequeue()}")
    q1.enqueue(30)
    println("Circular next: ${q1.dequeue()}, ${q1.dequeue()}")

    val q2: Queue<String> = LinkedQueue()
    q2.enqueue("alpha")
    q2.enqueue("beta")
    println("Linked: ${q2.dequeue()}, ${q2.dequeue()}")

    val q3: Queue<Int> = DynamicArrayQueue(2)
    for (i in 1..5) q3.enqueue(i)
    print("DynamicArray: ")
    while (!q3.isEmpty()) print("${q3.dequeue()} ")
    println()
}

fun testService() {
    Logger.level = LogLevel.TRACE
    val logger = Logger("ServiceTest", PatternFormatter("[%l] %n: %m"), Writer())
    val stats = Stats()

    val e1: Refuelable = ElectricStation(stats, logger)
    val e2: Refuelable = ElectricStation(stats, logger)
    val gas: Refuelable = GasStation(stats, logger)
    val peopleDinner: Dineable = PeopleDinner(stats, logger)
    val robotDinner: Dineable = RobotDinner(stats, logger)

    val car1 = Car(1, CarType.ELECTRIC, Passengers.PEOPLE, true, 30)
    val car2 = Car(2, CarType.ELECTRIC, Passengers.ROBOTS, false, 20)
    val car3 = Car(3, CarType.GAS, Passengers.ROBOTS, true, 45)

    stats.total = 3

    e1.refuel(car1); peopleDinner.serveDinner(car1); stats.recordServedCar(car1)
    e2.refuel(car2); stats.recordServedCar(car2)
    gas.refuel(car3); robotDinner.serveDinner(car3); stats.recordServedCar(car3)

    println(stats.toJsonString())
}

fun main(args: Array<String>) {
    // testService()
    // return

    val configPath = if (args.isNotEmpty()) args[0] else "test.conf"
    try {
        val config = Config.load(configPath)
        val builder = Builder(config)

        val inputPath = config.getOr("input", "cars-sample.txt")
        val reader: CarReader = if (inputPath.endsWith(".json")) {
            JsonCarReader(builder.create("CarReader"))
        } else {
            LinesCarReader(builder.create("CarReader"))
        }

        val result = reader.readCars(inputPath)
        println("Total: ${result.total}, Valid: ${result.cars.size}, Rejected: ${result.rejected}")
    } catch (e: FileNotFoundException) {
        println("ERROR: ${e.message}")
    } catch (e: ConfigException) {
        println("CONFIG ERROR: ${e.message}")
    }

    val configPath = if (args.isNotEmpty()) args[0] else "stations-good.conf"

    try {
        val config = Config.load(configPath)
        val builder = Builder(config)

        val mainLogger = builder.create("Main")
        val readerLogger = builder.create("CarReader")
        val dispatcherLogger = builder.create("Dispatcher")

        val serveEveryStr = config.getOr("serve.every", "5")
        val serveEvery = serveEveryStr.toIntOrNull()
            ?: throw ConfigException("Invalid serve.every value: '$serveEveryStr'")
        if (serveEvery <= 0) {
            throw ConfigException("serve.every must be > 0, got $serveEvery")
        }

        val inputPath = config.getOr("input", "cars.txt")
        val stats = Stats()

        val stations = StationBuilder(stats, builder).buildAll(config)
        val dispatcher = Dispatcher(stations, serveEvery, dispatcherLogger)

        val reader: CarReader = if (inputPath.endsWith(".json")) {
            JsonCarReader(readerLogger)
        } else {
            LinesCarReader(readerLogger)
        }

        val readResult = reader.readCars(inputPath)
        stats.total = readResult.total
        stats.rejected = readResult.rejected

        for (car in readResult.cars) {
            try {
                dispatcher.dispatch(car)
            } catch (e: NoStationException) {
                stats.unserved++
                dispatcherLogger.error("No station: %", e.message)
            }
        }

        dispatcher.serveAll()

        mainLogger.info("Final stats: %", stats.toJsonString().replace("\n", " "))
        println(stats.toJsonString())
    } catch (e: FileNotFoundException) {
        println("ERROR: ${e.message}")
    } catch (e: ConfigException) {
        println("CONFIG ERROR: ${e.message}")
    }

    
}