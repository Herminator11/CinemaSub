package com.cinemasub.app.ui.player

import android.app.Activity
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.util.Rational
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.cinemasub.app.R

/**
 * Verbindet die Kino-Ansicht mit der Activity für das schwebende Untertitel-Fenster (Bild-in-Bild).
 * Eine Activity genügt, deshalb reicht ein einfacher Singleton.
 */
object Pip {
    const val ACTION_TOGGLE = "com.cinemasub.app.PIP_TOGGLE"

    /** true, solange die Kino-Ansicht offen ist und die Uhr läuft – nur dann darf die Activity automatisch ins Fenster wechseln. */
    var armed = false
        private set

    var inPip by mutableStateOf(false)

    /** Wird von der Kino-Ansicht gesetzt und löst Play/Pause aus. */
    var onToggle: (() -> Unit)? = null

    private var lastRunning = false

    fun update(activity: Activity, running: Boolean, cinemaOpen: Boolean, armed: Boolean = running) {
        this.armed = cinemaOpen && armed
        lastRunning = running
        runCatching { activity.setPictureInPictureParams(params(activity, running)) }
    }

    fun disable(activity: Activity) {
        armed = false
        onToggle = null
        runCatching { activity.setPictureInPictureParams(params(activity, false)) }
    }

    /** Für Android 8–11: dort gibt es kein automatisches Betreten, die Activity ruft das beim Verlassen auf. */
    fun enterIfArmed(activity: Activity) {
        if (armed && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            runCatching { activity.enterPictureInPictureMode(params(activity, lastRunning)) }
        }
    }

    private fun params(activity: Activity, running: Boolean): PictureInPictureParams {
        val intent = Intent(ACTION_TOGGLE).setPackage(activity.packageName)
        val pending = PendingIntent.getBroadcast(activity, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val label = activity.getString(if (running) R.string.player_pause else R.string.player_play)
        val icon = Icon.createWithResource(activity, if (running) R.drawable.ic_pip_pause else R.drawable.ic_pip_play)
        return PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .setActions(listOf(RemoteAction(icon, label, label, pending)))
            .apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setAutoEnterEnabled(armed)
                    setSeamlessResizeEnabled(true)
                }
            }
            .build()
    }
}
