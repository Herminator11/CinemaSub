package com.cinemasub.app.ui.player

import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * true, solange „Tippen zum Entdecken" (TalkBack) aktiv ist. Dann blendet sich die Steuerung nicht von selbst aus,
 * und der Entsperr-Knopf bleibt sichtbar (P-A4, P-A5). Folgt Änderungen, während der Player offen ist.
 */
@Composable
internal fun rememberTouchExplorationEnabled(): State<Boolean> {
    val manager = LocalContext.current.getSystemService(AccessibilityManager::class.java)
    val enabled = remember(manager) { mutableStateOf(manager?.isTouchExplorationEnabled == true) }
    DisposableEffect(manager) {
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { enabled.value = it }
        manager?.addTouchExplorationStateChangeListener(listener)
        onDispose { manager?.removeTouchExplorationStateChangeListener(listener) }
    }
    return enabled
}
