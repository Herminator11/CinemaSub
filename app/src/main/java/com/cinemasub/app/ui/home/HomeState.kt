package com.cinemasub.app.ui.home

import androidx.compose.runtime.Immutable
import com.cinemasub.app.data.LibraryFilter
import com.cinemasub.app.data.SeriesGroup
import com.cinemasub.app.data.SortMode
import com.cinemasub.app.data.SubtitleFile

/** Alles, was der Home-Screen anzeigt. [all] ist `null`, solange die Bibliothek lädt. */
@Immutable
data class HomeState(
    val all: List<SubtitleFile>?,
    val visible: List<SubtitleFile> = emptyList(),
    val query: String = "",
    val sort: SortMode = SortMode.RECENT,
    val filter: LibraryFilter = LibraryFilter.ALL,
    val language: String? = null,
    val expanded: Set<String> = emptySet(),
    val busy: Boolean = false,
) {
    val filtering: Boolean get() = query.isNotBlank() || filter != LibraryFilter.ALL || language != null
}

/** Callbacks des Home-Screens. Das ViewModel bleibt in [HomeScreen]; alles darunter ist zustandslos. */
@Immutable
class HomeActions(
    val onOpen: (String) -> Unit = {},
    val onFind: () -> Unit = {},
    val onSettings: () -> Unit = {},
    val onAddFile: () -> Unit = {},
    val onQuery: (String) -> Unit = {},
    val onSort: (SortMode) -> Unit = {},
    val onFilter: (LibraryFilter) -> Unit = {},
    val onLanguageFilter: (String?) -> Unit = {},
    val onClearFilters: () -> Unit = {},
    val onToggleGroup: (String) -> Unit = {},
    val file: FileActions = FileActions(),
    val onRefreshGroupPoster: (SeriesGroup) -> Unit = {},
    val onResetGroup: (SeriesGroup) -> Unit = {},
    val onDeleteGroup: (SeriesGroup) -> Unit = {},
)

/** Aktionen einer einzelnen Datei (Karte, Weiterlesen-Kachel, Folge) – Inhalt des Kontextmenüs. */
@Immutable
class FileActions(
    val onPlayVideo: (SubtitleFile) -> Unit = {},
    val onRefreshPoster: (SubtitleFile) -> Unit = {},
    val onEditPosterQuery: (SubtitleFile) -> Unit = {},
    val onLanguage: (SubtitleFile, String?) -> Unit = { _, _ -> },
    val onDetails: (SubtitleFile) -> Unit = {},
    val onReset: (SubtitleFile) -> Unit = {},
    val onDelete: (SubtitleFile) -> Unit = {},
)
