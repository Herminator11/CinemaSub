package com.cinemasub.app.ui.search

import com.cinemasub.app.data.SubdlException
import com.cinemasub.app.data.SubdlSubtitle
import com.cinemasub.app.data.TmdbMatch
import java.io.IOException

/** Fehlerart statt roher Exception-Texte; die Texte stehen in `strings_search.xml` (siehe [messageRes]). */
enum class SearchError { Offline, Service, NoFileInDownload, NoEpisodeInPackage, Unknown }

/** Ordnet eine Exception einer Fehlerart zu: SubDL-Fehler = Dienst, übrige IO-Fehler = Netz, sonst unbekannt. */
fun classifyError(e: Throwable): SearchError = when (e) {
    is SubdlException -> SearchError.Service
    is IOException -> SearchError.Offline
    else -> SearchError.Unknown
}

data class FindState(
    val query: String = "",
    val searching: Boolean = false,
    val searched: Boolean = false,
    val results: List<TmdbMatch> = emptyList(),
    val selected: TmdbMatch? = null,
    val season: String = "1",
    val episode: String = "1",
    val language: String = "en",
    val loadingSubs: Boolean = false,
    val subs: List<SubdlSubtitle>? = null,
    val downloading: String? = null,
    /** Titelsuche (TMDB) fehlgeschlagen; die Seite zeigt „Erneut versuchen“. */
    val titleError: SearchError? = null,
    /** Untertitelsuche (SubDL) fehlgeschlagen; die Seite zeigt „Erneut versuchen“. */
    val subsError: SearchError? = null,
)

/** Einmal-Ereignisse für die Snackbar. Sie liegen in einem Kanal und kommen nach Drehen oder Neuaufbau nicht noch einmal. */
sealed interface SearchEvent {
    /** Untertitel wurde hinzugefügt; [id] öffnet die Datei im Kino-Modus. */
    data class Added(val title: String, val id: String) : SearchEvent
    /** Download fehlgeschlagen (die Fehlerseiten decken nur die Suche ab). */
    data class DownloadFailed(val error: SearchError) : SearchEvent
}

/** Was unter dem Suchfeld steht (Titelauswahl). */
enum class TitlePhase { Start, Loading, Results, Empty, Error }

/** Was unter Titel und Sprachauswahl steht (Untertitelliste). */
enum class SubsPhase { Prompt, Loading, Results, Empty, Error }

fun FindState.titlePhase(): TitlePhase = when {
    searching -> TitlePhase.Loading
    titleError != null -> TitlePhase.Error
    !searched -> TitlePhase.Start
    results.isEmpty() -> TitlePhase.Empty
    else -> TitlePhase.Results
}

fun FindState.subsPhase(): SubsPhase = when {
    loadingSubs -> SubsPhase.Loading
    subsError != null -> SubsPhase.Error
    subs == null -> SubsPhase.Prompt
    subs.isEmpty() -> SubsPhase.Empty
    else -> SubsPhase.Results
}
