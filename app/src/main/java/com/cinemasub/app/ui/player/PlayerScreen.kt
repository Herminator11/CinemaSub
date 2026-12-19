package com.cinemasub.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cinemasub.app.ui.theme.PlayerColors

@Composable
fun PlayerScreen(vm: PlayerViewModel, onExit: () -> Unit) {
    // Ohne Surface ist LocalContentColor schwarz – im Player gilt überall Weiß als Standard-Textfarbe.
    CompositionLocalProvider(LocalContentColor provides PlayerColors.onScrim) {
        PlayerContent(vm, onExit)
    }
}

@Composable
private fun PlayerContent(vm: PlayerViewModel, onExit: () -> Unit) {
    DisposableEffect(vm) {
        vm.start()
        onDispose { vm.stop() }
    }
    val loaded by vm.loaded.collectAsState()
    val error by vm.error.collectAsState()

    if (error != null) {
        Column(Modifier.fillMaxSize().background(PlayerColors.screen).padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(error!!, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            Button(shape = MaterialTheme.shapes.small, onClick = onExit) { Text("Zurück") }
        }
        return
    }
    if (!loaded) {
        Box(Modifier.fillMaxSize().background(PlayerColors.screen), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    CinemaPlayer(vm, onExit)
}
