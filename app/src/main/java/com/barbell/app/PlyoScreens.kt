package com.barbell.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** The plyometrics part of the home screen. */
@Composable
fun PlyoHomeCard(plyo: PlyoState, onOpenWorkout: () -> Unit, onOpenPlan: () -> Unit) {
    val active = plyo.active
    val day = active?.day ?: plyo.nextDay
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                if (active != null) "Plyometrics in progress" else "Plyometrics for runners",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            if (day == null) {
                Text("Plyo A and B", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Make your own two trainings from ${PlyoExercise.entries.size} exercises.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(onClick = onOpenPlan, modifier = Modifier.fillMaxWidth()) { Text("Choose exercises") }
            } else {
                Text(day.label, style = MaterialTheme.typography.headlineSmall)
                if (active != null) {
                    active.exercises.forEach { PlyoLine(it.exercise, it.sets.size, it.amount) }
                } else {
                    PlyoTotal(plyo, day)
                    plyo.planFor(day).forEach {
                        val dose = plyo.doseFor(it)
                        PlyoLine(it, dose.sets, dose.amount)
                    }
                }
                Button(onClick = onOpenWorkout, modifier = Modifier.fillMaxWidth()) {
                    Text(if (active != null) "Continue ${day.label}" else "Start ${day.label}")
                }
                TextButton(onClick = onOpenPlan, modifier = Modifier.fillMaxWidth()) {
                    Text("Change exercises")
                }
            }
        }
    }
}

@Composable
private fun PlyoLine(exercise: PlyoExercise, sets: Int, amount: Int) =
    ExerciseLine(exercise.label, exercise.level.label, doseText(exercise, sets, amount))

/** How long the whole training takes. */
@Composable
private fun PlyoTotal(plyo: PlyoState, day: PlyoDay, modifier: Modifier = Modifier) = PlyoDetail(
    if (plyo.planFor(day).isEmpty()) {
        "No exercises in ${day.label} yet."
    } else {
        "Total ${aboutText(plyo.secondsFor(day))}, with rests but without warm-up"
    },
    modifier,
)

/** Shows what is in Plyo A and B, and how much of it to do. */
@Composable
fun PlyoPlanScreen(
    plyo: PlyoState,
    day: PlyoDay,
    onDayChange: (PlyoDay) -> Unit,
    update: ((AppState) -> AppState) -> Unit,
    onOpenLibrary: () -> Unit,
    onBack: () -> Unit,
) {
    val plan = plyo.planFor(day)
    ScreenColumn(title = "Plyometrics", actions = listOf("Done" to onBack)) {
        if (plyo.active != null) {
            Text(
                "You have ${plyo.active.day.label} in progress. Changes here apply from the next one.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PlyoDay.entries.forEach {
                FilterChip(
                    selected = it == day,
                    onClick = { onDayChange(it) },
                    label = { Text("${it.label} (${plyo.planFor(it).size})") },
                )
            }
        }
        PlyoTotal(plyo, day)
        plan.forEach { exercise ->
            PlyoDoseCard(
                exercise = exercise,
                dose = plyo.doseFor(exercise),
                seconds = plyo.secondsFor(exercise),
                onChange = { dose -> update { it.withPlyo { withDose(exercise, dose) } } },
                onRemove = { update { it.withPlyo { toggle(day, exercise) } } },
            )
        }
        Button(onClick = onOpenLibrary, modifier = Modifier.fillMaxWidth()) { Text("Add exercises") }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Good to know", style = MaterialTheme.typography.titleLarge)
                Text(
                    "New to this? Start with 3 to 5 easy exercises. Do them warmed up and with fresh legs, and " +
                        "leave about two days between plyometric trainings. Stop a set when your landings get " +
                        "heavy or slow, and skip jumping if something hurts.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Stepper(
                    label = "Rest after each set",
                    name = "plyo rest time",
                    value = plyo.restSeconds,
                    range = REST_SECONDS_RANGE,
                    step = REST_STEP_SECONDS,
                    display = ::restText,
                    onChange = { value -> update { it.withPlyo { copy(restSeconds = value) } } },
                )
            }
        }
    }
}

@Composable
private fun PlyoDoseCard(
    exercise: PlyoExercise,
    dose: PlyoDose,
    seconds: Int,
    onChange: (PlyoDose) -> Unit,
    onRemove: () -> Unit,
) {
    val name = exercise.label
    val unit = exercise.unit
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleLarge)
                    PlyoDetail("${exercise.level.label} · ${aboutText(seconds)}")
                }
                TextButton(
                    onClick = onRemove,
                    modifier = Modifier.semantics { contentDescription = "Remove $name" },
                ) { Text("Remove") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Stepper("Sets", "$name sets", dose.sets, SETS_RANGE) { onChange(dose.copy(sets = it)) }
                Stepper(
                    label = unit.label,
                    name = "$name ${unit.label.lowercase()}",
                    value = dose.amount,
                    range = unit.range,
                    step = unit.step,
                ) { onChange(dose.copy(amount = it)) }
            }
        }
    }
}

/** All exercises, to add to or take out of one training. */
@Composable
fun PlyoLibraryScreen(
    plyo: PlyoState,
    day: PlyoDay,
    onToggle: (PlyoExercise) -> Unit,
    onBack: () -> Unit,
) {
    var level by rememberSaveable { mutableStateOf<PlyoLevel?>(null) }
    val plan = plyo.planFor(day)
    val listState = rememberLazyListState()
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        ScreenHeader(title = "${day.label} (${plan.size})", actions = listOf("Done" to onBack))
        PlyoTotal(plyo, day, Modifier.padding(horizontal = 16.dp))
        FlowRow(
            Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            (listOf(null) + PlyoLevel.entries).forEach {
                FilterChip(
                    selected = it == level,
                    onClick = {
                        level = it
                        listState.requestScrollToItem(0)
                    },
                    label = { Text(it?.label ?: "All") },
                )
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.testTag("library"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PlyoGroup.entries.forEach { group ->
                val exercises = PlyoExercise.entries.filter {
                    it.group == group && (level == null || it.level == level)
                }
                if (exercises.isEmpty()) return@forEach
                item(key = group.name) {
                    Column(Modifier.padding(top = 8.dp)) {
                        Text(group.label, style = MaterialTheme.typography.titleLarge)
                        PlyoDetail(group.benefit)
                    }
                }
                items(exercises, key = { it.name }) { exercise ->
                    LibraryCard(
                        exercise = exercise,
                        dose = plyo.doseFor(exercise),
                        seconds = plyo.secondsFor(exercise),
                        chosen = exercise in plan,
                    ) { onToggle(exercise) }
                }
            }
        }
    }
}

@Composable
private fun LibraryCard(
    exercise: PlyoExercise,
    dose: PlyoDose,
    seconds: Int,
    chosen: Boolean,
    onToggle: () -> Unit,
) {
    val name = exercise.label
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleMedium)
                    PlyoDetail(
                        "${exercise.level.label} · ${doseText(exercise, dose.sets, dose.amount)} · ${aboutText(seconds)}",
                    )
                }
                FilterChip(
                    selected = chosen,
                    onClick = onToggle,
                    label = { Text(if (chosen) "✓ Added" else "Add") },
                    modifier = Modifier.semantics { contentDescription = "Add $name" },
                )
            }
            PlyoAnimation(exercise, autoplay = false)
            PlyoInstructions(exercise)
        }
    }
}

@Composable
private fun PlyoInstructions(exercise: PlyoExercise) {
    Text(exercise.how, style = MaterialTheme.typography.bodyMedium)
    exercise.needs?.let { PlyoDetail("You need $it.") }
}

@Composable
private fun PlyoDetail(text: String, modifier: Modifier = Modifier) = Text(
    text,
    modifier = modifier,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
fun PlyoWorkoutScreen(
    workout: PlyoWorkout,
    restEndsAt: Long?,
    onTapSet: (PlyoExercise, Int) -> Unit,
    onStopRest: () -> Unit,
    onFinish: () -> Unit,
    onDiscard: () -> Unit,
    onBack: () -> Unit,
) {
    ScreenColumn(
        title = workout.day.label,
        actions = listOf("Home" to onBack),
        bottomBar = { restEndsAt?.let { RestBar(it, onDismiss = onStopRest) } },
    ) {
        Text(
            "Tap a set once if you did all of it, twice if you didn't.",
            style = MaterialTheme.typography.bodyMedium,
        )
        workout.exercises.forEach { log ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PlyoLine(log.exercise, log.sets.size, log.amount)
                    PlyoAnimation(log.exercise, autoplay = true)
                    PlyoInstructions(log.exercise)
                    SetButtons(log.exercise.label, log.sets) { onTapSet(log.exercise, it) }
                }
            }
        }
        FinishButtons(workout.day.label, workout.pendingSets, onFinish, onDiscard)
    }
}
