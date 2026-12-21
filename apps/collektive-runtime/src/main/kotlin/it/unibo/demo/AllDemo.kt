package it.unibo.demo

import it.nicolasfarabegoli.mktt.MkttClient
import it.unibo.core.geometry.Vector
import it.unibo.core.loop.both
import it.unibo.core.program.formationCommandOf
import it.unibo.mqtt.MqttAggregateActuator
import it.unibo.mqtt.MqttEnvironmentProvider
import it.unibo.mqtt.MqttMotorsActuator
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

private const val DEFAULT_BROKER = "localhost"
private const val BROKER_PORT = 1883
private const val FORMATION_TOPIC = "/config/formation"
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
    val client = MkttClient {
        brokerUrl = System.getenv("MQTT_BROKER") ?: DEFAULT_BROKER
        port = BROKER_PORT
    }
    client.connect()
    val provider = MqttEnvironmentProvider(client)
    val subscriptions = provider.start(this)
    val motors = MqttMotorsActuator(client)
    var programJob: Job? = null
    try {
        client.subscribe(FORMATION_TOPIC).collect { message ->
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
            client.unsubscribe(FORMATION_TOPIC)
            client.unsubscribe("/neighbors/+")
            client.unsubscribe("/pose/+")
            subscriptions.forEach { it.cancelAndJoin() }
            client.disconnect()
        }
    }
}
