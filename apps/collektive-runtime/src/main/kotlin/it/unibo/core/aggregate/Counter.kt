package it.unibo.core.aggregate

import it.unibo.collektive.aggregate.api.Aggregate
import it.unibo.collektive.stdlib.accumulation.countDevices

/**
 * Counts the robots in the network and makes every robot know the total.
 * The count is accumulated in the [sink] and then broadcast to everyone.
 * */
inline fun <reified ID : Any> Aggregate<ID>.countRobots(sink: Boolean): Int {
    val numberRobot = countDevices(potential = hopsFrom(sink))
    return broadcastFrom(source = sink, value = numberRobot)
}
