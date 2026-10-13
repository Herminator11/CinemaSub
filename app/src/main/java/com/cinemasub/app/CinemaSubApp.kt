package com.cinemasub.app

import android.app.Application
import com.cinemasub.app.data.AppDatabase
import com.cinemasub.app.data.SubtitleRepository

class CinemaSubApp : Application() {
    val repository: SubtitleRepository by lazy {
        SubtitleRepository(this, AppDatabase.create(this).subtitleFileDao())
    }
}
