package io.github.justcallmesu.aristotle.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.justcallmesu.aristotle.ui.theme.BarItemShape
import io.github.justcallmesu.aristotle.ui.theme.BarShape
import io.github.justcallmesu.aristotle.ui.theme.Sizes

/** A mode of the bar (Chats, Stocks): [selectedIcon] is the filled icon shown while [value] is the active mode. */
@Immutable
class BarMode<T>(val value: T, val label: String, val icon: Painter, val selectedIcon: Painter)

/** A one-shot action of the bar (Scheduled, More): never selected. */
@Immutable
class BarAction(val label: String, val icon: Painter, val onClick: () -> Unit)

@Immutable
internal class BarItemColors(val container: Color, val content: Color)

/** The active item is a `primary` square; the others have no container. */
internal fun barItemColors(selected: Boolean, scheme: ColorScheme): BarItemColors =
    if (selected) BarItemColors(scheme.primary, scheme.onPrimary) else BarItemColors(Color.Transparent, scheme.onSurfaceVariant)

/**
 * The Home floating bar (design.md §5, P9). Modes are `Role.Tab` items in one `selectableGroup`; actions are
 * `Role.Button` items outside it. Not an M3 NavigationBar: no shadow, no tonal elevation, no divider. The caller aligns
 * it `BottomCenter` in a `Box` over the list and applies `Spacing.barInset` / `Spacing.barBottom` plus the navigation-bar inset.
 */
@Composable
fun <T> FloatingBar(
    modes: List<BarMode<T>>,
    selectedMode: T,
    onSelectMode: (T) -> Unit,
    actions: List<BarAction>,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth().height(Sizes.barHeight),
        shape = BarShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BarGroup(modes.size, Modifier.selectableGroup()) {
                for (mode in modes) {
                    val selected = mode.value == selectedMode
                    BarItem(
                        label = mode.label,
                        icon = if (selected) mode.selectedIcon else mode.icon,
                        selected = selected,
                        modifier = Modifier.selectable(selected = selected, role = Role.Tab, onClick = { onSelectMode(mode.value) }),
                    )
                }
            }
            BarGroup(actions.size, Modifier) {
                for (action in actions) {
                    BarItem(
                        label = action.label,
                        icon = action.icon,
                        selected = false,
                        modifier = Modifier.clickable(role = Role.Button, onClick = action.onClick),
                    )
                }
            }
        }
    }
}

/** A row weighted by its item count, so the item centres fall where one `SpaceAround` row of all the items would put them. */
@Composable
private fun RowScope.BarGroup(count: Int, modifier: Modifier, content: @Composable RowScope.() -> Unit) {
    if (count == 0) return
    Row(
        modifier.weight(count.toFloat()),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun BarItem(label: String, icon: Painter, selected: Boolean, modifier: Modifier = Modifier) {
    val colors = barItemColors(selected, MaterialTheme.colorScheme)
    // The ripple takes its colour from LocalContentColor, so it stays visible on the active square.
    CompositionLocalProvider(LocalContentColor provides colors.content) {
        Box(
            Modifier.size(Sizes.barItem).clip(BarItemShape).background(colors.container).then(modifier),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painter = icon, contentDescription = label)
        }
    }
}
