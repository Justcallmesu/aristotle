package io.github.justcallmesu.aristotle.ui.components

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color

/**
 * The one selected-row look of every sheet (board `.rw.sel`): a `shapes.medium` row on `secondaryContainer`. Put it before
 * `selectable` so the ripple and the touch area stay inside the shape. Text and icons on it use [selectedRowContent].
 */
@Composable
fun Modifier.selectedRow(selected: Boolean): Modifier {
    val colors = MaterialTheme.colorScheme
    return clip(MaterialTheme.shapes.medium).background(if (selected) colors.secondaryContainer else Color.Transparent)
}

/** The colour for text and icons in a row: `onSecondaryContainer` when [selected], else [normal] (default: the inherited one). */
@Composable
fun selectedRowContent(selected: Boolean, normal: Color = Color.Unspecified): Color =
    if (selected) MaterialTheme.colorScheme.onSecondaryContainer else normal
