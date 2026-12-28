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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Buttons to choose one of a few. */
@Composable
fun <T> Chips(options: List<T>, chosen: T, label: (T) -> String, modifier: Modifier = Modifier, onChoose: (T) -> Unit) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach {
            FilterChip(selected = it == chosen, onClick = { onChoose(it) }, label = { Text(label(it)) })
        }
    }
}

/** How long the whole training takes. */
@Composable
fun TrainingTotal(state: AppState, training: Training, modifier: Modifier = Modifier) = Detail(
    if (state.planFor(training).isEmpty()) {
        "No exercises in ${training.label} yet."
    } else {
        "Total ${aboutText(state.secondsFor(training))}, with rests but without warm-up"
    },
    modifier,
)

/** Shows what is in each training, and how much of it to do. */
@Composable
fun PlanScreen(
    state: AppState,
    training: Training,
    onTrainingChange: (Training) -> Unit,
    update: ((AppState) -> AppState) -> Unit,
    onOpenLibrary: () -> Unit,
    onBack: () -> Unit,
) {
    val plan = state.planFor(training)
    ScreenColumn(title = "Trainings", actions = listOf("Done" to onBack)) {
        if (state.active != null) {
            Text(
                "You have ${state.active.label} in progress. Changes here apply from the next one.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Chips(
            options = state.trainingsInUse,
            chosen = training,
            label = { "${it.name} (${state.planFor(it).size})" },
            onChoose = onTrainingChange,
        )
        Column {
            Text(training.label, style = MaterialTheme.typography.titleLarge)
            TrainingTotal(state, training)
        }
        plan.forEachIndexed { index, exercise ->
            // Keeps what is typed with its exercise when the order changes.
            key(training, exercise) {
                PlanCard(
                    exercise = exercise,
                    settings = state.settingsFor(exercise),
                    seconds = state.secondsFor(exercise),
                    alsoIn = state.trainingsInUse.filter { it != training && exercise in state.planFor(it) },
                    onChange = { value -> update { it.withSettings(exercise, value) } },
                    onMoveUp = if (index > 0) ({ update { it.moveUp(training, exercise) } }) else null,
                    onRemove = { update { it.toggle(training, exercise) } },
                )
            }
        }
        Button(onClick = onOpenLibrary, modifier = Modifier.fillMaxWidth()) { Text("Add exercises") }
        if (plan.any { it.group.type == ExerciseType.PLYO }) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Good to know about plyo", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "New to this? Start with 3 to 5 easy exercises. Do them warmed up and with fresh legs, so " +
                            "before the heavy lifts, and leave about two days between trainings with jumps. Stop a " +
                            "set when your landings get heavy or slow, and skip jumping if something hurts.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

/** One exercise in the training that is being changed. */
@Composable
private fun PlanCard(
    exercise: Exercise,
    settings: ExerciseSettings,
    seconds: Int,
    alsoIn: List<Training>,
    onChange: (ExerciseSettings) -> Unit,
    onMoveUp: (() -> Unit)?,
    onRemove: () -> Unit,
) {
    val name = exercise.label
    val unit = exercise.unit
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleLarge)
                    Detail("${exercise.level.label} · ${aboutText(seconds)}")
                }
                if (onMoveUp != null) {
                    TextButton(
                        onClick = onMoveUp,
                        modifier = Modifier.semantics { contentDescription = "Move $name up" },
                    ) { Text("↑") }
                }
                TextButton(
                    onClick = onRemove,
                    modifier = Modifier.semantics { contentDescription = "Remove $name" },
                ) { Text("Remove") }
            }
            if (settings.weightKg != null) {
                WeightField("Weight, including the bar", settings.weightKg) { onChange(settings.copy(weightKg = it)) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Stepper("Sets", "$name sets", settings.sets, SETS_RANGE) { onChange(settings.copy(sets = it)) }
                Stepper(
                    label = unit.label,
                    name = "$name ${unit.label.lowercase()}",
                    value = settings.amount,
                    range = unit.range,
                    step = unit.step,
                ) { onChange(settings.copy(amount = it)) }
            }
            if (alsoIn.isNotEmpty()) {
                Detail("Also in ${alsoIn.joinToString(" and ") { it.label }}. Changes here apply there too.")
            }
        }
    }
}

/** All exercises, to add to or take out of one training. */
@Composable
fun LibraryScreen(
    state: AppState,
    training: Training,
    onToggle: (Exercise) -> Unit,
    onBack: () -> Unit,
) {
    var type by rememberSaveable { mutableStateOf(ExerciseType.STRENGTH) }
    var level by rememberSaveable { mutableStateOf<Level?>(null) }
    val plan = state.planFor(training)
    val listState = rememberLazyListState()
    val exercises = Exercise.entries.filter { it.group.type == type && (level == null || it.level == level) }
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        ScreenHeader(title = "${training.label} (${plan.size})", actions = listOf("Done" to onBack))
        TrainingTotal(state, training, Modifier.padding(horizontal = 16.dp))
        Chips(
            options = ExerciseType.entries,
            chosen = type,
            label = { option ->
                val count = plan.count { it.group.type == option }
                if (count > 0) "${option.label} ($count)" else option.label
            },
            modifier = Modifier.padding(horizontal = 16.dp),
        ) {
            type = it
            listState.requestScrollToItem(0)
        }
        Chips(
            options = listOf(null) + Level.entries,
            chosen = level,
            label = { it?.label ?: "All levels" },
            modifier = Modifier.padding(horizontal = 16.dp),
        ) {
            level = it
            listState.requestScrollToItem(0)
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.testTag("library"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (exercises.isEmpty()) item { Text("No exercises of this level here.") }
            exercises.groupBy { it.group }.toSortedMap().forEach { (group, inGroup) ->
                item(key = "group ${group.name}") {
                    Column(Modifier.padding(top = 8.dp)) {
                        Text(group.label, style = MaterialTheme.typography.titleLarge)
                        Detail(group.benefit)
                    }
                }
                items(inGroup, key = { it.name }) { exercise ->
                    LibraryCard(
                        exercise = exercise,
                        settings = state.settingsFor(exercise),
                        seconds = state.secondsFor(exercise),
                        chosen = exercise in plan,
                    ) { onToggle(exercise) }
                }
            }
        }
    }
}

@Composable
private fun LibraryCard(
    exercise: Exercise,
    settings: ExerciseSettings,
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
                    Detail(
                        "${exercise.level.label} · ${doseText(exercise, settings.sets, settings.amount)} · " +
                            aboutText(seconds),
                    )
                }
                FilterChip(
                    selected = chosen,
                    onClick = onToggle,
                    label = { Text(if (chosen) "✓ Added" else "Add") },
                    modifier = Modifier.semantics { contentDescription = "Add $name" },
                )
            }
            ExerciseFigure(exercise, autoplay = false)
            Instructions(exercise)
        }
    }
}

@Composable
fun Instructions(exercise: Exercise) {
    Text(exercise.how, style = MaterialTheme.typography.bodyMedium)
    exercise.needs?.let { Detail("You need $it.") }
}

@Composable
fun Detail(text: String, modifier: Modifier = Modifier) = Text(
    text,
    modifier = modifier,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)
