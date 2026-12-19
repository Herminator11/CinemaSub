package com.cinemasub.app.ui

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Forward5
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Replay30
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay5
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import com.cinemasub.app.data.SubtitlePosition
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import android.content.pm.ActivityInfo
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import com.cinemasub.app.ui.theme.CinemaType
import com.cinemasub.app.ui.theme.PlayerColors
import com.cinemasub.app.ui.theme.top

import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private val ControlBg = AppTheme.DarkSurface2

@Composable
fun PlayerScreen(vm: PlayerViewModel, onExit: () -> Unit) {
    // Ohne Surface ist LocalContentColor schwarz – im Player gilt überall Weiß als Standard-Textfarbe.
    CompositionLocalProvider(LocalContentColor provides PlayerColors.onScrim) {
        PlayerContent(vm, onExit)
    }
}

@Composable
private fun PlayerContent(vm: PlayerViewModel, onExit: () -> Unit) {
    DisposableEffect(vm) {
        vm.start()
        onDispose { vm.stop() }
    }
    val loaded by vm.loaded.collectAsState()
    val error by vm.error.collectAsState()

    if (error != null) {
        Column(Modifier.fillMaxSize().background(PlayerColors.screen).padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(error!!, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            Button(shape = MaterialTheme.shapes.small, onClick = onExit) { Text("Zurück") }
        }
        return
    }
    if (!loaded) {
        Box(Modifier.fillMaxSize().background(PlayerColors.screen), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    CinemaPlayer(vm, onExit)
}

@Composable
private fun CinemaPlayer(vm: PlayerViewModel, onExit: () -> Unit) {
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

@Composable
private fun TopBar(title: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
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
private fun BottomControls(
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

@Composable
private fun SpeedPanel(current: Float, onPick: (Float) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().clip(MaterialTheme.shapes.large.top())
            .background(AppTheme.DarkSurface).clickable(enabled = false) {}.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Wiedergabegeschwindigkeit", style = MaterialTheme.typography.headlineSmall, color = PlayerColors.onScrim)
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
private fun SettingsPanel(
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
            Text("SYNCHRONISATION", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, color = AppTheme.TextPrimary)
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
private fun CinemaButton(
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

/** Touch-Lock: schluckt alle Eingaben; Entsperren nur durch 1 s langes Halten des Schloss-Symbols. */
@Composable
private fun LockOverlay(onUnlock: () -> Unit) {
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


private fun formatCountdown(ms: Long): String {
    val total = (ms + 999) / 1000
    return "%d:%02d".format(total / 60, total % 60)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimerDialog(onStart: (Int) -> Unit, onDismiss: () -> Unit) {
    var custom by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppTheme.DarkSurface,
        title = { Text("FILM BEGINNT IN …", style = MaterialTheme.typography.headlineSmall, color = AppTheme.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Die Uhr startet automatisch – ideal für die Werbung vor dem Film.",
                    style = MaterialTheme.typography.bodyMedium, color = AppTheme.TextSecondary,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 20, 25, 30).forEach { m -> CinemaButton("$m min", { onStart(m) }, minWidth = 72.dp) }
                }
                OutlinedTextField(
                    value = custom, onValueChange = { custom = it.filter(Char::isDigit).take(3) },
                    label = { Text("Eigene Minuten") }, singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                )
            }
        },
        confirmButton = {
            TextButton(shape = MaterialTheme.shapes.small, onClick = { custom.toIntOrNull()?.takeIf { it > 0 }?.let(onStart) }, enabled = custom.toIntOrNull()?.let { it > 0 } == true) {
                Text("Starten")
            }
        },
        dismissButton = { TextButton(shape = MaterialTheme.shapes.small, onClick = onDismiss) { Text("Abbrechen") } },
    )
}


private fun skipIcon(back: Boolean, seconds: Int): ImageVector = when (seconds) {
    10 -> if (back) Icons.Rounded.Replay10 else Icons.Rounded.Forward10
    30 -> if (back) Icons.Rounded.Replay30 else Icons.Rounded.Forward30
    else -> if (back) Icons.Rounded.Replay5 else Icons.Rounded.Forward5
}
