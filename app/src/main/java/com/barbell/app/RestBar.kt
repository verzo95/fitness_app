package com.barbell.app

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** The countdown at the bottom of the workout screen. */
@Composable
fun RestBar(endsAt: Long, onDismiss: () -> Unit) {
    var remaining by remember(endsAt) { mutableLongStateOf(endsAt - System.currentTimeMillis()) }
    LaunchedEffect(endsAt) {
        while (remaining > 0) {
            delay(250)
            remaining = endsAt - System.currentTimeMillis()
        }
    }
    val over = remaining <= 0
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                // Rounded up, so it shows 0:01 until the rest is really over.
                if (over) "Rest is over" else "Rest ${formatDuration(((remaining + 999) / 1000).toInt())}",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f).padding(vertical = 12.dp),
            )
            TextButton(onClick = onDismiss) { Text(if (over) "Close" else "Skip") }
        }
    }
}

/** 150 becomes "2:30". */
fun formatDuration(seconds: Int): String =
    "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
