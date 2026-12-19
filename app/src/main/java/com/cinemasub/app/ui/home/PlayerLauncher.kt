package com.cinemasub.app.ui.home

import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import com.cinemasub.app.data.SubtitleFile
import dev.anilbeesetti.nextplayer.feature.player.PlayerActivity

/** Startet den NextPlayer-Videoplayer mit [video] und der Untertiteldatei [sub] als vorausgewählter Spur. */
internal fun playWithSubtitle(context: android.content.Context, video: Uri, sub: SubtitleFile) {
    val subUri = sub.uri.toUri()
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
