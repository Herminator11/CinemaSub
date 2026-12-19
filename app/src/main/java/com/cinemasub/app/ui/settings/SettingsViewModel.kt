package com.cinemasub.app.ui.settings

import android.content.ContentResolver
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cinemasub.app.R
import com.cinemasub.app.data.AppSettings
import com.cinemasub.app.data.SubtitleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.IOException

/** Ergebnis einer Sicherungs-Aktion für den Dialog; Texte als Ressourcen, damit das ViewModel keinen Context braucht. */
data class Notice(@StringRes val title: Int, @StringRes val text: Int, val args: List<Any> = emptyList())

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
            _notice.value = if (n == 0) Notice(R.string.settings_notice_cleanup_title, R.string.settings_notice_cleanup_none)
            else Notice(R.string.settings_notice_cleanup_title, R.string.settings_notice_cleanup_done, listOf(n))
            refreshStorage()
        }
    }

    fun export(resolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _busy.value = true
            try {
                val n = resolver.openOutputStream(uri)?.use { repo.exportBackup(it) } ?: throw IOException("Zieldatei nicht schreibbar")
                _notice.value = Notice(R.string.settings_notice_backup_done_title, R.string.settings_notice_backup_done_text, listOf(n))
            } catch (e: Exception) {
                _notice.value = Notice(R.string.settings_notice_backup_failed_title, R.string.settings_notice_backup_failed_text)
            } finally {
                _busy.value = false
            }
        }
    }

    fun import(resolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _busy.value = true
            try {
                val r = resolver.openInputStream(uri)?.use { repo.importBackup(it) } ?: throw IOException("Datei nicht lesbar")
                _notice.value = if (r.missingFiles > 0) {
                    Notice(R.string.settings_notice_restore_done_title, R.string.settings_notice_restore_done_missing, listOf(r.added, r.updated, r.skipped, r.missingFiles))
                } else {
                    Notice(R.string.settings_notice_restore_done_title, R.string.settings_notice_restore_done_text, listOf(r.added, r.updated, r.skipped))
                }
            } catch (e: Exception) {
                // IllegalArgumentException stammt aus Backup/Repository und trägt einen verständlichen deutschen Text; alles andere (JSON, I/O) bekommt den allgemeinen.
                val reason = (e as? IllegalArgumentException)?.message
                _notice.value = if (reason != null) {
                    Notice(R.string.settings_notice_restore_failed_title, R.string.settings_notice_restore_failed_reason, listOf(reason))
                } else {
                    Notice(R.string.settings_notice_restore_failed_title, R.string.settings_notice_restore_failed_text)
                }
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
