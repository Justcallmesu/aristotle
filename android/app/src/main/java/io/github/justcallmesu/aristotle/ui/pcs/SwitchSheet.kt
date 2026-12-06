package io.github.justcallmesu.aristotle.ui.pcs

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.AddPcResult
import io.github.justcallmesu.aristotle.data.MAX_PCS
import io.github.justcallmesu.aristotle.ui.theme.Sizes
import io.github.justcallmesu.aristotle.ui.theme.Spacing
import kotlinx.coroutines.launch

/**
 * The switch sheet (design.md §5 Switch sheet, Q149), opened by the PC chip: a radio row per PC, one tap switches and
 * closes, then "Add a PC". [activeLine]: the active row's live line (`192.168.1.42 · via Wi-Fi · connected`); the other
 * rows say when they were last used, never a live state (an inactive PC has none).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwitchSheet(
    entries: List<PcEntry>,
    labels: Map<String, PcLabel>,
    activeLine: String,
    actions: HomePcActions,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val picker = remember(actions) { PcPicker(actions::switchTo) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<Int?>(null) }
    val activeId = entries.firstOrNull { it.active }?.pcId
    val atCap = SwitchSheetRules.addDisabled(entries.size)
    // §5: the sheet opens with the active row focused, so TalkBack starts on "where you are".
    val activeFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (activeId == null) return@LaunchedEffect
        withFrameNanos { }
        runCatching { activeFocus.requestFocus() }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Spacing.xxl)) {
            Text(
                text = stringResource(R.string.pc_switch_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(horizontal = Spacing.xxl).padding(bottom = Spacing.s).semantics { heading() },
            )
            message?.let {
                Text(
                    text = if (it == R.string.pc_limit_reached) stringResource(it, MAX_PCS) else stringResource(it),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = Spacing.xxl).padding(bottom = Spacing.s).semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            Column(
                modifier = Modifier
                    .padding(horizontal = Spacing.m)
                    .selectableGroup()
                    .semantics { collectionInfo = CollectionInfo(rowCount = entries.size, columnCount = 1) },
                verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
            ) {
                entries.forEachIndexed { index, entry ->
                    val label = labels[entry.pcId] ?: PcLabel(entry.name, null)
                    SwitchRow(
                        label = label,
                        line = if (entry.active) activeLine else lastUsedLine(entry),
                        selected = entry.active,
                        index = index,
                        enabled = !busy,
                        modifier = if (entry.active) Modifier.focusRequester(activeFocus) else Modifier,
                        onPick = {
                            busy = true
                            scope.launch {
                                val result = picker.pick(entry.pcId, activeId)
                                busy = false
                                when (result) {
                                    PickResult.Close -> onDismiss()
                                    is PickResult.Message -> message = result.text
                                }
                            }
                        },
                    )
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = Spacing.s, horizontal = Spacing.m), color = MaterialTheme.colorScheme.outlineVariant)
            AddRow(
                atCap = atCap,
                onAdd = {
                    when (actions.addPc()) {
                        AddPcResult.Started -> onDismiss()
                        AddPcResult.LimitReached -> message = R.string.pc_limit_reached
                    }
                },
            )
        }
    }
}

/** A radio row (`Role.RadioButton`, min 64 dp, `medium` shape, the active one on `surfaceContainerHighest`). Name 1 line, line 1 line. */
@Composable
private fun SwitchRow(label: PcLabel, line: String, selected: Boolean, index: Int, enabled: Boolean, onPick: () -> Unit, modifier: Modifier = Modifier) {
    val spoken = if (label.suffix == null) label.name else stringResource(R.string.pc_fingerprint_spoken, label.name, label.suffix)
    val description = stringResource(R.string.pc_row_spoken, spoken, line)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ROW_MIN_HEIGHT)
            .clip(MaterialTheme.shapes.medium)
            .then(if (selected) Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest) else Modifier)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onPick)
            .semantics { contentDescription = description; collectionItemInfo = CollectionItemInfo(index, 1, 0, 1) }
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label.text, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = line,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** "Add a PC": 56 dp, add icon `onSurfaceVariant`, `titleMedium`; disabled with "Up to 8 PCs" at [MAX_PCS]. */
@Composable
private fun AddRow(atCap: Boolean, onAdd: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.m)
            .heightIn(min = Sizes.listRowHeight)
            .clip(MaterialTheme.shapes.medium)
            .clickable(enabled = !atCap, role = Role.Button, onClick = onAdd)
            .padding(horizontal = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_add),
            contentDescription = null,
            tint = if (atCap) colors.onSurfaceVariant.copy(alpha = DISABLED_ALPHA) else colors.onSurfaceVariant,
            modifier = Modifier.size(Sizes.fieldIcon),
        )
        Column {
            Text(
                text = stringResource(R.string.pc_switch_add),
                style = MaterialTheme.typography.titleMedium,
                color = if (atCap) colors.onSurface.copy(alpha = DISABLED_ALPHA) else colors.onSurface,
            )
            if (atCap) Text(text = stringResource(R.string.pc_max, MAX_PCS), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
    }
}

/** `address · last used yesterday`; a PC never made active shows `address · not used yet`. */
@Composable
internal fun lastUsedLine(entry: PcEntry, now: Long = System.currentTimeMillis()): String {
    val address = entry.host.orEmpty()
    val used = entry.lastUsedAt ?: return stringResource(R.string.pc_row_never, address)
    val ago = DateUtils.getRelativeTimeSpanString(used, now, DateUtils.MINUTE_IN_MILLIS).toString()
    return stringResource(R.string.pc_row_used, address, ago.replaceFirstChar { it.lowercase() })
}

private val ROW_MIN_HEIGHT = 64.dp
private const val DISABLED_ALPHA = 0.38f
