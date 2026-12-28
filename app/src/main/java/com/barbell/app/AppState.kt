package com.barbell.app

import kotlin.math.roundToInt

val COUNT_RANGE = 1..Training.entries.size
val SETS_RANGE = 1..10
const val MAX_WEIGHT_KG = 500.0

/** Every exercise with weight starts with an empty bar. */
private const val START_WEIGHT_KG = 20.0

/** Zero means the rest timer is off. */
val REST_SECONDS_RANGE = 0..600
const val REST_STEP_SECONDS = 30

/** Getting into position and marking the set, for every set. */
private const val SET_UP_SECONDS = 10

/** How much to do. Only exercises with weight have a weight. What [amount] counts depends on the [AmountUnit]. */
data class ExerciseSettings(val weightKg: Double?, val sets: Int, val amount: Int)
enum class SetResult {
    PENDING,
    DONE,
    FAILED;

    /** What a tap on the set button changes it to. */
    fun next(): SetResult = entries[(ordinal + 1) % entries.size]
}

fun List<SetResult>.tapped(setIndex: Int): List<SetResult> =
    mapIndexed { i, result -> if (i == setIndex) result.next() else result }

/** One exercise within a training, with the weight and amount as they were when the training started. */
data class ExerciseLog(
    val exercise: Exercise,
    val weightKg: Double?,
    val amount: Int,
    val sets: List<SetResult>,
)

/** [finishedAt] is in epoch milliseconds, and null while the training is in progress. */
data class Workout(
    val training: Training,
    val exercises: List<ExerciseLog>,
    val finishedAt: Long? = null,
    /** The name it had. Older ones can be called Plyo A or B. */
    val label: String = training.label,
) {
    val pendingSets: Int get() = exercises.sumOf { log -> log.sets.count { it == SetResult.PENDING } }
}

data class AppState(
    val count: Int = 2,
    val next: Training = Training.A,
    /** Trainings above the count keep their exercises, for when the user wants them back. */
    val plans: Map<Training, List<Exercise>> = defaultPlans(),
    /** Only the exercises that changed. The others use their own defaults. */
    val settings: Map<Exercise, ExerciseSettings> = emptyMap(),
    val active: Workout? = null,
    val history: List<Workout> = emptyList(),
    /** The rest after a set with weights, and after all other sets. */
    val restSeconds: Int = 180,
    val lightRestSeconds: Int = 90,
    /** When the current rest is over, in epoch milliseconds. Null if no rest was started. */
    val restEndsAt: Long? = null,
    val barKg: Double = 20.0,
    val plates: Set<Double> = PLATE_SIZES_KG.toSet(),
) {
    val trainingsInUse: List<Training> get() = Training.entries.take(count)

    /** The training to do next. Skips the ones without exercises, and is null if all are empty. */
    val nextTraining: Training?
        get() {
            val first = maxOf(0, trainingsInUse.indexOf(next))
            return (trainingsInUse.drop(first) + trainingsInUse.take(first)).find { planFor(it).isNotEmpty() }
        }

    fun planFor(training: Training): List<Exercise> = plans.getValue(training)

    private fun withPlan(training: Training, plan: List<Exercise>) = copy(plans = plans + (training to plan))

    /** Adds the exercise at the end of the training, or takes it out. */
    fun toggle(training: Training, exercise: Exercise): AppState {
        val plan = planFor(training)
        return withPlan(training, if (exercise in plan) plan - exercise else plan + exercise)
    }

    /** Swaps the exercise with the one before it. */
    fun moveUp(training: Training, exercise: Exercise): AppState {
        val plan = planFor(training).toMutableList()
        val index = plan.indexOf(exercise)
        if (index < 1) return this
        plan[index] = plan[index - 1]
        plan[index - 1] = exercise
        return withPlan(training, plan)
    }

    fun settingsFor(exercise: Exercise): ExerciseSettings = settings[exercise] ?: ExerciseSettings(
        weightKg = if (exercise.weighted) START_WEIGHT_KG else null,
        sets = exercise.defaultSets,
        amount = exercise.defaultAmount,
    )

    fun withSettings(exercise: Exercise, value: ExerciseSettings): AppState =
        copy(settings = settings + (exercise to value))

    /** Exercises with weight have their own, longer rest. */
    private fun restAfter(exercise: Exercise): Int = if (exercise.weighted) restSeconds else lightRestSeconds

    /** The estimated time for one exercise, with a rest after every set. */
    fun secondsFor(exercise: Exercise): Int {
        val (_, sets, amount) = settingsFor(exercise)
        return sets * (setSeconds(exercise, amount) + SET_UP_SECONDS + restAfter(exercise))
    }

    /** The estimated time for a whole training. There is no rest after the last set. */
    fun secondsFor(training: Training): Int {
        val plan = planFor(training)
        return if (plan.isEmpty()) 0 else plan.sumOf { secondsFor(it) } - restAfter(plan.last())
    }

    /** Starts the next training, or keeps the one already in progress. */
    fun startWorkout(): AppState {
        val training = nextTraining
        if (active != null || training == null) return this
        val logs = planFor(training).map {
            val s = settingsFor(it)
            ExerciseLog(it, s.weightKg, s.amount, List(s.sets) { SetResult.PENDING })
        }
        return copy(active = Workout(training, logs))
    }

    /** Changes the result of a set. Marking it as done starts the rest, unless it was the last set. */
    fun tapSet(exercise: Exercise, setIndex: Int, now: Long): AppState {
        val workout = active ?: return this
        val logs = workout.exercises.map { log ->
            if (log.exercise == exercise) log.copy(sets = log.sets.tapped(setIndex)) else log
        }
        val updated = workout.copy(exercises = logs)
        val result = logs.find { it.exercise == exercise }?.sets?.getOrNull(setIndex)
        val rest = restAfter(exercise)
        return copy(
            active = updated,
            restEndsAt = when {
                updated.pendingSets == 0 || result == SetResult.PENDING -> null
                result == SetResult.DONE -> if (rest > 0) now + rest * 1000L else null
                // The second tap corrects the first one, so the rest keeps running.
                else -> restEndsAt
            },
        )
    }

    fun stopRest(): AppState = copy(restEndsAt = null)

    /** Saves the training, sets the next weight of the exercises with weight and moves on to the next training. */
    fun finishWorkout(now: Long): AppState {
        val workout = active ?: return this
        val newSettings = settings.toMutableMap()
        workout.exercises.forEach { log ->
            val current = settingsFor(log.exercise)
            // A weight changed by hand during the training is the user's choice, so it stays.
            if (log.weightKg != null && log.weightKg == current.weightKg) {
                newSettings[log.exercise] = current.copy(weightKg = nextWeight(log, history))
            }
        }
        return copy(
            settings = newSettings,
            next = trainingsInUse[(trainingsInUse.indexOf(workout.training) + 1) % count],
            active = null,
            history = history + workout.copy(finishedAt = now),
            restEndsAt = null,
        )
    }

    fun discardWorkout(): AppState = copy(active = null, restEndsAt = null)
}

fun defaultPlans(): Map<Training, List<Exercise>> = mapOf(
    Training.A to listOf(Exercise.SQUAT, Exercise.BENCH_PRESS, Exercise.ROW),
    Training.B to listOf(Exercise.SQUAT, Exercise.DEADLIFT, Exercise.SHOULDER_PRESS),
    Training.C to emptyList(),
    Training.D to emptyList(),
)

/** The estimated time to do one set, without rest. */
fun setSeconds(exercise: Exercise, amount: Int): Int =
    (amount * (if (exercise.unit.sides) 2 else 1) * exercise.secondsEach).roundToInt()

/** For example "about 5.5 min". Rounded to half minutes, and to whole ones from 10 minutes. */
fun aboutText(seconds: Int): String {
    val halves = maxOf(1, (seconds + 15) / 30)
    val minutes = if (halves < 20) "${halves / 2}${if (halves % 2 == 1) ".5" else ""}" else "${(seconds + 30) / 60}"
    return "about $minutes min"
}

/** For example "3 × 8 per leg" or "3 × 20 m". */
fun doseText(exercise: Exercise, sets: Int, amount: Int): String = "$sets × $amount${exercise.unit.suffix}"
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
