package com.barbell.app

import android.app.NotificationManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun HomeScreen(
    state: AppState,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWorkout: () -> Unit,
    onChooseNext: (Training) -> Unit,
    onOpenPlan: (Training) -> Unit,
) {
    val active = state.active
    val next = state.nextTraining
    ScreenColumn(
        title = "Barbell",
        actions = listOf("History" to onOpenHistory, "Settings" to onOpenSettings),
    ) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when {
                    active != null -> {
                        HomeTitle("In progress", active.label)
                        active.exercises.forEach { DoseLine(it.exercise, it.weightKg, it.sets.size, it.amount) }
                        Button(onClick = onOpenWorkout, modifier = Modifier.fillMaxWidth()) {
                            Text("Continue training")
                        }
                    }

                    next != null -> {
                        HomeTitle("Next", next.label)
                        val choices = state.trainingsInUse.filter { state.planFor(it).isNotEmpty() }
                        if (choices.size > 1) Chips(choices, next, label = { it.name }, onChoose = onChooseNext)
                        TrainingTotal(state, next)
                        state.planFor(next).forEach {
                            val s = state.settingsFor(it)
                            DoseLine(it, s.weightKg, s.sets, s.amount)
                        }
                        Button(onClick = onOpenWorkout, modifier = Modifier.fillMaxWidth()) {
                            Text("Start training")
                        }
                        TextButton(onClick = { onOpenPlan(next) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Change exercises")
                        }
                    }

                    else -> {
                        Text("Make your trainings", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Choose from ${Exercise.entries.size} exercises.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Button(onClick = { onOpenPlan(Training.A) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Choose exercises")
                        }
                    }
                }
            }
        }
        if (active == null && next != null && state.history.isEmpty()) {
            Text(
                "First time? Set your starting weights under Change exercises.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun HomeTitle(status: String, name: String) {
    Text(status, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    Text(name, style = MaterialTheme.typography.headlineSmall)
}

/** One exercise with how much of it to do. */
@Composable
fun DoseLine(exercise: Exercise, weightKg: Double?, sets: Int, amount: Int) {
    val dose = doseText(exercise, sets, amount)
    if (weightKg == null) {
        ExerciseLine(exercise.label, exercise.group.type.label, dose)
    } else {
        ExerciseLine(exercise.label, dose, "${formatWeight(weightKg)} kg")
    }
}
@Composable
fun ExerciseLine(name: String, detail: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyLarge)
            Text(
                detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun SettingsScreen(
    state: AppState,
    update: ((AppState) -> AppState) -> Unit,
    onOpenPlan: (Training) -> Unit,
    onBack: () -> Unit,
) {
    ScreenColumn(title = "Settings", actions = listOf("Done" to onBack)) {
        TrainingSettingsCard(
            state = state,
            onCountChange = { value -> update { it.copy(count = value) } },
            onOpenPlan = onOpenPlan,
        )
        RestSettingsCard(
            restSeconds = state.restSeconds,
            lightRestSeconds = state.lightRestSeconds,
            onRestChange = { value -> update { it.copy(restSeconds = value) } },
            onLightRestChange = { value -> update { it.copy(lightRestSeconds = value) } },
        )
        PlateSettingsCard(
            barKg = state.barKg,
            plates = state.plates,
            onBarChange = { value -> update { it.copy(barKg = value) } },
            onPlatesChange = { value -> update { it.copy(plates = value) } },
        )
    }
}

@Composable
private fun TrainingSettingsCard(state: AppState, onCountChange: (Int) -> Unit, onOpenPlan: (Training) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Trainings", style = MaterialTheme.typography.titleLarge)
            Stepper("Number of trainings", "number of trainings", state.count, COUNT_RANGE, onChange = onCountChange)
            Detail("They take turns. If you lower the number, the last ones keep their exercises.")
            state.trainingsInUse.forEach { training ->
                val size = state.planFor(training).size
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(training.label, style = MaterialTheme.typography.bodyLarge)
                        Detail(if (size == 1) "1 exercise" else "$size exercises")
                    }
                    TextButton(
                        onClick = { onOpenPlan(training) },
                        modifier = Modifier.semantics { contentDescription = "Change ${training.label}" },
                    ) { Text("Change") }
                }
            }
        }
    }
}

@Composable
private fun RestSettingsCard(
    restSeconds: Int,
    lightRestSeconds: Int,
    onRestChange: (Int) -> Unit,
    onLightRestChange: (Int) -> Unit,
) {
    val notifications = LocalContext.current.getSystemService(NotificationManager::class.java)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Rest timer", style = MaterialTheme.typography.titleLarge)
            RestStepper("Rest after a set with weights", "rest time with weights", restSeconds, onRestChange)
            RestStepper("Rest after other sets", "other rest time", lightRestSeconds, onLightRestChange)
            if (restSeconds + lightRestSeconds > 0 && !notifications.areNotificationsEnabled()) {
                Text(
                    "To get an alert when your rest is over, allow notifications for Barbell in " +
                        "your phone's settings.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun RestStepper(label: String, name: String, seconds: Int, onChange: (Int) -> Unit) = Stepper(
    label = label,
    name = name,
    value = seconds,
    range = REST_SECONDS_RANGE,
    step = REST_STEP_SECONDS,
    display = ::restText,
    onChange = onChange,
)
fun restText(seconds: Int): String = if (seconds == 0) "Off" else formatDuration(seconds)

@Composable
private fun PlateSettingsCard(
    barKg: Double,
    plates: Set<Double>,
    onBarChange: (Double) -> Unit,
    onPlatesChange: (Set<Double>) -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Bar and plates", style = MaterialTheme.typography.titleLarge)
            WeightField("Weight of the bar", barKg, onBarChange)
            Text("Plates you can use (kg)", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PLATE_SIZES_KG.forEach { size ->
                    val selected = size in plates
                    FilterChip(
                        selected = selected,
                        onClick = { onPlatesChange(if (selected) plates - size else plates + size) },
                        label = { Text(formatWeight(size)) },
                    )
                }
            }
        }
    }
}

@Composable
fun WeightField(label: String, weightKg: Double, onChange: (Double) -> Unit) {
    // Holds what is typed, which may not be a valid weight yet. Only valid weights are saved.
    var text by rememberSaveable { mutableStateOf(formatWeight(weightKg)) }
    val invalid = parseWeight(text) == null
    OutlinedTextField(
        value = text,
        onValueChange = {
            text = it
            parseWeight(it)?.let(onChange)
        },
        label = { Text(label) },
        suffix = { Text("kg") },
        isError = invalid,
        supportingText = if (invalid) {
            { Text("Not saved. Enter a weight from 0 to ${formatWeight(MAX_WEIGHT_KG)} kg.") }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** [name] tells screen readers what the buttons change. */
@Composable
fun Stepper(
    label: String,
    name: String,
    value: Int,
    range: IntRange,
    step: Int = 1,
    display: (Int) -> String = { "$it" },
    onChange: (Int) -> Unit,
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedIconButton(
                onClick = { onChange(value - step) },
                enabled = value - step >= range.first,
                modifier = Modifier.semantics { contentDescription = "Decrease $name" },
            ) { Text("−") }
            Text(
                display(value),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 40.dp),
            )
            OutlinedIconButton(
                onClick = { onChange(value + step) },
                enabled = value + step <= range.last,
                modifier = Modifier.semantics { contentDescription = "Increase $name" },
            ) { Text("+") }
        }
    }
}

@Composable
fun WorkoutScreen(
    state: AppState,
    workout: Workout,
    onTapSet: (Exercise, Int) -> Unit,
    onStopRest: () -> Unit,
    onFinish: () -> Unit,
    onDiscard: () -> Unit,
    onBack: () -> Unit,
) {
    ScreenColumn(
        title = workout.label,
        actions = listOf("Home" to onBack),
        bottomBar = { state.restEndsAt?.let { RestBar(it, onDismiss = onStopRest) } },
    ) {
        Text(
            "Tap a set once if you did all of it, twice if you didn't.",
            style = MaterialTheme.typography.bodyMedium,
        )
        workout.exercises.forEach { log ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DoseLine(log.exercise, log.weightKg, log.sets.size, log.amount)
                    if (log.weightKg != null) {
                        Text(
                            plateText(log.weightKg, state.barKg, state.plates),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    ExerciseFigure(log.exercise, autoplay = true)
                    Instructions(log.exercise)
                    SetButtons(log.exercise.label, log.sets) { onTapSet(log.exercise, it) }
                }
            }
        }
        FinishButtons(workout.label, workout.pendingSets, onFinish, onDiscard)
    }
}

private enum class Confirm { FINISH, DISCARD }

/** The buttons at the end of a training. [label] is the name of the training. */
@Composable
fun FinishButtons(label: String, pendingSets: Int, onFinish: () -> Unit, onDiscard: () -> Unit) {
    var confirm by rememberSaveable { mutableStateOf<Confirm?>(null) }

    Button(
        onClick = { if (pendingSets > 0) confirm = Confirm.FINISH else onFinish() },
        modifier = Modifier.fillMaxWidth(),
    ) { Text("Finish training") }
    TextButton(onClick = { confirm = Confirm.DISCARD }, modifier = Modifier.fillMaxWidth()) {
        Text("Discard training", color = MaterialTheme.colorScheme.error)
    }

    when (confirm) {
        Confirm.FINISH -> ConfirmDialog(
            title = "Finish training?",
            text = "Sets you haven't marked: $pendingSets. They count as failed.",
            confirmLabel = "Finish",
            onConfirm = onFinish,
            onDismiss = { confirm = null },
        )

        Confirm.DISCARD -> ConfirmDialog(
            title = "Discard training?",
            text = "The sets you marked are deleted, and $label stays next.",
            confirmLabel = "Discard",
            onConfirm = onDiscard,
            onDismiss = { confirm = null },
        )

        null -> Unit
    }
}

/** [name] is the name of the exercise, for screen readers. */
@Composable
fun SetButtons(name: String, sets: List<SetResult>, onTap: (Int) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        sets.forEachIndexed { index, result -> SetButton(name, index + 1, result) { onTap(index) } }
    }
}

@Composable
private fun SetButton(name: String, number: Int, result: SetResult, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val (symbol, status, color) = when (result) {
        SetResult.PENDING -> Triple("$number", "not marked", colors.surface)
        SetResult.DONE -> Triple("✓", "done", colors.primary)
        SetResult.FAILED -> Triple("✕","failed", colors.error)
    }
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = color,
        modifier = Modifier
            .size(56.dp)
            .semantics { contentDescription = "$name set $number, $status" },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(symbol, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Keep training") } },
    )
}

@Composable
fun ScreenHeader(title: String, actions: List<Pair<String, () -> Unit>>) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
        actions.forEach { (label, onClick) -> TextButton(onClick = onClick) { Text(label) } }
    }
}

@Composable
fun ScreenColumn(
    title: String,
    actions: List<Pair<String, () -> Unit>>,
    bottomBar: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        ScreenHeader(title, actions)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
        bottomBar()
    }
}
