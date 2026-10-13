package com.cinemasub.app

import android.os.Bundle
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
