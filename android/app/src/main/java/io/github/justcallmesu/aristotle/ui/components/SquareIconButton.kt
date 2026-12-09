package io.github.justcallmesu.aristotle.ui.components

import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import io.github.justcallmesu.aristotle.ui.theme.AristotleSurfaces
import io.github.justcallmesu.aristotle.ui.theme.SquareIconButtonShape

/**
 * A 40 dp square icon button (design.md §5). [filled] sits on `AristotleSurfaces.block`; otherwise it is a ghost. The
 * button keeps Material's 40 dp size: its 48 dp touch area comes from `minimumInteractiveComponentSize`.
 */
@Composable
fun SquareIconButton(
    icon: Painter,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val colors = if (filled) {
        IconButtonDefaults.filledIconButtonColors(containerColor = AristotleSurfaces.block, contentColor = scheme.onSurface)
    } else {
        IconButtonDefaults.filledIconButtonColors(containerColor = Color.Transparent, contentColor = scheme.onSurfaceVariant)
    }
    FilledIconButton(onClick = onClick, modifier = modifier, enabled = enabled, shape = SquareIconButtonShape, colors = colors) {
        Icon(painter = icon, contentDescription = label)
    }
}
