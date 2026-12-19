package com.cinemasub.app.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import com.cinemasub.app.ui.AppTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TimerDialog(onStart: (Int) -> Unit, onDismiss: () -> Unit) {
    var custom by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppTheme.DarkSurface,
        title = { Text("FILM BEGINNT IN …", style = MaterialTheme.typography.headlineSmall, color = AppTheme.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Die Uhr startet automatisch – ideal für die Werbung vor dem Film.",
                    style = MaterialTheme.typography.bodyMedium, color = AppTheme.TextSecondary,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 20, 25, 30).forEach { m -> CinemaButton("$m min", { onStart(m) }, minWidth = 72.dp) }
                }
                OutlinedTextField(
                    value = custom, onValueChange = { custom = it.filter(Char::isDigit).take(3) },
                    label = { Text("Eigene Minuten") }, singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                )
            }
        },
        confirmButton = {
            TextButton(shape = MaterialTheme.shapes.small, onClick = { custom.toIntOrNull()?.takeIf { it > 0 }?.let(onStart) }, enabled = custom.toIntOrNull()?.let { it > 0 } == true) {
                Text("Starten")
            }
        },
        dismissButton = { TextButton(shape = MaterialTheme.shapes.small, onClick = onDismiss) { Text("Abbrechen") } },
    )
}
