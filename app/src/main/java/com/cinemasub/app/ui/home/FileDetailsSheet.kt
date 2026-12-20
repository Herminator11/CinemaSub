package com.cinemasub.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cinemasub.app.R
import com.cinemasub.app.data.FileDetails
import com.cinemasub.app.data.FileDetailsFormat
import com.cinemasub.app.data.FileLocation
import com.cinemasub.app.data.Languages
import com.cinemasub.app.ui.AppTheme
import com.cinemasub.app.ui.theme.CinemaType
import com.cinemasub.app.ui.theme.top

/**
 * Sheet „Dateidetails“: Name, Speicherort, Größe, Format, Sprache, Anzahl, Länge, Datum und Zuordnung einer Datei,
 * dazu „Öffnen mit…“. Zustandslos: [state] kommt aus dem ViewModel; `details == null` heißt „wird gelesen“.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FileDetailsSheet(state: DetailsSheetState, onOpenWith: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = MaterialTheme.shapes.large.top(),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = null,
    ) {
        Column(Modifier.navigationBarsPadding()) {
            Row(Modifier.padding(start = 20.dp, end = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.home_details_title), style = CinemaType.panelTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, stringResource(R.string.home_details_close)) }
            }
            HorizontalDivider(color = AppTheme.Hairline)
            val details = state.details
            if (details == null) {
                val loading = stringResource(R.string.home_details_loading)
                Box(Modifier.fillMaxWidth().heightIn(min = 160.dp).semantics { contentDescription = loading }, Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                DetailsBody(details, onOpenWith)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailsBody(d: FileDetails, onOpenWith: () -> Unit) {
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Field(stringResource(R.string.home_details_name), d.name)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Field(stringResource(R.string.home_details_location), locationText(d.location))
            // Die volle URI zum Markieren und Kopieren, klein in Mono
            SelectionContainer {
                Text(d.uri, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (!d.readable) UnreadableHint()
        FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            val cell = Modifier.widthIn(min = 120.dp)
            if (d.readable) {
                d.sizeBytes?.let { Field(stringResource(R.string.home_details_size), FileDetailsFormat.size(it), cell, mono = true) }
            }
            Field(stringResource(R.string.home_details_format), d.format, cell, mono = true)
            Field(stringResource(R.string.home_details_language), languageLabel(d.language), cell)
            if (d.readable) {
                d.cueCount?.let { Field(stringResource(R.string.home_details_cues), pluralStringResource(R.plurals.home_details_cue_count, it, it), cell) }
                d.durationMs?.let { Field(stringResource(R.string.home_details_duration), FileDetailsFormat.duration(it), cell, mono = true) }
            }
        }
        Field(stringResource(R.string.home_details_added), FileDetailsFormat.dateTime(d.addedAt))
        d.title?.let { title -> Field(stringResource(R.string.home_details_media), mediaText(title, d.year, d.mediaType)) }
        d.episode?.let { Field(stringResource(R.string.home_details_episode), it) }
        if (d.readable) {
            Button(
                onClick = onOpenWith, shape = MaterialTheme.shapes.small,
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Text(stringResource(R.string.home_details_open_with), modifier = Modifier.padding(start = ButtonDefaults.IconSpacing))
            }
        }
    }
}

/** Beschriftung über Wert; TalkBack liest beides zusammen. */
@Composable
private fun Field(label: String, value: String, modifier: Modifier = Modifier, mono: Boolean = false) {
    Column(modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label.uppercase(), style = CinemaType.monoOverline, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value, style = if (mono) CinemaType.monoBody else MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun UnreadableHint() {
    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.small) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Text(
                stringResource(R.string.home_details_unreadable), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

@Composable
private fun locationText(loc: FileLocation): String = when (loc) {
    is FileLocation.Device -> {
        val volume = stringResource(if (loc.primary) R.string.home_details_loc_internal else R.string.home_details_loc_external)
        if (loc.folder.isBlank()) volume
        else volume + stringResource(R.string.home_details_loc_separator) +
            loc.folder.split('/').joinToString(stringResource(R.string.home_details_loc_separator))
    }
    FileLocation.Downloads -> stringResource(R.string.home_details_loc_downloads)
    FileLocation.AppStorage -> stringResource(R.string.home_details_loc_app)
    is FileLocation.Other -> loc.label
}

@Composable
private fun languageLabel(code: String?): String =
    Languages.all.firstOrNull { it.first == code }?.second ?: code ?: stringResource(R.string.home_details_language_none)

@Composable
private fun mediaText(title: String, year: String?, type: String?): String {
    val kind = when (type) {
        "movie" -> stringResource(R.string.home_details_movie)
        "tv" -> stringResource(R.string.home_details_series)
        else -> null
    }
    return listOfNotNull(title, year, kind).joinToString(" · ")
}
