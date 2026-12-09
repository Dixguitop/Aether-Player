package com.aetherplayer.music.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aetherplayer.music.R
import com.aetherplayer.music.util.TimeFormat

private val PRESET_MINUTES = listOf(5, 10, 15, 30, 45, 60, 90)

@Composable
fun SleepTimerDialog(
    remainingMs: Long,
    onStart: (Int) -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.sleep_timer_title)) },
        text = {
            Column {
                Text(
                    text = if (remainingMs > 0L) {
                        stringResource(R.string.sleep_timer_active, TimeFormat.duration(remainingMs))
                    } else {
                        stringResource(R.string.sleep_timer_hint)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                PRESET_MINUTES.forEach { minutes ->
                    Text(
                        text = stringResource(R.string.sleep_timer_minutes, minutes),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onStart(minutes)
                                onDismiss()
                            }
                            .padding(vertical = 12.dp)
                    )
                }
            }
        },
        confirmButton = {
            if (remainingMs > 0L) {
                TextButton(onClick = {
                    onCancelTimer()
                    onDismiss()
                }) {
                    Text(stringResource(R.string.sleep_timer_cancel))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
