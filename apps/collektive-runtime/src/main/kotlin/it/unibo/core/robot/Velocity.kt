package it.unibo.core.robot

import it.unibo.core.geometry.Vector
import it.unibo.core.world.RobotPose

/** The longest velocity a program can return: flock and navGrad cut their velocity to this length. */
const val MAX_SPEED = 1.0
private const val STOP_SPEED = 0.15

/** Turns a velocity into a motor command: go to where the velocity points. */
fun toCommand(pose: RobotPose, velocity: Vector): MotorCommand =
    goTo(pose, Vector(pose.x + velocity.x, pose.y + velocity.y), STOP_SPEED)
