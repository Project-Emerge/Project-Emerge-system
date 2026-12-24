package it.unibo.core.navgrad

import it.unibo.collektive.aggregate.api.Aggregate
import it.unibo.collektive.aggregate.api.field.alignedMapValues
import it.unibo.collektive.aggregate.api.field.mapValues
import it.unibo.collektive.aggregate.api.neighboring
import it.unibo.collektive.aggregate.values
import it.unibo.core.aggregate.distanceFrom
import it.unibo.core.geometry.Vector
import it.unibo.core.geometry.Vector.Companion.ZERO
import it.unibo.core.robot.MAX_SPEED
import it.unibo.core.robot.SEPARATION_WEIGHT
import it.unibo.core.robot.position
import it.unibo.core.robot.separation
import it.unibo.core.world.RobotPose

@PublishedApi
internal const val NAV_WEIGHT = 1.0

/**
 * A neighbour as a possible next step towards the source.
 *
 * @property pose where the neighbour is.
 * @property distanceThrough how far the source is from this robot, going through the neighbour.
 */
@PublishedApi
internal data class Step(val pose: RobotPose, val distanceThrough: Double)

/**
 * Adds to the direction [nav] the [push] of the robots that are too close.
 * When the push holds the robot back (a robot in its way), the part that holds it back is also
 * turned into a push to the side, away from the other robot (to the left if it is exactly in front):
 * the robot goes around it instead of stopping behind it.
 */
fun avoid(nav: Vector, push: Vector): Vector {
    val holdBack = -(push dot nav)
    if (holdBack <= 0.0) return nav + push
    val left = nav.turnedLeft()
    val side = if (push dot left < 0.0) -left else left
    return nav + push + side * holdBack
}

/**
 * Runs the navigation gradient for this robot and returns its velocity.
 * The source and the relays stay still and build the distance field;
 * each mover heads for the neighbour its distance goes through (the next step down the gradient),
 * goes around the robots in its way, and stops within [arrivalRadius] of the source.
 */
inline fun <reified ID : Any> Aggregate<ID>.navGrad(
    pose: RobotPose,
    isSource: Boolean,
    isMover: Boolean,
    arrivalRadius: Double,
): Vector {
    val poses = neighboring(pose)
    val metric = poses.mapValues { other -> (other.position - pose.position).length }
    val toSource = distanceFrom(isSource, metric)
    val shared = if (isMover) Double.POSITIVE_INFINITY else toSource
    val throughNeighbor = metric.alignedMapValues(neighboring(shared)) { step, rest -> step + rest }
    val steps: List<Step> = poses
        .alignedMapValues(throughNeighbor) { other, distance -> Step(other, distance) }
        .neighbors.values.list
    val next = steps.filter { it.distanceThrough.isFinite() }.minByOrNull { it.distanceThrough }
    if (!isMover || (next != null && next.distanceThrough < arrivalRadius)) return ZERO
    // Not the average of the slopes towards every neighbour: with many neighbours far away they can
    // cancel out, and the robot spins on the spot following the noise (seen in the simulator, 2026-12-04).
    val nav = next?.let { (it.pose.position - pose.position).normalized() } ?: ZERO
    val sep = separation(pose, steps.map { it.pose })
    return avoid(nav * NAV_WEIGHT, sep * SEPARATION_WEIGHT).limitedTo(MAX_SPEED)
}
