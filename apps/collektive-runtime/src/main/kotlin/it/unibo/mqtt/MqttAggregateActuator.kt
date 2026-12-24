package it.unibo.mqtt

import it.nicolasfarabegoli.mktt.MkttClient
import it.unibo.core.loop.Actuator
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Publishes the value of [program] for each robot on /aggregate/<id>, where the dashboard reads it. */
class MqttAggregateActuator<A : Any>(private val client: MkttClient, private val program: String) : Actuator<A> {
    override suspend fun act(id: String, actuation: A) {
        client.publish(Topics.aggregate(id), aggregatePayload(program, actuation).encodeToByteArray())
    }
}

/** The JSON that [MqttAggregateActuator] publishes: a number as it is, anything else as a JSON string. */
fun aggregatePayload(program: String, value: Any): String = buildJsonObject {
    put("program", program)
    put("value", if (value is Number) JsonPrimitive(value) else JsonPrimitive(value.toString()))
}.toString()
