package com.barbell.app

import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.FileNotFoundException

/** Keeps the whole app state in one JSON file in the app's private storage. */
class StateStore(private val file: File) {
    private val atomicFile = AtomicFile(file)

    fun load(): AppState {
        val text = try {
            atomicFile.readFully().decodeToString()
        } catch (_: FileNotFoundException) {
            return AppState()
        }
        return try {
            decodeState(text).also { if (JSONObject(text).getInt("version") == 1) keepVersion1() }
        } catch (_: JSONException) {
            startFreshKeepingCopy()
        } catch (_: IllegalArgumentException) {
            startFreshKeepingCopy()
        }
    }

    fun save(state: AppState) {
        val out = atomicFile.startWrite()
        try {
            out.write(encodeState(state).encodeToByteArray())
            atomicFile.finishWrite(out)
        } catch (e: Exception) {
            atomicFile.failWrite(out)
            throw e
        }
    }

    /** The file from before trainings could hold any exercise stays as a copy. */
    private fun keepVersion1() {
        val copy = File(file.path + ".version-1")
        if (!copy.exists()) file.copyTo(copy)
    }

    /** An unreadable file is set aside, so the training data in it can still be recovered. */
    private fun startFreshKeepingCopy(): AppState {
        file.copyTo(File(file.path + ".unreadable-" + System.currentTimeMillis()))
        return AppState()
    }
}

fun encodeState(state: AppState): String = JSONObject()
    .put("version", 2)
    .put("count", state.count)
    .put("next", state.next.name)
    .put(
        "plans",
        JSONObject().apply {
            state.plans.forEach { (training, plan) -> put(training.name, JSONArray(plan.map { it.name })) }
        },
    )
    .put(
        "settings",
        JSONObject().apply {
            state.settings.forEach { (exercise, s) ->
                put(
                    exercise.name,
                    JSONObject()
                        .put("weightKg", s.weightKg ?: JSONObject.NULL)
                        .put("sets", s.sets)
                        .put("amount", s.amount),
                )
            }
        },
    )
    .put("active", state.active?.let(::encodeWorkout) ?: JSONObject.NULL)
    .put("history", JSONArray(state.history.map(::encodeWorkout)))
    .put("restSeconds", state.restSeconds)
    .put("lightRestSeconds", state.lightRestSeconds)
    .put("restEndsAt", state.restEndsAt ?: JSONObject.NULL)
    .put("barKg", state.barKg)
    .put("plates", JSONArray(state.plates.toList()))
    .toString()

fun decodeState(text: String, now: Long = System.currentTimeMillis()): AppState {
    val json = JSONObject(text)
    val version = json.getInt("version")
    if (version == 1) return decodeVersion1(json, now)
    require(version == 2) { "Unknown version $version" }
    val plans = json.getJSONObject("plans")
    val settings = json.getJSONObject("settings")
    return AppState(
        count = json.getInt("count").also { require(it in COUNT_RANGE) },
        next = Training.valueOf(json.getString("next")),
        plans = Training.entries.associateWith { plans.getJSONArray(it.name).strings().map(Exercise::valueOf) },
        settings = settings.keys().asSequence().associate { name ->
            val s = settings.getJSONObject(name)
            Exercise.valueOf(name) to ExerciseSettings(s.weight(), s.getInt("sets"), s.getInt("amount"))
        },
        active = if (json.isNull("active")) null else decodeWorkout(json.getJSONObject("active")),
        history = json.getJSONArray("history").objects().map(::decodeWorkout),
        restSeconds = json.getInt("restSeconds"),
        lightRestSeconds = json.getInt("lightRestSeconds"),
        restEndsAt = if (json.isNull("restEndsAt")) null else json.getLong("restEndsAt"),
        barKg = json.getDouble("barKg"),
        plates = json.getJSONArray("plates").doubles().toSet(),
    )
}

private fun encodeWorkout(workout: Workout): JSONObject = JSONObject()
    .put("training", workout.training.name)
    .put("label", workout.label)
    .put("finishedAt", workout.finishedAt ?: JSONObject.NULL)
    .put(
        "exercises",
        JSONArray(
            workout.exercises.map { log ->
                JSONObject()
                    .put("exercise", log.exercise.name)
                    .put("weightKg", log.weightKg ?: JSONObject.NULL)
                    .put("amount", log.amount)
                    .put("sets", JSONArray(log.sets.map { it.name }))
            },
        ),
    )

private fun decodeWorkout(json: JSONObject): Workout {
    val training = Training.valueOf(json.getString("training"))
    return json.workout(training, json.getString("label"), amountName = "amount")
}

private fun JSONObject.workout(training: Training, label: String, amountName: String) = Workout(
    training = training,
    label = label,
    finishedAt = if (isNull("finishedAt")) null else getLong("finishedAt"),
    exercises = getJSONArray("exercises").objects().map { log ->
        ExerciseLog(
            exercise = Exercise.valueOf(log.getString("exercise")),
            weightKg = log.weight(),
            amount = log.getInt(amountName),
            sets = log.getJSONArray("sets").strings().map(SetResult::valueOf),
        )
    },
)

/**
 * Before version 2 there were two fixed barbell trainings, and separately Plyo A and B.
 * The plyo trainings that had exercises become Training C and D. Nothing else changes.
 */
private fun decodeVersion1(json: JSONObject, now: Long): AppState {
    val defaults = AppState()
    val plyo = json.optJSONObject("plyo")
    val days = listOf("A", "B")
        .associateWith { plyo?.getJSONObject("plans")?.getJSONArray(it)?.strings().orEmpty().map(Exercise::valueOf) }
        .filterValues { it.isNotEmpty() }
    val trainings = days.keys.zip(listOf(Training.C, Training.D)).toMap()

    val lifts = json.getJSONObject("settings")
    val settings = lifts.keys().asSequence().associate { name ->
        val s = lifts.getJSONObject(name)
        Exercise.valueOf(name) to ExerciseSettings(s.getDouble("weightKg"), s.getInt("sets"), s.getInt("reps"))
    }
    val doses = plyo?.getJSONObject("doses")
    val plyoSettings = doses?.keys()?.asSequence().orEmpty().associate { name ->
        val dose = doses!!.getJSONObject(name)
        Exercise.valueOf(name) to ExerciseSettings(null, dose.getInt("sets"), dose.getInt("amount"))
    }

    fun barbell(workout: JSONObject): Workout {
        val training = Training.valueOf(workout.getString("training"))
        return workout.workout(training, training.label, amountName = "reps")
    }

    fun plyometric(workout: JSONObject): Workout {
        val day = workout.getString("day")
        return workout.workout(trainings[day] ?: Training.C, "Plyo $day", amountName = "amount")
    }

    val active = if (json.isNull("active")) null else barbell(json.getJSONObject("active"))
    val activePlyo = if (plyo == null || plyo.isNull("active")) null else plyometric(plyo.getJSONObject("active"))
    // Only one training can be in progress now. If there were two, the plyo one is saved as it is.
    val saved = activePlyo
        ?.takeIf { active != null && it.pendingSets < it.exercises.sumOf { log -> log.sets.size } }
        ?.copy(finishedAt = now)
    val history = json.getJSONArray("history").objects().map(::barbell) +
        plyo?.getJSONArray("history")?.objects().orEmpty().map(::plyometric) + listOfNotNull(saved)
    return AppState(
        count = 2 + days.size,
        next = Training.valueOf(json.getString("nextTraining")),
        plans = defaults.plans + days.map { (day, plan) -> trainings.getValue(day) to plan },
        settings = plyoSettings + settings,
        active = active ?: activePlyo,
        history = history.sortedBy { it.finishedAt },
        // Files from before the timer and the plates don't have these.
        restSeconds = json.optInt("restSeconds", defaults.restSeconds),
        lightRestSeconds = plyo?.getInt("restSeconds") ?: defaults.lightRestSeconds,
        restEndsAt = if (json.isNull("restEndsAt")) null else json.getLong("restEndsAt"),
        barKg = json.optDouble("barKg", defaults.barKg),
        plates = json.optJSONArray("plates")?.doubles()?.toSet() ?: defaults.plates,
    )
}

/** Only exercises with weight have one. */
private fun JSONObject.weight(): Double? = if (isNull("weightKg")) null else getDouble("weightKg")

private fun JSONArray.doubles(): List<Double> = List(length()) { getDouble(it) }
private fun JSONArray.objects(): List<JSONObject> = List(length()) { getJSONObject(it) }

private fun JSONArray.strings(): List<String> = List(length()) { getString(it) }
