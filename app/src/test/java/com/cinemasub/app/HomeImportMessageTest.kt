package com.cinemasub.app

import android.content.Context
import android.net.Uri
import android.os.Looper
import androidx.room.Room
import com.cinemasub.app.data.AppDatabase
import com.cinemasub.app.data.SettingsRepository
import com.cinemasub.app.data.SubtitleRepository
import com.cinemasub.app.data.TmdbMatch
import com.cinemasub.app.ui.home.HomeMessage
import com.cinemasub.app.ui.home.HomeViewModel
import com.cinemasub.app.ui.home.actionLabel
import com.cinemasub.app.ui.home.text
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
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

/** Meldung nach dem Import (B3): erkannt mit „Ändern“, kein Titel mit „Titel suchen“, offline nur „Hinzugefügt“. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = ScreenshotTestApp::class, qualifiers = "de-rDE")
class HomeImportMessageTest {
    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repo: SubtitleRepository
    private val titles = FakeTitleSearch()
    private val scope = CoroutineScope(Dispatchers.Unconfined)

    private val srt = "1\n00:00:01,000 --> 00:00:02,000\nYes, chef.\n"

    @Before fun setUp() {
        context = RuntimeEnvironment.getApplication()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        repo = SubtitleRepository(context, db.subtitleFileDao(), SettingsRepository(context), titles) { /* SAF erlaubt */ }
    }

    @After fun tearDown() {
        scope.cancel()
        db.close()
    }

    private fun importAndAwait(name: String): HomeMessage {
        val uri = Uri.parse("content://test.provider/doc/$name")
        shadowOf(context.contentResolver).registerInputStreamSupplier(uri) { srt.byteInputStream() }
        val vm = HomeViewModel(repo, com.cinemasub.app.data.FileDetailsReader(context))
        val received = mutableListOf<HomeMessage>()
        scope.launch { vm.messages.collect { received += it } }
        vm.import(uri)
        val deadline = System.currentTimeMillis() + 10_000
        while (received.isEmpty()) {
            shadowOf(Looper.getMainLooper()).idle()
            check(System.currentTimeMillis() < deadline) { "Keine Meldung" }
            Thread.sleep(10)
        }
        return received.single()
    }

    @Test fun matchedShowsTitleYearAndChange() {
        titles.results = listOf(TmdbMatch(136315, "The Bear", "movie", "2022", "/bear.jpg"))
        val msg = importAndAwait("the.bear.2022.srt") as HomeMessage.Recognized
        assertEquals("The Bear", msg.title)
        assertEquals("2022", msg.year)
        assertNull(msg.episode)
        assertEquals("The Bear", msg.file.mediaTitle) // „Ändern“ füllt den Dialog damit vor
        val res = context.resources
        assertEquals("Als „The Bear“ (2022) erkannt", msg.text(res))
        assertEquals("Ändern", msg.actionLabel(res))
    }

    @Test fun noMatchOffersTitleSearch() {
        val msg = importAndAwait("skljaslkhghwaha1.srt")
        assertTrue(msg is HomeMessage.Unrecognized)
        assertEquals("Kein passender Titel gefunden", msg.text(context.resources))
        assertEquals("Titel suchen", msg.actionLabel(context.resources))
    }

    @Test fun offlineKeepsPlainAdded() {
        titles.error = IOException("kein Netz")
        val msg = importAndAwait("thebear.srt")
        assertEquals(HomeMessage.Added("thebear.srt"), msg)
        assertNull(msg.actionLabel(context.resources))
    }

    @Test fun notConfiguredKeepsPlainAdded() {
        titles.isConfigured = false
        assertEquals(HomeMessage.Added("thebear.srt"), importAndAwait("thebear.srt"))
    }

    @Test fun duplicateStaysAlreadyInLibrary() {
        importAndAwait("thebear.srt")
        assertTrue(importAndAwait("thebear.srt") is HomeMessage.AlreadyInLibrary)
    }

    @Test fun seriesShowsEpisodeInText() {
        val file = com.cinemasub.app.data.SubtitleFile(id = "x", name = "a.srt", uri = "u", language = null, createdAt = 0)
        val msg = HomeMessage.Recognized(file, "The Bear", "2022", "S01E02")
        assertEquals("Als „The Bear S01E02“ (2022) erkannt", msg.text(context.resources))
        assertEquals("Als „The Bear“ erkannt", HomeMessage.Recognized(file, "The Bear", null, null).text(context.resources))
    }
}
