package com.cinemasub.app.ui.player

import android.app.Activity
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.drawable.Icon
import android.os.Build
import android.util.Rational
import androidx.core.content.ContextCompat
import com.cinemasub.app.R

/**
 * [PipWindow] einer Activity: Fenster-Parameter (16:9, Play/Pause-Knopf) und der Empfänger für den Knopf.
 * Hält die Activity nur so lange wie diese den Controller hält; der Konstruktor greift noch nicht auf sie zu.
 *
 * Die Action ist in Dev- und Release-App gleich. Getrennt werden sie durch `setPackage(packageName)` (Debug:
 * `com.cinemasub.app.dev`, Release: `com.cinemasub.app`) und `RECEIVER_NOT_EXPORTED`: Der Knopf erreicht nur die App,
 * deren Fenster er gehört.
 */
class ActivityPipWindow(private val activity: Activity) : PipWindow {
    private var onToggle: (() -> Unit)? = null
    private var registered = false
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ACTION_TOGGLE) onToggle?.invoke()
        }
    }

    override val autoEnterSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    override fun setParams(running: Boolean, autoEnter: Boolean) {
        runCatching { activity.setPictureInPictureParams(params(running, autoEnter)) }
    }

    override fun enter(running: Boolean, autoEnter: Boolean) {
        runCatching { activity.enterPictureInPictureMode(params(running, autoEnter)) }
    }

    override fun startToggleReceiver(onToggle: () -> Unit) {
        this.onToggle = onToggle
        if (registered) return
        ContextCompat.registerReceiver(activity, receiver, IntentFilter(ACTION_TOGGLE), ContextCompat.RECEIVER_NOT_EXPORTED)
        registered = true
    }

    override fun stopToggleReceiver() {
        onToggle = null
        if (!registered) return
        activity.unregisterReceiver(receiver)
        registered = false
    }

    private fun params(running: Boolean, autoEnter: Boolean): PictureInPictureParams {
        val intent = Intent(ACTION_TOGGLE).setPackage(activity.packageName)
        val pending = PendingIntent.getBroadcast(activity, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val label = activity.getString(if (running) R.string.player_pause else R.string.player_play)
        val icon = Icon.createWithResource(activity, if (running) R.drawable.ic_pip_pause else R.drawable.ic_pip_play)
        return PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .setActions(listOf(RemoteAction(icon, label, label, pending)))
            .apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setAutoEnterEnabled(autoEnter)
                    setSeamlessResizeEnabled(true)
                }
            }
            .build()
    }

    companion object {
        const val ACTION_TOGGLE = "com.cinemasub.app.PIP_TOGGLE"
    }
}
