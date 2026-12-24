package it.unibo.core.robot

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.shouldBe
import kotlin.math.PI

class DriveConfigTest : StringSpec({
    "without variables the robot is the standard one" {
        val config = DriveConfig.of(emptyMap())
        config.markerYawOffset shouldBe (PI / 2 plusOrMinus 1e-9)
        config.invertWheels shouldBe false
    }

    "the variables of the Scala runtime are read" {
        val config = DriveConfig.of(
            mapOf("DRIVE_MARKER_YAW_OFFSET_DEG" to "-90", "DRIVE_INVERT_WHEELS" to "true"),
        )
        config.markerYawOffset shouldBe (-PI / 2 plusOrMinus 1e-9)
        config.invertWheels shouldBe true
    }

    "an angle that is not a number gets the default one" {
        DriveConfig.of(mapOf("DRIVE_MARKER_YAW_OFFSET_DEG" to "ninety")).markerYawOffset shouldBe
            (PI / 2 plusOrMinus 1e-9)
        DriveConfig.of(mapOf("DRIVE_MARKER_YAW_OFFSET_DEG" to "NaN")).markerYawOffset shouldBe
            (PI / 2 plusOrMinus 1e-9)
    }
})
