package com.barbell.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Shown right after finishing: what each exercise will weigh next time, and why. */
@Composable
fun SummaryScreen(state: AppState, onBack: () -> Unit) {
    val workout = state.history.last()
    val earlier = state.history.dropLast(1)
    ScreenColumn(title = "Training saved", actions = emptyList()) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Next time", style = MaterialTheme.typography.titleLarge)
                workout.exercises.forEach { log ->
                    SummaryLine(log, earlier, state.settingsFor(log.exercise).weightKg)
                }
            }
        }
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Done") }
    }
}

@Composable
private fun SummaryLine(log: ExerciseLog, earlier: List<Workout>, newWeightKg: Double) {
    val result = if (log.succeeded) {
        "All sets done"
    } else {
        "Failed ${failureCount(log, earlier)} of $FAILURES_BEFORE_DECREASE"
    }
    val weight = if (newWeightKg == log.weightKg) {
        "${formatWeight(newWeightKg)} kg"
    } else {
        "${formatWeight(log.weightKg)} → ${formatWeight(newWeightKg)} kg"
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(log.exercise.label, style = MaterialTheme.typography.bodyLarge)
            Text(
                result,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(weight, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun HistoryScreen(state: AppState, onBack: () -> Unit) {
    val entries = remember(state.history, state.plyo.history) { historyEntries(state) }
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        ScreenHeader(title = "History", actions = listOf("Home" to onBack))
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (entries.isEmpty()) {
                item { Text("No trainings yet. They appear here when you finish them.") }
            }
            items(entries) { HistoryCard(it) }
        }
    }
}

private class HistoryLine(val name: String, val detail: String, val value: String, val sets: List<SetResult>)

private class HistoryEntry(val title: String, val finishedAt: Long?, val lines: List<HistoryLine>)

/** Barbell and plyometric trainings together, with the newest first. */
private fun historyEntries(state: AppState): List<HistoryEntry> {
    val barbell = state.history.map { workout ->
        HistoryEntry(
            workout.training.label,
            workout.finishedAt,
            workout.exercises.map {
                HistoryLine(it.exercise.label, "${it.sets.size} × ${it.reps}", "${formatWeight(it.weightKg)} kg", it.sets)
            },
        )
    }
    val plyo = state.plyo.history.map { workout ->
        HistoryEntry(
            workout.day.label,
            workout.finishedAt,
            workout.exercises.map {
                HistoryLine(
                    it.exercise.label,
                    it.exercise.level.label,
                    doseText(it.exercise, it.sets.size, it.amount),
                    it.sets,
                )
            },
        )
    }
    return (barbell + plyo).asReversed().sortedByDescending { it.finishedAt }
}

@Composable
private fun HistoryCard(entry: HistoryEntry) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column {
                entry.finishedAt?.let {
                    Text(
                        formatDate(it),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(entry.title, style = MaterialTheme.typography.titleLarge)
            }
            entry.lines.forEach { line ->
                val done = line.sets.count { it == SetResult.DONE }
                Column {
                    ExerciseLine(line.name, line.detail, line.value)
                    Text(
                        line.sets.joinToString("  ") { it.symbol },
                        modifier = Modifier.semantics {
                            contentDescription = "${line.name}: $done of ${line.sets.size} sets done"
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
