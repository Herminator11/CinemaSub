package com.cinemasub.app.ui.player

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import com.cinemasub.app.R
import com.cinemasub.app.ui.formatSpeed
import com.cinemasub.app.ui.theme.top

private val TabMinHeight = 48.dp

internal enum class PlayerSheetTab(val label: Int) {
    SPEED(R.string.player_tab_speed), SYNC(R.string.player_tab_sync), APPEARANCE(R.string.player_tab_appearance),
}

/**
 * Ein Panel von unten mit Tabs Tempo, Sync und Darstellung (P-M5, P-S6) statt selbstgebauter Panels.
 * Der Scrim ist durchsichtig und die Höhe begrenzt, damit der Untertitel sichtbar bleibt, während man ihn abgleicht;
 * die gemessene Höhe meldet [onHeightChange], damit die Untertitelebene darüber Platz macht.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerSheet(
    tab: PlayerSheetTab,
    onTabChange: (PlayerSheetTab) -> Unit,
    state: PlayerUiState,
    actions: PlayerActions,
    maxHeight: Dp,
    onHeightChange: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = MaterialTheme.shapes.large.top(),
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = Color.Transparent,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0) },
    ) {
        SheetWindowEffect(state.brightness)
        Column(Modifier.heightIn(max = maxHeight).navigationBarsPadding().onSizeChanged { onHeightChange(it.height) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PrimaryTabRow(
                    selectedTabIndex = tab.ordinal, modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.surface,
                ) {
                    PlayerSheetTab.entries.forEach { t ->
                        // Inhalt statt text-Parameter: Der setzt 16 dp Innenabstand je Seite, und „Darstellung"
                        // brach auf einem 411-dp-Handy in zwei Zeilen um (Gerätetest 20.12.).
                        Tab(
                            selected = t == tab, onClick = { onTabChange(t) },
                            modifier = Modifier.heightIn(min = TabMinHeight),
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ) {
                            Text(
                                stringResource(t.label), maxLines = 1, softWrap = false,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                    }
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, stringResource(R.string.player_sheet_close)) }
            }
            when (tab) {
                PlayerSheetTab.SPEED -> SpeedTab(state.speed, onPick = { actions.setSpeed(it); onDismiss() })
                PlayerSheetTab.SYNC -> SyncTab(state, actions)
                PlayerSheetTab.APPEARANCE -> AppearanceTab(state, actions)
            }
        }
    }
}

/** Tempo-Auswahl: gewähltes Tempo mit Häkchen und `selected`-Semantik, nicht nur farbig (P-A3). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpeedTab(current: Float, onPick: (Float) -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        SPEEDS.forEach { v ->
            val selected = v == current
            FilterChip(
                selected = selected,
                onClick = { onPick(v) },
                label = { Text(formatSpeed(v)) },
                leadingIcon = if (selected) {
                    { Icon(Icons.Rounded.Check, null, Modifier.size(FilterChipDefaults.IconSize)) }
                } else null,
                shape = MaterialTheme.shapes.small,
            )
        }
    }
}

/**
 * Das Panel ist ein eigenes Fenster und erbt weder Vollbild noch Kino-Helligkeit sicher (design-review P-S6).
 * Deshalb beides auch auf das Panel-Fenster anwenden. Wirkung nur am Gerät prüfbar.
 */
@Composable
private fun SheetWindowEffect(brightness: Int) {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window ?: return
    DisposableEffect(window) {
        hideSystemBars(window)
        onDispose {}
    }
    LaunchedEffect(window, brightness) { setWindowBrightness(window, brightness / 100f) }
}
