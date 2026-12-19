package com.cinemasub.app.ui.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Was der [PipController] von der Activity braucht. Die echte Umsetzung ist [ActivityPipWindow]; Tests setzen
 * eine Attrappe ein, damit die Besitzer-Logik ohne Android-PiP prüfbar ist.
 */
interface PipWindow {
    /** Ab Android 12 betritt das System das Fenster selbst (`setAutoEnterEnabled`), darunter ruft die Activity [enter]. */
    val autoEnterSupported: Boolean
    fun setParams(running: Boolean, autoEnter: Boolean)
    fun enter(running: Boolean, autoEnter: Boolean)
    fun startToggleReceiver(onToggle: () -> Unit)
    fun stopToggleReceiver()
}

/**
 * Schwebendes Untertitel-Fenster (Bild-in-Bild) für genau eine Activity. Die Activity erzeugt den Controller,
 * leitet ihre Callbacks an ihn weiter und reicht ihn über [LocalPipController] an den Player. Er lebt und stirbt
 * mit der Activity; es gibt keinen globalen Zustand (P-S3).
 *
 * Der Player meldet sich mit [attach] an und bekommt ein [Handle]. Nur das zuletzt angemeldete Handle ist Besitzer:
 * Ein spät laufendes `release()` oder `update()` eines alten Players (A → Home → B) ändert nichts an B.
 */
class PipController(private val window: PipWindow) {
    /** true, solange die Activity im schwebenden Fenster läuft. Compose-State, damit der Player sofort umschaltet. */
    var inPip by mutableStateOf(false)
        private set

    private var owner: Handle? = null

    /** true, solange die Kino-Ansicht offen ist und Uhr oder Timer laufen – nur dann wechselt die Activity ins Fenster. */
    var armed = false
        private set

    private var lastRunning = false

    /** Meldet einen Player als neuen Besitzer an; ein früherer Besitzer verliert damit jede Wirkung. */
    fun attach(onToggle: () -> Unit): Handle {
        val handle = Handle(onToggle)
        owner = handle
        armed = false
        // Parameter des Vorgängers sofort zurücknehmen, nicht erst beim ersten update (zwei Frames später)
        window.setParams(running = false, autoEnter = false)
        return handle
    }

    /** Play/Pause aus dem Fenster: geht nur an den aktuellen Besitzer. */
    fun toggle() {
        owner?.onToggle?.invoke()
    }

    // --- Activity-Callbacks ---

    fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean) {
        inPip = isInPictureInPictureMode
        if (isInPictureInPictureMode) window.startToggleReceiver(::toggle) else window.stopToggleReceiver()
    }

    /**
     * Der Callback kann ausbleiben (Fenster geschlossen, Activity im Fenster neu erzeugt): Zustand direkt von der
     * Activity übernehmen und den Empfänger für Play/Pause passend an- oder abmelden (beides idempotent).
     */
    fun onResume(isInPictureInPictureMode: Boolean) {
        inPip = isInPictureInPictureMode
        if (isInPictureInPictureMode) window.startToggleReceiver(::toggle) else window.stopToggleReceiver()
    }

    /** Für Android 8–11: dort gibt es kein automatisches Betreten, die Activity meldet das Verlassen. */
    fun onUserLeaveHint() {
        if (armed && !window.autoEnterSupported) window.enter(lastRunning, armed)
    }

    fun onDestroy() {
        inPip = false
        owner = null
        armed = false
        window.stopToggleReceiver()
    }

    /** Anmeldung eines Players. Wirkt nur, solange es der aktuelle Besitzer ist. */
    inner class Handle internal constructor(internal val onToggle: () -> Unit) {
        val isOwner: Boolean get() = owner === this

        fun update(running: Boolean, armed: Boolean) {
            if (!isOwner) return
            this@PipController.armed = armed
            lastRunning = running
            window.setParams(running, autoEnter = armed)
        }

        fun release() {
            if (!isOwner) return
            owner = null
            this@PipController.armed = false
            window.setParams(running = false, autoEnter = false)
        }
    }
}
