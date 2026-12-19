package com.cinemasub.app

import com.cinemasub.app.ui.player.PipController
import com.cinemasub.app.ui.player.PipWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Besitzer-Logik des schwebenden Fensters ohne Android-PiP (P-S3, Lücke A → Home → B aus der Prüfung von 5a). */
class PipControllerTest {
    private class FakeWindow(override val autoEnterSupported: Boolean = true) : PipWindow {
        val params = mutableListOf<Pair<Boolean, Boolean>>()
        val entered = mutableListOf<Pair<Boolean, Boolean>>()
        var receiver: (() -> Unit)? = null
        var receiverStarts = 0
        override fun setParams(running: Boolean, autoEnter: Boolean) { params += running to autoEnter }
        override fun enter(running: Boolean, autoEnter: Boolean) { entered += running to autoEnter }
        override fun startToggleReceiver(onToggle: () -> Unit) { receiver = onToggle; receiverStarts++ }
        override fun stopToggleReceiver() { receiver = null }
    }

    private val window = FakeWindow()
    private val pip = PipController(window)
    private val toggles = mutableListOf<String>()

    @Test fun lateReleaseOfOldPlayerKeepsNewOwner() {
        val a = pip.attach { toggles += "A" }
        a.update(running = true, armed = true)
        val b = pip.attach { toggles += "B" }
        b.update(running = true, armed = true)
        val paramsBefore = window.params.size

        a.release()

        pip.toggle()
        assertEquals(listOf("B"), toggles)
        assertTrue(pip.armed)
        assertTrue(b.isOwner)
        assertFalse(a.isOwner)
        assertEquals("fremdes release darf die Fenster-Parameter nicht zurücksetzen", paramsBefore, window.params.size)
    }

    @Test fun releaseBeforeNextAttach() {
        val a = pip.attach { toggles += "A" }
        a.update(running = true, armed = true)
        a.release()
        assertFalse(pip.armed)
        assertEquals(false to false, window.params.last())
        pip.toggle()
        assertTrue(toggles.isEmpty())

        val b = pip.attach { toggles += "B" }
        b.update(running = false, armed = true)
        pip.toggle()
        assertEquals(listOf("B"), toggles)
        assertTrue(pip.armed)
    }

    @Test fun staleUpdateIsIgnored() {
        val a = pip.attach { toggles += "A" }
        val b = pip.attach { toggles += "B" }
        b.update(running = false, armed = false)
        a.update(running = true, armed = true)
        assertFalse(pip.armed)
        assertTrue("veraltetes update darf keine Parameter setzen", window.params.all { it == (false to false) })
    }

    @Test fun newOwnerStartsUnarmed() {
        pip.attach { }.update(running = true, armed = true)
        pip.attach { }
        assertFalse(pip.armed)
    }

    @Test fun toggleWithoutOwnerDoesNothing() {
        pip.toggle()
        assertTrue(toggles.isEmpty())
    }

    @Test fun receiverOnlyWhileInPip() {
        pip.attach { toggles += "A" }
        pip.onPictureInPictureModeChanged(true)
        assertTrue(pip.inPip)
        window.receiver!!.invoke()
        assertEquals(listOf("A"), toggles)

        pip.onPictureInPictureModeChanged(false)
        assertFalse(pip.inPip)
        assertNull(window.receiver)
    }

    @Test fun receiverReachesOwnerAttachedLater() {
        pip.attach { toggles += "A" }
        pip.onPictureInPictureModeChanged(true)
        pip.attach { toggles += "B" }
        window.receiver!!.invoke()
        assertEquals(listOf("B"), toggles)
    }

    @Test fun attachResetsPredecessorParamsAtOnce() {
        pip.attach { }.update(running = true, armed = true)
        pip.attach { }
        assertEquals(false to false, window.params.last())
    }

    @Test fun updateAfterOwnReleaseIgnored() {
        val a = pip.attach { toggles += "A" }
        a.release()
        val paramsBefore = window.params.size
        a.update(running = true, armed = true)
        assertFalse(pip.armed)
        assertEquals(paramsBefore, window.params.size)
    }

    @Test fun resumeInPipStartsReceiverAfterRecreation() {
        pip.attach { toggles += "A" }
        pip.onResume(true)
        assertTrue(pip.inPip)
        window.receiver!!.invoke()
        assertEquals(listOf("A"), toggles)
        pip.onResume(false)
        assertNull(window.receiver)
    }

    @Test fun repeatedPipEnterKeepsOneWorkingReceiver() {
        pip.attach { toggles += "A" }
        pip.onPictureInPictureModeChanged(true)
        pip.onResume(true)
        window.receiver!!.invoke()
        assertEquals("ein Tipp löst genau einen Toggle aus", listOf("A"), toggles)
    }

    @Test fun resumeTakesStateFromActivity() {
        pip.onPictureInPictureModeChanged(true)
        pip.onResume(false)
        assertFalse(pip.inPip)
    }

    @Test fun destroyClearsEverything() {
        val a = pip.attach { toggles += "A" }
        a.update(running = true, armed = true)
        pip.onPictureInPictureModeChanged(true)
        pip.onDestroy()
        assertFalse(pip.inPip)
        assertFalse(pip.armed)
        assertNull(window.receiver)
        pip.toggle()
        assertTrue(toggles.isEmpty())
        val paramsBefore = window.params.size
        a.release() // Composition wird nach onDestroy abgebaut: kein Zugriff mehr auf die Activity
        assertEquals(paramsBefore, window.params.size)
    }

    @Test fun leaveHintEntersOnlyWhenArmedAndBelowAndroid12() {
        val old = FakeWindow(autoEnterSupported = false)
        val pipOld = PipController(old)
        val h = pipOld.attach { }
        pipOld.onUserLeaveHint()
        assertTrue(old.entered.isEmpty())
        h.update(running = true, armed = true)
        pipOld.onUserLeaveHint()
        assertEquals(listOf(true to true), old.entered)

        val modern = pip.attach { }
        modern.update(running = true, armed = true)
        pip.onUserLeaveHint()
        assertTrue("ab Android 12 betritt das System das Fenster selbst", window.entered.isEmpty())
    }

    @Test fun countdownArmsWhilePaused() {
        val old = FakeWindow(autoEnterSupported = false)
        val pipOld = PipController(old)
        pipOld.attach { }.update(running = false, armed = true)
        pipOld.onUserLeaveHint()
        assertEquals(listOf(false to true), old.entered)
    }
}
