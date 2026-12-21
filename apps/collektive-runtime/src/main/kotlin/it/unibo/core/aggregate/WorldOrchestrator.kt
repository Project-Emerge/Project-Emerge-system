package it.unibo.core.aggregate

import it.unibo.collektive.aggregate.api.Aggregate
import it.unibo.core.world.WorldSnapshot

/** Runs an aggregate [program] that can read the world: each call of the returned function is one round. */
fun <R> worldOrchestrator(program: Aggregate<String>.(WorldSnapshot) -> R): (WorldSnapshot) -> Map<String, R> {
    var current = WorldSnapshot(emptyMap(), emptyMap())
    val orchestrator = AggregateOrchestrator(
        neighborsOf = { id -> current.neighborsOf(id) },
        program = { program(current) },
    )
    return { world ->
        current = world
        orchestrator.tick(world.robots)
    }
}
