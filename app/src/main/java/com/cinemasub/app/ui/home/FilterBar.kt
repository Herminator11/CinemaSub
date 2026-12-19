package com.cinemasub.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.cinemasub.app.data.LibraryFilter
import com.cinemasub.app.ui.components.languageName

/** Filter nach Art und, bei mehr als einer Sprache, nach Sprache (ausgeschrieben statt Flagge, H-U8). */
@Composable
internal fun FilterBar(
    filter: LibraryFilter, onFilter: (LibraryFilter) -> Unit,
    languages: List<String>, language: String?, onLanguage: (String?) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val colors = FilterChipDefaults.filterChipColors(
        containerColor = scheme.surface, labelColor = scheme.onSurfaceVariant,
        selectedContainerColor = scheme.primary, selectedLabelColor = scheme.onPrimary,
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
        items(LibraryFilter.entries.toList(), key = { it.name }) { f ->
            FilterChip(
                selected = f == filter, onClick = { onFilter(f) },
                label = { Text(f.text(), style = MaterialTheme.typography.labelLarge) },
                colors = colors, border = null,
            )
        }
        if (languages.size > 1) items(languages, key = { "lang-$it" }) { code ->
            FilterChip(
                selected = code == language, onClick = { onLanguage(if (code == language) null else code) },
                label = { Text(languageName(code) ?: code.uppercase(), style = MaterialTheme.typography.labelLarge) },
                colors = colors, border = null,
            )
        }
    }
}
