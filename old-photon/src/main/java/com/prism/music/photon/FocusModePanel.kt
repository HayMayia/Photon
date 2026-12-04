package com.prism.music.photon

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Deliberate navigation replaces the recommendation feed; timer uses monotonic time. */
@Composable
internal fun FocusModePanel(enabled: Boolean, change: (Boolean) -> Unit,
    search: () -> Unit, subscriptions: () -> Unit, saved: () -> Unit) {
    var deadline by rememberSaveable { mutableLongStateOf(0L) }
    var remaining by remember { mutableLongStateOf(0L) }
    LaunchedEffect(enabled, deadline) {
        if (!enabled) { deadline = 0; remaining = 0; return@LaunchedEffect }
        while (deadline > 0) {
            remaining = (deadline - android.os.SystemClock.elapsedRealtime()).coerceAtLeast(0)
            if (remaining == 0L) { deadline = 0; break }
            delay(1000)
        }
    }
    Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Focus mode", style = MaterialTheme.typography.titleLarge)
                    Text(if (enabled) "No recommendations. No Shorts." else "Make room for what matters.", style = MaterialTheme.typography.bodySmall)
                }
                Switch(enabled, change)
            }
            if (enabled) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = search) { Text("Search") }
                    OutlinedButton(onClick = subscriptions) { Text("Subscriptions") }
                }
                TextButton(onClick = saved) { Text("Saved library & playlists") }
                Text(if (deadline > 0) "Study session · ${remaining / 60000}:${(remaining / 1000 % 60).toString().padStart(2, '0')}" else "Choose a 25-minute study session")
                TextButton(onClick = { deadline = if (deadline > 0) 0 else android.os.SystemClock.elapsedRealtime() + 25 * 60_000L }) {
                    Text(if (deadline > 0) "End session" else "Start 25 minutes")
                }
            }
        }
    }
}
