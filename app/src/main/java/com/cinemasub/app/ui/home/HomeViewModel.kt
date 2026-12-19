package com.cinemasub.app.ui.home

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cinemasub.app.data.LibraryFilter
import com.cinemasub.app.data.LibraryQuery
import com.cinemasub.app.data.SortMode
import com.cinemasub.app.data.SubtitleFile
import com.cinemasub.app.data.SubtitleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Meldung mit Rückgängig-Aktion für die Snackbar. */
data class UndoEvent(val message: String, val undo: () -> Unit)

class HomeViewModel(private val repo: SubtitleRepository) : ViewModel() {
    val files: StateFlow<List<SubtitleFile>> =
        repo.files.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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

    init { viewModelScope.launch { repo.backfillPosters() } }

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message
    fun messageShown() { _message.value = null }

    private val _undo = MutableStateFlow<UndoEvent?>(null)
    val undo: StateFlow<UndoEvent?> = _undo
    fun undoShown() { _undo.value = null }

    fun import(uri: Uri, onDone: (String) -> Unit) {
        viewModelScope.launch {
            try {
                onDone(repo.import(uri).id)
            } catch (e: Exception) {
                _message.value = e.message ?: "Import fehlgeschlagen"
            }
        }
    }

    fun refreshPoster(file: SubtitleFile, query: String? = null) {
        viewModelScope.launch {
            when (repo.lookupPoster(file, query)) {
                SubtitleRepository.LookupResult.MATCHED -> Unit
                SubtitleRepository.LookupResult.NO_MATCH ->
                    _message.value = "Kein Treffer${query?.takeIf { it.isNotBlank() }?.let { " für „$it“" } ?: ""} – die bisherige Zuordnung bleibt."
                SubtitleRepository.LookupResult.OFFLINE -> _message.value = "TMDB ist gerade nicht erreichbar."
            }
        }
    }

    fun delete(file: SubtitleFile) {
        viewModelScope.launch {
            repo.delete(file)
            _undo.value = UndoEvent("„${file.mediaTitle ?: file.name}“ entfernt") { viewModelScope.launch { repo.restore(file) } }
        }
    }

    fun deleteAll(files: List<SubtitleFile>, label: String) {
        viewModelScope.launch {
            files.forEach { repo.delete(it) }
            _undo.value = UndoEvent("$label (${files.size} Folgen) entfernt") { viewModelScope.launch { files.forEach { repo.restore(it) } } }
        }
    }

    fun resetAll(files: List<SubtitleFile>, label: String) {
        viewModelScope.launch {
            val before = files.mapNotNull { repo.get(it.id) }
            before.forEach { repo.resetProgress(it.id) }
            _undo.value = UndoEvent("$label (${before.size} Folgen) zurückgesetzt") { viewModelScope.launch { before.forEach { repo.restoreProgress(it) } } }
        }
    }

    /** Setzt Position, Sync-Offset und Tempo zurück (Schrift und Helligkeit bleiben). */
    fun reset(file: SubtitleFile) {
        viewModelScope.launch {
            val current = repo.get(file.id) ?: return@launch
            repo.resetProgress(file.id)
            _undo.value = UndoEvent("„${file.mediaTitle ?: file.name}“ zurückgesetzt") { viewModelScope.launch { repo.restoreProgress(current) } }
        }
    }

    fun setLanguage(file: SubtitleFile, code: String?) {
        viewModelScope.launch { repo.setLanguage(file.id, code) }
    }

    class Factory(private val repo: SubtitleRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = HomeViewModel(repo) as T
    }
}
