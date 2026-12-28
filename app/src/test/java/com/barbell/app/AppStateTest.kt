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
        assertEquals(defaultPlans()[Training.A], workout.exercises.map { it.exercise })
        assertEquals(
            ExerciseLog(Exercise.BENCH_PRESS, 62.5, 8, List(3) { SetResult.PENDING }),
            workout.exercises[1],
        )
    }

    private val mixed = AppState(count = 3, next = Training.C)
        .toggle(Training.C, Exercise.POGO_JUMPS)
        .toggle(Training.C, Exercise.PLANK)
        .toggle(Training.C, Exercise.SQUAT)

    @Test
    fun aTrainingCanHoldAnyMixInTheChosenOrder() {
        assertEquals(listOf(Exercise.POGO_JUMPS, Exercise.PLANK, Exercise.SQUAT), mixed.planFor(Training.C))
        assertEquals(
            listOf(Exercise.POGO_JUMPS, Exercise.SQUAT, Exercise.PLANK),
            mixed.moveUp(Training.C, Exercise.SQUAT).planFor(Training.C),
        )
        assertEquals(mixed, mixed.moveUp(Training.C, Exercise.POGO_JUMPS))
        assertEquals(
            ExerciseLog(Exercise.PLANK, null, 30, List(3) { SetResult.PENDING }),
            mixed.startWorkout().active!!.exercises[1],
        )
    }

    @Test
    fun onlyExercisesWithWeightChangeAfterATraining() {
        var state = mixed.withSettings(Exercise.PLANK, ExerciseSettings(null, 1, 45)).startWorkout()
        state.active!!.exercises.forEach { log ->
            log.sets.indices.forEach { state = state.tapSet(log.exercise, it, now = 0) }
        }
        state = state.finishWorkout(now = 1)
        assertEquals(ExerciseSettings(22.5, 5, 5), state.settingsFor(Exercise.SQUAT))
        assertEquals(setOf(Exercise.PLANK, Exercise.SQUAT), state.settings.keys)
        assertEquals(ExerciseSettings(null, 1, 45), state.settingsFor(Exercise.PLANK))
    }

    @Test
    fun oneToFourTrainingsTakeTurnsAndEmptyOnesAreSkipped() {
        fun turns(start: AppState, times: Int): String {
            var state = start
            repeat(times) { state = state.startWorkout().finishWorkout(now = it.toLong()) }
            return state.history.joinToString("") { it.training.name }
        }
        assertEquals("AAA", turns(AppState(count = 1), 3))
        assertEquals("CABC", turns(mixed, 4))
        assertEquals("CABCA", turns(mixed.copy(count = 4), 5))
        assertEquals("CDABC", turns(mixed.copy(count = 4).toggle(Training.D, Exercise.PLANK), 5))
        // Fewer trainings hides the last ones, but keeps what is in them.
        assertEquals(Training.A, mixed.copy(count = 2).nextTraining)
        assertEquals(3, mixed.copy(count = 2).planFor(Training.C).size)
        assertEquals(Training.A, mixed.startWorkout().copy(count = 2).finishWorkout(now = 1).next)
        val empty = AppState(plans = Training.entries.associateWith { emptyList() })
        assertNull(empty.nextTraining)
        assertEquals(empty, empty.startWorkout())
    }

    @Test
    fun setsWithoutWeightHaveTheirOwnRest() {
        assertEquals(90_000L, mixed.startWorkout().tapSet(Exercise.PLANK, 0, now = 0).restEndsAt)
        assertEquals(180_000L, mixed.startWorkout().tapSet(Exercise.SQUAT, 0, now = 0).restEndsAt)
    }

    @Test
    fun timeIsEstimatedFromSetsRepsAndRest() {
        assertEquals(10, setSeconds(Exercise.POGO_JUMPS, 20))
        assertEquals(24, setSeconds(Exercise.SKATER_JUMPS, 8)) // Per leg, so 16 jumps.
        assertEquals(40, setSeconds(Exercise.SIDE_PLANK, 20))
        // Pogo jumps 3 × (10 + 10 + 90), plank 3 × (30 + 10 + 90) and squat 5 × (20 + 10 + 180), without the last rest.
        assertEquals(330, mixed.secondsFor(Exercise.POGO_JUMPS))
        assertEquals(330 + 390 + 1050 - 180, mixed.secondsFor(Training.C))
        assertEquals(0, mixed.secondsFor(Training.D))
        assertEquals(
            listOf("0.5", "5.5", "9.5", "9.5", "10", "22").map { "about $it min" },
            listOf(5, 330, 576, 584, 585, 1290).map(::aboutText),
        )
    }

    @Test
    fun mixedTrainingsSurviveSavingAndLoading() {
        val state = mixed.withSettings(Exercise.PLANK, ExerciseSettings(null, 4, 60))
            .startWorkout().tapSet(Exercise.PLANK, 3, now = 0).finishWorkout(now = 1_800_000_000_000)
            .copy(next = Training.C).startWorkout()
        assertEquals(state, decodeState(encodeState(state)))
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
        assertEquals(Training.B, first.next)
        assertEquals(1000L, first.history.single().finishedAt)

        val second = first.startWorkout().finishWorkout(now = 2000)
        assertEquals(Training.A, second.next)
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

    /** What the app saved before trainings could hold any exercise. */
    private fun version1(): JSONObject = JSONObject(
        """
        {"version": 1, "nextTraining": "B",
         "settings": {
           "SQUAT": {"weightKg": 72.5, "sets": 5, "reps": 5}, "BENCH_PRESS": {"weightKg": 50, "sets": 5, "reps": 5},
           "ROW": {"weightKg": 40, "sets": 5, "reps": 5}, "DEADLIFT": {"weightKg": 90, "sets": 1, "reps": 5},
           "SHOULDER_PRESS": {"weightKg": 30, "sets": 5, "reps": 5}},
         "active": null,
         "history": [
           {"training": "A", "finishedAt": 1000, "exercises": [{"exercise": "SQUAT", "weightKg": 70, "reps": 5, "sets": ["DONE", "DONE"]}]},
           {"training": "A", "finishedAt": 3000, "exercises": [{"exercise": "SQUAT", "weightKg": 72.5, "reps": 5, "sets": ["DONE", "FAILED"]}]}],
         "restSeconds": 150, "restEndsAt": null, "barKg": 15, "plates": [20, 10],
         "plyo": {
           "plans": {"A": ["POGO_JUMPS", "A_SKIP"], "B": ["BOX_JUMP"]},
           "doses": {"A_SKIP": {"sets": 4, "amount": 25}}, "next": "B", "active": null,
           "history": [{"day": "A", "finishedAt": 2000, "exercises": [{"exercise": "A_SKIP", "amount": 25, "sets": ["DONE", "PENDING"]}]}],
           "restSeconds": 60}}
        """,
    )

    @Test
    fun olderFilesKeepEverythingWithPlyoAsTrainingCAndD() {
        val state = decodeState(version1().toString())
        assertEquals(4, state.count)
        assertEquals(Training.B, state.next)
        assertEquals(defaultPlans()[Training.A], state.planFor(Training.A))
        assertEquals(listOf(Exercise.POGO_JUMPS, Exercise.A_SKIP), state.planFor(Training.C))
        assertEquals(listOf(Exercise.BOX_JUMP), state.planFor(Training.D))
        assertEquals(ExerciseSettings(72.5, 5, 5), state.settingsFor(Exercise.SQUAT))
        assertEquals(ExerciseSettings(null, 4, 25), state.settingsFor(Exercise.A_SKIP))
        assertEquals(listOf(150, 60), listOf(state.restSeconds, state.lightRestSeconds))
        assertEquals(15.0, state.barKg, 0.0)
        assertEquals(setOf(20.0, 10.0), state.plates)
        assertEquals(listOf("Training A", "Plyo A", "Training A"), state.history.map { it.label })
        assertEquals(
            ExerciseLog(Exercise.A_SKIP, null, 25, listOf(SetResult.DONE, SetResult.PENDING)),
            state.history[1].exercises.single(),
        )
        assertEquals(state, decodeState(encodeState(state)))
    }

    @Test
    fun theOldestFilesStillLoad() {
        val oldest = version1().apply {
            listOf("restSeconds", "restEndsAt", "barKg", "plates", "plyo").forEach { remove(it) }
        }
        val state = decodeState(oldest.toString())
        assertEquals(listOf(2, 180, 90), listOf(state.count, state.restSeconds, state.lightRestSeconds))
        assertEquals(PLATE_SIZES_KG.toSet(), state.plates)
        assertEquals(2, state.history.size)
    }

    @Test
    fun olderTrainingsInProgressAreKept() {
        val lifting = JSONObject(
            """{"training": "B", "finishedAt": null, "exercises": [{"exercise": "DEADLIFT", "weightKg": 90, "reps": 5, "sets": ["PENDING"]}]}""",
        )
        val jumping = JSONObject(
            """{"day": "B", "finishedAt": null, "exercises": [{"exercise": "BOX_JUMP", "amount": 5, "sets": ["DONE", "PENDING"]}]}""",
        )
        val plyoOnly = version1().apply { getJSONObject("plyo").put("active", jumping) }
        val active = decodeState(plyoOnly.toString()).active!!
        assertEquals("Plyo B" to Training.D, active.label to active.training)

        // Only one can be in progress now, so the plyo one is saved with the sets that were done.
        val both = decodeState(plyoOnly.put("active", lifting).toString(), now = 5000)
        assertEquals("Training B", both.active!!.label)
        assertEquals("Plyo B" to 5000L, both.history.last().label to both.history.last().finishedAt)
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
        Exercise.entries.filter { it.weighted }.forEach { state = state.withSettings(it, ExerciseSettings(60.0, 1, 5)) }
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
