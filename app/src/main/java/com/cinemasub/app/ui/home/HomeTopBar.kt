package com.cinemasub.app.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.cinemasub.app.R
import com.cinemasub.app.data.SortMode
import com.cinemasub.app.ui.theme.CinemaType

/**
 * Leiste oben: Titel bzw. Suchfeld, Suche, Datei hinzufügen, Sortierung, Einstellungen.
 * „Datei hinzufügen“ ist die zweite Aktion und steht hier statt als zweiter FAB (H-E7).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeTopBar(
    searching: Boolean,
    onSearchingChange: (Boolean) -> Unit,
    query: String,
    onQuery: (String) -> Unit,
    sort: SortMode,
    onSort: (SortMode) -> Unit,
    onAddFile: () -> Unit,
    onSettings: () -> Unit,
) {
    TopAppBar(
        navigationIcon = {
            if (searching) {
                IconButton(onClick = { onQuery(""); onSearchingChange(false) }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.home_search_close))
                }
            }
        },
        title = {
            // Wechsel Titel ↔ Suchfeld nur als Antwort auf den Tipp (H-N2)
            AnimatedContent(searching, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "title") { open ->
                if (open) SearchField(query, onQuery) else Text(stringResource(R.string.home_title), style = MaterialTheme.typography.headlineLarge)
            }
        },
        actions = {
            if (!searching) {
                IconButton(onClick = { onSearchingChange(true) }) { Icon(Icons.Rounded.Search, stringResource(R.string.home_search_open)) }
                IconButton(onClick = onAddFile) { Icon(Icons.AutoMirrored.Rounded.NoteAdd, stringResource(R.string.home_add_file)) }
            }
            SortMenu(sort, onSort)
            if (!searching) {
                IconButton(onClick = onSettings) { Icon(Icons.Rounded.Settings, stringResource(R.string.home_settings)) }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            // Titel neutral: Cyan gehört der Hauptaktion (H-N4)
            titleContentColor = MaterialTheme.colorScheme.onBackground,
            navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
            actionIconContentColor = MaterialTheme.colorScheme.onBackground,
        ),
    )
}

/** Suchfeld als Material-`TextField` mit Platzhalter und Löschen-Knopf (H-E2). */
@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    TextField(
        value = query, onValueChange = onQuery, singleLine = true,
        textStyle = CinemaType.bodyXLarge,
        placeholder = { Text(stringResource(R.string.home_search_placeholder), style = CinemaType.bodyXLarge) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQuery("") }) { Icon(Icons.Rounded.Close, stringResource(R.string.home_search_clear)) }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            unfocusedIndicatorColor = MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier.fillMaxWidth().focusRequester(focus),
    )
    LaunchedEffect(Unit) { focus.requestFocus() }
}

/** Sortiermenü; die aktive Sortierung trägt ein Häkchen (H-E5, H-U4). */
@Composable
private fun SortMenu(sort: SortMode, onSort: (SortMode) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.AutoMirrored.Rounded.Sort, stringResource(R.string.home_sort)) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
            SortMode.entries.forEach { mode ->
                DropdownMenuItem(
                    text = { Text(mode.text()) },
                    leadingIcon = {
                        if (mode == sort) Icon(Icons.Rounded.Check, contentDescription = null) else Spacer(Modifier.size(24.dp))
                    },
                    onClick = { onSort(mode); open = false },
                    modifier = Modifier.semantics { selected = mode == sort },
                )
            }
        }
    }
}
