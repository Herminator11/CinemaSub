package com.cinemasub.app.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cinemasub.app.data.SubdlClient
import com.cinemasub.app.data.SubdlSubtitle
import com.cinemasub.app.data.SubtitleRepository
import com.cinemasub.app.data.SubtitleSource
import com.cinemasub.app.data.TitleSearch
import com.cinemasub.app.data.TmdbMatch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class FindSubtitlesViewModel(
    private val repo: SubtitleRepository,
    private val titles: TitleSearch,
    private val subtitles: SubtitleSource,
) : ViewModel() {
    private val _state = MutableStateFlow(FindState(language = repo.settings.settings.value.searchLanguage))
    val state: StateFlow<FindState> = _state
    private val _events = Channel<SearchEvent>(Channel.BUFFERED)
    /** Einmal-Ereignisse (Hinzugefügt, Download-Fehler): jedes kommt genau einmal an, auch zweimal derselbe Fehler. */
    val events: Flow<SearchEvent> = _events.receiveAsFlow()

    private var searchJob: Job? = null
    private var subsJob: Job? = null

    val configured: Boolean get() = subtitles.isConfigured && titles.isConfigured

    fun setQuery(q: String) = _state.update { it.copy(query = q) }
    fun setSeason(v: String) = _state.update { it.copy(season = v.filter(Char::isDigit).take(3)) }
    fun setEpisode(v: String) = _state.update { it.copy(episode = v.filter(Char::isDigit).take(4)) }

    fun search() {
        val q = _state.value.query.trim()
        if (q.isEmpty()) return
        searchJob?.cancel()
        subsJob?.cancel()
        searchJob = viewModelScope.launch {
            _state.update { it.copy(searching = true, titleError = null, subsError = null, selected = null, subs = null, loadingSubs = false) }
            try {
                val results = titles.searchTitles(q)
                _state.update { it.copy(results = results, searched = true, searching = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(searching = false, titleError = classifyError(e)) }
            }
        }
    }

    fun select(match: TmdbMatch) {
        subsJob?.cancel()
        _state.update { it.copy(selected = match, subs = null, subsError = null) }
        if (match.mediaType == "movie") loadSubs()
    }

    /** Zurück von der Untertitel-Liste zur Titel-Auswahl. Gibt false zurück, wenn es nichts zu schließen gab. */
    fun back(): Boolean {
        if (_state.value.selected == null) return false
        subsJob?.cancel()
        _state.update { it.copy(selected = null, subs = null, loadingSubs = false, subsError = null) }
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
            _state.update { it.copy(loadingSubs = true, subsError = null, subs = null) }
            try {
                val subs = subtitles.search(match.id, match.mediaType, s.season.toIntOrNull(), s.episode.toIntOrNull(), s.language)
                _state.update { it.copy(loadingSubs = false, subs = subs) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(loadingSubs = false, subsError = classifyError(e)) }
            }
        }
    }

    fun download(sub: SubdlSubtitle) {
        val s = _state.value
        val match = s.selected ?: return
        if (s.downloading != null) return
        viewModelScope.launch {
            _state.update { it.copy(downloading = sub.key) }
            try {
                val files = subtitles.download(sub)
                val season = s.season.toIntOrNull()
                val episode = s.episode.toIntOrNull()
                val pick = SubdlClient.pickEntry(files, season.takeIf { match.mediaType == "tv" }, episode.takeIf { match.mediaType == "tv" })
                    ?: run {
                        _events.send(SearchEvent.DownloadFailed(if (files.isEmpty()) SearchError.NoFileInDownload else SearchError.NoEpisodeInPackage))
                        return@launch
                    }
                val label = if (match.mediaType == "tv" && season != null && episode != null) "S%02dE%02d".format(season, episode) else null
                val added = repo.addDownloaded(pick.fileName, pick.bytes, match, s.language, label)
                _events.send(SearchEvent.Added(added.mediaTitle ?: added.name, added.id))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.send(SearchEvent.DownloadFailed(classifyError(e)))
            } finally {
                _state.update { it.copy(downloading = null) }
            }
        }
    }

    class Factory(private val repo: SubtitleRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = FindSubtitlesViewModel(repo, com.cinemasub.app.data.TmdbClient, SubdlClient) as T
    }
}
