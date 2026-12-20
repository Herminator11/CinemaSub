package com.cinemasub.app.ui.player

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cinemasub.app.R
import com.cinemasub.app.ui.formatSpeed
import kotlin.math.abs

/** Was die Gestenebene auslöst; jede Geste hat dieselbe Wirkung wie ihre TalkBack-Aktion. */
internal class GestureCallbacks(
    val onTap: () -> Unit,
    val onSkip: (direction: Int) -> Unit,
    val onTogglePlay: () -> Unit,
    val onBoost: (on: Boolean) -> Unit,
    val onSeekBy: (Long) -> Unit,
    val onBrightness: (Int) -> Unit,
)

/** Schritt der TalkBack-Aktionen „Heller"/„Dunkler" in Prozentpunkten. */
private const val BRIGHTNESS_STEP = 10
/** Ab dieser Wegstrecke steht fest, ob horizontal (Spulen) oder vertikal (Helligkeit) gewischt wird. */
private const val AXIS_SLOP_PX = 8f

/**
 * Gestenebene über der Untertitelfläche (berechtigte Ausnahme laut CLAUDE.md, P-M8):
 * Tippen = Steuerung ein/aus; Doppeltippen links/rechts = Sprung zurück/vor (weiteres Tippen addiert),
 * Doppeltippen Mitte = Start/Pause; Halten = schneller (Boost); Wischen horizontal = Spulen, links vertikal = Helligkeit.
 *
 * TalkBack-Alternativen (E5, P-A5): Doppeltippen der Fläche schaltet die Steuerung um; Sprünge, Start/Pause,
 * Boost und Helligkeit sind als Aktionen erreichbar.
 */
@Composable
internal fun GestureLayer(
    controlsVisible: Boolean,
    running: Boolean,
    boosting: Boolean,
    brightness: Int,
    skipSeconds: Int,
    boostSpeed: Float,
    swipeStepDp: Int,
    callbacks: GestureCallbacks,
    modifier: Modifier = Modifier,
) {
    val cb by rememberUpdatedState(callbacks)
    val currentBrightness by rememberUpdatedState(brightness)
    val stepSeconds by rememberUpdatedState(skipSeconds)
    val stepDp by rememberUpdatedState(swipeStepDp)
    val haptics by rememberUpdatedState(LocalHapticFeedback.current)

    val toggleLabel = stringResource(if (controlsVisible) R.string.player_controls_hide else R.string.player_controls_show)
    val actions = listOf(
        CustomAccessibilityAction(stringResource(R.string.player_skip_back, skipSeconds)) { cb.onSkip(-1); true },
        CustomAccessibilityAction(stringResource(R.string.player_skip_forward, skipSeconds)) { cb.onSkip(1); true },
        CustomAccessibilityAction(stringResource(if (running) R.string.player_pause else R.string.player_play)) { cb.onTogglePlay(); true },
        CustomAccessibilityAction(
            stringResource(if (boosting) R.string.player_boost_off else R.string.player_boost_on, formatSpeed(boostSpeed)),
        ) { cb.onBoost(!boosting); true },
        CustomAccessibilityAction(stringResource(R.string.player_brighter)) { cb.onBrightness(currentBrightness + BRIGHTNESS_STEP); true },
        CustomAccessibilityAction(stringResource(R.string.player_darker)) { cb.onBrightness(currentBrightness - BRIGHTNESS_STEP); true },
    )
    val description = stringResource(R.string.player_gesture_area)

    Box(
        modifier
            .fillMaxSize()
            .semantics {
                contentDescription = description
                onClick(label = toggleLabel) { cb.onTap(); true }
                customActions = actions
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { tryAwaitRelease(); cb.onBoost(false) },
                    onTap = { cb.onTap() },
                    onDoubleTap = { o ->
                        val third = size.width / 3f
                        when {
                            o.x < third -> cb.onSkip(-1)
                            o.x > 2 * third -> cb.onSkip(1)
                            else -> cb.onTogglePlay()
                        }
                    },
                    onLongPress = {
                        // Kurzer Ruck beim Start von Halten für 2× (respektiert die Systemeinstellung), nicht beim Loslassen
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        cb.onBoost(true)
                    },
                )
            }
            .pointerInput(Unit) {
                var axis = 0 // 0 offen, 1 horizontal, 2 vertikal
                var sumX = 0f
                var sumY = 0f
                var stepsDone = 0
                var brightnessAcc = 0f
                var leftHalf = false
                detectDragGestures(
                    onDragStart = { o ->
                        axis = 0; sumX = 0f; sumY = 0f; stepsDone = 0
                        brightnessAcc = currentBrightness.toFloat()
                        leftHalf = o.x < size.width / 2f
                    },
                    onDrag = { change, d ->
                        change.consume()
                        sumX += d.x; sumY += d.y
                        if (axis == 0 && (abs(sumX) + abs(sumY)) > AXIS_SLOP_PX) {
                            axis = if (abs(sumX) > abs(sumY)) 1 else 2
                        }
                        if (axis == 1) {
                            val steps = (sumX / stepDp.dp.toPx()).toInt()
                            if (steps != stepsDone) {
                                cb.onSeekBy((steps - stepsDone) * stepSeconds * 1000L)
                                stepsDone = steps
                            }
                        } else if (axis == 2 && leftHalf) {
                            brightnessAcc = (brightnessAcc - d.y / size.height * 100f).coerceIn(1f, 100f)
                            cb.onBrightness(brightnessAcc.toInt())
                        }
                    },
                )
            },
    )
}
