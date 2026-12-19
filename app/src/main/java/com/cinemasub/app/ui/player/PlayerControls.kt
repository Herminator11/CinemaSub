package com.cinemasub.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cinemasub.app.ui.formatClock
import com.cinemasub.app.ui.formatSpeed
import com.cinemasub.app.ui.theme.CinemaType
import com.cinemasub.app.ui.theme.PlayerColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun TopBar(title: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Zurück", onBack)
        Text(
            title, Modifier.weight(1f).padding(horizontal = 8.dp),
            style = CinemaType.bodyXLarge, fontWeight = FontWeight.SemiBold, color = PlayerColors.onScrim,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BottomControls(
    vm: PlayerViewModel, running: Boolean, filmMs: Long, speed: Float,
    countdownActive: Boolean, skipSeconds: Int, onTimer: () -> Unit,
    onTouch: () -> Unit, onSpeed: () -> Unit, onSync: () -> Unit, onRotate: () -> Unit, onLock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(formatClock(filmMs), style = CinemaType.monoClock, color = PlayerColors.onScrim)
            Slider(
                value = (filmMs.toFloat() / vm.lengthMs).coerceIn(0f, 1f),
                onValueChange = { vm.seekTo((it * vm.lengthMs).toLong()); onTouch() },
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                colors = SliderDefaults.colors(thumbColor = PlayerColors.onScrim, activeTrackColor = PlayerColors.onScrim, inactiveTrackColor = PlayerColors.controlFillStrong),
            )
            Text(formatClock(vm.lengthMs), style = CinemaType.monoClock, color = PlayerColors.onScrimSoft)
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
        ) {
            RepeatIconButton(skipIcon(true, skipSeconds), "$skipSeconds Sekunden zurück", { vm.seekBy(-skipSeconds * 1000L); onTouch() })
            Box(
                Modifier.size(68.dp).clip(CircleShape).background(PlayerColors.onScrim).clickable { vm.togglePlay(); onTouch() },
                contentAlignment = Alignment.Center,
            ) { Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (running) "Pause" else "Start", tint = PlayerColors.screen, modifier = Modifier.size(40.dp)) }
            RepeatIconButton(skipIcon(false, skipSeconds), "$skipSeconds Sekunden vor", { vm.seekBy(skipSeconds * 1000L); onTouch() })
        }
        FlowRow(
            Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LabeledChip(Icons.Rounded.Timer, if (countdownActive) "Timer aus" else "Timer", onTimer)
            LabeledChip(Icons.Rounded.Speed, formatSpeed(speed), onSpeed)
            LabeledChip(Icons.Rounded.Tune, "Sync", onSync)
            LabeledChip(Icons.Rounded.ScreenRotation, "Drehen", onRotate)
            LabeledChip(Icons.Rounded.Lock, "Sperren", onLock)
        }
    }
}

@Composable
private fun RoundIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, description, tint = PlayerColors.onScrim, modifier = Modifier.size(26.dp))
    }
}

/** Rundes Symbol, das bei gedrückt halten wiederholt auslöst. */
@Composable
private fun RepeatIconButton(icon: ImageVector, description: String, onAction: () -> Unit) {
    val scope = rememberCoroutineScope()
    val action by rememberUpdatedState(onAction)
    var pressed by remember { mutableStateOf(false) }
    Box(
        Modifier.size(52.dp).clip(CircleShape).background(if (pressed) PlayerColors.controlFillStrong else PlayerColors.controlFill)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown().consume()
                    pressed = true
                    action()
                    val job = scope.launch {
                        delay(400)
                        var n = 0
                        while (true) { action(); n++; delay(if (n < 8) 120 else 60) }
                    }
                    waitForUpOrCancellation()
                    job.cancel()
                    pressed = false
                }
            },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, tint = PlayerColors.onScrim, modifier = Modifier.size(30.dp)) }
}

@Composable
private fun LabeledChip(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier.clip(MaterialTheme.shapes.large).background(PlayerColors.controlFill).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, null, tint = PlayerColors.onScrim, modifier = Modifier.size(18.dp))
        Text(label, style = CinemaType.caption, fontWeight = FontWeight.Medium, color = PlayerColors.onScrim, maxLines = 1)
    }
}
