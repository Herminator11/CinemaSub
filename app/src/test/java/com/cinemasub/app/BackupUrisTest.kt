package com.cinemasub.app

import com.cinemasub.app.data.BackupUris
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupUrisTest {
    private val dir = "/data/user/0/com.cinemasub.app/files/subtitles"

    @Test fun contentUrisAreAllowed() = assertTrue(BackupUris.isAllowed("content://com.android.providers.media/document/1", dir))

    @Test fun ownSubtitleFilesAreAllowed() = assertTrue(BackupUris.isAllowed("file://$dir/abc-123.srt", dir))

    @Test fun otherPrivateFilesAreRejected() {
        assertFalse(BackupUris.isAllowed("file:///data/user/0/com.cinemasub.app/databases/cinemasub.db", dir))
        assertFalse(BackupUris.isAllowed("file:///data/user/0/com.cinemasub.app/shared_prefs/settings.xml", dir))
    }

    @Test fun pathTraversalIsRejected() = assertFalse(BackupUris.isAllowed("file://$dir/../../databases/cinemasub.db", dir))

    @Test fun siblingDirectoryWithSamePrefixIsRejected() = assertFalse(BackupUris.isAllowed("file://${dir}_evil/x.srt", dir))

    @Test fun otherSchemesAndGarbageAreRejected() {
        assertFalse(BackupUris.isAllowed("http://evil.example/x.srt", dir))
        assertFalse(BackupUris.isAllowed("", dir))
        assertFalse(BackupUris.isAllowed("not a uri at all", dir))
    }
}
