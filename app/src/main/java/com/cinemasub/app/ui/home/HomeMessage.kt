package com.cinemasub.app.ui.home

import android.content.res.Resources
import com.cinemasub.app.R

/** Meldungen der Bibliothek für die Snackbar. Das ViewModel liefert die Art, der Text kommt aus `strings_home.xml` (H-F4, H-S5). */
sealed interface HomeMessage {
    data class Added(val title: String) : HomeMessage
    data class AlreadyInLibrary(val title: String) : HomeMessage
    data object ImportNoSubtitles : HomeMessage
    data object ImportFailed : HomeMessage
    data class NoMatch(val query: String?) : HomeMessage
    data object TmdbOffline : HomeMessage
    data class Removed(val title: String) : HomeMessage
    data class RemovedEpisodes(val series: String, val count: Int) : HomeMessage
    data class Reset(val title: String) : HomeMessage
    data class ResetEpisodes(val series: String, val count: Int) : HomeMessage
    data object NoAppToOpen : HomeMessage
}

/** Meldung mit Rückgängig-Aktion für die Snackbar. */
data class UndoEvent(val message: HomeMessage, val undo: () -> Unit)

fun HomeMessage.text(res: Resources): String = when (this) {
    is HomeMessage.Added -> res.getString(R.string.home_msg_added, title)
    is HomeMessage.AlreadyInLibrary -> res.getString(R.string.home_msg_duplicate, title)
    HomeMessage.ImportNoSubtitles -> res.getString(R.string.home_msg_import_empty)
    HomeMessage.ImportFailed -> res.getString(R.string.home_msg_import_failed)
    is HomeMessage.NoMatch ->
        query?.takeIf { it.isNotBlank() }?.let { res.getString(R.string.home_msg_no_match_query, it) }
            ?: res.getString(R.string.home_msg_no_match)
    HomeMessage.TmdbOffline -> res.getString(R.string.home_msg_offline)
    is HomeMessage.Removed -> res.getString(R.string.home_msg_removed, title)
    is HomeMessage.RemovedEpisodes -> res.getQuantityString(R.plurals.home_msg_removed_episodes, count, series, count)
    is HomeMessage.Reset -> res.getString(R.string.home_msg_reset, title)
    is HomeMessage.ResetEpisodes -> res.getQuantityString(R.plurals.home_msg_reset_episodes, count, series, count)
    HomeMessage.NoAppToOpen -> res.getString(R.string.home_msg_no_app)
}
