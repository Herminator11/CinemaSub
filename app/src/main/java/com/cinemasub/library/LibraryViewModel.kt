package com.cinemasub.library

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cinemasub.data.SubtitleFileEntity
import com.cinemasub.data.SubtitleRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LibraryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SubtitleRepository(application)
    val files: StateFlow<List<SubtitleFileEntity>> = repository.files.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    fun import(uri: Uri, onError: (String) -> Unit) = viewModelScope.launch {
        repository.import(uri).onFailure { onError(it.message ?: "Import fehlgeschlagen.") }
    }
    fun delete(id: String) = viewModelScope.launch { repository.delete(id) }
    fun rename(file: SubtitleFileEntity, name: String) = viewModelScope.launch {
        val cleanedName = name.trim()
        if (cleanedName.isNotEmpty()) repository.save(file.copy(name = cleanedName))
    }
}
