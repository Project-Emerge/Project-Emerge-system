package it.unibo.demo

import it.unibo.core.geometry.Vector
import it.unibo.core.loop.both
import it.unibo.core.program.formationCommandOf
import it.unibo.mqtt.MqttAggregateActuator
import it.unibo.mqtt.MqttEnvironmentProvider
import it.unibo.mqtt.MqttMotorsActuator
import it.unibo.mqtt.Topics
import it.unibo.mqtt.connectMqtt
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

private const val DEFAULT_X = 5.0
private const val DEFAULT_Y = 3.0
private const val DEFAULT_MOVERS = 3
private const val DEFAULT_ARRIVAL = 1.0

/** How often every program runs a round. */
internal val ROUND_TIME = 100.milliseconds

/**
 * Waits for the program chosen in the dashboard:
 * "flock" moves all the robots towards a waypoint,
 * "navGrad" moves some of them towards the chosen robot, anything else stops them.
 * "counter" shows in the dashboard how many robots are in each island.
 */
fun main(): Unit = runBlocking {
    val client = connectMqtt()
    val provider = MqttEnvironmentProvider(client)
    provider.start(this)
    val motors = MqttMotorsActuator(client)
    var programJob: Job? = null
    try {
        client.subscribe(Topics.FORMATION).collect { message ->
            val command = formationCommandOf(message.payloadAsString())
            programJob?.cancelAndJoin()
            motors.stopAll()
            programJob = when (command?.program) {
                "counter" -> launch { runCounter(provider, client) }

                "flock" -> {
                    val waypoint = Vector(
                        x = command.params["waypointX"] ?: DEFAULT_X,
                        y = command.params["waypointY"] ?: DEFAULT_Y,
                    )
                    println("Flock towards $waypoint")
                    val actuator = both(motors, MqttAggregateActuator<String>(client, program = "flock"))
                    launch { runFlock(provider, actuator, waypoint) }
                }

                "navGrad" -> command.leaderId?.let { source ->
                    val movers = command.params["movers"]?.toInt() ?: DEFAULT_MOVERS
                    val arrival = command.params["arrivalRadius"] ?: DEFAULT_ARRIVAL
                    println("navGrad towards $source with $movers movers")
                    val actuator = both(motors, MqttAggregateActuator<String>(client, program = "navGrad"))
                    launch { runNavGrad(provider, actuator, source, movers, arrival) }
                }

                else -> null
            }
            if (programJob == null) println("Nothing to run, the robots stay still: $command")
        }
    } finally {
        withContext(NonCancellable) {
            programJob?.cancelAndJoin()
            motors.stopAll()
            client.unsubscribe(Topics.FORMATION)
            provider.stop()
            client.disconnect()
        }
    }
}
