package it.unibo.core.robot

import it.unibo.core.geometry.Vector
import it.unibo.core.geometry.Vector.Companion.ZERO
import it.unibo.core.world.RobotPose

/** The distance (in metres) under which a neighbour is too close and pushes the robot away. */
const val SEPARATION_DISTANCE = 0.5

/** How much the separation counts compared to the other forces that move the robot. */
const val SEPARATION_WEIGHT = 1.5

/** The position of the robot as a vector, without the heading. */
val RobotPose.position: Vector get() = Vector(x, y)

/** Pushes [me] away from the [neighbors] closer than [SEPARATION_DISTANCE], harder the closer they are. */
fun separation(me: RobotPose, neighbors: List<RobotPose>): Vector = neighbors
    .map { me.position - it.position }
    .filter { it.length < SEPARATION_DISTANCE }
    .map { away -> away.normalized() * (1 - away.length / SEPARATION_DISTANCE) }
    .fold(ZERO, Vector::plus)
