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
private const val DEFAULT_MOVERS = 3.0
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
            if (command?.program == "counter") {
                println("Counter started")
                programJob = this@runBlocking.launch { runCounter(provider, client) }
            } else if (command?.program == "flock") {
                val waypoint =
                    Vector(command.params["waypointX"] ?: DEFAULT_X, command.params["waypointY"] ?: DEFAULT_Y)
                println("Flock towards $waypoint")
                val actuator = both(motors, MqttAggregateActuator<String>(client, program = "flock"))
                programJob = this@runBlocking.launch { runFlock(provider, actuator, waypoint) }
            } else if (command?.program == "navGrad") {
                val source = command.leaderId
                if (source == null) {
                    println("navGrad without a source: pick a leader in the dashboard")
                } else {
                    val movers = command.params["movers"]?.toInt() ?: DEFAULT_MOVERS.toInt()
                    val arrival = command.params["arrivalRadius"] ?: DEFAULT_ARRIVAL
                    println("navGrad towards $source with $movers movers")
                    val actuator = both(motors, MqttAggregateActuator<String>(client, program = "navGrad"))
                    programJob = this@runBlocking.launch { runNavGrad(provider, actuator, source, movers, arrival) }
                }
            } else {
                println("Not a Collektive program, the robots stay still: ${command?.program}")
            }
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
