package com.cinemasub.app

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import org.junit.Test

/** Home: leer, Liste, Serie aufgeklappt, Kontextmenü. */
class HomeScreenshotTest(device: String, qualifiers: String) : ScreenshotHarness(device, qualifiers) {

    private fun showHomeWithList() {
        seed()
        showHome()
        settle { exists(hasText(Sel.HOME_FIRST_CARD, substring = true)) }
    }

    @Test
    fun homeEmpty() {
        showHome()
        advance(600)
        capture("home-leer")
    }

    @Test
    fun homeList() {
        showHomeWithList()
        capture("home-liste")
    }

    @Test
    fun homeSeriesExpanded() {
        showHomeWithList()
        val series = hasText(ScreenshotFixtures.SERIES_TITLE, substring = true)
        scrollTo(series)
        rule.onNode(series).performClick()
        advance(600)
        scrollTo(hasText(Sel.EPISODE, substring = true)) // Folgen liegen im Querformat unter dem Bildrand
        capture("home-serie-offen")
    }

    @Test
    fun homeMenu() {
        showHomeWithList()
        val card = hasText(Sel.MENU_CARD, substring = true)
        scrollTo(card)
        rule.onNode(card).performTouchInput { longClick() }
        settle { exists(hasText(Sel.MENU_LAST_ITEM)) }
        capture("home-menue")
    }
}
