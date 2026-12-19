package com.cinemasub.app.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp
import com.cinemasub.app.R
import com.cinemasub.app.ui.theme.CinemaType
import com.cinemasub.app.ui.theme.PlayerColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Touch-Sperre: schluckt alle Eingaben. Entsperren durch 1 s Halten des Schloss-Knopfs (berechtigte Ausnahme laut
 * CLAUDE.md, P-M7). Ein Tipp irgendwo zeigt Knopf und Hinweis.
 *
 * TalkBack (P-E9, P-A4): Der Knopf steht immer im Semantikbaum, heißt „Entsperren, 1 Sekunde halten" und entsperrt
 * per Doppeltippen bzw. über die Aktion „Entsperren". Bei aktivem TalkBack ist er dauerhaft sichtbar.
 */
@Composable
internal fun LockOverlay(touchExploration: Boolean, onUnlock: () -> Unit) {
    var hint by remember { mutableStateOf(false) }
    var holding by remember { mutableStateOf(false) }
    LaunchedEffect(hint) { if (hint) { delay(PlayerTiming.LOCK_HINT_MS); hint = false } }
    val visible = hint || holding || touchExploration

    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures(onTap = { hint = true }, onDoubleTap = { hint = true }) }) {
        Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedVisibility(visible, enter = fadeIn(), exit = fadeOut()) {
                Text(stringResource(R.string.player_locked_hint), style = CinemaType.caption, color = PlayerColors.onScrimHint)
            }
            Spacer(Modifier.height(8.dp))
            UnlockButton(
                visible = visible,
                onShowHint = { hint = true },
                onHoldingChange = { holding = it },
                holding = holding,
                onUnlock = onUnlock,
            )
        }
    }
}

/** Runder Knopf mit Fortschrittsring, solange gehalten wird. Unsichtbar heißt nur: durchsichtig, nicht entfernt. */
@Composable
private fun UnlockButton(
    visible: Boolean,
    holding: Boolean,
    onShowHint: () -> Unit,
    onHoldingChange: (Boolean) -> Unit,
    onUnlock: () -> Unit,
) {
    val unlock by rememberUpdatedState(onUnlock)
    val shown by rememberUpdatedState(visible)
    val alpha by animateFloatAsState(if (visible) 1f else 0f, label = "unlockAlpha")
    val progress by animateFloatAsState(
        targetValue = if (holding) 1f else 0f,
        animationSpec = if (holding) tween(PlayerTiming.UNLOCK_HOLD_MS, easing = LinearEasing) else snap(),
        label = "unlock",
    )
    val description = stringResource(R.string.player_unlock_description)
    val actionLabel = stringResource(R.string.player_unlock_action)

    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .size(72.dp)
            .alpha(alpha)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                // Doppeltippen mit TalkBack (oder Schalterbedienung) entsperrt direkt; ein Finger muss halten
                onClick(label = actionLabel) { unlock(); true }
                customActions = listOf(CustomAccessibilityAction(actionLabel) { unlock(); true })
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown().consume()
                    // Solange der Knopf nicht zu sehen ist, zeigt der erste Druck nur den Hinweis
                    if (!shown) { onShowHint(); return@awaitEachGesture }
                    onHoldingChange(true)
                    // null nur bei Timeout; Loslassen oder Abbruch (Finger rutscht ab) beenden den Block regulär
                    val heldLongEnough = withTimeoutOrNull(PlayerTiming.UNLOCK_HOLD_MS.toLong()) { waitForUpOrCancellation(); Unit } == null
                    onHoldingChange(false)
                    if (heldLongEnough) { unlock(); waitForUpOrCancellation() }
                }
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(progress = { progress }, Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.onSurface, trackColor = Color.Transparent)
            Icon(Icons.Rounded.Lock, null, Modifier.size(28.dp))
        }
    }
}
