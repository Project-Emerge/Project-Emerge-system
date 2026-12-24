package it.unibo.core.program

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.shouldBe

class FormationCommandTest : StringSpec({
    "Reads the program and the parameters published by the dashboard" {
        val payload =
            """{"program":"flock","leaderId":null,"anchor":"leader",""" +
                """"params":{"waypointX":5,"waypointY":3},"custom":null}"""
        val command = formationCommandOf(payload)
        command?.program shouldBe "flock"
        command?.params?.getValue("waypointX") shouldBe (5.0 plusOrMinus 1e-9)
    }

    "Ignores a payload that is not a formation command" {
        formationCommandOf("not json") shouldBe null
    }
})
