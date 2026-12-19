package com.cinemasub.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cinemasub.app.ui.AppTheme
import com.cinemasub.app.ui.formatOffset
import com.cinemasub.app.ui.formatSpeed
import com.cinemasub.app.ui.theme.CinemaType
import com.cinemasub.app.ui.theme.PlayerColors
import com.cinemasub.app.ui.theme.top
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ControlBg = AppTheme.DarkSurface2

@Composable
internal fun SpeedPanel(current: Float, onPick: (Float) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().clip(MaterialTheme.shapes.large.top())
            .background(AppTheme.DarkSurface).clickable(enabled = false) {}.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Wiedergabegeschwindigkeit", style = CinemaType.panelTitle, color = PlayerColors.onScrim)
        SPEEDS.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { v ->
                    CinemaButton(formatSpeed(v), { onPick(v) }, highlighted = v == current, minWidth = 36.dp, modifier = Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
internal fun SettingsPanel(
    vm: PlayerViewModel, offsetMs: Long, fontSize: Int, brightness: Int, keepOn: Boolean, speed: Float,
    onClose: () -> Unit, modifier: Modifier,
) {
    Column(
        modifier.fillMaxWidth().clip(MaterialTheme.shapes.large.top())
            .background(AppTheme.DarkSurface).clickable(enabled = false) {}
            .verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("SYNCHRONISATION", Modifier.weight(1f), style = CinemaType.panelTitleWide, color = AppTheme.TextPrimary)
            CinemaButton("Fertig", onClose)
        }
        Text(formatOffset(offsetMs), Modifier.fillMaxWidth(), textAlign = TextAlign.Center, style = CinemaType.monoValue, color = AppTheme.Accent)
        Text(
            "Verschiebt die Untertitel gegenüber der Filmzeit. Positiv = Untertitel erscheinen früher.",
            style = CinemaType.captionSmall, color = AppTheme.TextSecondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("−5 s" to -5000L, "−1 s" to -1000L, "−0,1" to -100L, "+0,1" to 100L, "+1 s" to 1000L, "+5 s" to 5000L)
                .forEach { (label, delta) ->
                    RepeatButton(label, { vm.adjustOffset(delta) }, Modifier.weight(1f), minWidth = 0.dp, hPad = 2.dp)
                }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            CinemaButton("Offset zurücksetzen", { vm.setOffset(0) })
        }
        HorizontalDivider(color = AppTheme.Hairline)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Schriftgröße  $fontSize", Modifier.weight(1f))
            CinemaButton("A−", { vm.setFontSize(fontSize - 4) }, minWidth = 56.dp)
            Spacer(Modifier.width(8.dp))
            CinemaButton("A+", { vm.setFontSize(fontSize + 4) }, minWidth = 56.dp)
        }
        Text("Kino-Helligkeit  $brightness %")
        Slider(
            value = brightness.toFloat(), onValueChange = { vm.setBrightness(it.toInt()) }, valueRange = 1f..100f,
            colors = SliderDefaults.colors(thumbColor = AppTheme.Accent, activeTrackColor = AppTheme.Accent, inactiveTrackColor = AppTheme.DarkSurface2),
        )
        Text("Geschwindigkeit")
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SPEEDS.forEach { s ->
                CinemaButton(formatSpeed(s), { vm.setSpeed(s) }, highlighted = s == speed, minWidth = 56.dp)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Bildschirm bleibt an", Modifier.weight(1f))
            Switch(
                checked = keepOn, onCheckedChange = { vm.setKeepScreenOn(it) },
                colors = SwitchDefaults.colors(checkedThumbColor = AppTheme.DarkBg, checkedTrackColor = AppTheme.Accent),
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
internal fun CinemaButton(
    label: String, onClick: () -> Unit, modifier: Modifier = Modifier, highlighted: Boolean = false, minWidth: androidx.compose.ui.unit.Dp = 64.dp,
) {
    Box(
        modifier.widthIn(min = minWidth).clip(MaterialTheme.shapes.small)
            .background(if (highlighted) AppTheme.Accent else ControlBg)
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1,
            color = if (highlighted) AppTheme.DarkBg else AppTheme.TextPrimary,
        )
    }
}

/** Button, der bei gedrückt halten wiederholt auslöst. */
@Composable
private fun RepeatButton(label: String, onAction: () -> Unit, modifier: Modifier = Modifier, minWidth: androidx.compose.ui.unit.Dp = 64.dp, hPad: androidx.compose.ui.unit.Dp = 12.dp) {
    val scope = rememberCoroutineScope()
    val action by rememberUpdatedState(onAction)
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier.widthIn(min = minWidth).heightIn(min = 48.dp).clip(MaterialTheme.shapes.small)
            .background(if (pressed) PlayerColors.controlPressed else ControlBg)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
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
            }
            .padding(horizontal = hPad, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, color = AppTheme.TextPrimary) }
}
