package io.github.justcallmesu.aristotle.ui.pcs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.Network
import io.github.justcallmesu.aristotle.ui.theme.AristotleTextStyles
import io.github.justcallmesu.aristotle.ui.theme.Spacing

/**
 * Home's PC chip row (design.md §5 PC chip), under the `displaySmall` title on Stocks and on the error pages (Chats has the PC
 * block's name button instead): the chip (computer or cloud-off icon, name, caret) opens the switch sheet, then the status
 * text. Shown with one PC too (Q164). [address]: the link's host for the status text.
 */
@Composable
fun HomePcChip(
    pcs: HomePcs,
    link: LinkState,
    address: String,
    timeText: (Long) -> String,
    modifier: Modifier = Modifier,
) {
    HomePcSwitcher(pcs, link, address, timeText) { control ->
        PcChip(
            label = control.label,
            state = control.state,
            icon = control.icon,
            status = control.status,
            statusLive = control.statusLive,
            onOpen = control.onOpen,
            focusRequester = control.focusRequester,
            modifier = modifier,
        )
    }
}

/** What a PC switch control shows and does: the chip, and the PC block's name button on Home. */
class PcControl(
    val label: PcLabel,
    val state: PcState,
    val icon: Int,
    val status: String,
    val statusLive: Boolean,
    val onOpen: () -> Unit,
    val focusRequester: FocusRequester,
)

/**
 * The switch sheet and its focus rule (§5: closing it returns focus to the control that opened it), shared by every control
 * that opens it. [content] draws the control from [PcControl].
 */
@Composable
fun HomePcSwitcher(
    pcs: HomePcs,
    link: LinkState,
    address: String,
    timeText: (Long) -> String,
    content: @Composable (PcControl) -> Unit,
) {
    var sheetOpen by rememberSaveable { mutableStateOf(false) }
    // §5: closing the sheet returns focus to the chip (TalkBack lands where it started).
    val chipFocus = remember { FocusRequester() }
    var returnFocus by remember { mutableStateOf(false) }
    LaunchedEffect(returnFocus) {
        if (!returnFocus) return@LaunchedEffect
        withFrameNanos { }
        runCatching { chipFocus.requestFocus() }
        returnFocus = false
    }
    val labels = pcs.labels
    val activeLabel = pcs.active?.let { labels[it.pcId] } ?: PcLabel(address.ifEmpty { "—" }, null)
    val state = PcChipRules.state(link)
    val statusText = statusText(PcChipRules.status(link), address, timeText)
    content(
        PcControl(
            label = activeLabel,
            state = state,
            icon = PcChipRules.icon(link),
            status = statusText,
            statusLive = link is LinkState.Offline,
            onOpen = { sheetOpen = true },
            focusRequester = chipFocus,
        ),
    )
    if (sheetOpen) {
        SwitchSheet(
            entries = pcs.entries,
            labels = labels,
            activeLine = activeRowLine(PcChipRules.status(link), state, address, timeText),
            actions = pcs.actions,
            onDismiss = {
                sheetOpen = false
                returnFocus = true
            },
        )
    }
}

@Composable
private fun statusText(status: PcStatusLine, address: String, timeText: (Long) -> String): String = when (status) {
    // The address is not shown on Home (§5): it stays in the status card, the sheet and Settings.
    is PcStatusLine.Via -> stringResource(if (status.network == Network.Tailscale) R.string.pc_status_via_tailscale else R.string.pc_status_via_wifi)
    is PcStatusLine.OfflineSince -> stringResource(R.string.sessions_offline_since, timeText(status.sinceMillis))
    PcStatusLine.Connecting -> stringResource(R.string.pair_connecting)
    PcStatusLine.Address -> address
}

/** The switch sheet's active row line: `192.168.1.42 · via Wi-Fi · connected`; offline: `Offline since 09:12` (§5). */
@Composable
internal fun activeRowLine(status: PcStatusLine, state: PcState, address: String, timeText: (Long) -> String): String = when (status) {
    is PcStatusLine.OfflineSince -> stringResource(R.string.sessions_offline_since, timeText(status.sinceMillis))
    is PcStatusLine.Via -> stringResource(
        R.string.pc_row_active,
        stringResource(if (status.network == Network.Tailscale) R.string.sessions_via_tailscale else R.string.sessions_via_wifi, address),
        stringResource(state.word),
    )
    PcStatusLine.Connecting, PcStatusLine.Address -> stringResource(R.string.pc_row_active, address, stringResource(state.word))
}

/**
 * What TalkBack reads for a PC: the FULL name (the visible cut at 32 + "…" is for the screen only, §5 "Long names are read in
 * full"), and for namesakes ", fingerprint 4F2A".
 */
@Composable
internal fun PcLabel.spoken(): String =
    if (suffix == null) fullName else stringResource(R.string.pc_fingerprint_spoken, fullName, suffix)

/**
 * The chip and its status line. `FlowRow`: the status text wraps under the chip when the row is full (Large text, §5); the
 * name ellipsizes only when the chip alone exceeds the head's width. The chip is 32 dp visible; its 48 dp touch area comes
 * from Material's `minimumInteractiveComponentSize` (the theme's, §4, Q67), which also makes the layout 48 dp tall, so the
 * head is 12 + 36 + 48 + 4 = 100 dp, not the 84 dp §5 counts (reported, MP6 build report).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PcChip(
    label: PcLabel,
    state: PcState,
    icon: Int,
    status: String,
    statusLive: Boolean,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
) {
    val colors = MaterialTheme.colorScheme
    val spoken = label.spoken()
    val description = stringResource(R.string.pc_switch_description, spoken, stringResource(state.word))
    val clickLabel = stringResource(R.string.pc_switch_title)
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onOpen,
            shape = MaterialTheme.shapes.small,
            color = Color.Transparent,
            contentColor = colors.onSurface,
            border = BorderStroke(CHIP_BORDER, colors.outline),
            modifier = (if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier).clearAndSetSemantics {
                role = Role.Button
                contentDescription = description
                onClick(label = clickLabel) { onOpen(); true }
            },
        ) {
            Row(
                modifier = Modifier.heightIn(min = CHIP_HEIGHT).padding(start = CHIP_START, end = CHIP_END),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CHIP_GAP),
            ) {
                Icon(painter = painterResource(icon), contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(CHIP_ICON))
                Text(
                    text = label.name,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                label.suffix?.let {
                    Text(text = "· $it", style = AristotleTextStyles.tabular(MaterialTheme.typography.labelLarge), color = colors.onSurfaceVariant, maxLines = 1)
                }
                Icon(painter = painterResource(R.drawable.ic_arrow_drop_down), contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(CHIP_ICON))
            }
        }
        Text(
            text = status,
            style = AristotleTextStyles.tabular(MaterialTheme.typography.bodySmall),
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.then(if (statusLive) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier),
        )
    }
}

internal val CHIP_HEIGHT = 32.dp
private val CHIP_BORDER = 1.dp
private val CHIP_START = 10.dp
private val CHIP_END = 6.dp
private val CHIP_GAP = 6.dp
internal val CHIP_ICON = 18.dp
