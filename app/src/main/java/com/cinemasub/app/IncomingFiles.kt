package com.cinemasub.app

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Liest aus einem „Öffnen mit“- oder „Teilen“-Intent die Untertitel-URI. Alles andere ergibt `null`. */
object IncomingSubtitleIntent {
    fun uriOf(intent: Intent?): Uri? {
        if (intent == null) return null
        // Aus den „Letzten Apps“ neu gestartet: Der Intent ist alt, die Leseberechtigung meist abgelaufen.
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
        val uri = when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            else -> null
        }
        // Nur content:. file:// ist seit Android 7 tabu und könnte auf eigene private Dateien zeigen.
        return uri?.takeIf { it.scheme == ContentResolver.SCHEME_CONTENT }
    }
}

/**
 * Briefkasten zwischen [MainActivity] und der Bibliothek: Die Activity legt eine eingehende Datei ab, die Navigation
 * wechselt zur Bibliothek, und die Bibliothek holt sie genau einmal ab und importiert sie.
 */
class IncomingFiles {
    private val _pending = MutableStateFlow<Uri?>(null)
    val pending: StateFlow<Uri?> = _pending

    fun offer(uri: Uri) { _pending.value = uri }

    /** Nimmt [uri] aus dem Briefkasten; `false`, wenn ein anderer Abnehmer schneller war. */
    fun consume(uri: Uri): Boolean = _pending.compareAndSet(uri, null)
}
