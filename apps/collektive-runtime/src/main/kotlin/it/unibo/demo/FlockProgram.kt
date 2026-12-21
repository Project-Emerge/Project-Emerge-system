package it.unibo.demo

import it.unibo.core.aggregate.AggregateOrchestrator
import it.unibo.core.flock.flock
import it.unibo.core.geometry.Vector
import it.unibo.core.loop.Actuator
import it.unibo.core.loop.EnvironmentProvider
import it.unibo.core.loop.updateLoop
import it.unibo.core.program.CommandAndOutput
import it.unibo.core.program.flockOutput
import it.unibo.core.robot.toCommand
import it.unibo.core.world.WorldSnapshot

/**
 * Runs the flock towards [waypoint] on the update loop, until it is cancelled;
 * the output of each robot is its velocity.
 */
internal suspend fun runFlock(provider: EnvironmentProvider, actuator: Actuator<CommandAndOutput>, waypoint: Vector) {
    var current = WorldSnapshot(emptyMap(), emptyMap())
    val orchestrator = AggregateOrchestrator(
        neighborsOf = { id -> current.neighborsOf(id) },
        program = { flock(current.poses.getValue(localId), waypoint) },
    )
    updateLoop(
        period = ROUND_TIME,
        provider = provider,
        tick = { world ->
            current = world
            orchestrator.tick(world.robots).mapValues { (id, velocity) ->
                toCommand(world.poses.getValue(id), velocity) to flockOutput(velocity)
            }
        },
        actuator = actuator,
    )
}
