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
            decodeState(text)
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

    /** An unreadable file is set aside, so the training data in it can still be recovered. */
    private fun startFreshKeepingCopy(): AppState {
        file.copyTo(File(file.path + ".unreadable-" + System.currentTimeMillis()))
        return AppState()
    }
}

fun encodeState(state: AppState): String = JSONObject()
    .put("version", 1)
    .put("nextTraining", state.nextTraining.name)
    .put(
        "settings",
        JSONObject().apply {
            state.settings.forEach { (exercise, s) ->
                put(
                    exercise.name,
                    JSONObject().put("weightKg", s.weightKg).put("sets", s.sets).put("reps", s.reps),
                )
            }
        },
    )
    .put("active", state.active?.let(::encodeWorkout) ?: JSONObject.NULL)
    .put("history", JSONArray(state.history.map(::encodeWorkout)))
    .put("restSeconds", state.restSeconds)
    .put("restEndsAt", state.restEndsAt ?: JSONObject.NULL)
    .put("barKg", state.barKg)
    .put("plates", JSONArray(state.plates.toList()))
    .put("plyo", encodePlyo(state.plyo))
    .toString()

fun decodeState(text: String): AppState {
    val json = JSONObject(text)
    val settings = json.getJSONObject("settings")
    val defaults = AppState()
    return AppState(
        settings = Exercise.entries.associateWith {
            val s = settings.getJSONObject(it.name)
            ExerciseSettings(s.getDouble("weightKg"), s.getInt("sets"), s.getInt("reps"))
        },
        nextTraining = Training.valueOf(json.getString("nextTraining")),
        active = if (json.isNull("active")) null else decodeWorkout(json.getJSONObject("active")),
        history = json.getJSONArray("history").objects().map(::decodeWorkout),
        // Added later, so files saved by older versions don't have these.
        restSeconds = json.optInt("restSeconds", defaults.restSeconds),
        restEndsAt = if (json.isNull("restEndsAt")) null else json.getLong("restEndsAt"),
        barKg = json.optDouble("barKg", defaults.barKg),
        plates = json.optJSONArray("plates")
            ?.let { sizes -> List(sizes.length()) { sizes.getDouble(it) }.toSet() }
            ?: defaults.plates,
        plyo = json.optJSONObject("plyo")?.let(::decodePlyo) ?: defaults.plyo,
    )
}

private fun encodePlyo(plyo: PlyoState): JSONObject = JSONObject()
    .put(
        "plans",
        JSONObject().apply {
            plyo.plans.forEach { (day, plan) -> put(day.name, JSONArray(plan.map { it.name })) }
        },
    )
    .put(
        "doses",
        JSONObject().apply {
            plyo.doses.forEach { (exercise, dose) ->
                put(exercise.name, JSONObject().put("sets", dose.sets).put("amount", dose.amount))
            }
        },
    )
    .put("next", plyo.next.name)
    .put("active", plyo.active?.let(::encodePlyoWorkout) ?: JSONObject.NULL)
    .put("history", JSONArray(plyo.history.map(::encodePlyoWorkout)))
    .put("restSeconds", plyo.restSeconds)

private fun decodePlyo(json: JSONObject): PlyoState {
    val plans = json.getJSONObject("plans")
    val doses = json.getJSONObject("doses")
    return PlyoState(
        plans = PlyoDay.entries.associateWith { day ->
            plans.getJSONArray(day.name).strings().map(PlyoExercise::valueOf)
        },
        doses = doses.keys().asSequence().associate { name ->
            val dose = doses.getJSONObject(name)
            PlyoExercise.valueOf(name) to PlyoDose(dose.getInt("sets"), dose.getInt("amount"))
        },
        next = PlyoDay.valueOf(json.getString("next")),
        active = if (json.isNull("active")) null else decodePlyoWorkout(json.getJSONObject("active")),
        history = json.getJSONArray("history").objects().map(::decodePlyoWorkout),
        restSeconds = json.getInt("restSeconds"),
    )
}

private fun encodePlyoWorkout(workout: PlyoWorkout): JSONObject = JSONObject()
    .put("day", workout.day.name)
    .put("finishedAt", workout.finishedAt ?: JSONObject.NULL)
    .put(
        "exercises",
        JSONArray(
            workout.exercises.map { log ->
                JSONObject()
                    .put("exercise", log.exercise.name)
                    .put("amount", log.amount)
                    .put("sets", JSONArray(log.sets.map { it.name }))
            },
        ),
    )

private fun decodePlyoWorkout(json: JSONObject) = PlyoWorkout(
    day = PlyoDay.valueOf(json.getString("day")),
    finishedAt = if (json.isNull("finishedAt")) null else json.getLong("finishedAt"),
    exercises = json.getJSONArray("exercises").objects().map { log ->
        PlyoLog(
            exercise = PlyoExercise.valueOf(log.getString("exercise")),
            amount = log.getInt("amount"),
            sets = log.getJSONArray("sets").strings().map(SetResult::valueOf),
        )
    },
)

private fun encodeWorkout(workout: Workout): JSONObject = JSONObject()
    .put("training", workout.training.name)
    .put("finishedAt", workout.finishedAt ?: JSONObject.NULL)
    .put(
        "exercises",
        JSONArray(
            workout.exercises.map { log ->
                JSONObject()
                    .put("exercise", log.exercise.name)
                    .put("weightKg", log.weightKg)
                    .put("reps", log.reps)
                    .put("sets", JSONArray(log.sets.map { it.name }))
            },
        ),
    )

private fun decodeWorkout(json: JSONObject) = Workout(
    training = Training.valueOf(json.getString("training")),
    finishedAt = if (json.isNull("finishedAt")) null else json.getLong("finishedAt"),
    exercises = json.getJSONArray("exercises").objects().map { log ->
        val sets = log.getJSONArray("sets")
        ExerciseLog(
            exercise = Exercise.valueOf(log.getString("exercise")),
            weightKg = log.getDouble("weightKg"),
            reps = log.getInt("reps"),
            sets = List(sets.length()) { SetResult.valueOf(sets.getString(it)) },
        )
    },
)

private fun JSONArray.objects(): List<JSONObject> = List(length()) { getJSONObject(it) }

private fun JSONArray.strings(): List<String> = List(length()) { getString(it) }
