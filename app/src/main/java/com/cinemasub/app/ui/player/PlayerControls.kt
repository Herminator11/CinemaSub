package com.cinemasub.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cinemasub.app.R
import com.cinemasub.app.ui.formatClock
import com.cinemasub.app.ui.theme.CinemaType
import com.cinemasub.app.ui.theme.PlayerColors

/** Eingaben der eingeblendeten Steuerung. */
internal class ControlsCallbacks(
    val onBack: () -> Unit,
    val onTogglePlay: () -> Unit,
    val onSkip: (direction: Int) -> Unit,
    val onSeekTo: (Long) -> Unit,
    val onTimer: () -> Unit,
    val onSpeed: () -> Unit,
    val onSync: () -> Unit,
    val onRotate: () -> Unit,
    val onLock: () -> Unit,
)

/**
 * Steuerung als Overlay über der Untertitelebene: Verlauf oben mit Titel, Verlauf unten mit Zeitstrahl,
 * Start/Pause, Sprüngen und Chips. Im Querformat ([compact]) stehen Chips und Sprünge in einer Zeile.
 */
@Composable
internal fun ControlsOverlay(
    state: PlayerUiState,
    filmMs: () -> Long,
    compact: Boolean,
    callbacks: ControlsCallbacks,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        Box(
            Modifier.align(Alignment.TopCenter).fillMaxWidth().height(PlayerLayout.topScrim)
                .background(Brush.verticalGradient(listOf(PlayerColors.scrimTop, Color.Transparent))),
        )
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(PlayerLayout.bottomScrim(compact))
                .background(Brush.verticalGradient(listOf(Color.Transparent, PlayerColors.scrimStrong))),
        )
        TopBar(state.title, callbacks.onBack, Modifier.align(Alignment.TopCenter))
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 16.dp, vertical = if (compact) 4.dp else 8.dp)) {
            SeekBar(filmMs, state.lengthMs, callbacks.onSeekTo)
            if (compact) {
                CompactRow(state, callbacks)
            } else {
                Transport(state, callbacks, Modifier.fillMaxWidth().padding(vertical = 4.dp))
                ChipRow(state, callbacks)
            }
        }
    }
}

/**
 * Querformat: Chips links, Transport, Chips rechts in einer Zeile. Die Gruppen nehmen ihre eigene Breite statt
 * gleicher Hälften, sonst schnitt die linke (drei Chips) „Sync“ ab (Gerätetest 20.12., 780 dp). Unter
 * [PlayerLayout.compactRowMinWidth] werden Drehen und Sperren zu Symbolknöpfen.
 */
@Composable
private fun CompactRow(state: PlayerUiState, callbacks: ControlsCallbacks) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val iconOnly = maxWidth < PlayerLayout.compactRowMinWidth
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TimerChip(state.countdownActive, callbacks.onTimer)
                SpeedChip(state.speed, callbacks.onSpeed)
                SyncChip(state.offsetMs, callbacks.onSync)
            }
            Transport(state, callbacks, Modifier.padding(horizontal = 12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RotateChip(callbacks.onRotate, iconOnly)
                LockChip(callbacks.onLock, iconOnly)
            }
        }
    }
}

@Composable
private fun TopBar(title: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.player_back), Modifier.size(26.dp))
        }
        Text(
            title, Modifier.weight(1f).padding(horizontal = 8.dp),
            style = CinemaType.bodyXLarge, fontWeight = FontWeight.SemiBold, color = PlayerColors.onScrim,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Zeitstrahl mit Beschriftung „Filmposition" und der Zeit als Zustand statt Prozent (P-A6); liest die Filmzeit selbst (P-E5). */
@Composable
private fun SeekBar(filmMs: () -> Long, lengthMs: Long, onSeekTo: (Long) -> Unit) {
    val now = filmMs()
    val label = stringResource(R.string.player_seek_label)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(formatClock(now), Modifier.clearAndSetSemantics {}, style = CinemaType.monoClock, color = PlayerColors.onScrim)
        Slider(
            value = (now.toFloat() / lengthMs).coerceIn(0f, 1f),
            onValueChange = { onSeekTo((it * lengthMs).toLong()) },
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp).semantics {
                contentDescription = label
                stateDescription = formatClock(now)
            },
        )
        Text(formatClock(lengthMs), style = CinemaType.monoClock, color = PlayerColors.onScrimSoft)
    }
}

/** Sprung zurück, Start/Pause, Sprung vor. Start/Pause ist die Hauptaktion in Akzentfarbe statt weißem Kreis (P-M4, P-N4). */
@Composable
private fun Transport(state: PlayerUiState, callbacks: ControlsCallbacks, modifier: Modifier = Modifier) {
    val seconds = state.settings.skipSeconds
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        HoldRepeatIconButton(onStep = { callbacks.onSkip(-1) }, Modifier.size(PlayerLayout.skipButton)) {
            Icon(skipIcon(true, seconds), stringResource(R.string.player_skip_back, seconds), Modifier.size(30.dp))
        }
        FilledIconButton(onClick = callbacks.onTogglePlay, modifier = Modifier.size(PlayerLayout.playButton)) {
            Icon(
                if (state.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                stringResource(if (state.running) R.string.player_pause else R.string.player_play),
                Modifier.size(40.dp),
            )
        }
        HoldRepeatIconButton(onStep = { callbacks.onSkip(1) }, Modifier.size(PlayerLayout.skipButton)) {
            Icon(skipIcon(false, seconds), stringResource(R.string.player_skip_forward, seconds), Modifier.size(30.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipRow(state: PlayerUiState, callbacks: ControlsCallbacks) {
    FlowRow(
        Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        TimerChip(state.countdownActive, callbacks.onTimer)
        SpeedChip(state.speed, callbacks.onSpeed)
        SyncChip(state.offsetMs, callbacks.onSync)
        RotateChip(callbacks.onRotate)
        LockChip(callbacks.onLock)
    }
}
