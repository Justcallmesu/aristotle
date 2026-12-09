package io.github.justcallmesu.aristotle.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import io.github.justcallmesu.aristotle.ui.theme.LargeButtonShape
import io.github.justcallmesu.aristotle.ui.theme.Sizes

/**
 * The screen's one 48 dp `primary` button (design.md §5). `enabled = false` draws Material's disabled colours and is not
 * clickable. A minimum height rather than a fixed one, so a large text size grows it instead of clipping the label.
 */
@Composable
fun LargePrimaryButton(
    text: String,
    icon: Painter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().defaultMinSize(minHeight = Sizes.largeButton),
        enabled = enabled,
        shape = LargeButtonShape,
    ) {
        Icon(painter = icon, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(text)
    }
}
