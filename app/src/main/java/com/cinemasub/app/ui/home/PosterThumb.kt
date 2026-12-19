package com.cinemasub.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.cinemasub.app.data.TmdbClient

/**
 * Poster aus TMDB oder, ohne Poster, ein Vektor-Icon als Platzhalter (H-U6, statt Flaggen- bzw. Filmstreifen-Emoji).
 * Dekorativ (`contentDescription = null`): Den Titel liest TalkBack schon aus der Karte (H-A5).
 * Das Bild füllt nur die vorgegebene Fläche und bestimmt die Kartenhöhe nicht mit.
 */
@Composable
internal fun PosterThumb(
    posterPath: String?,
    placeholder: ImageVector,
    shape: Shape,
    placeholderColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(modifier.clip(shape).background(placeholderColor), contentAlignment = Alignment.Center) {
        if (posterPath != null) {
            AsyncImage(
                model = "${TmdbClient.IMAGE_BASE}$posterPath",
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Icon(placeholder, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(32.dp))
        }
    }
}
