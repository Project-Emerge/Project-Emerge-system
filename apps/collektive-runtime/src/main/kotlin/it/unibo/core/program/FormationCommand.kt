package it.unibo.core.program

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val json = Json { ignoreUnknownKeys = true }

/**
 * The program the dashboard asks for on /config/formation, with its parameters.
 *
 * @property program the name of the program, e.g. "flock" or "stop".
 * @property params the parameters set with the sliders, e.g. "waypointX".
 * @property leaderId the robot chosen in the dashboard, e.g. the source of "navGrad", or null if none.
 */
@Serializable
data class FormationCommand(
    val program: String,
    val params: Map<String, Double> = emptyMap(),
    val leaderId: String? = null,
)

/** The command in [payload], or null if [payload] is not a formation command. */
fun formationCommandOf(payload: String): FormationCommand? =
    runCatching { json.decodeFromString<FormationCommand>(payload) }.getOrNull()
