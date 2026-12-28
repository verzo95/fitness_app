package com.barbell.app

val SETS_RANGE = 1..10
val REPS_RANGE = 1..30
const val MAX_WEIGHT_KG = 500.0

/** Zero means the rest timer is off. */
val REST_SECONDS_RANGE = 0..600
const val REST_STEP_SECONDS = 30

data class ExerciseSettings(val weightKg: Double, val sets: Int, val reps: Int)

enum class SetResult {
    PENDING,
    DONE,
    FAILED;

    /** What a tap on the set button changes it to. */
    fun next(): SetResult = entries[(ordinal + 1) % entries.size]
}

fun List<SetResult>.tapped(setIndex: Int): List<SetResult> =
    mapIndexed { i, result -> if (i == setIndex) result.next() else result }

/** One exercise within a training, with the weight and reps as they were when the training started. */
data class ExerciseLog(
    val exercise: Exercise,
    val weightKg: Double,
    val reps: Int,
    val sets: List<SetResult>,
)

/** [finishedAt] is in epoch milliseconds, and null while the training is in progress. */
data class Workout(
    val training: Training,
    val exercises: List<ExerciseLog>,
    val finishedAt: Long? = null,
) {
    val pendingSets: Int get() = exercises.sumOf { log -> log.sets.count { it == SetResult.PENDING } }
}

data class AppState(
    val settings: Map<Exercise, ExerciseSettings> = defaultSettings(),
    val nextTraining: Training = Training.A,
    val active: Workout? = null,
    val history: List<Workout> = emptyList(),
    val restSeconds: Int = 180,
    /** When the current rest is over, in epoch milliseconds. Null if no rest was started. */
    val restEndsAt: Long? = null,
    val barKg: Double = 20.0,
    val plates: Set<Double> = PLATE_SIZES_KG.toSet(),
    val plyo: PlyoState = PlyoState(),
) {
    fun settingsFor(exercise: Exercise): ExerciseSettings = settings.getValue(exercise)

    fun withSettings(exercise: Exercise, value: ExerciseSettings): AppState =
        copy(settings = settings + (exercise to value))

    /** Starts the next training, or keeps the one already in progress. */
    fun startWorkout(): AppState {
        if (active != null) return this
        val logs = nextTraining.exercises.map {
            val s = settingsFor(it)
            ExerciseLog(it, s.weightKg, s.reps, List(s.sets) { SetResult.PENDING })
        }
        return copy(active = Workout(nextTraining, logs))
    }

    /** Changes the result of a set. Marking it as done starts the rest, unless it was the last set. */
    fun tapSet(exercise: Exercise, setIndex: Int, now: Long): AppState {
        val workout = active ?: return this
        val logs = workout.exercises.map { log ->
            if (log.exercise == exercise) log.copy(sets = log.sets.tapped(setIndex)) else log
        }
        val updated = workout.copy(exercises = logs)
        val result = logs.find { it.exercise == exercise }?.sets?.getOrNull(setIndex)
        return copy(
            active = updated,
            restEndsAt = restAfterTap(result, updated.pendingSets, restSeconds, now),
        )
    }

    /** When the rest is over after a tap that changed a set to [result], with [pendingSets] still to do. */
    fun restAfterTap(result: SetResult?, pendingSets: Int, restSeconds: Int, now: Long): Long? = when {
        pendingSets == 0 || result == SetResult.PENDING -> null
        result == SetResult.DONE -> if (restSeconds > 0) now + restSeconds * 1000L else null
        // The second tap corrects the first one, so the rest keeps running.
        else -> restEndsAt
    }

    fun stopRest(): AppState = copy(restEndsAt = null)

    /** Saves the training, sets the next weight of each exercise in it and moves on to the other training. */
    fun finishWorkout(now: Long): AppState {
        val workout = active ?: return this
        val newSettings = settings.mapValues { (exercise, current) ->
            val log = workout.exercises.find { it.exercise == exercise }
            // A weight changed in Settings during the training is the user's choice, so it stays.
            if (log == null || log.weightKg != current.weightKg) {
                current
            } else {
                current.copy(weightKg = nextWeight(log, history))
            }
        }
        return copy(
            settings = newSettings,
            nextTraining = workout.training.other(),
            active = null,
            history = history + workout.copy(finishedAt = now),
            restEndsAt = null,
        )
    }

    fun discardWorkout(): AppState = copy(active = null, restEndsAt = null)
}

/** Every exercise starts with an empty 20 kg bar. */
fun defaultSettings(): Map<Exercise, ExerciseSettings> = Exercise.entries.associateWith {
    ExerciseSettings(weightKg = 20.0, sets = if (it == Exercise.DEADLIFT) 1 else 5, reps = 5)
}

private val WEIGHT_PATTERN = Regex("""\d{1,3}([.,]\d{0,2})?""")

/** Reads a typed weight, with either a comma or a point. Returns null if it is not a usable weight. */
fun parseWeight(text: String): Double? =
    text.trim()
        .takeIf { WEIGHT_PATTERN.matches(it) }
        ?.replace(',', '.')
        ?.toDoubleOrNull()
        ?.takeIf { it <= MAX_WEIGHT_KG }

/** 60.0 becomes "60", 62.5 stays "62.5". */
fun formatWeight(kg: Double): String = kg.toString().removeSuffix(".0")
