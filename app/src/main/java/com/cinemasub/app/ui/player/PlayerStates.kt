package com.cinemasub.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cinemasub.app.R
import com.cinemasub.app.ui.theme.PlayerColors

/** Ladeanzeige auf Schwarz, mit Beschreibung für TalkBack (P-A7). */
@Composable
internal fun PlayerLoadingState() {
    val description = stringResource(R.string.player_loading)
    Box(Modifier.fillMaxSize().background(PlayerColors.screen), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.semantics { contentDescription = description })
    }
}

/** Datei fehlt oder ist nicht lesbar: Meldung und Zurück (P-E12: Text kommt aus den Ressourcen, nicht aus dem ViewModel). */
@Composable
internal fun PlayerErrorState(error: PlayerError, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(PlayerColors.screen).safeDrawingPadding().padding(32.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(error.message), textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Button(shape = MaterialTheme.shapes.small, onClick = onBack) { Text(stringResource(R.string.player_back)) }
    }
}

private val PlayerError.message: Int
    get() = when (this) {
        PlayerError.FILE_NOT_FOUND -> R.string.player_error_not_found
        PlayerError.FILE_UNREADABLE -> R.string.player_error_unreadable
    }
