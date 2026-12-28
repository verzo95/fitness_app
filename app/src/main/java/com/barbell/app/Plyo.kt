package com.barbell.app

import kotlin.math.roundToInt

/** The two plyometric trainings. Unlike [Training], the user chooses what is in them. */
enum class PlyoDay {
    A,
    B;

    val label: String get() = "Plyo $name"

    fun other(): PlyoDay = if (this == A) B else A
}

/** How much to do. What [amount] counts depends on the exercise's [PlyoUnit]. */
data class PlyoDose(val sets: Int, val amount: Int)

/** One exercise within a plyometric training, with the amount as it was when the training started. */
data class PlyoLog(val exercise: PlyoExercise, val amount: Int, val sets: List<SetResult>)

/** [finishedAt] is in epoch milliseconds, and null while the training is in progress. */
data class PlyoWorkout(val day: PlyoDay, val exercises: List<PlyoLog>, val finishedAt: Long? = null) {
    val pendingSets: Int get() = exercises.sumOf { log -> log.sets.count { it == SetResult.PENDING } }
}

/** Everything about plyometrics. It is separate from the barbell trainings, except for the running rest. */
data class PlyoState(
    val plans: Map<PlyoDay, List<PlyoExercise>> = PlyoDay.entries.associateWith { emptyList() },
    /** Only the exercises the user changed. The others use their own defaults. */
    val doses: Map<PlyoExercise, PlyoDose> = emptyMap(),
    val next: PlyoDay = PlyoDay.A,
    val active: PlyoWorkout? = null,
    val history: List<PlyoWorkout> = emptyList(),
    val restSeconds: Int = 90,
) {
    /** The training to do next. Skips one without exercises, and is null if both have none. */
    val nextDay: PlyoDay? get() = listOf(next, next.other()).find { planFor(it).isNotEmpty() }

    fun planFor(day: PlyoDay): List<PlyoExercise> = plans.getValue(day)

    fun doseFor(exercise: PlyoExercise): PlyoDose =
        doses[exercise] ?: PlyoDose(exercise.defaultSets, exercise.defaultAmount)

    /** The estimated time for one exercise, with a rest after every set. */
    fun secondsFor(exercise: PlyoExercise): Int {
        val dose = doseFor(exercise)
        return dose.sets * (setSeconds(exercise, dose.amount) + SET_UP_SECONDS + restSeconds)
    }

    /** The estimated time for a whole training. There is no rest after the last set. */
    fun secondsFor(day: PlyoDay): Int {
        val plan = planFor(day)
        return if (plan.isEmpty()) 0 else plan.sumOf { secondsFor(it) } - restSeconds
    }

    fun withDose(exercise: PlyoExercise, dose: PlyoDose): PlyoState = copy(doses = doses + (exercise to dose))

    /** Adds the exercise at the end of the training, or takes it out. */
    fun toggle(day: PlyoDay, exercise: PlyoExercise): PlyoState {
        val plan = planFor(day)
        return copy(plans = plans + (day to if (exercise in plan) plan - exercise else plan + exercise))
    }

    /** Starts the next training, or keeps the one already in progress. */
    fun start(): PlyoState {
        val day = nextDay
        if (active != null || day == null) return this
        val logs = planFor(day).map {
            val dose = doseFor(it)
            PlyoLog(it, dose.amount, List(dose.sets) { SetResult.PENDING })
        }
        return copy(active = PlyoWorkout(day, logs))
    }
}

fun AppState.withPlyo(change: PlyoState.() -> PlyoState): AppState = copy(plyo = plyo.change())

/** Changes the result of a set, and starts the rest in the same way as [AppState.tapSet]. */
fun AppState.tapPlyoSet(exercise: PlyoExercise, setIndex: Int, now: Long): AppState {
    val workout = plyo.active ?: return this
    val logs = workout.exercises.map {
        if (it.exercise == exercise) it.copy(sets = it.sets.tapped(setIndex)) else it
    }
    val updated = workout.copy(exercises = logs)
    val result = logs.find { it.exercise == exercise }?.sets?.getOrNull(setIndex)
    return copy(
        plyo = plyo.copy(active = updated),
        restEndsAt = restAfterTap(result, updated.pendingSets, plyo.restSeconds, now),
    )
}

/** Saves the plyometric training and moves on to the other one. */
fun AppState.finishPlyo(now: Long): AppState {
    val workout = plyo.active ?: return this
    return copy(
        plyo = plyo.copy(
            next = workout.day.other(),
            active = null,
            history = plyo.history + workout.copy(finishedAt = now),
        ),
        restEndsAt = null,
    )
}

fun AppState.discardPlyo(): AppState = copy(plyo = plyo.copy(active = null), restEndsAt = null)

/** Getting into position and marking the set, for every set. */
private const val SET_UP_SECONDS = 10

/** The estimated time to do one set, without rest. */
fun setSeconds(exercise: PlyoExercise, amount: Int): Int {
    val legs = if (exercise.unit == PlyoUnit.PER_LEG) 2 else 1
    return (amount * legs * exercise.secondsEach).roundToInt()
}

/** For example "about 5.5 min". Rounded to half minutes, and to whole ones from 10 minutes. */
fun aboutText(seconds: Int): String {
    val halves = maxOf(1, (seconds + 15) / 30)
    val minutes = if (halves < 20) "${halves / 2}${if (halves % 2 == 1) ".5" else ""}" else "${(seconds + 30) / 60}"
    return "about $minutes min"
}

/** For example "3 × 8 per leg" or "3 × 20 m". */
fun doseText(exercise: PlyoExercise, sets: Int, amount: Int): String =
    "$sets × $amount${exercise.unit.suffix}"
