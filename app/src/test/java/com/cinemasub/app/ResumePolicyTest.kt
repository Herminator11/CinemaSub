package com.cinemasub.app

import com.cinemasub.app.data.SubtitleFile
import com.cinemasub.app.engine.ResumePolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResumePolicyTest {
    private fun file(running: Boolean, saved: Long?, pos: Long = 60_000, speed: Float = 1f) = SubtitleFile(
        id = "a", name = "a.srt", uri = "u", language = null, createdAt = 0,
        lastPositionMs = pos, playbackSpeed = speed, lastSavedWallMs = saved, wasRunning = running,
    )

    @Test fun pausedStaysWhereItWas() {
        val r = ResumePolicy.compute(file(false, 1_000), 500_000)
        assertEquals(60_000, r.positionMs); assertFalse(r.running)
    }

    @Test fun runningAdvancesByElapsedWallTime() {
        val r = ResumePolicy.compute(file(true, 1_000), 31_000)
        assertEquals(90_000, r.positionMs); assertTrue(r.running)
    }

    @Test fun speedIsAppliedToTheGap() {
        val r = ResumePolicy.compute(file(true, 0, speed = 2f), 10_000)
        assertEquals(80_000, r.positionMs)
    }

    @Test fun tooLongAgoIsIgnored() {
        val r = ResumePolicy.compute(file(true, 0), ResumePolicy.MAX_GAP_MS + 1)
        assertEquals(60_000, r.positionMs); assertFalse(r.running)
    }

    @Test fun clockGoingBackwardsIsIgnored() {
        val r = ResumePolicy.compute(file(true, 10_000), 5_000)
        assertFalse(r.running)
    }
}
