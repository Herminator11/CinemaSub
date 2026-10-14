package com.cinemasub.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.core.content.ContextCompat
import com.cinemasub.app.ui.Pip
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cinemasub.app.ui.CinemaTheme
import com.cinemasub.app.ui.HomeScreen
import com.cinemasub.app.ui.HomeViewModel
import com.cinemasub.app.ui.PlayerScreen
import com.cinemasub.app.ui.PlayerViewModel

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

    override fun onDestroy() {
        if (pipReceiverRegistered) { unregisterReceiver(pipReceiver); pipReceiverRegistered = false }
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repo = (application as CinemaSubApp).repository
        setContent {
            CinemaTheme {
                var openId by rememberSaveable { mutableStateOf<String?>(null) }
                val id = openId
                if (id == null) {
                    val vm: HomeViewModel = viewModel(factory = HomeViewModel.Factory(repo))
                    HomeScreen(vm, onOpen = { openId = it })
                } else {
                    val vm: PlayerViewModel = viewModel(key = id, factory = PlayerViewModel.Factory(repo, id))
                    PlayerScreen(vm, onExit = { openId = null })
                }
            }
        }
    }
}
