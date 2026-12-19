package com.cinemasub.app.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cinemasub.app.ui.AppTheme
import com.cinemasub.app.ui.theme.CinemaType

/** Plakette in Großbuchstaben („FILM", „3 FOLGEN", „HI"); [highlighted] färbt sie im Akzent. */
@Composable
fun Tag(text: String, highlighted: Boolean = false) {
    Surface(shape = MaterialTheme.shapes.extraSmall, color = if (highlighted) AppTheme.AccentTint else AppTheme.DarkSurface2) {
        Text(
            text, style = CinemaType.monoBadge,
            color = if (highlighted) AppTheme.AccentBright else AppTheme.TextSecondary,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}
