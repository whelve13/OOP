class DisplayManager(
    val name: String,
    private val logger: Logger
) {
    private val assignedDisplays: MutableList<Display> = mutableListOf()

    init {
        logger.trace("Manager % created", name)
    }

    fun assignDisplay(d: Display) {
        if (assignedDisplays.contains(d)) {
            logger.warn("% already has % assigned; skipping duplicate", name, d.model)
            return
        }
        assignedDisplays.add(d)
        logger.trace("% assigned to %", d.model, name)
    }

    fun assist() {
        println("\n> Manager $name assisting")
        if (assignedDisplays.isEmpty()) {
            logger.warn("Manager % has no displays to assist with", name)
            return
        }
        if (assignedDisplays.size == 1) {
            logger.warn("Manager % only has 1 display (%); cannot compare", name, assignedDisplays[0].model)
            return
        }

        for (i in 0 until assignedDisplays.size - 1) {
            assignedDisplays[i].compareWithMonitor(assignedDisplays[i + 1])
        }
    }

    fun buyDisplay(d: Display): Display? {
        return if (assignedDisplays.remove(d)) {
            logger.info("% sold %", name, d.model)
            if (assignedDisplays.isEmpty()) {
                logger.warn("Manager % now has 0 displays left", name)
            }
            d
        } else {
            logger.error("Cannot buy % from %: display is not assigned to this manager", d.model, name)
            null
        }
    }
}