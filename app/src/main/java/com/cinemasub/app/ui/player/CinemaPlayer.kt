package com.cinemasub.app.ui.player

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.cinemasub.app.data.SubtitlePosition
import com.cinemasub.app.ui.AppTheme
import com.cinemasub.app.ui.SubtitleText
import com.cinemasub.app.ui.formatClock
import com.cinemasub.app.ui.formatSpeed
import com.cinemasub.app.ui.theme.CinemaType
import com.cinemasub.app.ui.theme.PlayerColors
import kotlinx.coroutines.delay

@Composable
internal fun CinemaPlayer(vm: PlayerViewModel, onExit: () -> Unit) {
    val activity = LocalContext.current as Activity
    val window = activity.window

    val title by vm.title.collectAsState()
    val filmMs by vm.filmMs.collectAsState()
    val running by vm.running.collectAsState()
    val speed by vm.speed.collectAsState()
    val boosting by vm.boosting.collectAsState()
    val offsetMs by vm.offsetMs.collectAsState()
    val fontSize by vm.fontSize.collectAsState()
    val brightness by vm.brightness.collectAsState()
    val keepOn by vm.keepScreenOn.collectAsState()
    val index by vm.currentIndex.collectAsState()
    val countdown by vm.countdownMs.collectAsState()
    val appSettings by vm.settings.collectAsState()
    val currentSettings by rememberUpdatedState(appSettings)
    val entry = vm.entryAt(index)

    var controlsVisible by remember { mutableStateOf(true) }
    var interaction by remember { mutableIntStateOf(0) }
    var showPanel by remember { mutableStateOf(false) }
    var showSpeed by remember { mutableStateOf(false) }
    var showTimer by remember { mutableStateOf(false) }
    var streakDir by remember { mutableIntStateOf(0) }
    var streakAt by remember { mutableLongStateOf(0L) }
    var streakTotal by remember { mutableIntStateOf(0) }
    var flashId by remember { mutableIntStateOf(0) }
    var flashVisible by remember { mutableStateOf(false) }
    var locked by rememberSaveable { mutableStateOf(false) }
    var brightnessHudAt by remember { mutableLongStateOf(0L) }

    fun touch() { interaction++ }
    fun leave() { vm.pauseAndSave(); onExit() }
    fun skip(dir: Int) {
        val now = System.currentTimeMillis()
        val step = currentSettings.skipSeconds
        streakTotal = if (dir == streakDir && now - streakAt < 900) streakTotal + step else step
        streakDir = dir; streakAt = now
        vm.seekBy(dir * step * 1000L)
        flashId++
    }
    LaunchedEffect(flashId) {
        if (flashId == 0) return@LaunchedEffect
        flashVisible = true; delay(700); flashVisible = false
    }

    // Vollbild, Helligkeit, Bildschirm-an
    DisposableEffect(Unit) {
        val c = WindowCompat.getInsetsController(window, window.decorView)
        c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        c.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            c.show(WindowInsetsCompat.Type.systemBars())
            window.attributes = window.attributes.also { it.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE }
        }
    }
    LaunchedEffect(brightness) {
        window.attributes = window.attributes.also { it.screenBrightness = brightness / 100f }
    }
    DisposableEffect(keepOn) {
        if (keepOn) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.save() }

    // Schwebendes Untertitel-Fenster: automatisch beim Verlassen, solange die Uhr läuft oder ein Timer zählt
    DisposableEffect(Unit) {
        Pip.onToggle = { vm.togglePlay() }
        onDispose { Pip.disable(activity) }
    }
    LaunchedEffect(running, countdown != null) {
        Pip.update(activity, running = running, cinemaOpen = true, armed = running || countdown != null)
    }

    // Bedienelemente nach Inaktivität ausblenden
    LaunchedEffect(controlsVisible, interaction, showPanel, showSpeed) {
        if (controlsVisible && !showPanel && !showSpeed) {
            delay(4000)
            controlsVisible = false
        }
    }
    BackHandler(enabled = true) {
        when {
            locked -> {}
            showPanel -> showPanel = false
            showSpeed -> showSpeed = false
            else -> leave()
        }
    }

    Box(Modifier.fillMaxSize().background(PlayerColors.screen).safeDrawingPadding()) {
        // Untertitel
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(if (controlsVisible) 64.dp else 0.dp))
            if (!controlsVisible) {
                Text(
                    "${formatClock(filmMs)}" +
                        (if (speed != 1f || boosting) " · ${if (boosting) formatSpeed(appSettings.boostSpeed) else formatSpeed(speed)}" else "") +
                        (if (running) "" else " · ⏸"),
                    Modifier.padding(top = 10.dp),
                    style = CinemaType.monoClock, color = PlayerColors.onScrimDim,
                )
            }
            Box(
                Modifier.weight(1f).fillMaxWidth().padding(16.dp),
                contentAlignment = when (appSettings.subtitlePosition) {
                    SubtitlePosition.TOP -> Alignment.TopCenter
                    SubtitlePosition.CENTER -> Alignment.Center
                    SubtitlePosition.BOTTOM -> Alignment.BottomCenter
                },
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (countdown != null) {
                        Text("FILM BEGINNT IN", style = CinemaType.monoCaps, color = AppTheme.TextSecondary)
                        Text(
                            formatCountdown(countdown!!), style = MaterialTheme.typography.displayLarge, color = AppTheme.Accent,
                        )
                    } else SubtitleText(
                        entry?.text ?: if (filmMs == 0L && !running) "Drücke ▶, sobald der Film beginnt." else "",
                        appSettings, fontSize.toFloat(), Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(18.dp))
                    Text(
                        entry?.let { "Untertitel #${it.id} · ${formatClock(it.startTimeMs)}" } ?: " ",
                        style = CinemaType.bodyCompact, color = PlayerColors.onScrimMuted,
                    )
                }
            }
            Spacer(Modifier.height(if (controlsVisible) 250.dp else 0.dp))
        }

        // Gestenebene: Tippen = Bedienelemente, Doppeltippen links/rechts = ∓5 s (weiteres Tippen addiert, wie YouTube),
        // Doppeltippen Mitte = Play/Pause, Halten = Tempo-Boost, Wischen horizontal = Spulen, links vertikal = Helligkeit
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(locked) {
                    if (locked) return@pointerInput
                    detectTapGestures(
                        onPress = { tryAwaitRelease(); vm.endBoost() },
                        onTap = {
                            if (streakDir != 0 && System.currentTimeMillis() - streakAt < 700) skip(streakDir)
                            else { controlsVisible = !controlsVisible; touch() }
                        },
                        onDoubleTap = { o ->
                            val third = size.width / 3f
                            when {
                                o.x < third -> skip(-1)
                                o.x > 2 * third -> skip(1)
                                else -> vm.togglePlay()
                            }
                        },
                        onLongPress = { vm.startBoost() },
                    )
                }
                .pointerInput(locked) {
                    if (locked) return@pointerInput
                    var axis = 0 // 0 offen, 1 horizontal, 2 vertikal
                    var sumX = 0f
                    var sumY = 0f
                    var stepsDone = 0
                    var brightnessAcc = 0f
                    var leftHalf = false
                    
                    detectDragGestures(
                        onDragStart = { o ->
                            axis = 0; sumX = 0f; sumY = 0f; stepsDone = 0
                            brightnessAcc = vm.brightness.value.toFloat()
                            leftHalf = o.x < size.width / 2f
                        },
                        onDrag = { change, d ->
                            change.consume()
                            sumX += d.x; sumY += d.y
                            if (axis == 0 && (kotlin.math.abs(sumX) + kotlin.math.abs(sumY)) > 8f) {
                                axis = if (kotlin.math.abs(sumX) > kotlin.math.abs(sumY)) 1 else 2
                            }
                            if (axis == 1) {
                                val stepPx = currentSettings.swipeSensitivity.stepDp.dp.toPx()
                                val steps = (sumX / stepPx).toInt()
                                if (steps != stepsDone) {
                                    vm.seekBy((steps - stepsDone) * currentSettings.skipSeconds * 1000L)
                                    stepsDone = steps
                                }
                            } else if (axis == 2 && leftHalf) {
                                brightnessAcc -= d.y / size.height * 100f
                                brightnessAcc = brightnessAcc.coerceIn(1f, 100f)
                                vm.setBrightness(brightnessAcc.toInt())
                                brightnessHudAt = System.currentTimeMillis()
                            }
                        },
                    )
                }
        )

        // Doppeltipp-Anzeige (links/rechts)
        AnimatedVisibility(
            visible = flashVisible && streakDir != 0,
            enter = fadeIn(), exit = fadeOut(),
            modifier = Modifier.align(if (streakDir < 0) Alignment.CenterStart else Alignment.CenterEnd),
        ) {
            Column(
                Modifier.padding(horizontal = 28.dp).size(96.dp).clip(CircleShape).background(PlayerColors.skipFlash),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Icon(skipIcon(streakDir < 0, appSettings.skipSeconds), null, tint = PlayerColors.onScrim, modifier = Modifier.size(34.dp))
                Text("${if (streakDir < 0) "−" else "+"}$streakTotal s", style = CinemaType.monoBody, color = PlayerColors.onScrim)
            }
        }

        // 2×-Halten-Anzeige
        AnimatedVisibility(boosting, Modifier.align(Alignment.TopCenter).padding(top = 16.dp), enter = fadeIn(), exit = fadeOut()) {
            Text(
                "▶▶  ${formatSpeed(appSettings.boostSpeed)}", Modifier.clip(MaterialTheme.shapes.large).background(PlayerColors.pill).padding(horizontal = 16.dp, vertical = 8.dp),
                style = CinemaType.monoStrong, color = PlayerColors.onScrim,
            )
        }

        // Bedienelemente (Verlauf statt fester Leiste)
        AnimatedVisibility(visible = controlsVisible && !locked, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier.align(Alignment.TopCenter).fillMaxWidth().height(110.dp)
                        .background(Brush.verticalGradient(listOf(PlayerColors.scrimTop, Color.Transparent))),
                )
                Box(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(300.dp)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, PlayerColors.scrimStrong))),
                )
                TopBar(title, onBack = ::leave, modifier = Modifier.align(Alignment.TopCenter))
                BottomControls(
                    vm, running, filmMs, speed,
                    onTouch = ::touch,
                    countdownActive = countdown != null,
                    skipSeconds = appSettings.skipSeconds,
                    onTimer = { if (countdown != null) vm.cancelCountdown() else showTimer = true; touch() },
                    onSpeed = { showSpeed = true },
                    onSync = { showPanel = true },
                    onRotate = {
                        activity.requestedOrientation =
                            if (activity.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE)
                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                        touch()
                    },
                    onLock = { locked = true; showPanel = false; showSpeed = false; controlsVisible = false },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }

        // Sync-/Einstellungs-Panel
        if (showPanel && !locked) {
            Box(Modifier.fillMaxSize().background(PlayerColors.scrimSoft).clickable { showPanel = false })
            SettingsPanel(vm, offsetMs, fontSize, brightness, keepOn, speed, onClose = { showPanel = false },
                modifier = Modifier.align(Alignment.BottomCenter))
        }

        // Geschwindigkeits-Auswahl
        if (showSpeed && !locked) {
            Box(Modifier.fillMaxSize().background(PlayerColors.scrimSoft).clickable { showSpeed = false })
            SpeedPanel(speed, onPick = { vm.setSpeed(it); showSpeed = false }, modifier = Modifier.align(Alignment.BottomCenter))
        }

        // Helligkeitsanzeige
        var hudVisible by remember { mutableStateOf(false) }
        LaunchedEffect(brightnessHudAt) {
            if (brightnessHudAt == 0L) return@LaunchedEffect
            hudVisible = true; delay(900); hudVisible = false
        }
        AnimatedVisibility(hudVisible, Modifier.align(Alignment.CenterStart).padding(start = 24.dp), enter = fadeIn(), exit = fadeOut()) {
            Text("☀ $brightness%", Modifier.background(PlayerColors.hudSurface, MaterialTheme.shapes.small).padding(12.dp, 8.dp), style = CinemaType.bodyXLarge)
        }

        if (showTimer) TimerDialog(onStart = { vm.startCountdown(it); showTimer = false; controlsVisible = false }, onDismiss = { showTimer = false })

        // Schwebendes Fenster: nur Untertitel (oder Countdown), ohne Bedienelemente
        if (Pip.inPip) {
            Box(Modifier.fillMaxSize().background(PlayerColors.screen).padding(8.dp), contentAlignment = Alignment.Center) {
                val text = if (countdown != null) formatCountdown(countdown!!) else entry?.text ?: ""
                SubtitleText(text, appSettings, (fontSize * 0.36f).coerceIn(12f, 22f))
            }
        }

        if (locked) LockOverlay(onUnlock = { locked = false; controlsVisible = true; touch() })
    }
}
