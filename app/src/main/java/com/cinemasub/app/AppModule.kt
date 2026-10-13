package com.cinemasub.app

import android.content.Context
import coil3.ImageLoader
import dev.anilbeesetti.nextplayer.core.common.di.DispatchersModule
import dev.anilbeesetti.nextplayer.core.data.DataModule
import dev.anilbeesetti.nextplayer.feature.player.PlayerModule
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

@Module(includes = [DispatchersModule::class, DataModule::class, PlayerModule::class])
class AppModule {
    @Single
    fun provideImageLoader(context: Context): ImageLoader = ImageLoader.Builder(context).build()
}
