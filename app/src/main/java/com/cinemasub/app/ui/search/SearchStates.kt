package com.cinemasub.app.ui.search

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cinemasub.app.R
import com.cinemasub.app.ui.AppTheme
import com.cinemasub.app.ui.theme.CinemaType

/** Zustandsseite mit Titel, Text und optionaler Aktion (Start, leer, Fehler). Kandidat für ui/components. */
@Composable
fun StateMessage(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    action: Pair<String, () -> Unit>? = null,
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, Modifier.size(40.dp), tint = AppTheme.TextSecondary)
            Spacer(Modifier.height(6.dp))
        }
        Text(title, style = CinemaType.panelTitle, color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center)
        Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (action != null) {
            Spacer(Modifier.height(10.dp))
            Button(onClick = action.second, shape = MaterialTheme.shapes.small) { Text(action.first) }
        }
    }
}

@Composable
fun SearchErrorMessage(title: String, error: SearchError, onRetry: () -> Unit) {
    StateMessage(
        title = title, text = stringResource(error.messageRes()), icon = Icons.Rounded.CloudOff,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        action = stringResource(R.string.search_retry) to onRetry,
    )
}

@Composable
fun SearchLoading(description: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(32.dp).semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}
