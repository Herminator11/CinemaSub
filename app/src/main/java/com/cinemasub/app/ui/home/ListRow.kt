package com.cinemasub.app.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.cinemasub.app.data.SeriesGroup
import com.cinemasub.app.data.SubtitleFile

/** Zeilen der Liste: Einzeltitel, Serien-Kopf oder aufgeklappte Folge. */
internal sealed interface ListRow {
    val key: String

    data class One(val file: SubtitleFile) : ListRow { override val key get() = file.id }
    data class Group(val group: SeriesGroup, val expanded: Boolean) : ListRow { override val key get() = "group-${group.key}" }
    data class Episode(val file: SubtitleFile) : ListRow { override val key get() = "ep-${file.id}" }
}
