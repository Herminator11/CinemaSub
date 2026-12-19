package com.cinemasub.app.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cinemasub.app.R

/** Vorgaben für den Start-Timer in Minuten. */
private val TIMER_MINUTES = listOf(5, 10, 15, 20, 25, 30)

/** „Film beginnt in …": startet die Uhr automatisch nach der Werbung. Minuten-Knöpfe als Chips (P-M12). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TimerDialog(onStart: (Int) -> Unit, onDismiss: () -> Unit) {
    var custom by remember { mutableStateOf("") }
    val customMinutes = custom.toIntOrNull()?.takeIf { it > 0 }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(stringResource(R.string.player_timer_title), style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.player_timer_text),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TIMER_MINUTES.forEach { m ->
                        AssistChip(onClick = { onStart(m) }, label = { Text(stringResource(R.string.player_timer_minutes, m)) })
                    }
                }
                OutlinedTextField(
                    value = custom, onValueChange = { custom = it.filter(Char::isDigit).take(3) },
                    label = { Text(stringResource(R.string.player_timer_custom)) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
        },
        confirmButton = {
            TextButton(shape = MaterialTheme.shapes.small, onClick = { customMinutes?.let(onStart) }, enabled = customMinutes != null) {
                Text(stringResource(R.string.player_timer_start))
            }
        },
        dismissButton = {
            TextButton(shape = MaterialTheme.shapes.small, onClick = onDismiss) { Text(stringResource(R.string.player_cancel)) }
        },
    )
}
