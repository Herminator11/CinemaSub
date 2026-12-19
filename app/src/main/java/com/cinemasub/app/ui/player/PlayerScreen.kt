package com.cinemasub.app.ui.player

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.cinemasub.app.ui.theme.PlayerColors

/**
 * Kino-Ansicht. Einziger Ort, der das ViewModel kennt: sammelt den Zustand und reicht ihn mit [PlayerActions] weiter.
 * Vollbild, Zurück und das Zurücksetzen der Orientierung gelten schon im Lade- und Fehlerzustand (P-E3, P-E4).
 */
@Composable
fun PlayerScreen(vm: PlayerViewModel, onExit: () -> Unit) {
    // Ohne Surface ist LocalContentColor schwarz – im Player gilt die Scrim-Textfarbe als Standard.
    CompositionLocalProvider(LocalContentColor provides PlayerColors.onScrim) {
        DisposableEffect(vm) {
            vm.start()
            onDispose { vm.stop() }
        }
        val activity = LocalActivity.current
        ImmersiveEffect(activity)
        RestoreOrientationEffect(activity)

        val loaded by vm.loaded.collectAsState()
        val error by vm.error.collectAsState()
        val failure = error
        when {
            failure != null -> {
                BackHandler(onBack = onExit)
                PlayerErrorState(failure, onExit)
            }
            !loaded -> {
                BackHandler(onBack = onExit)
                PlayerLoadingState()
            }
            else -> LoadedPlayer(vm, onExit)
        }
    }
}

@Composable
private fun LoadedPlayer(vm: PlayerViewModel, onExit: () -> Unit) {
    val title by vm.title.collectAsState()
    val running by vm.running.collectAsState()
    val speed by vm.speed.collectAsState()
    val boosting by vm.boosting.collectAsState()
    val offsetMs by vm.offsetMs.collectAsState()
    val fontSize by vm.fontSize.collectAsState()
    val brightness by vm.brightness.collectAsState()
    val keepOn by vm.keepScreenOn.collectAsState()
    val index by vm.currentIndex.collectAsState()
    val settings by vm.settings.collectAsState()
    // Nur die State-Objekte holen, nicht den Wert: gelesen wird erst in Uhr, Zeitstrahl und Countdown (P-E5)
    val filmMs = vm.filmMs.collectAsState()
    val countdownMs = vm.countdownMs.collectAsState()
    val countdownActive by remember { androidx.compose.runtime.derivedStateOf { countdownMs.value != null } }

    val state = PlayerUiState(
        title = title, running = running, speed = speed, boosting = boosting, offsetMs = offsetMs,
        fontSize = fontSize, brightness = brightness, keepScreenOn = keepOn, countdownActive = countdownActive,
        entry = vm.entryAt(index), lengthMs = vm.lengthMs, settings = settings,
    )
    val actions = remember(vm, onExit) { vm.actions(onExit) }
    CinemaPlayer(
        state = state,
        filmMs = { filmMs.value },
        countdownMs = { countdownMs.value },
        actions = actions,
        pip = LocalPipController.current,
    )
}
