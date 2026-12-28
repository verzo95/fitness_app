package com.barbell.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Shown right after finishing: what each exercise is next time, and why. */
@Composable
fun SummaryScreen(state: AppState, onBack: () -> Unit) {
    val workout = state.history.last()
    val earlier = state.history.dropLast(1)
    ScreenColumn(title = "Training saved", actions = emptyList()) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Next time", style = MaterialTheme.typography.titleLarge)
                workout.exercises.forEach { log ->
                    SummaryLine(log, earlier, state.settingsFor(log.exercise))
                }
            }
        }
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Done") }
    }
}

@Composable
private fun SummaryLine(log: ExerciseLog, earlier: List<Workout>, next: ExerciseSettings) {
    val result = when {
        log.succeeded -> "All sets done"
        log.weightKg != null -> "Failed ${failureCount(log, earlier)} of $FAILURES_BEFORE_DECREASE"
        else -> "${log.sets.count { it == SetResult.DONE }} of ${log.sets.size} sets done"
    }
    val value = when {
        log.weightKg == null || next.weightKg == null -> doseText(log.exercise, next.sets, next.amount)
        log.weightKg == next.weightKg -> "${formatWeight(next.weightKg)} kg"
        else -> "${formatWeight(log.weightKg)} → ${formatWeight(next.weightKg)} kg"
    }
    ExerciseLine(log.exercise.label, result, value)
}
@Composable
fun HistoryScreen(state: AppState, onBack: () -> Unit) {
    val newestFirst = state.history.asReversed()
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        ScreenHeader(title = "History", actions = listOf("Home" to onBack))
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (newestFirst.isEmpty()) {
                item { Text("No trainings yet. They appear here when you finish them.") }
            }
            items(newestFirst) { HistoryCard(it) }
        }
    }
}

@Composable
private fun HistoryCard(workout: Workout) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column {
                workout.finishedAt?.let {
                    Text(
                        formatDate(it),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(workout.label, style = MaterialTheme.typography.titleLarge)
            }
            workout.exercises.forEach { log ->
                val done = log.sets.count { it == SetResult.DONE }
                Column {
                    DoseLine(log.exercise, log.weightKg, log.sets.size, log.amount)
                    Text(
                        log.sets.joinToString("  ") { it.symbol },
                        modifier = Modifier.semantics {
                            contentDescription = "${log.exercise.label}: $done of ${log.sets.size} sets done"
                        },
                    )
                }
            }
        }
    }
}
private val SetResult.symbol: String
    get() = when (this) {
        SetResult.PENDING -> "–"
        SetResult.DONE -> "✓"
        SetResult.FAILED -> "✕"
    }

private val DATE_FORMAT = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ENGLISH)

/** For example "Mon 28 Dec 2026". */
fun formatDate(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    DATE_FORMAT.format(Instant.ofEpochMilli(epochMillis).atZone(zone))
