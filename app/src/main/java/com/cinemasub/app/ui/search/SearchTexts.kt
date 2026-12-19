package com.cinemasub.app.ui.search

import androidx.annotation.StringRes
import com.cinemasub.app.R

@StringRes
fun SearchError.messageRes(): Int = when (this) {
    SearchError.Offline -> R.string.search_error_offline
    SearchError.Service -> R.string.search_error_service
    SearchError.NoFileInDownload -> R.string.search_error_no_file
    SearchError.NoEpisodeInPackage -> R.string.search_error_no_episode
    SearchError.Unknown -> R.string.search_error_unknown
}
