package io.github.justcallmesu.aristotle.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.AddPcResult
import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.MAX_PCS
import io.github.justcallmesu.aristotle.ui.pcs.PcEntry
import io.github.justcallmesu.aristotle.ui.pcs.PcLabel
import io.github.justcallmesu.aristotle.ui.pcs.PcLabels
import io.github.justcallmesu.aristotle.ui.pcs.RenamePcDialog
import io.github.justcallmesu.aristotle.ui.pcs.SwitchSheetRules
import io.github.justcallmesu.aristotle.ui.pcs.UnpairNext
import io.github.justcallmesu.aristotle.ui.pcs.UnpairPcDialog
import io.github.justcallmesu.aristotle.ui.pcs.UnpairRules
import io.github.justcallmesu.aristotle.ui.pcs.lastUsedLine
import io.github.justcallmesu.aristotle.ui.theme.ButtonShape
import io.github.justcallmesu.aristotle.ui.theme.Sizes
import io.github.justcallmesu.aristotle.ui.theme.Spacing
import kotlinx.coroutines.launch

/** What the Settings PC list asks of the app (MP4 `PcSwitcher`, `PcNames`, MP5 `addPc`). */
interface PcListActions {
    /** The user's rename of [pcId]; null goes back to the PC's own name (`PcNames.rename`, never overwritten by the server). */
    fun rename(pcId: String, name: String?)

    /** Where Aristotle goes when [pcId] is unpaired (`PcSwitcher.nextAfterRemoving`); opens the Keystore, so it suspends. */
    suspend fun nextAfterRemoving(pcId: String): String?

    /** Unpair of that one PC (Q152). */
    fun unpair(pcId: String)

    /** The re-pair form for [pcId]: the active PC's opens at once, another PC's after switching to it (Q160, MP5 report). */
    fun pairAgain(pcId: String)

    /** "Add a PC": the pair form over the stored PCs, or [AddPcResult.LimitReached]. */
    fun addPc(): AddPcResult
}

/** The stored PCs and what Settings can do with them; null in a screen that has none (tests). */
class SettingsPcs(val entries: List<PcEntry>, val actions: PcListActions) {
    val labels: Map<String, PcLabel> = PcLabels.of(entries)
    val active: PcEntry? = entries.firstOrNull { it.active }
}

/**
 * Settings › Connection & PCs, the PCs block (design.md §5): a "PCs" header, a grouped row per PC (name and line, an "Active"
 * tag on the active one, its actions Rename / Pair again / Unpair when expanded), then "Add a PC" and the line saying which PC
 * the sections below belong to. No "Switch" here: Settings is for add, rename, pair again and unpair.
 */
@Composable
internal fun PcListSection(pcs: SettingsPcs, link: LinkState) {
    val scope = rememberCoroutineScope()
    // One row open at a time; the active PC's starts open (§5).
    var openId by rememberSaveable { mutableStateOf(pcs.active?.pcId) }
    var renamingId by rememberSaveable { mutableStateOf<String?>(null) }
    var unpair by remember { mutableStateOf<UnpairPlan?>(null) }
    var addMessage by rememberSaveable { mutableStateOf(false) }
    SubHeader(stringResource(R.string.settings_pcs_header))
    RowGroup(
        pcs.entries.map { entry ->
            {
                val label = pcs.labels[entry.pcId] ?: PcLabel(entry.name, null)
                PcListRow(
                    entry = entry,
                    label = label,
                    line = if (entry.active) linkStatus(link) else lastUsedLine(entry),
                    expanded = openId == entry.pcId,
                    onToggle = { openId = if (openId == entry.pcId) null else entry.pcId },
                    onRename = { renamingId = entry.pcId },
                    onPairAgain = { pcs.actions.pairAgain(entry.pcId) },
                    onUnpair = {
                        // Computed before the dialog shows (Q164): the Keystore says which PC is next.
                        scope.launch {
                            val next = UnpairRules.next(entry, pcs.actions.nextAfterRemoving(entry.pcId), pcs.labels)
                            unpair = UnpairPlan(entry, label.text, next)
                        }
                    },
                )
            }
        },
    )
    val atCap = SwitchSheetRules.addDisabled(pcs.entries.size)
    FilledTonalButton(
        onClick = { addMessage = pcs.actions.addPc() == AddPcResult.LimitReached },
        enabled = !atCap,
        shape = ButtonShape,
    ) { Text(stringResource(R.string.pc_switch_add)) }
    if (atCap || addMessage) {
        Text(
            text = if (atCap) stringResource(R.string.pc_max, MAX_PCS) else stringResource(R.string.pc_limit_reached, MAX_PCS),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    pcs.active?.let { active ->
        Text(
            text = stringResource(R.string.pc_settings_scope, pcs.labels[active.pcId]?.text ?: active.name),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    pcs.entries.firstOrNull { it.pcId == renamingId }?.let { entry ->
        RenamePcDialog(
            entry = entry,
            onSave = { name ->
                pcs.actions.rename(entry.pcId, name)
                renamingId = null
            },
            onDismiss = { renamingId = null },
        )
    }
    unpair?.let { plan ->
        UnpairPcDialog(
            name = plan.label,
            deviceId = plan.entry.deviceId ?: plan.entry.pcId,
            next = plan.next,
            onConfirm = {
                unpair = null
                pcs.actions.unpair(plan.entry.pcId)
            },
            onDismiss = { unpair = null },
        )
    }
}

/** The PC the Unpair confirm is for, with what it says comes next (computed before it shows). */
private class UnpairPlan(val entry: PcEntry, val label: String, val next: UnpairNext)

/**
 * One PC row: name `titleMedium` and line `bodyMedium` `onSurfaceVariant`, the "Active" tag, a chevron. The whole row is the
 * toggle (`stateDescription` Expanded / Collapsed, `onClickLabel` "Show actions for <name>"); its actions sit under it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PcListRow(
    entry: PcEntry,
    label: PcLabel,
    line: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    onRename: () -> Unit,
    onPairAgain: () -> Unit,
    onUnpair: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val showActions = stringResource(R.string.pc_actions_show, label.name)
    val state = stringResource(if (expanded) R.string.pc_state_expanded else R.string.pc_state_collapsed)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.listRowHeight)
                .clickable(onClickLabel = showActions, role = Role.Button, onClick = onToggle)
                .semantics { stateDescription = state }
                .padding(horizontal = Spacing.l, vertical = Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Text(text = label.text, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    if (entry.active) ActiveTag()
                }
                Text(text = line, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
            Icon(
                painter = painterResource(if (expanded) R.drawable.ic_arrow_drop_up else R.drawable.ic_expand_more),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
            )
        }
        if (expanded) {
            FlowRow(modifier = Modifier.padding(horizontal = Spacing.s), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                val rename = stringResource(R.string.pc_rename_for, label.name)
                val pairAgain = stringResource(R.string.pc_pair_again_for, label.name)
                val unpair = stringResource(R.string.pc_unpair_for, label.name)
                TextButton(onClick = onRename, shape = ButtonShape, modifier = Modifier.semantics { contentDescription = rename }) { Text(stringResource(R.string.pc_rename)) }
                TextButton(onClick = onPairAgain, shape = ButtonShape, modifier = Modifier.semantics { contentDescription = pairAgain }) { Text(stringResource(R.string.settings_repair)) }
                TextButton(
                    onClick = onUnpair,
                    shape = ButtonShape,
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                    modifier = Modifier.semantics { contentDescription = unpair },
                ) { Text(stringResource(R.string.settings_unpair_confirm)) }
            }
        }
    }
}

/** "Active": `labelMedium`, `secondaryContainer` / `onSecondaryContainer`, `extraSmall` shape (§5). Text, so colour is not the only signal. */
@Composable
private fun ActiveTag() {
    Surface(shape = MaterialTheme.shapes.extraSmall, color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer) {
        Text(
            text = stringResource(R.string.pc_tag_active),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = Spacing.s, vertical = Spacing.xxs),
        )
    }
}
