package com.cinemasub.app.ui.home

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.cinemasub.app.R
import com.cinemasub.app.data.FileDetailsFormat
import com.cinemasub.app.data.SubtitleFile
import java.io.File

/**
 * Öffnet [file] über die System-Auswahl („Öffnen mit…“). Dateien im App-Speicher gehen über den FileProvider
 * (`${applicationId}.files`), weil `file://`-URIs nicht an andere Apps gegeben werden dürfen.
 * Liefert `false`, wenn keine App die Datei öffnen kann.
 */
internal fun openWith(context: Context, file: SubtitleFile): Boolean {
    val uri = shareableUri(context, file.uri.toUri()) ?: return false
    val view = Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, FileDetailsFormat.mimeType(file.name))
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    return try {
        context.startActivity(Intent.createChooser(view, context.getString(R.string.home_details_chooser)))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

private fun shareableUri(context: Context, uri: Uri): Uri? =
    if (uri.scheme == "file") {
        runCatching { FileProvider.getUriForFile(context, "${context.packageName}.files", File(requireNotNull(uri.path))) }.getOrNull()
    } else uri
