package it.unibo.core.program

import it.unibo.core.geometry.Vector
import it.unibo.core.robot.MotorCommand
import java.util.Locale

/** A motor command for a robot, and the text that the dashboard shows as its output. */
typealias CommandAndOutput = Pair<MotorCommand, String>

/** Below this speed a robot counts as still. */
private const val MOVING_SPEED = 0.01

/** The flock output of a robot: its velocity as "(x, y)", with 2 decimals. */
fun flockOutput(velocity: Vector): String = "(%.2f, %.2f)".format(Locale.ROOT, velocity.x, velocity.y)

/** The navGrad output of a robot: "source", "relay", or "mover" and whether it is moving. */
fun navGradOutput(isSource: Boolean, isMover: Boolean, velocity: Vector): String = when {
    isSource -> "source"
    isMover && velocity.length > MOVING_SPEED -> "mover · moving"
    isMover -> "mover · still"
    else -> "relay"
}
