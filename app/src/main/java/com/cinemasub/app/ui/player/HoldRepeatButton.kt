package com.cinemasub.app.ui.player

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * Wiederholen bei gedrücktem Halten (berechtigte Gesten-Ausnahme laut CLAUDE.md, P-M6).
 * Basis ist ein Material-Button: Ripple, Fokus, 48 dp, Rolle und Klick-Aktion bleiben erhalten.
 * Ein Tipp (auch Doppeltippen mit TalkBack oder Schalterbedienung) löst genau einen Schritt aus;
 * nur bei echtem Halten mit dem Finger wiederholt sich der Schritt, und der Klick beim Loslassen entfällt dann.
 */

/** Verzögerung bis zur ersten Wiederholung, danach erst langsam, dann schnell. */
private const val HOLD_DELAY_MS = 400L
private const val REPEAT_SLOW_MS = 120L
private const val REPEAT_FAST_MS = 60L
private const val SLOW_STEPS = 8

private class HoldRepeat {
    val source = MutableInteractionSource()
    var repeated = false
}

/** Verbindet die Druck-Ereignisse des Buttons mit der Wiederholung; gibt den onClick-Callback zurück. */
@Composable
private fun rememberHoldRepeat(onStep: () -> Unit): Pair<MutableInteractionSource, () -> Unit> {
    val step by rememberUpdatedState(onStep)
    val hold = remember { HoldRepeat() }
    LaunchedEffect(hold) {
        var job: Job? = null
        hold.source.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    hold.repeated = false
                    job?.cancel()
                    job = launch {
                        delay(HOLD_DELAY_MS)
                        var n = 0
                        while (true) {
                            hold.repeated = true
                            step()
                            n++
                            delay(if (n < SLOW_STEPS) REPEAT_SLOW_MS else REPEAT_FAST_MS)
                        }
                    }
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> job?.cancel()
            }
        }
    }
    return hold.source to {
        if (!hold.repeated) step()
        hold.repeated = false
    }
}

/** Text-Button, der beim Halten wiederholt (Sync-Schritte). */
@Composable
internal fun HoldRepeatButton(
    onStep: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val (source, onClick) = rememberHoldRepeat(onStep)
    FilledTonalButton(
        onClick = onClick, modifier = modifier, shape = MaterialTheme.shapes.small,
        contentPadding = contentPadding, interactionSource = source, content = content,
    )
}

/** Symbol-Button, der beim Halten wiederholt (Springen im Film). */
@Composable
internal fun HoldRepeatIconButton(
    onStep: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val (source, onClick) = rememberHoldRepeat(onStep)
    FilledTonalIconButton(onClick = onClick, modifier = modifier, interactionSource = source, content = content)
}
