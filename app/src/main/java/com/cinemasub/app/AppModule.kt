package com.cinemasub.app

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import coil3.ImageLoader
import com.cinemasub.app.data.AppDatabase
import com.cinemasub.app.data.FileDetailsReader
import com.cinemasub.app.data.SettingsRepository
import com.cinemasub.app.data.SubdlClient
import com.cinemasub.app.data.SubtitleRepository
import com.cinemasub.app.data.SubtitleSource
import com.cinemasub.app.data.TitleSearch
import com.cinemasub.app.data.TmdbClient
import com.cinemasub.app.ui.navigation.Player
import com.cinemasub.app.ui.player.PlayerViewModel
import dev.anilbeesetti.nextplayer.core.common.di.DispatchersModule
import dev.anilbeesetti.nextplayer.core.data.DataModule
import dev.anilbeesetti.nextplayer.feature.player.PlayerModule
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

/**
 * Koin-Definitionen der App. Die ViewModels unter `ui` tragen `@KoinViewModel` und werden über [ComponentScan]
 * gefunden; `koinViewModel()` legt sie im Scope ihres Back-Stack-Eintrags an.
 */
@Module(includes = [DispatchersModule::class, DataModule::class, PlayerModule::class])
@ComponentScan("com.cinemasub.app.ui")
class AppModule {
    @Single
    fun provideImageLoader(context: Context): ImageLoader = ImageLoader.Builder(context).build()

    // Genau eine Datenbank und je ein Repository für die ganze App (vorher `lazy` in CinemaSubApp)
    @Single
    fun provideDatabase(context: Context): AppDatabase = AppDatabase.create(context)

    @Single
    fun provideSettingsRepository(context: Context): SettingsRepository = SettingsRepository(context)

    @Single
    fun provideSubtitleRepository(context: Context, db: AppDatabase, settings: SettingsRepository, titles: TitleSearch): SubtitleRepository =
        SubtitleRepository(context, db.subtitleFileDao(), settings, titles)

    @Single
    fun provideFileDetailsReader(context: Context): FileDetailsReader = FileDetailsReader(context)

    // Netzwerkquellen der Suche als Schnittstellen, damit Tests Fakes einsetzen können
    /** Briefkasten für Dateien aus „Öffnen mit“/„Teilen“ zwischen MainActivity und Bibliothek. */
    @Single
    fun provideIncomingFiles(): IncomingFiles = IncomingFiles()

    @Single
    fun provideTitleSearch(): TitleSearch = TmdbClient

    @Single
    fun provideSubtitleSource(): SubtitleSource = SubdlClient

    /**
     * Der Player liest seine Datei-ID aus der Route: Koin reicht den [SavedStateHandle] des Back-Stack-Eintrags
     * herein. Als Funktion statt Klassen-Annotation, damit [PlayerViewModel] eine einfache ID bekommt und ohne
     * Navigation testbar bleibt.
     */
    @KoinViewModel
    fun providePlayerViewModel(repo: SubtitleRepository, handle: SavedStateHandle): PlayerViewModel =
        PlayerViewModel(repo, handle.toRoute<Player>().id)
}
