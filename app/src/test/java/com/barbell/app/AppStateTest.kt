package com.barbell.app

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppStateTest {
    @Test
    fun startingUsesTheSettingsOfTheNextTraining() {
        val state = AppState()
            .withSettings(Exercise.BENCH_PRESS, ExerciseSettings(62.5, 3, 8))
            .startWorkout()

        val workout = state.active!!
        assertEquals(Training.A.exercises, workout.exercises.map { it.exercise })
        assertEquals(
            ExerciseLog(Exercise.BENCH_PRESS, 62.5, 8, List(3) { SetResult.PENDING }),
            workout.exercises[1],
        )
    }

    @Test
    fun startingAgainKeepsTheTrainingInProgress() {
        val state = AppState().startWorkout().tapSet(Exercise.SQUAT, 0, now = 0)
        assertEquals(state, state.startWorkout())
    }

    @Test
    fun tappingCyclesOnlyThatSet() {
        var state = AppState().startWorkout()
        val seen = List(3) {
            state = state.tapSet(Exercise.SQUAT, 1, now = 0)
            state.active!!.exercises[0].sets[1]
        }
        assertEquals(listOf(SetResult.DONE, SetResult.FAILED, SetResult.PENDING), seen)
        assertEquals(AppState().startWorkout(), state)

        state = state.tapSet(Exercise.SQUAT, 1, now = 0)
        assertEquals(state.active!!.exercises.sumOf { it.sets.size } - 1, state.active!!.pendingSets)
    }

    @Test
    fun finishingSavesTheTrainingAndAlternates() {
        val first = AppState().startWorkout().finishWorkout(now = 1000)
        assertNull(first.active)
        assertEquals(Training.B, first.nextTraining)
        assertEquals(1000L, first.history.single().finishedAt)

        val second = first.startWorkout().finishWorkout(now = 2000)
        assertEquals(Training.A, second.nextTraining)
        assertEquals(listOf(Training.A, Training.B), second.history.map { it.training })
    }

    @Test
    fun discardingKeepsTheSameTrainingNext() {
        assertEquals(AppState(), AppState().startWorkout().discardWorkout())
    }

    @Test
    fun stateSurvivesSavingAndLoading() {
        val state = AppState()
            .withSettings(Exercise.ROW, ExerciseSettings(47.5, 4, 6))
            .startWorkout()
            .tapSet(Exercise.ROW, 0, now = 0)
            .finishWorkout(now = 1_800_000_000_000)
            .startWorkout()
            .tapSet(Exercise.DEADLIFT, 0, now = 0)
            .tapSet(Exercise.DEADLIFT, 0, now = 0)

        assertEquals(state, decodeState(encodeState(state)))
        assertEquals(AppState(), decodeState(encodeState(AppState())))
    }

    @Test
    fun timerAndPlateSettingsSurviveSavingAndLoading() {
        val state = AppState(restSeconds = 90, barKg = 15.0, plates = setOf(20.0, 1.25))
            .startWorkout()
            .tapSet(Exercise.SQUAT, 0, now = 1_800_000_000_000)
        assertEquals(1_800_000_090_000, state.restEndsAt)
        assertEquals(state, decodeState(encodeState(state)))
        assertEquals(emptySet<Double>(), decodeState(encodeState(AppState(plates = emptySet()))).plates)
    }

    @Test
    fun filesFromBeforeTheTimerAndPlatesStillLoad() {
        val state = AppState()
            .withSettings(Exercise.SQUAT, ExerciseSettings(72.5, 5, 5))
            .startWorkout().finishWorkout(now = 1000)
        val old = JSONObject(encodeState(state)).apply {
            listOf("restSeconds", "restEndsAt", "barKg", "plates").forEach { remove(it) }
        }
        assertEquals(state, decodeState(old.toString()))
    }

    @Test
    fun restStartsAfterADoneSetAndSurvivesACorrection() {
        val done = AppState().startWorkout().tapSet(Exercise.SQUAT, 0, now = 1000)
        assertEquals(181_000L, done.restEndsAt)

        val failed = done.tapSet(Exercise.SQUAT, 0, now = 2000)
        assertEquals(181_000L, failed.restEndsAt)
        assertNull(failed.tapSet(Exercise.SQUAT, 0, now = 3000).restEndsAt)

        assertEquals(190_000L, failed.tapSet(Exercise.SQUAT, 1, now = 10_000).restEndsAt)
    }

    @Test
    fun restStopsWithTheTrainingOrWhenSkipped() {
        val resting = AppState().startWorkout().tapSet(Exercise.SQUAT, 0, now = 0)
        assertNull(resting.stopRest().restEndsAt)
        assertNull(resting.finishWorkout(now = 0).restEndsAt)
        assertNull(resting.discardWorkout().restEndsAt)
        assertNull(AppState(restSeconds = 0).startWorkout().tapSet(Exercise.SQUAT, 0, now = 0).restEndsAt)
    }

    @Test
    fun noRestAfterTheLastSet() {
        var state = AppState()
        Exercise.entries.forEach { state = state.withSettings(it, ExerciseSettings(60.0, 1, 5)) }
        state = state.startWorkout()
            .tapSet(Exercise.SQUAT, 0, now = 0)
            .tapSet(Exercise.BENCH_PRESS, 0, now = 0)
        assertEquals(180_000L, state.restEndsAt)
        assertNull(state.tapSet(Exercise.ROW, 0, now = 0).restEndsAt)
    }

    @Test
    fun weightsAcceptCommaAndPoint() {
        assertEquals(62.5, parseWeight("62,5"))
        assertEquals(62.5, parseWeight("62.5"))
        assertEquals(60.0, parseWeight("60"))
        assertEquals(500.0, parseWeight("500"))
        listOf("", "abc", "-5", "501", "1e2", "60,5,5").forEach { assertNull(it, parseWeight(it)) }
        assertEquals("60", formatWeight(60.0))
        assertEquals("62.5", formatWeight(62.5))
    }
}
