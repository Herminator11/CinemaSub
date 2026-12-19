package com.cinemasub.app.ui.player

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.cinemasub.app.R
import com.cinemasub.app.ui.formatSpeed

/*
 * Chips der Player-Steuerung (P-M2): Material-Chips mit 48 dp Trefferfläche und Rolle.
 * Dunkle Füllung statt Rahmen, damit sie auf dem Verlauf lesbar bleiben; Cyan nur, wenn ein Wert vom Standard
 * abweicht (Tempo ≠ 1×, Offset ≠ 0) oder der Timer läuft.
 */

@Composable
private fun ControlChip(icon: ImageVector, label: String, onClick: () -> Unit, highlighted: Boolean = false, iconDescription: String? = null) {
    val scheme = MaterialTheme.colorScheme
    val content = if (highlighted) scheme.primary else scheme.onSecondaryContainer
    AssistChip(
        onClick = onClick,
        label = { Text(label, maxLines = 1) },
        leadingIcon = { Icon(icon, iconDescription, Modifier.size(AssistChipDefaults.IconSize)) },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = scheme.secondaryContainer, labelColor = content, leadingIconContentColor = content,
        ),
        border = null,
    )
}

/** Timer als Umschalter: ausgewählt, solange der Countdown läuft; ein Tipp beendet ihn dann. */
@Composable
internal fun TimerChip(active: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    FilterChip(
        selected = active,
        onClick = onClick,
        label = { Text(stringResource(if (active) R.string.player_timer_off else R.string.player_timer), maxLines = 1) },
        leadingIcon = { Icon(Icons.Rounded.Timer, null, Modifier.size(FilterChipDefaults.IconSize)) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = scheme.secondaryContainer,
            labelColor = scheme.onSecondaryContainer,
            iconColor = scheme.onSecondaryContainer,
            selectedContainerColor = scheme.primaryContainer,
            selectedLabelColor = scheme.onPrimaryContainer,
            selectedLeadingIconColor = scheme.onPrimaryContainer,
        ),
        border = null,
    )
}

/** Zeigt das aktuelle Tempo; TalkBack liest „Wiedergabegeschwindigkeit, 1×". */
@Composable
internal fun SpeedChip(speed: Float, onClick: () -> Unit) = ControlChip(
    Icons.Rounded.Speed, formatSpeed(speed), onClick, highlighted = speed != 1f,
    iconDescription = stringResource(R.string.player_speed_label),
)

@Composable
internal fun SyncChip(offsetMs: Long, onClick: () -> Unit) =
    ControlChip(Icons.Rounded.Tune, stringResource(R.string.player_sync), onClick, highlighted = offsetMs != 0L)

@Composable
internal fun RotateChip(onClick: () -> Unit, iconOnly: Boolean = false) =
    if (iconOnly) ControlIcon(Icons.Rounded.ScreenRotation, stringResource(R.string.player_rotate), onClick)
    else ControlChip(Icons.Rounded.ScreenRotation, stringResource(R.string.player_rotate), onClick)

@Composable
internal fun LockChip(onClick: () -> Unit, iconOnly: Boolean = false) =
    if (iconOnly) ControlIcon(Icons.Rounded.Lock, stringResource(R.string.player_lock), onClick)
    else ControlChip(Icons.Rounded.Lock, stringResource(R.string.player_lock), onClick)

/** Schmales Querformat: Symbolknopf mit Beschriftung für TalkBack, gleiche Füllung wie die Chips. */
@Composable
private fun ControlIcon(icon: ImageVector, label: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    FilledTonalIconButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = scheme.secondaryContainer, contentColor = scheme.onSecondaryContainer,
        ),
    ) { Icon(icon, label) }
}
