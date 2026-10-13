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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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

private val ControlBg = Color(0xFF171717)
private val ControlPressed = Color(0xFF333333)

@Composable
fun PlayerScreen(vm: PlayerViewModel, onExit: () -> Unit) {
    val loaded by vm.loaded.collectAsState()
    val error by vm.error.collectAsState()

    if (error != null) {
        Column(Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(error!!, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            Button(onClick = onExit) { Text("Zurück") }
        }
        return
    }
    if (!loaded) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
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
    val entry = vm.entryAt(index)

    var controlsVisible by remember { mutableStateOf(true) }
    var interaction by remember { mutableIntStateOf(0) }
    var showPanel by remember { mutableStateOf(false) }
    var locked by rememberSaveable { mutableStateOf(false) }
    var brightnessHudAt by remember { mutableLongStateOf(0L) }

    fun touch() { interaction++ }
    fun leave() { vm.save(); onExit() }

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

    // Bedienelemente nach Inaktivität ausblenden
    LaunchedEffect(controlsVisible, interaction, showPanel) {
        if (controlsVisible && !showPanel) {
            delay(4000)
            controlsVisible = false
        }
    }
    BackHandler(enabled = true) {
        when {
            locked -> {}
            showPanel -> showPanel = false
            else -> leave()
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding()) {
        // Gestenebene
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(locked) {
                    if (locked) return@pointerInput
                    detectTapGestures(
                        onPress = { tryAwaitRelease(); vm.endBoost() },
                        onTap = { controlsVisible = !controlsVisible; touch() },
                        onDoubleTap = { vm.togglePlay() },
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
                    val stepPx = 120.dp.toPx()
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
                                val steps = (sumX / stepPx).toInt()
                                if (steps != stepsDone) {
                                    vm.seekBy((steps - stepsDone) * 5000L)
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

        // Anzeige
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${title.uppercase()} · ${formatClock(filmMs)}" +
                        (if (speed != 1f || boosting) " · ${if (boosting) "2×" else formatSpeed(speed)}" else "") +
                        (if (running) "" else " · ⏸"),
                    fontSize = 14.sp, color = Color.White.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Box(Modifier.weight(1f).fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        entry?.text ?: if (filmMs == 0L && !running) "Drücke ▶, sobald der Film beginnt." else "",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        color = Color.White,
                        style = TextStyle(
                            fontSize = fontSize.sp,
                            lineHeight = (fontSize * 1.22f).sp,
                            fontWeight = FontWeight.SemiBold,
                            shadow = Shadow(Color.Black, Offset(0f, 3f), 12f),
                        ),
                    )
                    Spacer(Modifier.height(18.dp))
                    Text(
                        entry?.let { "Untertitel #${it.id} · ${formatClock(it.startTimeMs)}" } ?: " ",
                        fontSize = 14.sp, color = Color.White.copy(alpha = 0.55f),
                    )
                }
            }
            Spacer(Modifier.height(if (controlsVisible) 190.dp else 0.dp))
        }

        // Steuerleiste
        AnimatedVisibility(
            visible = controlsVisible && !locked,
            enter = fadeIn(), exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Controls(vm, running, filmMs, speed,
                onTouch = ::touch,
                onBack = ::leave,
                onLock = { locked = true; showPanel = false; controlsVisible = false },
                onPanel = { showPanel = true })
        }

        // Sync-/Einstellungs-Panel
        if (showPanel && !locked) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).clickable { showPanel = false })
            SettingsPanel(vm, offsetMs, fontSize, brightness, keepOn, speed, onClose = { showPanel = false },
                modifier = Modifier.align(Alignment.BottomCenter))
        }

        // Helligkeitsanzeige
        var hudVisible by remember { mutableStateOf(false) }
        LaunchedEffect(brightnessHudAt) {
            if (brightnessHudAt == 0L) return@LaunchedEffect
            hudVisible = true; delay(900); hudVisible = false
        }
        AnimatedVisibility(hudVisible, Modifier.align(Alignment.CenterStart).padding(start = 24.dp), enter = fadeIn(), exit = fadeOut()) {
            Text("☀ $brightness%", Modifier.background(Color(0xCC222222), RoundedCornerShape(12.dp)).padding(12.dp, 8.dp), fontSize = 18.sp)
        }

        if (locked) LockOverlay(onUnlock = { locked = false; controlsVisible = true; touch() })
    }
}

@Composable
private fun Controls(
    vm: PlayerViewModel, running: Boolean, filmMs: Long, speed: Float,
    onTouch: () -> Unit, onBack: () -> Unit, onLock: () -> Unit, onPanel: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.6f)).padding(horizontal = 14.dp, vertical = 8.dp)) {
        Slider(
            value = (filmMs.toFloat() / vm.lengthMs).coerceIn(0f, 1f),
            onValueChange = { vm.seekTo((it * vm.lengthMs).toLong()); onTouch() },
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color(0xFF444444)),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            RepeatButton("−5 s", { vm.seekBy(-5000); onTouch() })
            RepeatButton("−1 s", { vm.seekBy(-1000); onTouch() })
            CinemaButton(if (running) "⏸" else "▶", { vm.togglePlay(); onTouch() }, highlighted = true)
            RepeatButton("+1 s", { vm.seekBy(1000); onTouch() })
            RepeatButton("+5 s", { vm.seekBy(5000); onTouch() })
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            CinemaButton("‹ Zurück", onBack)
            CinemaButton(formatSpeed(speed), {
                val i = SPEEDS.indexOf(speed)
                vm.setSpeed(SPEEDS[(i + 1) % SPEEDS.size]); onTouch()
            })
            CinemaButton("⇄ Sync", onPanel)
            CinemaButton("🔒", onLock)
        }
    }
}

@Composable
private fun SettingsPanel(
    vm: PlayerViewModel, offsetMs: Long, fontSize: Int, brightness: Int, keepOn: Boolean, speed: Float,
    onClose: () -> Unit, modifier: Modifier,
) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .background(Color(0xFF111111)).clickable(enabled = false) {}
            .verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Synchronisation", Modifier.weight(1f), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            CinemaButton("Fertig", onClose)
        }
        Text(formatOffset(offsetMs), Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontSize = 34.sp, fontWeight = FontWeight.Bold)
        Text(
            "Verschiebt die Untertitel gegenüber der Filmzeit. Positiv = Untertitel erscheinen später.",
            fontSize = 12.sp, color = Color.White.copy(alpha = 0.55f), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
            RepeatButton("−5 s", { vm.adjustOffset(-5000) }, minWidth = 56.dp)
            RepeatButton("−1 s", { vm.adjustOffset(-1000) }, minWidth = 56.dp)
            RepeatButton("−0,1", { vm.adjustOffset(-100) }, minWidth = 56.dp)
            RepeatButton("+0,1", { vm.adjustOffset(100) }, minWidth = 56.dp)
            RepeatButton("+1 s", { vm.adjustOffset(1000) }, minWidth = 56.dp)
            RepeatButton("+5 s", { vm.adjustOffset(5000) }, minWidth = 56.dp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            CinemaButton("Offset zurücksetzen", { vm.setOffset(0) })
        }
        HorizontalDivider(color = Color(0xFF333333))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Schriftgröße  $fontSize", Modifier.weight(1f))
            CinemaButton("A−", { vm.setFontSize(fontSize - 4) }, minWidth = 56.dp)
            Spacer(Modifier.width(8.dp))
            CinemaButton("A+", { vm.setFontSize(fontSize + 4) }, minWidth = 56.dp)
        }
        Text("Kino-Helligkeit  $brightness %")
        Slider(
            value = brightness.toFloat(), onValueChange = { vm.setBrightness(it.toInt()) }, valueRange = 1f..100f,
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color(0xFF444444)),
        )
        Text("Geschwindigkeit")
        Row(Modifier.fillMaxWidth().verticalScroll(rememberScrollState(), enabled = false), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SPEEDS.forEach { s ->
                CinemaButton(formatSpeed(s), { vm.setSpeed(s) }, highlighted = s == speed, minWidth = 36.dp, modifier = Modifier.weight(1f))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Bildschirm bleibt an", Modifier.weight(1f))
            Switch(checked = keepOn, onCheckedChange = { vm.setKeepScreenOn(it) })
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun CinemaButton(
    label: String, onClick: () -> Unit, modifier: Modifier = Modifier, highlighted: Boolean = false, minWidth: androidx.compose.ui.unit.Dp = 64.dp,
) {
    Box(
        modifier.widthIn(min = minWidth).clip(RoundedCornerShape(12.dp))
            .background(if (highlighted) Color(0xFF3A3A3A) else ControlBg)
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, fontSize = 16.sp, maxLines = 1) }
}

/** Button, der bei gedrückt halten wiederholt auslöst. */
@Composable
private fun RepeatButton(label: String, onAction: () -> Unit, modifier: Modifier = Modifier, minWidth: androidx.compose.ui.unit.Dp = 64.dp) {
    val scope = rememberCoroutineScope()
    val action by rememberUpdatedState(onAction)
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier.widthIn(min = minWidth).clip(RoundedCornerShape(12.dp))
            .background(if (pressed) ControlPressed else ControlBg)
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
            .padding(horizontal = 12.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, fontSize = 16.sp, maxLines = 1) }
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
                Text("Gesperrt – Schloss 1 s gedrückt halten", fontSize = 13.sp, color = Color.White.copy(alpha = 0.7f))
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier.size(72.dp).clip(RoundedCornerShape(36.dp)).background(Color(0xFF222222))
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown().consume()
                                holding = true
                                val up = withTimeoutOrNull(1000) { waitForUpOrCancellation() }
                                holding = false
                                if (up == null) { onUnlock() ; waitForUpOrCancellation() }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(progress = { progress }, Modifier.fillMaxSize(), color = Color.White, trackColor = Color.Transparent)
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
