package com.cinemasub.app

import com.cinemasub.app.data.AppDatabase
import com.cinemasub.app.data.SettingsRepository
import com.cinemasub.app.data.SubdlClient
import com.cinemasub.app.data.SubtitleRepository
import com.cinemasub.app.data.SubtitleSource
import com.cinemasub.app.data.TitleSearch
import com.cinemasub.app.data.TmdbClient
import org.junit.After
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.Koin
import org.koin.core.context.stopKoin
import org.koin.plugin.module.dsl.startKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Das echte [AppModule] liefert genau eine Datenbank und je ein Repository (wie früher die lazy-Felder). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = ScreenshotTestApp::class)
class KoinModuleTest {

    private lateinit var koin: Koin

    @Before
    fun setUp() {
        koin = startKoin<CinemaSubApp> { androidContext(RuntimeEnvironment.getApplication()) }.koin
    }

    @After
    fun tearDown() {
        koin.get<AppDatabase>().close()
        stopKoin()
    }

    @Test
    fun singletons() {
        assertSame(koin.get<AppDatabase>(), koin.get<AppDatabase>())
        assertSame(koin.get<SubtitleRepository>(), koin.get<SubtitleRepository>())
        assertSame(koin.get<SettingsRepository>(), koin.get<SubtitleRepository>().settings)
        assertSame(TmdbClient, koin.get<TitleSearch>())
        assertSame(SubdlClient, koin.get<SubtitleSource>())
    }
}
