package it.unibo.mqtt

/** The MQTT topics of the runtime, written only here. */
object Topics {
    /** The poses of all the robots. */
    const val POSE = "/pose/+"

    /** The neighbours of all the robots. */
    const val NEIGHBORS = "/neighbors/+"

    /** The program chosen in the dashboard. */
    const val FORMATION = "/config/formation"

    /** The motor commands of robot [id]. */
    fun motors(id: String): String = "/motors/$id"

    /** The output of the program on robot [id]. */
    fun aggregate(id: String): String = "/aggregate/$id"
}
