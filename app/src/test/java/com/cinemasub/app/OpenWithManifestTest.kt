package com.cinemasub.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Die Intent-Filter im Manifest: CinemaSub erscheint bei .srt/.vtt, aber nicht bei beliebigen Text- oder Binärdateien. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = ScreenshotTestApp::class)
class OpenWithManifestTest {
    private val context: Context = RuntimeEnvironment.getApplication()

    private fun offered(intent: Intent): Boolean =
        context.packageManager.queryIntentActivities(intent.setPackage(context.packageName), 0)
            .any { it.activityInfo.name == MainActivity::class.java.name }

    private fun view(path: String, type: String) =
        Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse("content://com.example.files/$path"), type)

    @Test fun subtitleTypesAreOffered() {
        assertTrue(offered(view("document/123", "application/x-subrip")))
        assertTrue(offered(view("document/123", "text/vtt")))
        assertTrue(offered(Intent(Intent.ACTION_SEND).setType("application/x-subrip")))
    }

    @Test fun genericTypesOnlyWithSubtitleExtension() {
        assertTrue(offered(view("files/Download/thebear.srt", "application/octet-stream")))
        assertTrue(offered(view("files/Download/The.Bear.S01E01.srt", "text/plain")))
        assertFalse(offered(view("files/Download/notes.txt", "text/plain")))
        assertFalse(offered(view("document/123", "application/octet-stream")))
        assertFalse(offered(Intent(Intent.ACTION_SEND).setType("text/plain")))
        assertFalse(offered(Intent(Intent.ACTION_SEND).setType("application/octet-stream")))
    }

    @Test fun fileSchemeIsNotOffered() {
        assertFalse(offered(Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse("file:///sdcard/a.srt"), "application/x-subrip")))
    }
}
