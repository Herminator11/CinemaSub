package com.cinemasub.app

import androidx.compose.ui.test.hasText
import org.junit.Test

/** Suche. */
class SearchScreenshotTest(device: String, qualifiers: String) : ScreenshotHarness(device, qualifiers) {

    @Test
    fun find() {
        requireApiKeys()
        showFind()
        settle { exists(hasText(Sel.SEARCH_TITLE)) }
        capture("suche-start")
    }
}
