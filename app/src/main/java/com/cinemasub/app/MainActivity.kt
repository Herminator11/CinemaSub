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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cinemasub.app.ui.CinemaTheme
import com.cinemasub.app.ui.home.HomeScreen
import com.cinemasub.app.ui.home.HomeViewModel
import com.cinemasub.app.ui.player.Pip
import com.cinemasub.app.ui.player.PlayerScreen
import com.cinemasub.app.ui.player.PlayerViewModel
import com.cinemasub.app.ui.search.FindSubtitlesScreen
import com.cinemasub.app.ui.search.FindSubtitlesViewModel
import com.cinemasub.app.ui.settings.SettingsScreen
import com.cinemasub.app.ui.settings.SettingsViewModel

class MainActivity : ComponentActivity() {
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
        val repo = (application as CinemaSubApp).repository
        setContent {
            CinemaTheme {
                var openId by rememberSaveable { mutableStateOf<String?>(null) }
                var finding by rememberSaveable { mutableStateOf(false) }
                var inSettings by rememberSaveable { mutableStateOf(false) }
                val id = openId
                if (id == null && inSettings) {
                    val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory(repo))
                    SettingsScreen(vm, onBack = { inSettings = false })
                } else if (id == null && finding) {
                    val vm: FindSubtitlesViewModel = viewModel(factory = FindSubtitlesViewModel.Factory(repo))
                    FindSubtitlesScreen(vm, onBack = { finding = false }, onOpen = { finding = false; openId = it })
                } else if (id == null) {
                    val vm: HomeViewModel = viewModel(factory = HomeViewModel.Factory(repo))
                    HomeScreen(vm, onOpen = { openId = it }, onFind = { finding = true }, onSettings = { inSettings = true })
                } else {
                    val vm: PlayerViewModel = viewModel(key = id, factory = PlayerViewModel.Factory(repo, id))
                    PlayerScreen(vm, onExit = { openId = null })
                }
            }
        }
    }
}
