package io.github.justcallmesu.aristotle.ui.sessions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.runtime.staticCompositionLocalOf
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
import io.github.justcallmesu.aristotle.ui.stocks.StocksNav
import io.github.justcallmesu.aristotle.ui.theme.Sizes

/** What Stocks mode puts in the floating bar: where its items go, and whether the server can be reached ([online]; adding needs it). */
class StocksBarActions(val online: Boolean, val nav: StocksNav, val onAdd: () -> Unit)

/** Where the Stocks body hands its [StocksBarActions] to Home (null outside Home); it passes null again when it leaves. */
internal val LocalStocksBarSink = staticCompositionLocalOf<((StocksBarActions?) -> Unit)?> { null }

/** An item of the bar's action group, in bar order. */
internal enum class BarSlot { Scheduled, News, Holdings, More, AddToWatchlist }

/** The bar's actions for [mode] (P15). Chats: Scheduled, More. Stocks: News, Holdings, More, and Add to watchlist only while [stocksOnline]. */
internal fun homeBarSlots(mode: HomeMode, stocksOnline: Boolean): List<BarSlot> = when (mode) {
    HomeMode.Chats -> listOf(BarSlot.Scheduled, BarSlot.More)
    HomeMode.Stocks -> buildList {
        add(BarSlot.News)
        add(BarSlot.Holdings)
        add(BarSlot.More)
        if (stocksOnline) add(BarSlot.AddToWatchlist)
    }
}

/** The More menu of Stocks mode, top to bottom. */
internal enum class StocksMenuEntry { Alerts, TrackRecord, Fees, Settings }

/**
 * Home's floating bar (design.md §5): Chats and Stocks are the modes (a tap switches the mode as the title words did; the mode
 * is remembered per PC by [onMode]'s owner). The actions follow the mode ([homeBarSlots]); More opens the mode's menu. The
 * bar has no modes when Home has no Stocks. [stocks] is what the Stocks body has registered, null before it has.
 */
@Composable
internal fun HomeFloatingBar(
    mode: HomeMode,
    withModes: Boolean,
    onMode: (HomeMode) -> Unit,
    onScheduled: () -> Unit,
    menuEntries: List<ListMenuEntry>,
    onEntry: (ListMenuEntry) -> Unit,
    stocks: StocksBarActions?,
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
    val barActions = homeBarSlots(mode, stocksOnline = stocks?.online == true).map { slot ->
        when (slot) {
            BarSlot.Scheduled -> BarAction(stringResource(R.string.cron_open), painterResource(R.drawable.ic_schedule), onScheduled)
            BarSlot.More -> BarAction(stringResource(R.string.sessions_more), painterResource(R.drawable.ic_more_vert)) { menuOpen = true }
            BarSlot.News -> BarAction(stringResource(R.string.stocks_news), painterResource(R.drawable.ic_newspaper)) { stocks?.nav?.openNews?.invoke() }
            BarSlot.Holdings -> BarAction(stringResource(R.string.stocks_holdings), painterResource(R.drawable.ic_account_balance_wallet)) { stocks?.nav?.openHoldings?.invoke() }
            BarSlot.AddToWatchlist -> BarAction(stringResource(R.string.stocks_add_to_watchlist), painterResource(R.drawable.ic_add)) { stocks?.onAdd?.invoke() }
        }
    }
    Box(modifier) {
        FloatingBar(
            modes = barModes,
            selectedMode = mode,
            onSelectMode = { if (it != mode) onMode(it) },
            actions = barActions,
        )
        Box(Modifier.align(Alignment.TopEnd)) {
            if (mode == HomeMode.Stocks) {
                StocksMoreMenu(menuOpen, { menuOpen = false }, stocks?.nav)
            } else {
                HomeMoreMenu(menuOpen, { menuOpen = false }, menuEntries, onEntry)
            }
        }
    }
}

/** The menu shell (`surfaceContainerHigh`, `medium`, 1 dp `outlineVariant` border; TU1 S6). */
@Composable
private fun MoreMenu(open: Boolean, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    DropdownMenu(
        expanded = open,
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.medium,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(Sizes.divider, MaterialTheme.colorScheme.outlineVariant),
        content = content,
    )
}

@Composable
private fun MenuRow(icon: Int, label: Int, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(stringResource(label)) },
        leadingIcon = { Icon(painter = painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
        onClick = onClick,
    )
}

/** Stocks mode's More menu: Alerts, AI track record, Broker fees, Settings (v2's Stocks bar menu). */
@Composable
private fun StocksMoreMenu(open: Boolean, onDismiss: () -> Unit, nav: StocksNav?) {
    MoreMenu(open, onDismiss) {
        for (entry in StocksMenuEntry.entries) {
            val (icon, label) = when (entry) {
                StocksMenuEntry.Alerts -> R.drawable.ic_notifications to R.string.stocks_alerts
                StocksMenuEntry.TrackRecord -> R.drawable.ic_history to R.string.stocks_record_title
                StocksMenuEntry.Fees -> R.drawable.ic_account_balance_wallet to R.string.stocks_broker_fees
                StocksMenuEntry.Settings -> R.drawable.ic_settings to R.string.settings_title
            }
            MenuRow(icon, label) {
                onDismiss()
                when (entry) {
                    StocksMenuEntry.Alerts -> nav?.openAlerts?.invoke()
                    StocksMenuEntry.TrackRecord -> nav?.openTrackRecord?.invoke()
                    StocksMenuEntry.Fees -> nav?.openFees?.invoke()
                    StocksMenuEntry.Settings -> nav?.openSettings?.invoke()
                }
            }
        }
    }
}

/** Chats mode's More menu: Running with its badge, Terminal when shown, Settings. */
@Composable
private fun HomeMoreMenu(open: Boolean, onDismiss: () -> Unit, entries: List<ListMenuEntry>, onEntry: (ListMenuEntry) -> Unit) {
    val running = LocalRunningNav.current
    MoreMenu(open, onDismiss) {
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
            MenuRow(icon, label) { onDismiss(); onEntry(entry) }
        }
    }
}
