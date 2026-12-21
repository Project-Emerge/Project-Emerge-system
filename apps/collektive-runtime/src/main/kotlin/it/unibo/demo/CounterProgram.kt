package it.unibo.demo

import it.nicolasfarabegoli.mktt.MkttClient
import it.unibo.core.aggregate.AggregateOrchestrator
import it.unibo.core.aggregate.countRobotsPerIsland
import it.unibo.core.loop.EnvironmentProvider
import it.unibo.core.loop.updateLoop
import it.unibo.core.world.WorldSnapshot
import it.unibo.mqtt.MqttAggregateActuator

private const val ROUNDS_PER_LOG = 50

/**
 * Counts the robots of each island on the update loop and
 * publishes the count on /aggregate/<id>, until it is cancelled.
 */
internal suspend fun runCounter(provider: EnvironmentProvider, client: MkttClient) {
    var current = WorldSnapshot(emptyMap(), emptyMap())
    val orchestrator = AggregateOrchestrator(
        neighborsOf = { id -> current.neighborsOf(id) },
        program = { countRobotsPerIsland(electionBound = current.robots.size) },
    )
    var round = 0
    updateLoop(
        period = ROUND_TIME,
        provider = provider,
        tick = { world ->
            current = world
            orchestrator.tick(world.robots)
        },
        actuator = MqttAggregateActuator<Int>(client, program = "counter"),
        boundary = { world ->
            if (round % ROUNDS_PER_LOG == 0) println("round $round: ${world.robots.size} robots")
            round++
        },
    )
}
