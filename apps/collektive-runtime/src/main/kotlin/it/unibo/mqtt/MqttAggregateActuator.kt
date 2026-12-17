package it.unibo.mqtt

import it.nicolasfarabegoli.mktt.MkttClient
import it.unibo.core.loop.Actuator

/** Publishes the value of [program] for each robot on /aggregate/<id>, where the dashboard reads it. */
class MqttAggregateActuator<A : Any>(private val client: MkttClient, private val program: String) : Actuator<A> {
    override suspend fun act(id: String, actuation: A) {
        client.publish("/aggregate/$id", aggregatePayload(program, actuation).encodeToByteArray())
    }
}

/** The JSON that [MqttAggregateActuator] publishes: a number as it is, anything else as a JSON string. */
fun aggregatePayload(program: String, value: Any): String {
    val json = if (value is Number) {
        value.toString()
    } else {
        val escaped = value.toString()
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
        "\"$escaped\""
    }
    return """{"program":"$program","value":$json}"""
}
