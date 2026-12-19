package com.cinemasub.app.ui.player

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.cinemasub.app.ui.theme.PlayerColors
import kotlinx.coroutines.delay

/**
 * Die geladene Kino-Ansicht in Ebenen: Untertitel (festes Layout) → Gesten → Anzeigen → Steuerung (Overlay)
 * → Panel/Dialog → Sperre. Im schwebenden Fenster nur der Untertitel, ohne Gesten (P3 PiP).
 */
@Composable
internal fun CinemaPlayer(
    state: PlayerUiState,
    filmMs: () -> Long,
    countdownMs: () -> Long?,
    actions: PlayerActions,
    inPip: Boolean,
) {
    val activity = LocalActivity.current
    val window = activity?.window
    val touchExploration by rememberTouchExplorationEnabled()

    var controlsVisible by remember { mutableStateOf(true) }
    var interaction by remember { mutableIntStateOf(0) }
    var sheetTab by remember { mutableStateOf<PlayerSheetTab?>(null) }
    var sheetHeightPx by remember { mutableIntStateOf(0) }
    var showTimer by remember { mutableStateOf(false) }
    var locked by rememberSaveable { mutableStateOf(false) }
    var brightnessHudAt by remember { mutableLongStateOf(0L) }
    val streak = remember { SkipStreak() }

    fun touch() { interaction++ }
    fun skip(dir: Int) {
        streak.register(dir, state.settings.skipSeconds)
        actions.seekBy(dir * state.settings.skipSeconds * 1000L)
    }
    fun openSheet(tab: PlayerSheetTab) { sheetTab = tab; controlsVisible = false }
    fun closeSheet() { sheetTab = null; sheetHeightPx = 0; controlsVisible = true; touch() }

    BrightnessEffect(window, state.brightness)
    KeepScreenOnEffect(window, state.keepScreenOn)
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { actions.save() }

    // Schwebendes Untertitel-Fenster: automatisch beim Verlassen, solange die Uhr läuft oder ein Timer zählt
    if (activity != null) {
        DisposableEffect(activity) {
            Pip.onToggle = actions.togglePlay
            onDispose { Pip.disable(activity) }
        }
        LaunchedEffect(state.running, state.countdownActive) {
            Pip.update(activity, running = state.running, cinemaOpen = true, armed = state.running || state.countdownActive)
        }
    }

    // Steuerung nach Ruhezeit ausblenden – nicht bei offenem Panel/Dialog und nicht bei aktivem TalkBack (P-A5, P-E8)
    LaunchedEffect(controlsVisible, interaction, sheetTab, showTimer, touchExploration) {
        if (controlsVisible && sheetTab == null && !showTimer && !touchExploration) {
            delay(PlayerTiming.AUTO_HIDE_MS)
            controlsVisible = false
        }
    }
    BackHandler(enabled = true) {
        if (!locked) actions.leave()
    }

    if (inPip) {
        PipSubtitle(state, countdownMs)
        return
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(PlayerColors.screen).safeDrawingPadding()) {
        val compact = maxHeight < PlayerLayout.compactHeight
        val density = LocalDensity.current
        val sheetHeight = with(density) { sheetHeightPx.toDp() }
        val bottomReserve by animateDpAsState(
            if (sheetTab != null) max(sheetHeight, PlayerLayout.bottomReserve(compact)) else PlayerLayout.bottomReserve(compact),
            label = "subtitleReserve",
        )

        SubtitleLayer(state, filmMs, countdownMs, PaddingValues(top = PlayerLayout.topReserve, bottom = bottomReserve))

        if (!locked) {
            GestureLayer(
                controlsVisible = controlsVisible, running = state.running, boosting = state.boosting,
                brightness = state.brightness, skipSeconds = state.settings.skipSeconds, boostSpeed = state.settings.boostSpeed,
                swipeStepDp = state.settings.swipeSensitivity.stepDp,
                callbacks = GestureCallbacks(
                    onTap = { if (streak.continues()) skip(streak.direction) else { controlsVisible = !controlsVisible; touch() } },
                    onSkip = ::skip,
                    onTogglePlay = actions.togglePlay,
                    onBoost = { if (it) actions.startBoost() else actions.endBoost() },
                    onSeekBy = actions.seekBy,
                    onBrightness = { actions.setBrightness(it); brightnessHudAt = System.currentTimeMillis() },
                ),
            )
        }

        SkipFlash(streak, state.settings.skipSeconds, Modifier.align(if (streak.direction < 0) Alignment.CenterStart else Alignment.CenterEnd))
        BoostPill(state.boosting, state.settings.boostSpeed, Modifier.align(Alignment.TopCenter).padding(top = 16.dp))
        BrightnessHud(brightnessHudAt, state.brightness, Modifier.align(Alignment.CenterStart).padding(start = 24.dp))

        AnimatedVisibility(!controlsVisible, Modifier.align(Alignment.TopCenter), enter = fadeIn(), exit = fadeOut()) {
            ReadingClock(filmMs, state)
        }
        AnimatedVisibility(controlsVisible && !locked, Modifier.fillMaxSize(), enter = fadeIn(), exit = fadeOut()) {
            ControlsOverlay(
                state, filmMs, compact,
                ControlsCallbacks(
                    onBack = actions.leave,
                    onTogglePlay = { actions.togglePlay(); touch() },
                    onSkip = { skip(it); touch() },
                    onSeekTo = { actions.seekTo(it); touch() },
                    onTimer = { if (state.countdownActive) actions.cancelCountdown() else showTimer = true; touch() },
                    onSpeed = { openSheet(PlayerSheetTab.SPEED) },
                    onSync = { openSheet(PlayerSheetTab.SYNC) },
                    onRotate = { toggleOrientation(activity); touch() },
                    onLock = { locked = true; sheetTab = null; controlsVisible = false },
                ),
            )
        }

        val tab = sheetTab
        if (tab != null && !locked) {
            PlayerSheet(
                tab = tab, onTabChange = { sheetTab = it }, state = state, actions = actions,
                maxHeight = maxHeight * if (compact) PlayerLayout.SHEET_MAX_FRACTION_COMPACT else PlayerLayout.SHEET_MAX_FRACTION,
                onHeightChange = { sheetHeightPx = it },
                onDismiss = ::closeSheet,
            )
        }
        if (showTimer) {
            TimerDialog(onStart = { actions.startCountdown(it); showTimer = false; controlsVisible = false }, onDismiss = { showTimer = false })
        }
        if (locked) LockOverlay(touchExploration, onUnlock = { locked = false; controlsVisible = true; touch() })
    }
}
