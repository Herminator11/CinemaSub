package com.cinemasub.app.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cinemasub.app.R
import com.cinemasub.app.data.SubtitleAppearance
import com.cinemasub.app.data.SubtitleColor
import com.cinemasub.app.data.SubtitleFont
import com.cinemasub.app.data.SubtitleOutline
import com.cinemasub.app.data.SubtitlePosition
import com.cinemasub.app.data.SubtitleWeight
import com.cinemasub.app.ui.SubtitleText
import com.cinemasub.app.ui.subtitleTextStyle
import com.cinemasub.app.ui.theme.PlayerColors

object AppearancePickerDefaults {
    /** Feste Höhe der Vorschau, damit die Auswahl darunter beim Umschalten der Position nicht springt (S-F6). */
    val PreviewHeight = 140.dp
    /** Schriftgröße ändert sich in Schritten von 4 sp (wie bisher im Sync-Panel). */
    const val FONT_STEP = 4
}

private val PreviewPadding = 12.dp
/** Größte Vorschau-Schrift (wie bisher in den Einstellungen). */
private const val PREVIEW_MAX_SIZE = 36
/** Kleinste Vorschau-Schrift und Schrittweite beim Einpassen. */
private const val PREVIEW_MIN_SIZE = 14
private const val PREVIEW_SHRINK_STEP = 2

/**
 * Darstellung des Untertitels: Vorschau, Auswahl von Schrift, Farbe, Stärke, Rand und Position, optional die
 * Schriftgröße und „Darstellung zurücksetzen“. Zustandslos; gemeinsam für die Einstellungen und das Player-Sheet.
 *
 * @param fontSize Größe für die Vorschau (in den Einstellungen die Vorgabe für neue Titel, im Player die Titelgröße).
 * @param onFontSize null blendet die Größenwahl aus (die Einstellungen haben dafür den Regler unter „Neue Titel“).
 * @param canReset ob es etwas zurückzusetzen gibt; Standard: Darstellung weicht vom Standard ab.
 */
@Composable
fun AppearancePicker(
    appearance: SubtitleAppearance,
    fontSize: Int,
    onChange: (SubtitleAppearance) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
    onFontSize: ((Int) -> Unit)? = null,
    fontSizeRange: IntRange = 24..80,
    canReset: Boolean = appearance != SubtitleAppearance.DEFAULT,
    /** Im Player-Sheet aus: Der echte Untertitel darüber zeigt die Änderung in echter Größe und Position. */
    showPreview: Boolean = true,
    previewHeight: Dp = AppearancePickerDefaults.PreviewHeight,
    previewText: String = stringResource(R.string.appearance_preview_text),
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showPreview) AppearancePreview(previewText, appearance, fontSize, previewHeight)
        if (onFontSize != null) FontSizeRow(fontSize, fontSizeRange, onFontSize)
        PickerLabel(R.string.appearance_font)
        Choice(SubtitleFont.entries.toList(), appearance.font, { it.label }) { onChange(appearance.copy(font = it)) }
        PickerLabel(R.string.appearance_color)
        ChoiceChips(SubtitleColor.entries.toList(), appearance.color, { it.label }, swatch = { Color(it.argb) }) { onChange(appearance.copy(color = it)) }
        PickerLabel(R.string.appearance_weight)
        Choice(SubtitleWeight.entries.toList(), appearance.weight, { it.label }) { onChange(appearance.copy(weight = it)) }
        PickerLabel(R.string.appearance_outline)
        Choice(SubtitleOutline.entries.toList(), appearance.outline, { it.label }) { onChange(appearance.copy(outline = it)) }
        PickerLabel(R.string.appearance_position)
        Choice(SubtitlePosition.entries.toList(), appearance.position, { it.label }) { onChange(appearance.copy(position = it)) }
        OutlinedButton(
            onClick = onReset, enabled = canReset, shape = MaterialTheme.shapes.small,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            Icon(Icons.Rounded.RestartAlt, null, Modifier.size(ButtonDefaults.IconSize))
            Text(stringResource(R.string.appearance_reset), Modifier.padding(start = ButtonDefaults.IconSpacing))
        }
    }
}

@Composable
private fun PickerLabel(@StringRes text: Int) =
    Text(stringResource(text), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)

/**
 * Vorschau auf schwarzem Grund wie im Saal, mit fester Höhe. Die Schrift wird so weit verkleinert, dass der Text
 * hineinpasst (schmale Sheets brechen ihn in drei Zeilen um).
 */
@Composable
private fun AppearancePreview(text: String, appearance: SubtitleAppearance, fontSize: Int, height: Dp) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(height).clip(MaterialTheme.shapes.small)
            .background(PlayerColors.screen).padding(PreviewPadding),
        contentAlignment = when (appearance.position) {
            SubtitlePosition.TOP -> Alignment.TopCenter
            SubtitlePosition.CENTER -> Alignment.Center
            SubtitlePosition.BOTTOM -> Alignment.BottomCenter
        },
    ) {
        val box = constraints
        val size = remember(text, appearance, fontSize, box) {
            var s = fontSize.coerceAtMost(PREVIEW_MAX_SIZE)
            while (s > PREVIEW_MIN_SIZE &&
                measurer.measure(text, subtitleTextStyle(appearance, s.toFloat()), constraints = Constraints(maxWidth = box.maxWidth)).size.height > box.maxHeight
            ) s -= PREVIEW_SHRINK_STEP
            s
        }
        SubtitleText(text, appearance, size.toFloat())
    }
}

/** Größe in Schritten mit A−/A+; die Knöpfe tragen für TalkBack „Schrift kleiner/größer“. */
@Composable
private fun FontSizeRow(fontSize: Int, range: IntRange, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.appearance_font_size, fontSize), Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface,
        )
        val step = AppearancePickerDefaults.FONT_STEP
        SizeButton(R.string.appearance_font_smaller, R.string.appearance_font_smaller_description, fontSize > range.first) {
            onChange((fontSize - step).coerceIn(range))
        }
        SizeButton(R.string.appearance_font_larger, R.string.appearance_font_larger_description, fontSize < range.last) {
            onChange((fontSize + step).coerceIn(range))
        }
    }
}

@Composable
private fun SizeButton(@StringRes label: Int, @StringRes description: Int, enabled: Boolean, onClick: () -> Unit) {
    val text = stringResource(description)
    FilledTonalButton(
        onClick = onClick, enabled = enabled, shape = MaterialTheme.shapes.small,
        modifier = Modifier.padding(start = 8.dp).semantics { contentDescription = text },
    ) { Text(stringResource(label)) }
}
