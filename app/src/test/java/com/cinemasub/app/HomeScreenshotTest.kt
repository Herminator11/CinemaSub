package com.cinemasub.app

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.cinemasub.app.ui.CinemaTheme
import com.cinemasub.app.ui.home.HomeActions
import com.cinemasub.app.ui.home.HomeContent
import com.cinemasub.app.ui.home.HomeState
import org.junit.Test

/** Home: lädt, leer, Liste, Serie aufgeklappt, Kontextmenü. */
class HomeScreenshotTest(device: String, qualifiers: String) : ScreenshotHarness(device, qualifiers) {

    private fun showHomeWithList() {
        seed()
        showHome()
        settle { exists(hasText(Sel.HOME_FIRST_CARD, substring = true)) }
    }

    @Test
    fun homeLoading() {
        // Zustandslos gerendert: Room antwortet im Test sofort, der Lade-Zustand wäre sonst nicht zu sehen.
        rule.setContent { CinemaTheme { HomeContent(HomeState(all = null), HomeActions()) } }
        advance(600)
        capture("home-laden")
    }

    @Test
    fun homeEmpty() {
        showHome()
        settle { exists(hasText(Sel.HOME_EMPTY)) }
        capture("home-leer")
    }

    @Test
    fun homeList() {
        showHomeWithList()
        capture("home-liste")
        // TalkBack: Der FAB braucht eine Beschriftung, Material blendet seinen Text aus (Gerätetest 20.12.)
        rule.onNode(hasContentDescription(Sel.HOME_FAB) and hasClickAction()).assertExists()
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
