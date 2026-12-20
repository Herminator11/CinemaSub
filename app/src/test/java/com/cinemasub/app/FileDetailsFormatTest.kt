package com.cinemasub.app

import com.cinemasub.app.data.FileDetailsFormat
import com.cinemasub.app.data.FileDetailsFormat.DOWNLOADS
import com.cinemasub.app.data.FileDetailsFormat.EXTERNAL_STORAGE
import com.cinemasub.app.data.FileLocation
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId

class FileDetailsFormatTest {
    private val appDir = "/data/user/0/com.cinemasub.app/files/subtitles"

    private fun loc(scheme: String?, authority: String?, docId: String? = null, path: String? = null, label: String? = null) =
        FileDetailsFormat.location(scheme, authority, docId, path, appDir, label)

    @Test fun internalStorageFolder() {
        assertEquals(FileLocation.Device(true, "Download"), loc("content", EXTERNAL_STORAGE, "primary:Download/x.srt"))
        assertEquals(FileLocation.Device(true, "Download/Kino"), loc("content", EXTERNAL_STORAGE, "primary:Download/Kino/x.srt"))
    }

    @Test fun internalStorageRootAndSdCard() {
        assertEquals(FileLocation.Device(true, ""), loc("content", EXTERNAL_STORAGE, "primary:x.srt"))
        assertEquals(FileLocation.Device(false, "Movies"), loc("content", EXTERNAL_STORAGE, "1A2B-3C4D:Movies/x.srt"))
    }

    @Test fun downloadsProvider() {
        assertEquals(FileLocation.Downloads, loc("content", DOWNLOADS, "msf:1234"))
        assertEquals(FileLocation.Downloads, loc("content", DOWNLOADS, null))
        assertEquals(
            FileLocation.Device(true, "Download"),
            loc("content", DOWNLOADS, "raw:/storage/emulated/0/Download/thebear.srt"),
        )
    }

    @Test fun appStorage() {
        assertEquals(FileLocation.AppStorage, loc("file", null, path = "$appDir/1234.srt"))
        // Nur der Untertitel-Ordner selbst zählt, kein Ordner mit ähnlichem Namen
        assertEquals(FileLocation.Other("/data/user/0/com.cinemasub.app/files/subtitles2"), loc("file", null, path = "${appDir}2/a.srt"))
    }

    @Test fun otherProviders() {
        assertEquals(FileLocation.Other("Google Drive"), loc("content", "com.google.android.apps.docs.storage", "abc", label = "Google Drive"))
        assertEquals(FileLocation.Other("com.example.files"), loc("content", "com.example.files", null))
    }

    @Test fun sizes() {
        assertEquals("0 B", FileDetailsFormat.size(0))
        assertEquals("999 B", FileDetailsFormat.size(999))
        assertEquals("45,4 kB", FileDetailsFormat.size(45_400))
        assertEquals("1,0 kB", FileDetailsFormat.size(1_000))
        assertEquals("1,2 MB", FileDetailsFormat.size(1_234_567))
        assertEquals("2,5 GB", FileDetailsFormat.size(2_500_000_000))
    }

    @Test fun durationAndDate() {
        assertEquals("01:26:04", FileDetailsFormat.duration(5_164_000))
        assertEquals("00:00:00", FileDetailsFormat.duration(-5))
        // 1_793_000_000_000 ms = 26.10.2026 07:33:20 UTC
        assertEquals("26. Oktober 2026, 07:33", FileDetailsFormat.dateTime(1_793_000_000_000, ZoneId.of("UTC")))
    }

    @Test fun formatAndMime() {
        assertEquals("SRT", FileDetailsFormat.format("Film.en.srt"))
        assertEquals("VTT", FileDetailsFormat.format("Film.vtt"))
        assertEquals("application/x-subrip", FileDetailsFormat.mimeType("Film.SRT"))
        assertEquals("text/vtt", FileDetailsFormat.mimeType("Film.vtt"))
        assertEquals("text/plain", FileDetailsFormat.mimeType("Film.ass"))
    }
}
