package io.github.justcallmesu.aristotle.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.justcallmesu.aristotle.ui.theme.AristotleSurfaces
import io.github.justcallmesu.aristotle.ui.theme.FieldShape

/**
 * A text field's fill on a block: [FieldShape] on `onBlock`, with a 2 dp ring in `primary` while [focused] or in `error` when
 * [error]. The field inside draws no container of its own, so a floating label never cuts into the fill.
 */
@Composable
fun FieldFrame(focused: Boolean, modifier: Modifier = Modifier, error: Boolean = false, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val ring = when {
        error -> BorderStroke(FIELD_RING, colors.error)
        focused -> BorderStroke(FIELD_RING, colors.primary)
        else -> null
    }
    Surface(shape = FieldShape, color = AristotleSurfaces.onBlock, border = ring, modifier = modifier, content = content)
}

private val FIELD_RING = 2.dp
