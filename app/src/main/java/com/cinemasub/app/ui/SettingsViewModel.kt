package com.cinemasub.app.ui

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cinemasub.app.data.AppSettings
import com.cinemasub.app.data.SubtitleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Ergebnis einer Sicherungs-Aktion für den Dialog. */
data class Notice(val title: String, val text: String)

class SettingsViewModel(private val repo: SubtitleRepository) : ViewModel() {
    val settings: StateFlow<AppSettings> = repo.settings.settings

    private val _storage = MutableStateFlow<SubtitleRepository.StorageInfo?>(null)
    val storage: StateFlow<SubtitleRepository.StorageInfo?> = _storage
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy
    private val _notice = MutableStateFlow<Notice?>(null)
    val notice: StateFlow<Notice?> = _notice
    fun noticeShown() { _notice.value = null }

    init { refreshStorage() }

    fun update(transform: (AppSettings) -> AppSettings) = repo.settings.update(transform)

    /** Wechselt die Sprache der Folgentitel und lädt sie neu. */
    fun setEpisodeLanguage(code: String) {
        if (code == repo.settings.settings.value.episodeTitleLanguage) return
        repo.settings.update { it.copy(episodeTitleLanguage = code) }
        viewModelScope.launch { repo.reloadEpisodeTitles() }
    }

    fun refreshStorage() { viewModelScope.launch { _storage.value = repo.storageInfo() } }

    fun cleanup() {
        viewModelScope.launch {
            val n = repo.cleanupOrphans()
            _notice.value = Notice("Aufgeräumt", if (n == 0) "Es gab nichts zu löschen." else "$n nicht mehr verwendete Datei(en) gelöscht.")
            refreshStorage()
        }
    }

    fun export(resolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _busy.value = true
            try {
                val n = resolver.openOutputStream(uri)?.use { repo.exportBackup(it) } ?: error("Zieldatei kann nicht geschrieben werden")
                _notice.value = Notice("Sicherung erstellt", "$n Titel samt Untertiteldateien und Einstellungen gesichert.")
            } catch (e: Exception) {
                _notice.value = Notice("Sicherung fehlgeschlagen", e.message ?: "Unbekannter Fehler")
            } finally {
                _busy.value = false
            }
        }
    }

    fun import(resolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _busy.value = true
            try {
                val r = resolver.openInputStream(uri)?.use { repo.importBackup(it) } ?: error("Datei kann nicht gelesen werden")
                val missing = if (r.missingFiles > 0) "\n${r.missingFiles} Titel ohne Untertiteldatei (waren bei der Sicherung nicht lesbar)." else ""
                _notice.value = Notice(
                    "Wiederhergestellt",
                    "${r.added} hinzugefügt, ${r.updated} aktualisiert, ${r.skipped} unverändert.$missing\nEinstellungen aus der Sicherung wurden übernommen.",
                )
            } catch (e: Exception) {
                _notice.value = Notice("Wiederherstellen fehlgeschlagen", e.message ?: "Unbekannter Fehler")
            } finally {
                _busy.value = false
                refreshStorage()
            }
        }
    }

    class Factory(private val repo: SubtitleRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = SettingsViewModel(repo) as T
    }
}
