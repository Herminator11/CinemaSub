package com.cinemasub.app.ui.home

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinemasub.app.data.FileDetails
import com.cinemasub.app.data.FileDetailsReader
import com.cinemasub.app.data.LibraryFilter
import com.cinemasub.app.data.LibraryQuery
import com.cinemasub.app.data.SeriesGrouping
import com.cinemasub.app.data.SortMode
import com.cinemasub.app.data.SubtitleFile
import com.cinemasub.app.data.SubtitleRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class HomeViewModel(private val repo: SubtitleRepository, private val detailsReader: FileDetailsReader) : ViewModel() {
    /** Alle Dateien; `null`, solange Room noch nicht geantwortet hat (H-F1: kein Leer-Zustand beim Start). */
    val files: StateFlow<List<SubtitleFile>?> =
        repo.files.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Suche, Sortierung und Filter
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query
    private val _sort = MutableStateFlow(SortMode.RECENT)
    val sort: StateFlow<SortMode> = _sort
    private val _filter = MutableStateFlow(LibraryFilter.ALL)
    val filter: StateFlow<LibraryFilter> = _filter
    private val _language = MutableStateFlow<String?>(null)
    val language: StateFlow<String?> = _language

    fun setQuery(q: String) { _query.value = q }
    fun setSort(s: SortMode) { _sort.value = s }
    fun setFilter(f: LibraryFilter) { _filter.value = f }
    fun setLanguage(code: String?) { _language.value = code }
    fun clearFilters() { _query.value = ""; _filter.value = LibraryFilter.ALL; _language.value = null }

    /** Die sichtbare Liste nach Suche, Filter und Sortierung. */
    val visible: StateFlow<List<SubtitleFile>> =
        combine(repo.files, _query, _sort, _filter, _language) { all, q, sort, filter, lang ->
            LibraryQuery.apply(all, q, sort, filter, lang)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Aufgeklappte Serien (Schlüssel der Gruppen)
    private val _expanded = MutableStateFlow<Set<String>>(emptySet())
    val expanded: StateFlow<Set<String>> = _expanded
    fun toggleGroup(key: String) { _expanded.value = _expanded.value.let { if (key in it) it - key else it + key } }

    // Import und Poster-Suche im Hintergrund (H-F6, H-F7)
    private val _importing = MutableStateFlow(false)
    private val _backfilling = MutableStateFlow(true)

    /** Läuft gerade ein Import oder die Poster-Suche für noch ungeprüfte Dateien? */
    val busy: StateFlow<Boolean> =
        combine(_importing, _backfilling, repo.files) { importing, backfilling, all ->
            importing || (backfilling && all.any { !it.posterChecked })
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    init {
        viewModelScope.launch {
            try {
                repo.backfillPosters()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Ohne Netz bleibt die Zuordnung offen; der nächste Start versucht es erneut.
            } finally {
                _backfilling.value = false
            }
        }
    }

    /** Einmal-Meldungen: ein Kanal statt StateFlow, damit dieselbe Meldung auch zweimal hintereinander erscheint. */
    private val _messages = Channel<HomeMessage>(Channel.BUFFERED)
    val messages: Flow<HomeMessage> = _messages.receiveAsFlow()

    private val _undo = MutableStateFlow<UndoEvent?>(null)
    val undo: StateFlow<UndoEvent?> = _undo
    fun undoShown() { _undo.value = null }

    fun import(uri: Uri) {
        viewModelScope.launch {
            _importing.value = true
            val message = try {
                val outcome = repo.import(uri)
                val file = outcome.file
                when {
                    !outcome.isNew -> HomeMessage.AlreadyInLibrary(file.mediaTitle ?: file.name)
                    outcome.lookup == null -> HomeMessage.Added(file.name)
                    else -> recognition(file, outcome.lookup)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: IllegalArgumentException) {
                HomeMessage.ImportNoSubtitles
            } catch (_: Exception) {
                HomeMessage.ImportFailed
            } finally {
                _importing.value = false
            }
            _messages.send(message)
        }
    }

    /**
     * Wartet kurz auf die Titelzuordnung (die Ladeanzeige bleibt so lange sichtbar). Dauert es länger, bleibt es bei
     * „Hinzugefügt“, und die Suche läuft im App-Scope des Repositorys weiter.
     */
    private suspend fun recognition(file: SubtitleFile, lookup: Deferred<SubtitleRepository.LookupResult>): HomeMessage {
        val result = try {
            withTimeoutOrNull(LOOKUP_TIMEOUT_MS) { lookup.await() }
        } catch (e: CancellationException) {
            if (!lookup.isCancelled) throw e
            null
        } catch (_: Exception) {
            null // Die Datei ist schon in der Bibliothek; ein Fehler der Zuordnung ist kein Importfehler
        }
        return when (result) {
            SubtitleRepository.LookupResult.MATCHED -> repo.get(file.id)?.let { matched ->
                val episode = SeriesGrouping.episodeOf(matched)?.label?.takeIf { matched.mediaType == "tv" }
                HomeMessage.Recognized(matched, matched.mediaTitle ?: matched.name, matched.releaseYear, episode)
            } ?: HomeMessage.Added(file.name)
            SubtitleRepository.LookupResult.NO_MATCH -> HomeMessage.Unrecognized(file)
            SubtitleRepository.LookupResult.OFFLINE, null -> HomeMessage.Added(file.name)
        }
    }

    fun refreshPoster(file: SubtitleFile, query: String? = null) {
        viewModelScope.launch {
            when (repo.lookupPoster(file, query)) {
                SubtitleRepository.LookupResult.MATCHED -> Unit
                SubtitleRepository.LookupResult.NO_MATCH -> _messages.send(HomeMessage.NoMatch(query))
                SubtitleRepository.LookupResult.OFFLINE -> _messages.send(HomeMessage.TmdbOffline)
            }
        }
    }

    fun delete(file: SubtitleFile) {
        viewModelScope.launch {
            repo.delete(file)
            _undo.value = UndoEvent(HomeMessage.Removed(file.mediaTitle ?: file.name)) { viewModelScope.launch { repo.restore(file) } }
        }
    }

    fun deleteAll(files: List<SubtitleFile>, label: String) {
        viewModelScope.launch {
            files.forEach { repo.delete(it) }
            _undo.value = UndoEvent(HomeMessage.RemovedEpisodes(label, files.size)) { viewModelScope.launch { files.forEach { repo.restore(it) } } }
        }
    }

    fun resetAll(files: List<SubtitleFile>, label: String) {
        viewModelScope.launch {
            val before = files.mapNotNull { repo.get(it.id) }
            before.forEach { repo.resetProgress(it.id) }
            _undo.value = UndoEvent(HomeMessage.ResetEpisodes(label, before.size)) { viewModelScope.launch { before.forEach { repo.restoreProgress(it) } } }
        }
    }

    /** Setzt Position, Sync-Offset und Tempo zurück (Schrift und Helligkeit bleiben). */
    fun reset(file: SubtitleFile) {
        viewModelScope.launch {
            val current = repo.get(file.id) ?: return@launch
            repo.resetProgress(file.id)
            _undo.value = UndoEvent(HomeMessage.Reset(file.mediaTitle ?: file.name)) { viewModelScope.launch { repo.restoreProgress(current) } }
        }
    }

    fun setLanguage(file: SubtitleFile, code: String?) {
        viewModelScope.launch { repo.setLanguage(file.id, code) }
    }

    // Dateidetails (Sheet): Datei sofort, Angaben nach dem Lesen im Hintergrund
    private val _details = MutableStateFlow<DetailsSheetState?>(null)
    val details: StateFlow<DetailsSheetState?> = _details

    fun showDetails(file: SubtitleFile) {
        _details.value = DetailsSheetState(file, null)
        viewModelScope.launch {
            val read = detailsReader.read(file)
            _details.value = _details.value?.takeIf { it.file.id == file.id }?.copy(details = read) ?: return@launch
        }
    }

    fun hideDetails() { _details.value = null }

    /** „Öffnen mit…“ fand keine passende App. Das Sheet schließt, sonst läge die Snackbar verdeckt darunter. */
    fun noAppToOpen() {
        _details.value = null
        _messages.trySend(HomeMessage.NoAppToOpen)
    }

    private companion object {
        /** Obergrenze für das Warten auf TMDB nach einem Import. */
        const val LOOKUP_TIMEOUT_MS = 5_000L
    }
}

/** Offenes Sheet „Dateidetails“; [details] ist `null`, solange gelesen wird. */
data class DetailsSheetState(val file: SubtitleFile, val details: FileDetails?)
