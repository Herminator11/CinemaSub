package com.cinemasub.app.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cinemasub.app.R
import com.cinemasub.app.ui.AppTheme
import com.cinemasub.app.ui.formatOffset
import com.cinemasub.app.ui.theme.CinemaType

/** Offset-Schritte: links zurück, rechts vor; in zwei Zeilen, damit jeder Knopf 48 dp breit bleibt (P-A2). */
private val STEPS_BACK = listOf(R.string.player_step_minus_5s to -5000L, R.string.player_step_minus_1s to -1000L, R.string.player_step_minus_01s to -100L)
private val STEPS_FORWARD = listOf(R.string.player_step_plus_01s to 100L, R.string.player_step_plus_1s to 1000L, R.string.player_step_plus_5s to 5000L)

/**
 * Sync-Tab: Offset mit Schritten (Halten wiederholt), Zurücksetzen des Offsets, Kino-Helligkeit, Bildschirm an.
 * Positiver Offset = Untertitel erscheinen früher; der Hinweis sagt das in Nutzersprache (E1). Die Schriftgröße
 * steht seit Phase 6 im Tab „Darstellung“.
 */
@Composable
internal fun SyncTab(state: PlayerUiState, actions: PlayerActions) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val offsetLabel = stringResource(R.string.player_offset_label)
        Text(
            formatOffset(state.offsetMs),
            Modifier.fillMaxWidth().semantics { contentDescription = offsetLabel; stateDescription = formatOffset(state.offsetMs) },
            textAlign = TextAlign.Center, style = CinemaType.monoValue,
            color = if (state.offsetMs != 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
        Text(
            stringResource(R.string.player_sync_hint), Modifier.fillMaxWidth(),
            style = CinemaType.captionSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
        StepRow(STEPS_BACK, actions.adjustOffset)
        StepRow(STEPS_FORWARD, actions.adjustOffset)
        TextButton(
            onClick = { actions.setOffset(0) }, enabled = state.offsetMs != 0L,
            shape = MaterialTheme.shapes.small, modifier = Modifier.align(Alignment.CenterHorizontally),
        ) { Text(stringResource(R.string.player_offset_reset)) }
        HorizontalDivider(color = AppTheme.Hairline)

        BrightnessRow(state.brightness, actions.setBrightness)
        Row(
            Modifier.fillMaxWidth()
                .toggleable(value = state.keepScreenOn, role = Role.Switch, onValueChange = actions.setKeepScreenOn)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.player_keep_screen_on), Modifier.weight(1f))
            Switch(checked = state.keepScreenOn, onCheckedChange = null)
        }
    }
}

@Composable
private fun StepRow(steps: List<Pair<Int, Long>>, onStep: (Long) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        steps.forEach { (label, delta) ->
            HoldRepeatButton(onStep = { onStep(delta) }, Modifier.weight(1f)) {
                Text(stringResource(label), maxLines = 1)
            }
        }
    }
}

@Composable
private fun BrightnessRow(brightness: Int, onChange: (Int) -> Unit) {
    val label = stringResource(R.string.player_brightness_label)
    val value = stringResource(R.string.player_brightness_value, brightness)
    Text(stringResource(R.string.player_brightness, brightness), Modifier.clearAndSetSemantics {})
    Slider(
        value = brightness.toFloat(), onValueChange = { onChange(it.toInt()) }, valueRange = 1f..100f,
        modifier = Modifier.semantics { contentDescription = label; stateDescription = value },
    )
}
