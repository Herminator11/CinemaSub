package com.cinemasub.app

import android.content.Intent
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Auswertung von „Öffnen mit“ (VIEW) und „Teilen“ (SEND) sowie der Briefkasten zur Bibliothek. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = ScreenshotTestApp::class)
class IncomingFilesTest {
    private val content = Uri.parse("content://com.example.files/document/thebear.srt")

    @Test fun viewWithContentData() {
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(content, "application/x-subrip")
        assertEquals(content, IncomingSubtitleIntent.uriOf(intent))
    }

    @Test fun sendWithExtraStream() {
        val intent = Intent(Intent.ACTION_SEND).setType("application/x-subrip").putExtra(Intent.EXTRA_STREAM, content)
        assertEquals(content, IncomingSubtitleIntent.uriOf(intent))
    }

    @Test fun ignoresLauncherEmptyAndForeignIntents() {
        assertNull(IncomingSubtitleIntent.uriOf(null))
        assertNull(IncomingSubtitleIntent.uriOf(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)))
        assertNull(IncomingSubtitleIntent.uriOf(Intent(Intent.ACTION_VIEW)))
        assertNull(IncomingSubtitleIntent.uriOf(Intent(Intent.ACTION_SEND).setType("application/x-subrip")))
        assertNull(IncomingSubtitleIntent.uriOf(Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, "hallo")))
    }

    @Test fun ignoresFileAndWebUris() {
        assertNull(IncomingSubtitleIntent.uriOf(Intent(Intent.ACTION_VIEW, Uri.parse("file:///sdcard/Download/a.srt"))))
        assertNull(IncomingSubtitleIntent.uriOf(Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com/a.srt"))))
        assertNull(IncomingSubtitleIntent.uriOf(Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, Uri.parse("file:///data/data/x/db"))))
    }

    @Test fun ignoresRelaunchFromRecents() {
        val intent = Intent(Intent.ACTION_VIEW, content).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
        assertNull(IncomingSubtitleIntent.uriOf(intent))
    }

    @Test fun mailboxHandsOutOnce() {
        val box = IncomingFiles()
        box.offer(content)
        assertEquals(content, box.pending.value)
        assertTrue(box.consume(content))
        assertFalse(box.consume(content))
        assertNull(box.pending.value)
    }
}
