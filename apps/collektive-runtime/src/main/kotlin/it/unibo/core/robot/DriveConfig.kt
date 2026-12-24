package it.unibo.core.robot

private const val OFFSET_VARIABLE = "DRIVE_MARKER_YAW_OFFSET_DEG"
private const val INVERT_VARIABLE = "DRIVE_INVERT_WHEELS"
private const val DEFAULT_OFFSET_DEGREES = 90.0
private val TRUE_VALUES = setOf("true", "1", "yes")

/**
 * How a real robot is built. It is read from the same environment variables as the Scala runtime,
 * so it changes with a restart and not in the code.
 * @property markerYawOffset the angle, in radians, from the ArUco marker to the front of the robot
 * @property invertWheels true if the "left" command drives the right wheel
 */
data class DriveConfig(val markerYawOffset: Double, val invertWheels: Boolean) {
    /** Reads the configuration from the environment. */
    companion object {
        /** The configuration of this run, read only once. */
        val current: DriveConfig = of(System.getenv())

        /** The configuration written in [env]: a missing or wrong value gets the default one. */
        fun of(env: Map<String, String>): DriveConfig {
            val degrees = env[OFFSET_VARIABLE]?.trim()?.toDoubleOrNull()?.takeIf { it.isFinite() }
            return DriveConfig(
                markerYawOffset = Math.toRadians(degrees ?: DEFAULT_OFFSET_DEGREES),
                invertWheels = env[INVERT_VARIABLE]?.trim()?.lowercase() in TRUE_VALUES,
            )
        }
    }
}
