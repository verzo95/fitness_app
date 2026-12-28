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
        val web = Regex("""^  (\w+): \{\n    label: '(.*)', group: '(\w+)', level: '(\w+)', sets: (\d+), amount: (\d+), unit: '(\w+)',\n(?:    needs: '(.*)',\n)?    how: '(.*)',""", RegexOption.MULTILINE)
            .findAll(js.replace("\r\n", "\n")).map { it.groupValues.drop(1) }.toList()
        val android = PlyoExercise.entries.map {
            listOf(
                it.name, it.label, it.group.name, it.level.name, "${it.defaultSets}", "${it.defaultAmount}",
                it.unit.name, it.needs.orEmpty(), it.how,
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