package com.cinemasub.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import com.cinemasub.app.ui.CinemaTheme
import com.cinemasub.app.ui.navigation.AppNavHost
import com.cinemasub.app.data.SubtitleRepository
import com.cinemasub.app.ui.player.Pip
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {
    private val repo: SubtitleRepository by inject()

    private val pipReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Pip.ACTION_TOGGLE) Pip.onToggle?.invoke()
        }
    }
    private var pipReceiverRegistered = false

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        Pip.enterIfArmed(this)
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        Pip.inPip = isInPictureInPictureMode
        if (isInPictureInPictureMode && !pipReceiverRegistered) {
            ContextCompat.registerReceiver(this, pipReceiver, IntentFilter(Pip.ACTION_TOGGLE), ContextCompat.RECEIVER_NOT_EXPORTED)
            pipReceiverRegistered = true
        } else if (!isInPictureInPictureMode && pipReceiverRegistered) {
            unregisterReceiver(pipReceiver)
            pipReceiverRegistered = false
        }
    }

    override fun onResume() {
        super.onResume()
        // Callback kann ausbleiben, wenn das Fenster geschlossen wurde: Zustand direkt von der Activity lesen.
        Pip.inPip = isInPictureInPictureMode
    }

    override fun onDestroy() {
        Pip.inPip = false
        if (pipReceiverRegistered) { unregisterReceiver(pipReceiver); pipReceiverRegistered = false }
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Pip.inPip = false
        // Systemleisten immer mit hellen Symbolen, unabhängig vom System-Theme (die App ist nur dunkel)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            CinemaTheme { AppNavHost(repo) }
        }
    }
}
