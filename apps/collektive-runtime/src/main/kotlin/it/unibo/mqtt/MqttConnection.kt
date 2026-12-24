package it.unibo.mqtt

import it.nicolasfarabegoli.mktt.MkttClient

private const val DEFAULT_BROKER = "localhost"
private const val BROKER_PORT = 1883

/** Connects to the broker in the MQTT_BROKER environment variable, or to the one on this machine. */
suspend fun connectMqtt(): MkttClient {
    val client = MkttClient {
        brokerUrl = System.getenv("MQTT_BROKER") ?: DEFAULT_BROKER
        port = BROKER_PORT
    }
    client.connect()
    return client
}
