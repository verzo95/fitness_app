package com.barbell.app

import org.junit.Assert.assertEquals
import org.junit.Test

class ProgressionTest {
    private val start = Exercise.entries.filter { it.weighted }.fold(AppState()) { state, exercise ->
        state.withSettings(exercise, ExerciseSettings(60.0, 3, 5))
    }

    private fun AppState.weight(exercise: Exercise) = settingsFor(exercise).weightKg!!

    /** Does the next training. Exercises in [failed] miss their last set, all others succeed. */
    private fun AppState.train(vararg failed: Exercise): AppState {
        var state = startWorkout()
        state.active!!.exercises.forEach { log ->
            log.sets.indices.forEach { i ->
                state = state.tapSet(log.exercise, i, now = 0)
                if (log.exercise in failed && i == log.sets.lastIndex) state = state.tapSet(log.exercise, i, now = 0)
            }
        }
        return state.finishWorkout(now = 0)
    }

    /** The squat weight after each training. Squats are in every training. */
    private fun squatWeights(state: AppState, vararg success: Boolean): List<Double> {
        var current = state
        return success.map {
            current = if (it) current.train() else current.train(Exercise.SQUAT)
            current.weight(Exercise.SQUAT)
        }
    }

    @Test
    fun onlySuccessfulExercisesInTheTrainingGoUp() {
        val state = start.train(Exercise.BENCH_PRESS)
        assertEquals(62.5, state.weight(Exercise.SQUAT), 0.0)
        assertEquals(60.0, state.weight(Exercise.BENCH_PRESS), 0.0)
        assertEquals(62.5, state.weight(Exercise.ROW), 0.0)
        assertEquals(60.0, state.weight(Exercise.DEADLIFT), 0.0)
        assertEquals(60.0, state.weight(Exercise.SHOULDER_PRESS), 0.0)
    }

    @Test
    fun setsAndRepsDoNotChange() {
        assertEquals(ExerciseSettings(62.5, 3, 5), start.train().settingsFor(Exercise.SQUAT))
    }

    @Test
    fun thirdFailureInARowGoesDownAndTheCountRestarts() {
        assertEquals(
            listOf(60.0, 60.0, 57.5, 57.5, 57.5, 55.0),
            squatWeights(start, false, false, false, false, false, false),
        )
    }

    @Test
    fun successRestartsTheCount() {
        assertEquals(
            listOf(60.0, 60.0, 62.5, 62.5, 62.5, 60.0),
            squatWeights(start, false, false, true, false, false, false),
        )
    }

    @Test
    fun returningToAWeightAfterGoingDownStartsANewCount() {
        assertEquals(
            listOf(60.0, 60.0, 57.5, 60.0, 60.0, 60.0, 57.5),
            squatWeights(start, false, false, false, true, false, false, false),
        )
    }

    @Test
    fun failuresAreCountedPerExerciseAcrossAlternatingTrainings() {
        // Bench press is only in Training A, so its three attempts are trainings 1, 3 and 5.
        var state = start
        val weights = List(5) {
            state = state.train(Exercise.BENCH_PRESS)
            state.weight(Exercise.BENCH_PRESS)
        }
        assertEquals(listOf(60.0, 60.0, 60.0, 60.0, 57.5), weights)
    }

    @Test
    fun failureCountRunsFromOneToThree() {
        var state = start
        val counts = List(4) {
            state = state.train(Exercise.SQUAT)
            failureCount(state.history.last().exercises[0], state.history.dropLast(1))
        }
        assertEquals(listOf(1, 2, 3, 1), counts)
    }

    @Test
    fun blankSetsCountAsFailed() {
        var state = start
        repeat(2) { state = state.startWorkout().finishWorkout(now = 0) }
        assertEquals(60.0, state.weight(Exercise.SQUAT), 0.0)
        state = state.startWorkout().finishWorkout(now = 0)
        assertEquals(57.5, state.weight(Exercise.SQUAT), 0.0)
    }

    @Test
    fun changingTheWeightByHandRestartsTheCount() {
        val twoFailures = start.train(Exercise.SQUAT).train(Exercise.SQUAT)
        val changed = twoFailures.withSettings(Exercise.SQUAT, ExerciseSettings(50.0, 3, 5))
        assertEquals(listOf(50.0, 50.0, 47.5), squatWeights(changed, false, false, false))
    }

    @Test
    fun puttingTheOldWeightBackAfterADecreaseStartsANewCount() {
        val decreased = start.train(Exercise.SQUAT).train(Exercise.SQUAT).train(Exercise.SQUAT)
        val restored = decreased.withSettings(Exercise.SQUAT, ExerciseSettings(60.0, 3, 5))
        assertEquals(listOf(60.0, 60.0, 57.5), squatWeights(restored, false, false, false))
    }

    @Test
    fun aWeightChangedDuringTheTrainingIsKept() {
        val state = start.startWorkout()
            .withSettings(Exercise.SQUAT, ExerciseSettings(80.0, 3, 5))
            .train()
        assertEquals(80.0, state.weight(Exercise.SQUAT), 0.0)
        assertEquals(62.5, state.weight(Exercise.ROW), 0.0)
    }

    @Test
    fun discardedTrainingsDoNotCount() {
        var state = start.train(Exercise.SQUAT).train(Exercise.SQUAT)
        state = state.startWorkout().discardWorkout()
        assertEquals(60.0, state.weight(Exercise.SQUAT), 0.0)
        assertEquals(57.5, state.train(Exercise.SQUAT).weight(Exercise.SQUAT), 0.0)
    }

    @Test
    fun theCountSurvivesRestartingTheApp() {
        val reloaded = decodeState(encodeState(start.train(Exercise.SQUAT).train(Exercise.SQUAT)))
        assertEquals(57.5, reloaded.train(Exercise.SQUAT).weight(Exercise.SQUAT), 0.0)
    }

    @Test
    fun weightsStayWithinLimitsAndExact() {
        fun squatAt(kg: Double) = start.withSettings(Exercise.SQUAT, ExerciseSettings(kg, 3, 5))
        assertEquals(listOf(500.0), squatWeights(squatAt(500.0), true))
        assertEquals(listOf(1.0, 1.0, 0.0), squatWeights(squatAt(1.0), false, false, false))
        assertEquals(listOf(62.6, 65.1, 67.6), squatWeights(squatAt(60.1), true, true, true))
    }
}
