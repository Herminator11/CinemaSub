package com.cinemasub.app

import com.cinemasub.app.data.SubdlException
import com.cinemasub.app.data.SubdlSubtitle
import com.cinemasub.app.ui.search.*
import org.junit.Assert.assertEquals
import java.io.IOException
import java.net.UnknownHostException
import org.junit.Test

class SearchErrorTest {
    @Test fun classifiesByKind() {
        assertEquals(SearchError.Service, classifyError(SubdlException("429")))
        assertEquals(SearchError.Offline, classifyError(UnknownHostException()))
        assertEquals(SearchError.Offline, classifyError(IOException()))
        assertEquals(SearchError.Unknown, classifyError(IllegalStateException()))
    }

    @Test fun phases() {
        assertEquals(TitlePhase.Start, FindState().titlePhase())
        assertEquals(TitlePhase.Loading, FindState(searching = true, searched = true).titlePhase())
        assertEquals(TitlePhase.Error, FindState(titleError = SearchError.Offline).titlePhase())
        assertEquals(TitlePhase.Empty, FindState(searched = true).titlePhase())
        assertEquals(SubsPhase.Prompt, FindState().subsPhase())
        assertEquals(SubsPhase.Empty, FindState(subs = emptyList()).subsPhase())
        assertEquals(SubsPhase.Error, FindState(subsError = SearchError.Service).subsPhase())
        val one = SubdlSubtitle("a", "en", null, null, false, null, false, null, "/p")
        assertEquals(SubsPhase.Results, FindState(subs = listOf(one)).subsPhase())
    }
}
