package com.cinemasub.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cinemasub.app.data.SubdlClient
import com.cinemasub.app.data.SubdlSubtitle
import com.cinemasub.app.data.SubtitleRepository
import com.cinemasub.app.data.TmdbClient
import com.cinemasub.app.data.TmdbMatch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
    val error: String? = null,
)

/** Ein „Hinzugefügt“-Ereignis für die Snackbar; [id] öffnet die Datei im Kino-Modus. */
data class AddedEvent(val title: String, val id: String)

class FindSubtitlesViewModel(private val repo: SubtitleRepository) : ViewModel() {
    private val _state = MutableStateFlow(FindState(language = repo.settings.settings.value.searchLanguage))
    val state: StateFlow<FindState> = _state
    private val _added = MutableStateFlow<AddedEvent?>(null)
    val added: StateFlow<AddedEvent?> = _added
    fun addedShown() { _added.value = null }

    private var searchJob: Job? = null
    private var subsJob: Job? = null

    val configured: Boolean get() = SubdlClient.isConfigured && TmdbClient.isConfigured

    fun setQuery(q: String) = _state.update { it.copy(query = q) }
    fun setSeason(v: String) = _state.update { it.copy(season = v.filter(Char::isDigit).take(3)) }
    fun setEpisode(v: String) = _state.update { it.copy(episode = v.filter(Char::isDigit).take(4)) }

    fun search() {
        val q = _state.value.query.trim()
        if (q.isEmpty()) return
        searchJob?.cancel()
        subsJob?.cancel()
        searchJob = viewModelScope.launch {
            _state.update { it.copy(searching = true, error = null, selected = null, subs = null, loadingSubs = false) }
            try {
                val results = TmdbClient.searchTitles(q)
                _state.update { it.copy(results = results, searched = true, searching = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(searching = false, error = "Keine Verbindung zu TMDB") }
            }
        }
    }

    fun select(match: TmdbMatch) {
        subsJob?.cancel()
        _state.update { it.copy(selected = match, subs = null, error = null) }
        if (match.mediaType == "movie") loadSubs()
    }

    /** Zurück von der Untertitel-Liste zur Titel-Auswahl. Gibt false zurück, wenn es nichts zu schließen gab. */
    fun back(): Boolean {
        if (_state.value.selected == null) return false
        subsJob?.cancel()
        _state.update { it.copy(selected = null, subs = null, loadingSubs = false, error = null) }
        return true
    }

    fun setLanguage(code: String) {
        _state.update { it.copy(language = code) }
        if (_state.value.selected?.mediaType == "movie" || _state.value.subs != null) loadSubs()
    }

    fun loadSubs() {
        val s = _state.value
        val match = s.selected ?: return
        subsJob?.cancel() // eine ältere, langsamere Antwort darf die neuere nicht überschreiben
        subsJob = viewModelScope.launch {
            _state.update { it.copy(loadingSubs = true, error = null, subs = null) }
            try {
                val subs = SubdlClient.search(match.id, match.mediaType, s.season.toIntOrNull(), s.episode.toIntOrNull(), s.language)
                _state.update { it.copy(loadingSubs = false, subs = subs) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(loadingSubs = false, error = e.message ?: "Suche fehlgeschlagen") }
            }
        }
    }

    fun download(sub: SubdlSubtitle) {
        val s = _state.value
        val match = s.selected ?: return
        if (s.downloading != null) return
        viewModelScope.launch {
            _state.update { it.copy(downloading = sub.key, error = null) }
            try {
                val files = SubdlClient.download(sub)
                val season = s.season.toIntOrNull()
                val episode = s.episode.toIntOrNull()
                val pick = SubdlClient.pickEntry(files, season.takeIf { match.mediaType == "tv" }, episode.takeIf { match.mediaType == "tv" })
                    ?: throw IllegalStateException(
                        if (files.isEmpty()) "Im Download war keine Untertiteldatei"
                        else "Im Staffelpaket wurde keine Datei für diese Folge gefunden – wähle einen Einzel-Untertitel.",
                    )
                val label = if (match.mediaType == "tv" && season != null && episode != null) "S%02dE%02d".format(season, episode) else null
                val added = repo.addDownloaded(pick.fileName, pick.bytes, match, s.language, label)
                _added.value = AddedEvent(added.mediaTitle ?: added.name, added.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: "Download fehlgeschlagen") }
            } finally {
                _state.update { it.copy(downloading = null) }
            }
        }
    }

    class Factory(private val repo: SubtitleRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = FindSubtitlesViewModel(repo) as T
    }
}
