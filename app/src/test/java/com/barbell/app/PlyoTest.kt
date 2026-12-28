package com.barbell.app

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PlyoTest {
    private val chosen = AppState().withPlyo {
        toggle(PlyoDay.A, PlyoExercise.POGO_JUMPS).toggle(PlyoDay.A, PlyoExercise.A_SKIP)
    }

    @Test
    fun defaultAmountsFitTheirUnit() {
        PlyoExercise.entries.forEach {
            assertTrue(it.name, it.defaultAmount in it.unit.range)
            assertEquals(it.name, 0, (it.defaultAmount - it.unit.range.first) % it.unit.step)
        }
    }

    @Test
    fun webVersionHasTheSameExercises() {
        val js = File("../web/site/plyo-exercises.js").readText()
        val web = Regex("""^  (\w+): \{\n    label: '(.*)', group: '(\w+)', level: '(\w+)', sets: (\d+), amount: (\d+), unit: '(\w+)', seconds: ([\d.]+),\n(?:    needs: '(.*)',\n)?    how: '(.*)',""", RegexOption.MULTILINE)
            .findAll(js.replace("\r\n", "\n")).map { it.groupValues.drop(1) }.toList()
        val android = PlyoExercise.entries.map {
            listOf(
                it.name, it.label, it.group.name, it.level.name, "${it.defaultSets}", "${it.defaultAmount}",
                it.unit.name, "${it.secondsEach}".removeSuffix(".0"), it.needs.orEmpty(), it.how,
            )
        }
        assertEquals(android, web)
    }

    @Test
    fun trainingsAlternateAndSkipAnEmptyOne() {
        assertNull(AppState().plyo.nextDay)
        assertEquals(AppState(), AppState().withPlyo { start() })
        val done = chosen.withPlyo { start() }.finishPlyo(now = 1)
        assertEquals(PlyoDay.B, done.plyo.next)
        assertEquals(PlyoDay.A, done.plyo.nextDay)
        assertEquals(PlyoDay.B, done.plyo.toggle(PlyoDay.B, PlyoExercise.BOX_JUMP).nextDay)
        // The barbell trainings stay as they were.
        assertEquals(AppState(), done.copy(plyo = PlyoState()))
    }

    @Test
    fun setsUseTheirOwnRest() {
        val state = chosen.withPlyo { start() }.tapPlyoSet(PlyoExercise.A_SKIP, 0, now = 0)
        assertEquals(90_000L, state.restEndsAt)
        assertEquals(SetResult.DONE, state.plyo.active!!.exercises[1].sets[0])
        assertEquals(5, state.plyo.active!!.pendingSets)
        assertEquals(chosen, state.discardPlyo())
    }

    @Test
    fun timeIsEstimatedFromSetsRepsAndRest() {
        assertEquals(10, setSeconds(PlyoExercise.POGO_JUMPS, 20))
        assertEquals(24, setSeconds(PlyoExercise.SKATER_JUMPS, 8)) // Per leg, so 16 jumps.
        // Pogo jumps 3 × (10 + 10 + 90) and A-skip 3 × (12 + 10 + 90), without the last rest.
        assertEquals(330, chosen.plyo.secondsFor(PlyoExercise.POGO_JUMPS))
        assertEquals(576, chosen.plyo.secondsFor(PlyoDay.A))
        assertEquals(0, chosen.plyo.secondsFor(PlyoDay.B))
        assertEquals(126, chosen.plyo.copy(restSeconds = 0).secondsFor(PlyoDay.A))
        assertEquals(
            listOf("0.5", "5.5", "9.5", "9.5", "10", "22").map { "about $it min" },
            listOf(5, 330, 576, 584, 585, 1290).map(::aboutText),
        )
    }

    @Test
    fun plyoSurvivesSavingAndLoading() {
        val state = chosen
            .withPlyo { withDose(PlyoExercise.A_SKIP, PlyoDose(4, 30)).start() }
            .finishPlyo(now = 1_800_000_000_000)
            .withPlyo { start() }
            .tapPlyoSet(PlyoExercise.A_SKIP, 3, now = 0)
        assertEquals(state, decodeState(encodeState(state)))
    }

    @Test
    fun filesFromBeforePlyometricsStillLoad() {
        val old = JSONObject(encodeState(AppState())).apply { remove("plyo") }
        assertEquals(AppState(), decodeState(old.toString()))
    }
}