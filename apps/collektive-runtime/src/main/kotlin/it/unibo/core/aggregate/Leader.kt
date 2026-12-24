package it.unibo.core.aggregate

import it.unibo.collektive.aggregate.api.Aggregate
import it.unibo.collektive.stdlib.consensus.boundedElection

/**
 * Counts the robots of every island. The sink is the leader of the island: the robot with the highest ID
 * among the ones at most [electionBound] hops away.
 */
inline fun <reified ID : Comparable<ID>> Aggregate<ID>.countRobotsPerIsland(electionBound: Int): Int =
    countRobots(sink = localId == boundedElection(electionBound))
