package it.unibo.core.aggregate

import it.unibo.collektive.aggregate.Field
import it.unibo.collektive.aggregate.api.Aggregate
import it.unibo.collektive.stdlib.spreading.gradientCast
import it.unibo.collektive.stdlib.spreading.hopGradientCast

// With Collektive 31.0.0 a gradient crashes when a robot and all its neighbours hold the same data.
// Here every robot writes its own ID next to the value, so the data are never the same.

/** The [value] of the nearest [source], as every robot receives it hop by hop. */
inline fun <reified ID : Any, reified T> Aggregate<ID>.broadcastFrom(source: Boolean, value: T): T =
    hopGradientCast(source, local = localId to value) { _, _, (_, received) -> localId to received }.second

/** How many hops away the nearest [source] is. */
inline fun <reified ID : Any> Aggregate<ID>.hopsFrom(source: Boolean): Int =
    hopGradientCast(source, local = localId to 0) { fromSource, step, _ -> localId to fromSource + step }.second

/** How far the nearest [source] is, adding up the distances in [metric]. */
inline fun <reified ID : Any> Aggregate<ID>.distanceFrom(source: Boolean, metric: Field<ID, Double>): Double =
    gradientCast(
        source = source,
        local = localId to if (source) 0.0 else Double.POSITIVE_INFINITY,
        metric = metric,
        accumulateData = { fromSource, step, _ -> localId to fromSource + step },
    ).second
