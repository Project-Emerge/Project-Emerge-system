package it.unibo.core.navgrad

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.doubles.shouldBeGreaterThan
import io.kotest.matchers.doubles.shouldBeLessThan
import io.kotest.matchers.shouldBe
import it.unibo.core.aggregate.AggregateOrchestrator
import it.unibo.core.geometry.Vector
import it.unibo.core.geometry.Vector.Companion.ZERO
import it.unibo.core.world.RobotPose
import kotlin.math.abs

/** Runs navGrad on [poses] with every robot neighbour of every other, and returns the velocities after 5 rounds. */
private fun navGradVelocities(
    poses: Map<String, RobotPose>,
    source: String,
    movers: Set<String>,
    arrivalRadius: Double,
): Map<String, Vector> {
    val orchestrator = AggregateOrchestrator(
        neighborsOf = { id -> poses.keys - id },
        program = {
            navGrad(
                pose = poses.getValue(localId),
                isSource = localId == source,
                isMover = localId in movers,
                arrivalRadius = arrivalRadius,
            )
        },
    )
    return (1..5).map { orchestrator.tick(poses.keys) }.last()
}

class NavGradTest : StringSpec({

    "A push that does not hold the robot back is just added" {
        avoid(Vector(1.0, 0.0), Vector(0.0, 0.5)) shouldBe Vector(1.0, 0.5)
    }

    "A robot right in front turns the push that holds the mover back into a step to the left" {
        val velocity = avoid(Vector(1.0, 0.0), Vector(-0.9, 0.0))
        velocity.x shouldBe (0.1 plusOrMinus 1e-9)
        velocity.y shouldBe (0.9 plusOrMinus 1e-9)
    }

    "A robot in front and a bit to the right makes the mover step to the left, away from it" {
        avoid(Vector(1.0, 0.0), Vector(-0.8, 0.2)).y shouldBeGreaterThan 0.2
    }

    "A mover goes towards the source through the relays" {
        val poses = mapOf(
            "000000" to RobotPose(0.0, 0.0, 0.0), // source
            "000001" to RobotPose(1.0, 0.0, 0.0), // relay
            "000002" to RobotPose(0.0, 1.0, 0.0), // relay
            "000003" to RobotPose(1.0, 1.0, 0.0), // relay
            "000004" to RobotPose(3.0, 3.0, 0.0), // mover
        )
        val velocities = navGradVelocities(poses, source = "000000", movers = setOf("000004"), arrivalRadius = 0.5)
        velocities.getValue("000004").x shouldBeLessThan 0.0
        velocities.getValue("000004").y shouldBeLessThan 0.0
        velocities.getValue("000001") shouldBe ZERO
    }

    "A mover within the arrival radius stops, and the source never moves" {
        val poses = mapOf(
            "000000" to RobotPose(0.0, 0.0, 0.0), // source
            "000001" to RobotPose(0.0, 1.0, 0.0), // relay
            "000002" to RobotPose(0.8, 0.0, 0.0), // mover, 0.8 m from the source
        )
        val velocities = navGradVelocities(poses, source = "000000", movers = setOf("000002"), arrivalRadius = 1.0)
        velocities.getValue("000002") shouldBe ZERO
        velocities.getValue("000000") shouldBe ZERO
    }

    "A mover heads straight to the source even when the slopes towards all its neighbours cancel out" {
        // Recorded in the simulator on 2026-12-04: with the average of the slopes, 000011 got a gradient
        // of length ~0.005 and spun on the spot 1.5 m from the source.
        val poses = mapOf(
            "000000" to RobotPose(2.96, 2.82, 0.0), // relay
            "000002" to RobotPose(5.05, 2.92, 0.0), // source
            "000003" to RobotPose(6.97, 1.95, 0.0), // relay
            "00000A" to RobotPose(5.13, 5.05, 0.0), // relay
            "00000B" to RobotPose(6.86, 5.23, 0.0), // relay
            "00000E" to RobotPose(2.6, 3.74, 0.0), // relay
            "00000F" to RobotPose(2.75, 2.87, 0.0), // mover
            "000011" to RobotPose(5.55, 1.5, 0.0), // mover
            "000012" to RobotPose(5.99, 3.24, 0.0), // mover
        )
        val velocities = navGradVelocities(
            poses,
            source = "000002",
            movers = setOf("00000F", "000011", "000012"),
            arrivalRadius = 1.0,
        )
        val towardsSource = Vector(5.05 - 5.55, 2.92 - 1.5).normalized()
        velocities.getValue("000011").normalized() dot towardsSource shouldBeGreaterThan 0.999
    }

    "A mover with a relay right in its way goes around it instead of stopping behind it" {
        val poses = mapOf(
            "000000" to RobotPose(0.0, 0.0, 0.0), // source
            "000001" to RobotPose(1.0, 0.0, 0.0), // relay
            "000002" to RobotPose(1.2, 0.0, 0.0), // mover, 20 cm behind the relay
        )
        val velocity = navGradVelocities(poses, source = "000000", movers = setOf("000002"), arrivalRadius = 0.5)
            .getValue("000002")
        abs(velocity.y) shouldBeGreaterThan 0.5 // it steps to the side...
        velocity.x shouldBeLessThan 0.0 // ...and still not away from the source
    }
})
