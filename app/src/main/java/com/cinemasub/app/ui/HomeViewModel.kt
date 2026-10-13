package com.cinemasub.app.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cinemasub.app.data.SubtitleFile
import com.cinemasub.app.data.SubtitleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(private val repo: SubtitleRepository) : ViewModel() {
    val files: StateFlow<List<SubtitleFile>> =
        repo.files.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init { viewModelScope.launch { repo.backfillPosters() } }

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message
    fun messageShown() { _message.value = null }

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
        viewModelScope.launch { repo.lookupPoster(file, query) }
    }

    fun delete(file: SubtitleFile) { viewModelScope.launch { repo.delete(file) } }
    fun setLanguage(file: SubtitleFile, code: String?) {
        viewModelScope.launch { repo.update(file.copy(language = code)) }
    }

    class Factory(private val repo: SubtitleRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = HomeViewModel(repo) as T
    }
}
