package io.github.justcallmesu.aristotle.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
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
            if (modes.isNotEmpty()) {
                Row(
                    Modifier.weight(modes.size.toFloat()).selectableGroup(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (mode in modes) {
                        val selected = mode.value == selectedMode
                        BarItem(
                            label = mode.label,
                            icon = if (selected) mode.selectedIcon else mode.icon,
                            selected = selected,
                            interaction = Modifier.selectable(selected = selected, role = Role.Tab, onClick = { onSelectMode(mode.value) }),
                        )
                    }
                }
            }
            if (actions.isNotEmpty()) {
                Row(
                    Modifier.weight(actions.size.toFloat()),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (action in actions) {
                        BarItem(
                            label = action.label,
                            icon = action.icon,
                            selected = false,
                            interaction = Modifier.clickable(role = Role.Button, onClick = action.onClick),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BarItem(label: String, icon: Painter, selected: Boolean, interaction: Modifier) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier.size(Sizes.barItem).clip(BarItemShape).then(interaction),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.size(Sizes.barItem),
            shape = BarItemShape,
            color = if (selected) scheme.primary else Color.Transparent,
            contentColor = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
        ) {
            Box(contentAlignment = Alignment.Center) { Icon(painter = icon, contentDescription = label) }
        }
    }
}
