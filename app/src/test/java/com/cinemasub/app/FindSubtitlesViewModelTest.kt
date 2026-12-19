package com.cinemasub.app

import android.content.Context
import android.os.Looper
import androidx.room.Room
import com.cinemasub.app.data.AppDatabase
import com.cinemasub.app.data.SettingsRepository
import com.cinemasub.app.data.SubtitleRepository
import com.cinemasub.app.data.TmdbMatch
import com.cinemasub.app.ui.search.FindSubtitlesViewModel
import com.cinemasub.app.ui.search.SearchError
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.IOException

/** Titelsuche des Such-Screens mit Fake-Quellen (H-S6): Erfolg, Netzfehler, leere Eingabe. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = ScreenshotTestApp::class)
class FindSubtitlesViewModelTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: SubtitleRepository
    private val titles = FakeTitleSearch()
    private val subtitles = FakeSubtitleSource()

    @Before
    fun setUp() {
        val context: Context = RuntimeEnvironment.getApplication()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        repo = SubtitleRepository(context, db.subtitleFileDao(), SettingsRepository(context))
    }

    @After
    fun tearDown() = db.close()

    private fun vm() = FindSubtitlesViewModel(repo, titles, subtitles)

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    @Test
    fun searchShowsResults() {
        val match = TmdbMatch(1, "Totoro", "movie", "1988", null)
        titles.results = listOf(match)
        val vm = vm()
        vm.setQuery("  Totoro ")
        vm.search()
        idle()
        val s = vm.state.value
        assertEquals(listOf("Totoro"), titles.queries) // Eingabe wird getrimmt
        assertEquals(listOf(match), s.results)
        assertTrue(s.searched)
        assertFalse(s.searching)
        assertNull(s.titleError)
    }

    @Test
    fun networkErrorIsOffline() {
        titles.error = IOException("kein Netz")
        val vm = vm()
        vm.setQuery("Totoro")
        vm.search()
        idle()
        val s = vm.state.value
        assertEquals(SearchError.Offline, s.titleError)
        assertFalse(s.searching)
        assertTrue(s.results.isEmpty())
    }

    @Test
    fun emptyQueryDoesNotSearch() {
        val vm = vm()
        vm.setQuery("   ")
        vm.search()
        idle()
        assertTrue(titles.queries.isEmpty())
        assertFalse(vm.state.value.searched)
    }

    @Test
    fun configuredFollowsSources() = assertTrue(vm().configured)
}
