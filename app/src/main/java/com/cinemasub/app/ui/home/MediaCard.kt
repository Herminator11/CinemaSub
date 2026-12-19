package com.cinemasub.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.cinemasub.app.R
import com.cinemasub.app.ui.AppTheme
import com.cinemasub.app.ui.theme.start

/** Mindesthöhe der Bibliothekskarten; mit großer Systemschrift wächst die Karte mit (H-F9). */
private val CardMinHeight = 110.dp
private val PosterWidth = 75.dp

/**
 * Gemeinsame Hülle der Bibliothekskarten (H-S3): Poster links, Inhalt, optional ein Element rechts, Menüknopf.
 *
 * `Card(onClick)` kennt keinen langen Druck. Darum liegt die Klickfläche als `combinedClickable` innerhalb der
 * Karte (Ripple in Kartenform), mit Rolle, `onClickLabel` und `onLongClickLabel` (H-E1, H-A1, H-A6).
 * Der `MoreVert`-Knopf öffnet dasselbe Menü sichtbar und für TalkBack.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MediaCard(
    posterPath: String?,
    placeholder: ImageVector,
    onClick: () -> Unit,
    onClickLabel: String,
    menuDescription: String,
    menuItems: @Composable ColumnScope.(close: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
    stateDescription: String? = null,
    verticalArrangement: Arrangement.Vertical = Arrangement.SpaceBetween,
    trailing: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = if (emphasized) colors.surfaceVariant else colors.surface),
        border = if (emphasized) BorderStroke(1.dp, AppTheme.Hairline) else null,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = CardMinHeight)
                .height(IntrinsicSize.Min)
                .combinedClickable(
                    role = Role.Button,
                    onClickLabel = onClickLabel,
                    onLongClickLabel = stringResource(R.string.home_actions_show),
                    onLongClick = { menu = true },
                    onClick = onClick,
                )
                .semantics { stateDescription?.let { this.stateDescription = it } },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PosterThumb(
                posterPath, placeholder,
                shape = MaterialTheme.shapes.medium.start(),
                placeholderColor = if (emphasized) colors.surface else colors.surfaceVariant,
                modifier = Modifier.width(PosterWidth).fillMaxHeight(),
            )
            Column(
                Modifier.weight(1f).fillMaxHeight().padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                verticalArrangement = verticalArrangement,
                content = content,
            )
            trailing()
            CardMenuButton(expanded = menu, onExpandedChange = { menu = it }, contentDescription = menuDescription, items = menuItems)
        }
    }
}
