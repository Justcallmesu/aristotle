package io.github.justcallmesu.aristotle.ui.components

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import io.github.justcallmesu.aristotle.ui.theme.AristotleSurfaces
import io.github.justcallmesu.aristotle.ui.theme.SquareIconButtonShape

/** The colour of a [SquareIconButton] (design.md §5): [Block] sits on the page, [Ghost] on a block, [Primary] and [Error] are Send and Stop. */
enum class SquareTone { Block, Ghost, Primary, Error }

@Immutable
internal class SquareColors(val container: Color, val content: Color, val disabledContainer: Color, val disabledContent: Color)

/** Material's disabled alphas for a filled icon button. A disabled ghost has no container to dim, so it stays transparent. */
internal fun squareIconButtonColors(tone: SquareTone, scheme: ColorScheme, block: Color): SquareColors {
    val disabledContent = scheme.onSurface.copy(alpha = 0.38f)
    val disabledContainer = scheme.onSurface.copy(alpha = 0.12f)
    return when (tone) {
        SquareTone.Block -> SquareColors(block, scheme.onSurface, disabledContainer, disabledContent)
        SquareTone.Ghost -> SquareColors(Color.Transparent, scheme.onSurfaceVariant, Color.Transparent, disabledContent)
        SquareTone.Primary -> SquareColors(scheme.primary, scheme.onPrimary, disabledContainer, disabledContent)
        SquareTone.Error -> SquareColors(scheme.errorContainer, scheme.onErrorContainer, disabledContainer, disabledContent)
    }
}

/**
 * A 40 dp square icon button (design.md §5). [tone] picks the colours; by default [filled] chooses between the
 * block-coloured square (for the page `surface`) and the ghost. The button keeps Material's 40 dp size: its 48 dp
 * touch area comes from `minimumInteractiveComponentSize`.
 */
@Composable
fun SquareIconButton(
    icon: Painter,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    enabled: Boolean = true,
    tone: SquareTone = if (filled) SquareTone.Block else SquareTone.Ghost,
) {
    val colors = squareIconButtonColors(tone, MaterialTheme.colorScheme, AristotleSurfaces.block)
    FilledIconButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = SquareIconButtonShape,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = colors.container,
            contentColor = colors.content,
            disabledContainerColor = colors.disabledContainer,
            disabledContentColor = colors.disabledContent,
        ),
    ) {
        Icon(painter = icon, contentDescription = label)
    }
}
