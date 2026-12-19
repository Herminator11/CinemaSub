package com.cinemasub.app.ui.home

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.cinemasub.app.data.SubtitleFile
import com.cinemasub.app.ui.theme.start
import dev.anilbeesetti.nextplayer.feature.player.PlayerActivity

/** Opens the NextPlayer-based video player with [video] and the given subtitle file preselected. */
internal fun playWithSubtitle(context: android.content.Context, video: Uri, sub: SubtitleFile) {
    val subUri = Uri.parse(sub.uri)
    val intent = Intent(Intent.ACTION_VIEW)
        .setClass(context, PlayerActivity::class.java)
        .setDataAndType(video, "video/*")
        .putExtra("title", sub.name.substringBeforeLast('.'))
        .putExtra("subs", arrayOf<android.os.Parcelable>(subUri))
        .putExtra("subs.name", arrayOf(sub.name))
        .putExtra("subs.enable", arrayOf<android.os.Parcelable>(subUri))
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(intent)
}
