package com.cinemasub.app

import android.content.Context
import android.net.Uri
import androidx.room.Room
import com.cinemasub.app.data.AppDatabase
import com.cinemasub.app.data.SettingsRepository
import com.cinemasub.app.data.SubtitleRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

/** [SubtitleRepository.import]: SAF verlinkt dauerhaft, fremde URIs ohne Dauerberechtigung werden kopiert. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = ScreenshotTestApp::class)
class RepositoryImportTest {
    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private val persisted = mutableListOf<Uri>()
    private var persistAllowed = true
    private lateinit var repo: SubtitleRepository

    private val srt = "1\n00:00:01,000 --> 00:00:02,000\nYes, chef.\n"
    private val subtitleDir get() = File(context.filesDir, "subtitles")

    @Before fun setUp() {
        context = RuntimeEnvironment.getApplication()
        subtitleDir.deleteRecursively()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val titles = FakeTitleSearch() // kein Netz; Zuordnung findet nichts
        repo = SubtitleRepository(context, db.subtitleFileDao(), SettingsRepository(context), titles) { uri ->
            if (!persistAllowed) throw SecurityException("No persistable permission grants found")
            persisted += uri
        }
    }

    @After fun tearDown() = db.close()

    private fun content(path: String, text: String = srt): Uri = Uri.parse("content://test.provider/$path").also { uri ->
        shadowOf(context.contentResolver).registerInputStreamSupplier(uri) { text.byteInputStream() }
    }

    @Test fun safImportLinksPermanentlyAndCopiesNothing() = runBlocking {
        val uri = content("tree/thebear.srt")
        val outcome = repo.import(uri)
        assertTrue(outcome.isNew)
        assertEquals(uri.toString(), outcome.file.uri)
        assertEquals("thebear.srt", outcome.file.name)
        assertEquals(listOf(uri), persisted)
        assertTrue(subtitleDir.listFiles().orEmpty().isEmpty())
        // Gleiche URI erneut: kein zweiter Eintrag
        assertFalse(repo.import(uri).isNew)
        assertEquals(1, db.subtitleFileDao().getAll().size)
    }

    @Test fun withoutPersistablePermissionTheFileIsCopied() = runBlocking {
        persistAllowed = false
        val outcome = repo.import(content("document/skljaslkhghwaha1.srt"))
        val file = outcome.file
        assertTrue(outcome.isNew)
        assertEquals("skljaslkhghwaha1.srt", file.name) // Anzeigename bleibt der Originalname
        assertTrue(file.uri.startsWith("file://"))
        val copy = File(Uri.parse(file.uri).path!!)
        assertEquals(subtitleDir.canonicalPath, copy.parentFile!!.canonicalPath)
        assertEquals("${file.id}.srt", copy.name)
        assertEquals(srt, copy.readText())
        // Lesbar über den normalen Weg, und die Speicher-Bereinigung lässt die Kopie stehen
        assertEquals("Yes, chef.", repo.load(file).single().text)
        assertEquals(0, repo.cleanupOrphans())
        assertTrue(copy.exists())
    }

    @Test fun sameFileThroughAnotherUriIsRecognizedAsDuplicate() = runBlocking {
        persistAllowed = false
        val first = repo.import(content("a/thebear.srt")).file
        val second = repo.import(content("b/thebear.srt"))
        assertFalse(second.isNew)
        assertEquals(first.id, second.file.id)
        assertEquals(1, subtitleDir.listFiles().orEmpty().size)
        // Gleicher Name, anderer Inhalt: eigene Datei
        assertTrue(repo.import(content("c/thebear.srt", srt.replace("chef", "Chef!"))).isNew)
    }

    @Test fun safPickAfterOpenWithCopyIsRecognizedAsDuplicate() = runBlocking {
        persistAllowed = false
        val copied = repo.import(content("share/thebear.srt")).file
        // Später dieselbe Datei über die Dateiauswahl: andere URI, Dauerberechtigung klappt
        persistAllowed = true
        val picked = repo.import(content("tree/thebear.srt"))
        assertFalse(picked.isNew)
        assertEquals(copied.id, picked.file.id)
        assertTrue(persisted.isEmpty()) // keine Berechtigung für eine Dublette
        assertEquals(1, db.subtitleFileDao().getAll().size)
    }

    @Test fun emptyFileLeavesNoCopyBehind() = runBlocking {
        persistAllowed = false
        val result = runCatching { repo.import(content("d/leer.srt", "kein Untertitel")) }
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        assertTrue(subtitleDir.listFiles().orEmpty().isEmpty())
        assertTrue(db.subtitleFileDao().getAll().isEmpty())
    }
}
