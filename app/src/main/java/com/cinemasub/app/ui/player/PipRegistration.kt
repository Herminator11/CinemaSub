package com.cinemasub.app.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Der [PipController] der umgebenden Activity. `null` außerhalb von `MainActivity` (Screenshot- und Navigationstests):
 * Dann gibt es kein schwebendes Fenster und der Player bleibt in der Vollansicht.
 */
val LocalPipController = staticCompositionLocalOf<PipController?> { null }

/**
 * Meldet die Kino-Ansicht beim [controller] an, hält Play/Pause-Knopf und automatisches Betreten aktuell und meldet
 * beim Verlassen nur die eigene Anmeldung ab.
 */
@Composable
internal fun PipRegistration(controller: PipController, running: Boolean, armed: Boolean, onToggle: () -> Unit) {
    val toggle by rememberUpdatedState(onToggle)
    var handle by remember(controller) { mutableStateOf<PipController.Handle?>(null) }
    DisposableEffect(controller) {
        val own = controller.attach { toggle() }
        handle = own
        onDispose { own.release() }
    }
    LaunchedEffect(handle, running, armed) {
        handle?.update(running = running, armed = armed)
    }
}
