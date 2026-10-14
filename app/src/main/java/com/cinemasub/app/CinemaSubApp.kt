package com.cinemasub.app

import android.app.Application
import com.cinemasub.app.data.AppDatabase
import com.cinemasub.app.data.SettingsRepository
import com.cinemasub.app.data.SubtitleRepository
import org.koin.android.ext.koin.androidContext
import org.koin.core.annotation.KoinApplication
import org.koin.plugin.module.dsl.startKoin

@KoinApplication(modules = [AppModule::class])
class CinemaSubApp : Application() {
    val settings: SettingsRepository by lazy { SettingsRepository(this) }
    val repository: SubtitleRepository by lazy {
        SubtitleRepository(this, AppDatabase.create(this).subtitleFileDao(), settings)
    }

    override fun onCreate() {
        super.onCreate()
        startKoin<CinemaSubApp> {
            androidContext(this@CinemaSubApp)
        }
    }
}
