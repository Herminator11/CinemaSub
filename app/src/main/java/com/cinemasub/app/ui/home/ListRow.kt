package com.cinemasub.app.ui.home

import com.cinemasub.app.data.SeriesGroup
import com.cinemasub.app.data.SeriesGrouping
import com.cinemasub.app.data.Single
import com.cinemasub.app.data.SubtitleFile

/** Zeilen der Liste: Einzeltitel, Serien-Kopf oder aufgeklappte Folge. */
internal sealed interface ListRow {
    val key: String

    data class One(val file: SubtitleFile) : ListRow { override val key get() = file.id }
    data class Group(val group: SeriesGroup, val expanded: Boolean) : ListRow { override val key get() = "group-${group.key}" }
    data class Episode(val file: SubtitleFile) : ListRow { override val key get() = "ep-${file.id}" }
}

/** Was die Liste zeigt: die Weiterlesen-Kachel (falls vorhanden) und darunter die Zeilen. */
internal data class LibraryRows(val resume: SubtitleFile?, val rows: List<ListRow>)

/**
 * Zuletzt gelesener Titel (unabhängig von der Sortierung), sichtbar, solange er zu Suche und Filter passt.
 * Serien mit mehreren Folgen werden zu einer Gruppe; die Weiterlesen-Kachel nimmt nur Einzeltitel heraus.
 */
internal fun libraryRows(all: List<SubtitleFile>, visible: List<SubtitleFile>, expanded: Set<String>): LibraryRows {
    val resume = all.filter { it.lastUsedAt != null }.maxByOrNull { it.lastUsedAt!! }
        ?.takeIf { r -> r.lastPositionMs > 0 && visible.any { it.id == r.id } }
    val rows = SeriesGrouping.group(visible).flatMap { item ->
        when (item) {
            is Single -> if (item.file.id == resume?.id) emptyList<ListRow>() else listOf<ListRow>(ListRow.One(item.file))
            is SeriesGroup -> buildList<ListRow> {
                add(ListRow.Group(item, item.key in expanded))
                if (item.key in expanded) item.episodes.forEach { add(ListRow.Episode(it)) }
            }
        }
    }
    return LibraryRows(resume, rows)
}
