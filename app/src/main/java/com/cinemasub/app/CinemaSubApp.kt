package com.cinemasub.app

import android.app.Application
import org.koin.android.ext.koin.androidContext
import org.koin.core.annotation.KoinApplication
import org.koin.plugin.module.dsl.startKoin

/** Startet Koin; Datenbank, Repositories und ViewModels stellt [AppModule] bereit. */
@KoinApplication(modules = [AppModule::class])
class CinemaSubApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin<CinemaSubApp> {
            androidContext(this@CinemaSubApp)
        }
    }
}
