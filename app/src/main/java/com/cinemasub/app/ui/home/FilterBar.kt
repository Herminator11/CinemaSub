package com.cinemasub.app.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinemasub.app.data.Languages
import com.cinemasub.app.data.LibraryFilter
import com.cinemasub.app.ui.AppTheme

@Composable
internal fun FilterBar(
    filter: LibraryFilter, onFilter: (LibraryFilter) -> Unit,
    languages: List<String>, language: String?, onLanguage: (String?) -> Unit,
) {
    val colors = FilterChipDefaults.filterChipColors(
        containerColor = AppTheme.DarkSurface, labelColor = AppTheme.TextSecondary,
        selectedContainerColor = AppTheme.Accent, selectedLabelColor = AppTheme.DarkBg,
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
        items(LibraryFilter.entries.toList()) { f ->
            FilterChip(
                selected = f == filter, onClick = { onFilter(f) },
                label = { Text(f.label, style = MaterialTheme.typography.labelLarge) },
                colors = colors, border = null,
            )
        }
        if (languages.size > 1) items(languages) { code ->
            FilterChip(
                selected = code == language, onClick = { onLanguage(if (code == language) null else code) },
                label = { Text(Languages.flag(code)) }, colors = colors, border = null,
            )
        }
    }
}
