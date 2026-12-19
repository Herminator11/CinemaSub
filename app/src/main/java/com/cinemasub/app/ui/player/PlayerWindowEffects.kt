package com.cinemasub.app.ui.player

import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.view.Window
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/** Systemleisten ausblenden (Wischen vom Rand holt sie kurz zurück) und beim Verlassen wieder zeigen. */
@Composable
internal fun ImmersiveEffect(activity: Activity?) {
    val window = activity?.window ?: return
    DisposableEffect(window) {
        hideSystemBars(window)
        onDispose { WindowCompat.getInsetsController(window, window.decorView).show(WindowInsetsCompat.Type.systemBars()) }
    }
}

internal fun hideSystemBars(window: Window) {
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    controller.hide(WindowInsetsCompat.Type.systemBars())
}

/** Kino-Helligkeit für das Fenster; beim Verlassen gilt wieder die Systemhelligkeit. */
@Composable
internal fun BrightnessEffect(window: Window?, percent: Int) {
    if (window == null) return
    LaunchedEffect(window, percent) { setWindowBrightness(window, percent / 100f) }
    DisposableEffect(window) {
        onDispose { setWindowBrightness(window, WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE) }
    }
}

internal fun setWindowBrightness(window: Window, value: Float) {
    window.attributes = window.attributes.also { it.screenBrightness = value }
}

/** Bildschirm bleibt an, solange gewünscht; beim Verlassen wieder normales Abschalten. */
@Composable
internal fun KeepScreenOnEffect(window: Window?, keepOn: Boolean) {
    if (window == null) return
    DisposableEffect(window, keepOn) {
        if (keepOn) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
}

/**
 * „Drehen" legt die Orientierung fest. Beim Verlassen des Players gilt wieder die vorherige Einstellung,
 * sonst bliebe die Bibliothek im Querformat gesperrt (design-review B6, Querformat).
 */
@Composable
internal fun RestoreOrientationEffect(activity: Activity?) {
    if (activity == null) return
    // Saveable: Nach einem Prozess-Tod stellt Android das gewählte Querformat schon wieder her; ohne den
    // gesicherten Wert hielte der Player das für die Einstellung von vorher und die Bibliothek bliebe quer.
    val before = rememberSaveable { activity.requestedOrientation }
    DisposableEffect(activity) {
        onDispose { if (!activity.isChangingConfigurations) activity.requestedOrientation = before }
    }
}

internal fun toggleOrientation(activity: Activity?) {
    activity ?: return
    activity.requestedOrientation =
        if (activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        else ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
}
