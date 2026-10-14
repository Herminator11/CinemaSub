package com.cinemasub.app

import com.cinemasub.app.data.DownloadedSubtitle
import com.cinemasub.app.data.SubdlClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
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

    @Test fun noGuessingInSeasonPackWithoutMatch() {
        assertNull(SubdlClient.pickEntry(listOf(f("x.srt"), f("y.srt")), 1, 5))
        assertNull(SubdlClient.pickEntry(emptyList(), 1, 1))
    }

    @Test fun moviesStillTakeTheFirstFile() {
        assertEquals("cd1.srt", SubdlClient.pickEntry(listOf(f("cd1.srt"), f("cd2.srt")), null, null)?.fileName)
    }

    @Test fun oversizedEntriesAreSkippedInsteadOfInflated() {
        // 9 MB Nullen komprimieren winzig, überschreiten aber das Limit pro Datei (8 MB)
        val bomb = ByteArray(9 * 1024 * 1024)
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            z.putNextEntry(ZipEntry("huge.srt")); z.write(bomb); z.closeEntry()
            z.putNextEntry(ZipEntry("ok.srt")); z.write("1".toByteArray()); z.closeEntry()
        }
        assertEquals(listOf("ok.srt"), SubdlClient.extractSubtitles(out.toByteArray()).map { it.fileName })
    }

    @Test fun totalDecompressedSizeIsCapped() {
        val chunk = ByteArray(7 * 1024 * 1024) { 'a'.code.toByte() }
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z -> repeat(6) { i -> z.putNextEntry(ZipEntry("s$i.srt")); z.write(chunk); z.closeEntry() } }
        assertThrows(Exception::class.java) { SubdlClient.extractSubtitles(out.toByteArray()) }
    }

    @Test fun tooManyEntriesAreRejected() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z -> repeat(450) { i -> z.putNextEntry(ZipEntry("n$i.txt")); z.closeEntry() } }
        assertThrows(Exception::class.java) { SubdlClient.extractSubtitles(out.toByteArray()) }
    }

    @Test fun searchResultsAreDeduplicatedByDownloadPath() {
        val json = """{"status":true,"subtitles":[
            {"release_name":"Pack","url":"/subtitle/1-2.zip?api_key=SECRET","language":"EN"},
            {"release_name":"Pack again","url":"/subtitle/1-2.zip?api_key=SECRET","language":"EN"},
            {"release_name":"Other","url":"/subtitle/3-4.zip?api_key=SECRET","language":"EN","season":1,"episode":2,"hi":true}]}"""
        val subs = SubdlClient.parseSearch(json)
        assertEquals(listOf("Pack", "Other"), subs.map { it.releaseName })
        assertEquals(listOf("/subtitle/1-2.zip", "/subtitle/3-4.zip"), subs.map { it.key })
        assertTrue(subs[1].hearingImpaired)
        assertEquals(2, subs[1].episode)
    }

    @Test fun apiKeyNeverShowsUpInToString() {
        val s = SubdlClient.parseSearch("""{"status":true,"subtitles":[{"release_name":"R","url":"/x.zip?api_key=SECRET","language":"EN"}]}""")[0]
        assertFalse(s.toString().contains("SECRET"))
    }

    @Test fun failedStatusThrows() {
        assertThrows(Exception::class.java) { SubdlClient.parseSearch("""{"status":false,"error":"nope"}""") }
    }
}
