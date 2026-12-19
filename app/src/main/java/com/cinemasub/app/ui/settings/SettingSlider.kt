package com.cinemasub.app.ui.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription

/**
 * Slider mit lokalem Zwischenwert: Beim Ziehen ändert sich nur die Anzeige,
 * gespeichert wird erst am Ende der Geste ([onFinished], S-F5).
 * [label] zeigt den aktuellen Wert, [stateText] ist die Ansage für TalkBack (S-A2).
 */
@Composable
internal fun SettingSlider(
    value: Int, range: IntRange, steps: Int,
    label: @Composable (Int) -> String, stateText: @Composable (Int) -> String,
    onFinished: (Int) -> Unit,
) {
    var local by remember(value) { mutableFloatStateOf(value.toFloat()) }
    val shown = local.toInt()
    val labelText = label(shown)
    val stateDesc = stateText(shown)
    Label(labelText, Modifier.clearAndSetSemantics {}) // Ansage trägt der Slider (keine Doppelansage)
    Slider(
        value = local, onValueChange = { local = it }, onValueChangeFinished = { onFinished(local.toInt()) },
        valueRange = range.first.toFloat()..range.last.toFloat(), steps = steps,
        modifier = Modifier.semantics {
            contentDescription = labelText.trim()
            stateDescription = stateDesc
        },
        colors = SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.primary,
            activeTrackColor = MaterialTheme.colorScheme.primary,
            inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
            activeTickColor = MaterialTheme.colorScheme.onPrimary,
            inactiveTickColor = MaterialTheme.colorScheme.surface,
        ),
    )
}
