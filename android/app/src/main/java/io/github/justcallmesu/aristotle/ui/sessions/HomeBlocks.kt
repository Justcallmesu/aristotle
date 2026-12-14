package io.github.justcallmesu.aristotle.ui.sessions

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.ui.components.Block
import io.github.justcallmesu.aristotle.ui.components.RunningSpinner
import io.github.justcallmesu.aristotle.ui.running.LocalRunningNav
import io.github.justcallmesu.aristotle.ui.theme.AristotleSurfaces
import io.github.justcallmesu.aristotle.ui.theme.AristotleTextStyles
import io.github.justcallmesu.aristotle.ui.theme.BlockShape
import io.github.justcallmesu.aristotle.ui.theme.ButtonShape
import io.github.justcallmesu.aristotle.ui.theme.Sizes
import io.github.justcallmesu.aristotle.ui.theme.Spacing

/**
 * Live now (design.md §5 Home, block 2): a `labelMedium` header with "See all" (opens the Running page), then one row per chat
 * that runs or waits for an approval ([inLiveNow], Q176): status line, title, time. No cards and no horizontal scroll.
 */
@Composable
internal fun LiveNowBlock(rows: List<SessionRow>, staleAt: String?, actions: ListActions, modifier: Modifier = Modifier) {
    val running = LocalRunningNav.current
    val seeAll = stringResource(R.string.running_see_all_label)
    Block(modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = Spacing.s)) {
            Row(Modifier.fillMaxWidth().padding(start = Spacing.blockPadding, end = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.sessions_section_live_now),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                running?.let { nav ->
                    TextButton(onClick = nav.open, shape = ButtonShape, modifier = Modifier.semantics { contentDescription = seeAll }) {
                        Text(stringResource(R.string.running_see_all))
                    }
                }
            }
            rows.forEach { row -> LiveRow(row, staleAt, actions) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LiveRow(row: SessionRow, staleAt: String?, actions: ListActions) {
    val more = stringResource(R.string.session_actions)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = { actions.open(row) }, onLongClick = { actions.showActions(row) }, role = Role.Button)
            .semantics { onLongClick(label = more) { actions.showActions(row); true } }
            .heightIn(min = Sizes.listRowHeight)
            .padding(horizontal = Spacing.blockPadding, vertical = Spacing.s),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Box(Modifier.weight(1f)) { LiveStatusLine(row, staleAt) }
            row.time?.let { RowTimeText(it, staleAt, AristotleTextStyles.tabular(MaterialTheme.typography.bodySmall)) }
        }
        Text(
            text = row.title ?: stringResource(R.string.session_untitled),
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * "Needs your approval" (`error`, hand icon) beats "Running" (`tertiary`, spinner), which beats the plain message count
 * ([liveLead]). Offline nothing reads as live: a running row says "Was running at HH:MM".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveStatusLine(row: SessionRow, staleAt: String?) {
    val colors = MaterialTheme.colorScheme
    val lead = liveLead(row, stale = staleAt != null)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs), itemVerticalAlignment = Alignment.CenterVertically) {
        when (lead) {
            LiveLead.Approval -> {
                Icon(painterResource(R.drawable.ic_pan_tool), contentDescription = null, tint = colors.error, modifier = Modifier.size(Sizes.lineIcon))
                Text(stringResource(R.string.chat_needs_approval), style = AristotleTextStyles.liveStatusSmall, color = colors.error)
            }
            LiveLead.Running -> {
                RunningSpinner()
                Text(stringResource(R.string.session_running), style = AristotleTextStyles.liveStatusSmall, color = colors.tertiary)
            }
            LiveLead.WasRunning -> Text(stringResource(R.string.session_was_running, staleAt.orEmpty()), style = AristotleTextStyles.liveStatusSmall, color = colors.onSurfaceVariant)
            LiveLead.None -> Unit
        }
        if (lead != LiveLead.None) Text("·", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        Text(
            text = pluralStringResource(R.plurals.session_messages, row.messageCount, row.messageCount),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
    }
}

/**
 * One piece of the History block: the ledger is one block drawn in slices, so the list can stay lazy. The first slice has the
 * block's top corners, the last its bottom corners; everything between is square and flush.
 */
@Composable
internal fun BlockSlice(first: Boolean, last: Boolean, content: @Composable () -> Unit) {
    val shape = BlockShape.copy(
        topStart = if (first) BlockShape.topStart else ZeroCornerSize,
        topEnd = if (first) BlockShape.topEnd else ZeroCornerSize,
        bottomStart = if (last) BlockShape.bottomStart else ZeroCornerSize,
        bottomEnd = if (last) BlockShape.bottomEnd else ZeroCornerSize,
    )
    Surface(shape = shape, color = AristotleSurfaces.block, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(top = if (first) Spacing.s else 0.dp, bottom = if (last) Spacing.s else 0.dp)) { content() }
    }
}

/** A History row: a 52 dp time column (today and yesterday a clock, earlier a date) and the title, min 56 dp. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun HistoryRow(row: SessionRow, staleAt: String?, actions: ListActions) {
    val more = stringResource(R.string.session_actions)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = { actions.open(row) }, onLongClick = { actions.showActions(row) }, role = Role.Button)
            .semantics { onLongClick(label = more) { actions.showActions(row); true } }
            .heightIn(min = Sizes.listRowHeight)
            .padding(horizontal = Spacing.blockPadding, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Box(Modifier.widthIn(min = TIME_COLUMN)) {
            row.time?.let { RowTimeText(it, staleAt, ledgerTimeStyle()) }
        }
        Text(
            text = row.title ?: stringResource(R.string.session_untitled),
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/** bodyMedium at 13 sp (it is 14), tabular, kept at the app's text size. */
@Composable
private fun ledgerTimeStyle(): TextStyle {
    val base = MaterialTheme.typography.bodyMedium
    return AristotleTextStyles.tabular(base.copy(fontSize = base.fontSize * LEDGER_TIME_SCALE))
}

@Composable
private fun RowTimeText(time: RowTime, staleAt: String?, style: TextStyle, modifier: Modifier = Modifier) {
    Text(
        text = when (time) {
            RowTime.Now -> staleAt ?: stringResource(R.string.session_now)
            is RowTime.At -> time.text
        },
        style = style,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        modifier = modifier,
    )
}

@Composable
internal fun LedgerHeader(header: LedgerItem.Header) {
    val date = header.date.orEmpty()
    val gutter = Spacing.blockPadding
    when (header.section) {
        LedgerSection.Pinned -> SectionHeader(stringResource(R.string.sessions_section_pinned), pinned = true, gutter = gutter)
        LedgerSection.Today -> SectionHeader(stringResource(R.string.sessions_section_today, date), gutter = gutter)
        LedgerSection.Yesterday -> SectionHeader(stringResource(R.string.sessions_section_yesterday, date), gutter = gutter)
        LedgerSection.Earlier -> SectionHeader(stringResource(R.string.sessions_section_earlier), gutter = gutter)
    }
}

/** Under the history: "Load more" (the scroll also loads), "Loading…", or where the relay's paging stops. */
@Composable
internal fun HistoryFooter(end: HistoryEnd, loadMore: () -> Unit, retry: () -> Unit) {
    val gutter = Spacing.blockPadding
    when (end) {
        HistoryEnd.More -> Box(modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.s)) {
            TextButton(onClick = loadMore, shape = ButtonShape) {
                Text(stringResource(R.string.sessions_load_more))
            }
        }
        HistoryEnd.Loading -> QuietLine(stringResource(R.string.sessions_loading_more), gutter)
        HistoryEnd.Capped -> QuietLine(stringResource(R.string.sessions_history_capped), gutter)
        HistoryEnd.Failed -> Row(
            modifier = Modifier.fillMaxWidth().padding(start = gutter, end = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.sessions_history_failed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).padding(vertical = Spacing.l),
            )
            TextButton(onClick = retry, shape = ButtonShape) {
                Text(stringResource(R.string.sessions_history_retry))
            }
        }
        HistoryEnd.All -> Unit
    }
}

internal fun ledgerKey(item: LedgerItem): String = when (item) {
    is LedgerItem.Header -> "header-${item.section}"
    is LedgerItem.Row -> "row-${item.row.key}"
    is LedgerItem.Footer -> "footer"
    LedgerItem.NoMatch -> "no-match"
    is LedgerItem.ViewBar -> "view-bar"
    is LedgerItem.StatusHeader -> "status-${item.bucket}"
    is LedgerItem.ProjectHeader -> "project-${item.id}"
    is LedgerItem.ProjectFooter -> "project-more-${item.id}"
    LedgerItem.ProjectsLoading -> "projects-loading"
    LedgerItem.ProjectsFailed -> "projects-failed"
    LedgerItem.ProjectsEmpty -> "projects-empty"
    LedgerItem.ProjectsCapped -> "projects-capped"
}

private const val LEDGER_TIME_SCALE = 13f / 14f
private val TIME_COLUMN = 52.dp
