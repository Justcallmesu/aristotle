package io.github.justcallmesu.aristotle.ui.sessions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Badge
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.HomeMode
import io.github.justcallmesu.aristotle.ui.components.BarAction
import io.github.justcallmesu.aristotle.ui.components.BarMode
import io.github.justcallmesu.aristotle.ui.components.FloatingBar
import io.github.justcallmesu.aristotle.ui.running.LocalRunningNav
import io.github.justcallmesu.aristotle.ui.theme.Sizes

/**
 * Home's floating bar (design.md §5): Chats and Stocks are the modes (a tap switches the mode as the title words did; the mode
 * is remembered per PC by [onMode]'s owner), Scheduled opens Cron, More opens the menu. the bar has no modes when Home has no Stocks.
 */
@Composable
internal fun HomeFloatingBar(
    mode: HomeMode,
    withModes: Boolean,
    onMode: (HomeMode) -> Unit,
    onScheduled: () -> Unit,
    menuEntries: List<ListMenuEntry>,
    onEntry: (ListMenuEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    // TY1: "Running" first in the menu, its badge from one read when it opens (never a poll from Home).
    val running = LocalRunningNav.current
    LaunchedEffect(menuOpen) { if (menuOpen) running?.countNow() }
    val barModes = if (withModes) {
        listOf(
            BarMode(HomeMode.Chats, stringResource(R.string.home_mode_chats), painterResource(R.drawable.ic_chat), painterResource(R.drawable.ic_chat_filled)),
            BarMode(HomeMode.Stocks, stringResource(R.string.home_mode_stocks), painterResource(R.drawable.ic_candlestick_chart), painterResource(R.drawable.ic_candlestick_chart)),
        )
    } else {
        emptyList()
    }
    Box(modifier) {
        FloatingBar(
            modes = barModes,
            selectedMode = mode,
            onSelectMode = { if (it != mode) onMode(it) },
            actions = listOf(
                BarAction(stringResource(R.string.cron_open), painterResource(R.drawable.ic_schedule), onScheduled),
                BarAction(stringResource(R.string.sessions_more), painterResource(R.drawable.ic_more_vert)) { menuOpen = true },
            ),
        )
        Box(Modifier.align(Alignment.TopEnd)) {
            HomeMoreMenu(menuOpen, { menuOpen = false }, menuEntries, onEntry)
        }
    }
}

/** The More menu (`surfaceContainerHigh`, `medium`, 1 dp `outlineVariant` border; TU1 S6): Running with its badge, Terminal when shown, Settings. */
@Composable
private fun HomeMoreMenu(open: Boolean, onDismiss: () -> Unit, entries: List<ListMenuEntry>, onEntry: (ListMenuEntry) -> Unit) {
    val running = LocalRunningNav.current
    DropdownMenu(
        expanded = open,
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.medium,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(Sizes.divider, MaterialTheme.colorScheme.outlineVariant),
    ) {
        running?.let { nav ->
            val count = nav.count
            val badge = if (count > 0) pluralStringResource(R.plurals.running_badge, count, count) else null
            DropdownMenuItem(
                text = { Text(stringResource(R.string.running_title)) },
                leadingIcon = { Icon(painter = painterResource(R.drawable.ic_bolt), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                trailingIcon = if (badge != null) {
                    { Badge(modifier = Modifier.semantics { contentDescription = badge }) { Text(count.toString()) } }
                } else {
                    null
                },
                onClick = { onDismiss(); nav.open() },
            )
        }
        entries.forEach { entry ->
            val (icon, label) = when (entry) {
                ListMenuEntry.Scheduled -> R.drawable.ic_schedule to R.string.cron_open
                ListMenuEntry.Terminal -> R.drawable.ic_terminal to R.string.terminal_open
                ListMenuEntry.Settings -> R.drawable.ic_settings to R.string.settings_title
            }
            DropdownMenuItem(
                text = { Text(stringResource(label)) },
                leadingIcon = { Icon(painter = painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                onClick = { onDismiss(); onEntry(entry) },
            )
        }
    }
}
