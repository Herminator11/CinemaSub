package com.cinemasub.app.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinemasub.app.ui.theme.CinemaType
import com.cinemasub.app.ui.theme.PlayerColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/** Touch-Lock: schluckt alle Eingaben; Entsperren nur durch 1 s langes Halten des Schloss-Symbols. */
@Composable
internal fun LockOverlay(onUnlock: () -> Unit) {
    var hint by remember { mutableStateOf(false) }
    var holding by remember { mutableStateOf(false) }
    LaunchedEffect(hint) { if (hint) { delay(3500); hint = false } }
    val progress by animateFloatAsStateCompat(holding)

    Box(
        Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures(onTap = { hint = true }, onDoubleTap = { hint = true }) },
    ) {
        AnimatedVisibility(hint || holding, Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp), enter = fadeIn(), exit = fadeOut()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Gesperrt – Schloss 1 s gedrückt halten", style = CinemaType.caption, color = PlayerColors.onScrimHint)
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier.size(72.dp).clip(CircleShape).background(PlayerColors.unlockFill)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown().consume()
                                holding = true
                                // null nur bei Timeout; Loslassen oder Abbruch (Finger rutscht ab) beenden den Block regulär
                                val heldFullSecond = withTimeoutOrNull(1000) { waitForUpOrCancellation(); Unit } == null
                                holding = false
                                if (heldFullSecond) { onUnlock(); waitForUpOrCancellation() }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(progress = { progress }, Modifier.fillMaxSize(), color = PlayerColors.onScrim, trackColor = Color.Transparent)
                    Text("🔒", fontSize = 28.sp)
                }
            }
        }
    }
}

@Composable
private fun animateFloatAsStateCompat(holding: Boolean): State<Float> =
    androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (holding) 1f else 0f,
        animationSpec = if (holding) androidx.compose.animation.core.tween(1000, easing = androidx.compose.animation.core.LinearEasing)
        else androidx.compose.animation.core.snap(),
        label = "unlock",
    )
