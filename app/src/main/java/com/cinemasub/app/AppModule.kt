package com.cinemasub.app

import android.content.Context
import coil3.ImageLoader
import com.cinemasub.app.data.AppDatabase
import com.cinemasub.app.data.SettingsRepository
import com.cinemasub.app.data.SubdlClient
import com.cinemasub.app.data.SubtitleRepository
import com.cinemasub.app.data.SubtitleSource
import com.cinemasub.app.data.TitleSearch
import com.cinemasub.app.data.TmdbClient
import dev.anilbeesetti.nextplayer.core.common.di.DispatchersModule
import dev.anilbeesetti.nextplayer.core.data.DataModule
import dev.anilbeesetti.nextplayer.feature.player.PlayerModule
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

@Module(includes = [DispatchersModule::class, DataModule::class, PlayerModule::class])
class AppModule {
    @Single
    fun provideImageLoader(context: Context): ImageLoader = ImageLoader.Builder(context).build()

    // Genau eine Datenbank und je ein Repository für die ganze App (vorher `lazy` in CinemaSubApp)
    @Single
    fun provideDatabase(context: Context): AppDatabase = AppDatabase.create(context)

    @Single
    fun provideSettingsRepository(context: Context): SettingsRepository = SettingsRepository(context)

    @Single
    fun provideSubtitleRepository(context: Context, db: AppDatabase, settings: SettingsRepository): SubtitleRepository =
        SubtitleRepository(context, db.subtitleFileDao(), settings)

    // Netzwerkquellen der Suche als Schnittstellen, damit Tests Fakes einsetzen können
    @Single
    fun provideTitleSearch(): TitleSearch = TmdbClient

    @Single
    fun provideSubtitleSource(): SubtitleSource = SubdlClient
}
