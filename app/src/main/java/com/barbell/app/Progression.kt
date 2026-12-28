package com.barbell.app

import kotlin.math.roundToLong

const val WEIGHT_STEP_KG = 2.5
const val FAILURES_BEFORE_DECREASE = 3

/** An exercise only succeeds if every set was marked as done. Blank sets count as not done. */
val ExerciseLog.succeeded: Boolean get() = sets.all { it == SetResult.DONE }

/**
 * The weight for the next time of an exercise with weight, given [log] of the training just finished and the trainings before it.
 *
 * Success adds 2.5 kg. Otherwise the weight stays, until every third failure in a row at the same
 * weight, which takes 2.5 kg off.
 */
fun nextWeight(log: ExerciseLog, earlier: List<Workout>): Double {
    val change = when {
        log.succeeded -> WEIGHT_STEP_KG
        failureCount(log, earlier) == FAILURES_BEFORE_DECREASE -> -WEIGHT_STEP_KG
        else -> 0.0
    }
    // Rounded to two decimals, so adding steps to a weight like 60.1 stays exact.
    val next = ((log.weightKg!! + change) * 100).roundToLong() / 100.0
    return next.coerceIn(0.0, MAX_WEIGHT_KG)
}

/** Which failure in the current round of three the failed [log] is: 1, 2 or 3. */
fun failureCount(log: ExerciseLog, earlier: List<Workout>): Int =
    (failuresInARow(log, earlier) - 1) % FAILURES_BEFORE_DECREASE + 1

/** Counts the failed [log] itself, plus the failures directly before it at the same weight. */
private fun failuresInARow(log: ExerciseLog, earlier: List<Workout>): Int =
    1 + earlier.asReversed()
        .mapNotNull { workout -> workout.exercises.find { it.exercise == log.exercise } }
        .takeWhile { !it.succeeded && it.weightKg == log.weightKg }
        .size
