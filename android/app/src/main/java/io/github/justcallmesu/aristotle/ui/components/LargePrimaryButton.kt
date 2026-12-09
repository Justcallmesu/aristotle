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
import io.github.justcallmesu.aristotle.ui.theme.LargeButtonShape
import io.github.justcallmesu.aristotle.ui.theme.Sizes
import io.github.justcallmesu.aristotle.ui.theme.Spacing

/**
 * The screen's one 48 dp `primary` button (design.md §5), with an optional leading [icon]. `enabled = false` draws
 * Material's disabled colours and is not clickable. A minimum height rather than a fixed one, so a large text size
 * grows it instead of clipping the label.
 */
@Composable
fun LargePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().defaultMinSize(minHeight = Sizes.largeButton),
        enabled = enabled,
        shape = LargeButtonShape,
    ) {
        if (icon != null) {
            Icon(painter = icon, contentDescription = null)
            Spacer(Modifier.width(Spacing.s))
        }
        Text(text)
    }
}
