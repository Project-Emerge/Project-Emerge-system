package it.unibo.core.flock

import it.unibo.collektive.aggregate.api.Aggregate
import it.unibo.collektive.aggregate.api.neighboring
import it.unibo.collektive.aggregate.values
import it.unibo.core.flock.Vector.Companion.ZERO
import it.unibo.core.robot.MAX_SPEED
import it.unibo.core.robot.Point
import it.unibo.core.robot.SEPARATION_WEIGHT
import it.unibo.core.robot.bodyHeading
import it.unibo.core.robot.position
import it.unibo.core.robot.separation
import it.unibo.core.world.RobotPose
import kotlin.math.cos
import kotlin.math.sin

private const val WAYPOINT_RADIUS = 0.5
private const val COHESION_WEIGHT = 0.6
private const val ALIGNMENT_WEIGHT = 0.2
private const val MIGRATION_WEIGHT = 0.8

private val RobotPose.direction: Vector get() = Vector(cos(bodyHeading), sin(bodyHeading))

/**
 * The velocity of robot [me] in a flock: it goes towards [waypoint], stays close to its [neighbors],
 * keeps away from the ones that are too close and faces the same way as them.
 */
fun flockVelocity(me: RobotPose, neighbors: List<RobotPose>, waypoint: Point): Vector {
    val toWaypoint = Vector(waypoint.x, waypoint.y) - me.position
    val arrived = toWaypoint.length < WAYPOINT_RADIUS
    val migration = if (arrived) toWaypoint / WAYPOINT_RADIUS else toWaypoint.normalized()
    if (neighbors.isEmpty()) {
        return (migration * MIGRATION_WEIGHT).limitedTo(MAX_SPEED)
    }

    val center = neighbors.map { it.position }.reduce(Vector::plus) / neighbors.size.toDouble()
    val cohesion = center - me.position

    val separation = separation(me, neighbors)

    val alignment = if (arrived) {
        ZERO
    } else {
        neighbors.map { it.direction }.reduce(Vector::plus) / neighbors.size.toDouble()
    }

    return (
        cohesion * COHESION_WEIGHT +
            separation * SEPARATION_WEIGHT +
            alignment * ALIGNMENT_WEIGHT +
            migration * MIGRATION_WEIGHT
        ).limitedTo(MAX_SPEED)
}

/** Runs the flock for this robot: it shares its [pose] with the neighbours and returns its velocity. */
fun Aggregate<String>.flock(pose: RobotPose, waypoint: Point): Vector {
    val neighbors = neighboring(pose).neighbors.values.list
    return flockVelocity(pose, neighbors, waypoint)
}
