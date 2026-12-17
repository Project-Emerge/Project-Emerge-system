package it.unibo.demo

import it.unibo.core.aggregate.AggregateOrchestrator
import it.unibo.core.loop.Actuator
import it.unibo.core.loop.EnvironmentProvider
import it.unibo.core.loop.updateLoop
import it.unibo.core.navgrad.navGrad
import it.unibo.core.program.CommandAndOutput
import it.unibo.core.program.navGradOutput
import it.unibo.core.robot.toCommand
import it.unibo.core.world.WorldSnapshot

/**
 * Runs the navigation gradient towards [source] on the update loop, until it is cancelled;
 * the output of each robot is its role (source, mover or relay).
 */
internal suspend fun runNavGrad(
    provider: EnvironmentProvider,
    actuator: Actuator<CommandAndOutput>,
    source: String,
    moversCount: Int,
    arrivalRadius: Double,
) {
    var current = WorldSnapshot(emptyMap(), emptyMap())
    var movers = emptySet<String>()
    var sourceWasMissing = false
    val orchestrator = AggregateOrchestrator(
        neighborsOf = { id -> current.neighborsOf(id) },
        program = {
            navGrad(
                pose = current.poses.getValue(localId),
                isSource = localId == source,
                isMover = localId in movers,
                arrivalRadius = arrivalRadius,
            )
        },
    )
    updateLoop(
        period = ROUND_TIME,
        provider = provider,
        tick = { world ->
            current = world
            val sourceIsMissing = source !in world.robots
            if (sourceIsMissing && !sourceWasMissing) {
                println("navGrad: the source $source is gone, the movers stop")
            }
            sourceWasMissing = sourceIsMissing
            movers = world.robots.filter { it != source }.sorted().takeLast(moversCount.coerceAtLeast(0)).toSet()
            orchestrator.tick(world.robots).mapValues { (id, velocity) ->
                toCommand(world.poses.getValue(id), velocity) to navGradOutput(id == source, id in movers, velocity)
            }
        },
        actuator = actuator,
    )
}
