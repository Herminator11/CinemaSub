package com.cinemasub.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.cinemasub.app.data.Languages

/** Ausgeschriebener Sprachname („Englisch") oder null, wenn der Code unbekannt ist. */
fun languageName(code: String?): String? = Languages.all.firstOrNull { it.first == code }?.second

/** Sprachkürzel als Plakette („EN", „DE") statt Flaggen-Emoji; TalkBack liest den Sprachnamen. */
@Composable
fun LanguageBadge(code: String?, modifier: Modifier = Modifier, highlighted: Boolean = false) {
    val name = languageName(code) ?: "Sprache unbekannt"
    Box(modifier.clearAndSetSemantics { contentDescription = name }) {
        Tag(code?.uppercase() ?: "–", highlighted)
    }
}
