package it.unibo.demo

import it.unibo.core.robot.Move
import it.unibo.mqtt.MqttMotorsActuator
import it.unibo.mqtt.connectMqtt
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

private const val ROBOT = "000000"
private const val SPIN_STEPS = 30
private const val SPIN_POWER = 0.3
private val SEND_PERIOD = 100.milliseconds

/** Spins robot 000000 on the spot for 3 seconds, then stops it. */
fun main() = runBlocking {
    val client = connectMqtt()
    val motors = MqttMotorsActuator(client)
    try {
        repeat(SPIN_STEPS) {
            motors.act(ROBOT, Move(SPIN_POWER, -SPIN_POWER))
            delay(SEND_PERIOD)
        }
    } finally {
        withContext(NonCancellable) {
            motors.stopAll()
            client.disconnect()
        }
    }
}
