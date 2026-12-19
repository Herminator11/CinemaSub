package com.cinemasub.app.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.cinemasub.app.R
import com.cinemasub.app.data.LibraryFilter
import com.cinemasub.app.data.SortMode

/** Beschriftungen aus `strings_home.xml` statt der festen `label`-Texte in `data/` (H-S5). */
@Composable
internal fun LibraryFilter.text(): String = stringResource(
    when (this) {
        LibraryFilter.ALL -> R.string.home_filter_all
        LibraryFilter.MOVIES -> R.string.home_filter_movies
        LibraryFilter.SERIES -> R.string.home_filter_series
        LibraryFilter.STARTED -> R.string.home_filter_started
        LibraryFilter.NEW -> R.string.home_filter_new
    },
)

@Composable
internal fun SortMode.text(): String = stringResource(
    when (this) {
        SortMode.RECENT -> R.string.home_sort_recent
        SortMode.TITLE -> R.string.home_sort_title
        SortMode.YEAR -> R.string.home_sort_year
        SortMode.ADDED -> R.string.home_sort_added
    },
)
