package com.cinemasub.app

import com.cinemasub.app.data.DownloadedSubtitle
import com.cinemasub.app.data.SubdlClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class SubdlClientTest {
    private fun zip(vararg entries: Pair<String, String>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z -> entries.forEach { (n, c) -> z.putNextEntry(ZipEntry(n)); z.write(c.toByteArray()); z.closeEntry() } }
        return out.toByteArray()
    }

    private fun f(name: String) = DownloadedSubtitle(name, ByteArray(0))

    @Test fun extractKeepsOnlySubtitlesAndStripsFolders() {
        val files = SubdlClient.extractSubtitles(zip("readme.txt" to "x", "sub/Movie.2010.en.srt" to "1", "cover.jpg" to "y", "b.vtt" to "z"))
        assertEquals(listOf("Movie.2010.en.srt", "b.vtt"), files.map { it.fileName })
    }

    @Test fun pickSingleFile() = assertEquals("a.srt", SubdlClient.pickEntry(listOf(f("a.srt")), 1, 2)?.fileName)

    @Test fun pickEpisodeFromSeasonPack() {
        val pack = listOf(f("Show.S01E01.srt"), f("Show.S01E02.srt"), f("Show.S01E10.srt"))
        assertEquals("Show.S01E02.srt", SubdlClient.pickEntry(pack, 1, 2)?.fileName)
        assertEquals("Show.S01E10.srt", SubdlClient.pickEntry(pack, 1, 10)?.fileName)
    }

    @Test fun pickEpisodeWithXNotation() {
        val pack = listOf(f("Show 1x01.srt"), f("Show 1x02.srt"))
        assertEquals("Show 1x02.srt", SubdlClient.pickEntry(pack, 1, 2)?.fileName)
    }

    @Test fun pickFallsBackToFirstAndHandlesEmpty() {
        assertEquals("x.srt", SubdlClient.pickEntry(listOf(f("x.srt"), f("y.srt")), 1, 5)?.fileName)
        assertNull(SubdlClient.pickEntry(emptyList(), 1, 1))
    }
}
