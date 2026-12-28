package com.barbell.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LibraryTest {
    @Test
    fun defaultAmountsFitTheirUnit() {
        Exercise.entries.forEach {
            assertTrue(it.name, it.defaultAmount in it.unit.range)
            assertEquals(it.name, 0, (it.defaultAmount - it.unit.range.first) % it.unit.step)
        }
    }

    @Test
    fun webVersionHasTheSameExercises() {
        val js = File("../web/site/exercises.js").readText()
        val web = Regex("""^  (\w+): \{\n    label: '(.*)', group: '(\w+)', level: '(\w+)', sets: (\d+), amount: (\d+), unit: '(\w+)', seconds: ([\d.]+)(, weighted: true)?,\n(?:    needs: '(.*)',\n)?    how: '(.*)',""", RegexOption.MULTILINE)
            .findAll(js.replace("\r\n", "\n")).map { it.groupValues.drop(1) }.toList()
        assertEquals(Exercise.entries.size, web.size)
        val android = Exercise.entries.map {
            listOf(
                it.name, it.label, it.group.name, it.level.name, "${it.defaultSets}", "${it.defaultAmount}",
                it.unit.name, "${it.secondsEach}".removeSuffix(".0"), if (it.weighted) ", weighted: true" else "", it.needs.orEmpty(), it.how,
            )
        }
        assertEquals(android, web)
    }

    @Test
    fun figuresStayInOnePieceAndAboveTheGround() {
        val moves = decodeMoves(File("../web/site/moves/moves.json").readText())
        assertEquals(Exercise.entries.toSet(), moves.keys)
        moves.forEach { (exercise, move) ->
            if (move.rise == 0.0) assertEquals(exercise.name, 0.0, move.travel % MARK_SPACING, 0.0)
            for (i in 0..200) {
                val where = "$exercise at $i"
                val figure = move.figureAt(move.roundTime * i / 200)
                listOf(figure.nearLeg, figure.farLeg).forEach { (hip, _, ankle, toe) ->
                    // The web tests also look at boxes and stairs.
                    if (move.rise == 0.0) {
                        listOf(ankle, toe).forEach { assertTrue(where, it.y - move.slope * it.x > SOLE - 0.2) }
                    }
                    assertTrue(where, Math.hypot(hip.x - ankle.x, hip.y - ankle.y) < 64.5)
                }
                listOf(figure.nearArm, figure.farArm).forEach { (shoulder, _, hand) ->
                    assertTrue(where, Math.hypot(shoulder.x - hand.x, shoulder.y - hand.y) < 42)
                }
                assertTrue(where, figure.head.y + HEAD_RADIUS <= move.height)
            }
            // The next round starts where this one ends.
            if (move.cut) return@forEach
            val end = move.figureAt(move.roundTime - 1e-6)
            val start = move.figureAt(0.0)
            (end.nearLeg + end.farLeg + end.nearArm + end.farArm)
                .zip(start.nearLeg + start.farLeg + start.nearArm + start.farArm)
                .forEach { (a, b) -> assertEquals(exercise.name, 0.0, Math.hypot(a.x - b.x, a.y - b.y), 0.01) }
        }
    }
}
