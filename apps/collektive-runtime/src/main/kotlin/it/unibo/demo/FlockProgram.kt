package it.unibo.demo

import it.unibo.core.aggregate.worldOrchestrator
import it.unibo.core.flock.flock
import it.unibo.core.geometry.Vector
import it.unibo.core.loop.Actuator
import it.unibo.core.loop.EnvironmentProvider
import it.unibo.core.loop.updateLoop
import it.unibo.core.program.CommandAndOutput
import it.unibo.core.program.flockOutput
import it.unibo.core.robot.toCommand

/**
 * Runs the flock towards [waypoint] on the update loop, until it is cancelled;
 * the output of each robot is its velocity.
 */
internal suspend fun runFlock(provider: EnvironmentProvider, actuator: Actuator<CommandAndOutput>, waypoint: Vector) {
    val velocities = worldOrchestrator { world -> flock(world.poses.getValue(localId), waypoint) }
    updateLoop(
        period = ROUND_TIME,
        provider = provider,
        tick = { world ->
            velocities(world).mapValues { (id, velocity) ->
                toCommand(world.poses.getValue(id), velocity) to flockOutput(velocity)
            }
        },
        actuator = actuator,
    )
}
