package com.cinemasub.app.ui.player

import androidx.compose.ui.res.stringResource
import com.cinemasub.app.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cinemasub.app.ui.formatSpeed
import com.cinemasub.app.ui.theme.CinemaType
import com.cinemasub.app.ui.theme.PlayerColors
import kotlinx.coroutines.delay

/**
 * Sprünge per Doppeltippen summieren sich wie bei YouTube: Jeder weitere Tipp in kurzer Folge springt erneut
 * in dieselbe Richtung, die Anzeige zeigt die Summe.
 */
@Stable
internal class SkipStreak {
    var direction by mutableIntStateOf(0)
        private set
    var total by mutableIntStateOf(0)
        private set
    /** Zählt jeden Sprung, damit die Anzeige auch bei gleicher Summe neu erscheint. */
    var flashId by mutableIntStateOf(0)
        private set
    private var at = 0L

    fun register(dir: Int, step: Int, now: Long = System.currentTimeMillis()) {
        total = if (dir == direction && now - at < PlayerTiming.STREAK_WINDOW_MS) total + step else step
        direction = dir
        at = now
        flashId++
    }

    /** Ein einfacher Tipp kurz nach einem Sprung setzt die Serie fort. */
    fun continues(now: Long = System.currentTimeMillis()) = direction != 0 && now - at < PlayerTiming.STREAK_TAP_MS
}

/** Kreis links oder rechts mit Sprungsymbol und Summe, solange der letzte Sprung frisch ist. */
@Composable
internal fun SkipFlash(streak: SkipStreak, skipSeconds: Int, modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(streak.flashId) {
        if (streak.flashId == 0) return@LaunchedEffect
        visible = true; delay(PlayerTiming.FLASH_MS); visible = false
    }
    val back = streak.direction < 0
    AnimatedVisibility(visible && streak.direction != 0, modifier, enter = fadeIn(), exit = fadeOut()) {
        Surface(Modifier.padding(horizontal = 28.dp).size(96.dp), shape = CircleShape, color = PlayerColors.skipFlash, contentColor = PlayerColors.onScrim) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(skipIcon(back, skipSeconds), null, Modifier.size(34.dp))
                Text(stringResource(R.string.player_skip_amount, if (back) "−" else "+", streak.total), style = CinemaType.monoBody)
            }
        }
    }
}

/** Plakette oben, solange per Halten schneller läuft (P-U3: Symbol statt „▶▶"). */
@Composable
internal fun BoostPill(visible: Boolean, boostSpeed: Float, modifier: Modifier = Modifier) {
    AnimatedVisibility(visible, modifier, enter = fadeIn(), exit = fadeOut()) {
        Surface(shape = MaterialTheme.shapes.large, color = PlayerColors.pill, contentColor = PlayerColors.onScrim) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.FastForward, null, Modifier.size(18.dp))
                Text(formatSpeed(boostSpeed), Modifier.padding(start = 8.dp), style = CinemaType.monoStrong)
            }
        }
    }
}

/** Helligkeitswert links, kurz nach jeder Änderung per Wischen (P-U4: Symbol statt „☀"). */
@Composable
internal fun BrightnessHud(changedAt: Long, brightness: Int, modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(changedAt) {
        if (changedAt == 0L) return@LaunchedEffect
        visible = true; delay(PlayerTiming.HUD_MS); visible = false
    }
    AnimatedVisibility(visible, modifier, enter = fadeIn(), exit = fadeOut()) {
        Surface(shape = MaterialTheme.shapes.small, color = PlayerColors.hudSurface, contentColor = PlayerColors.onScrim) {
            Row(Modifier.padding(12.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.LightMode, null, Modifier.size(20.dp))
                Text(stringResource(R.string.player_brightness_value, brightness), Modifier.padding(start = 8.dp), style = CinemaType.bodyXLarge)
            }
        }
    }
}
