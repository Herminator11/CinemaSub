package com.cinemasub.app.ui.player

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.Forward5
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Replay30
import androidx.compose.material.icons.rounded.Replay5
import androidx.compose.ui.graphics.vector.ImageVector

internal fun formatCountdown(ms: Long): String {
    val total = (ms + 999) / 1000
    return "%d:%02d".format(total / 60, total % 60)
}

internal fun skipIcon(back: Boolean, seconds: Int): ImageVector = when (seconds) {
    10 -> if (back) Icons.Rounded.Replay10 else Icons.Rounded.Forward10
    30 -> if (back) Icons.Rounded.Replay30 else Icons.Rounded.Forward30
    else -> if (back) Icons.Rounded.Replay5 else Icons.Rounded.Forward5
}
