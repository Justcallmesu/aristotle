package io.github.justcallmesu.aristotle.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.chat.ApprovalChoice
import io.github.justcallmesu.aristotle.data.chat.Prompt
import io.github.justcallmesu.aristotle.ui.components.Block
import io.github.justcallmesu.aristotle.ui.theme.AristotleTextStyles
import io.github.justcallmesu.aristotle.ui.theme.ButtonShape
import io.github.justcallmesu.aristotle.ui.theme.LargeButtonShape
import io.github.justcallmesu.aristotle.ui.theme.Sizes
import io.github.justcallmesu.aristotle.ui.theme.Spacing

/**
 * design.md §5 approval dock (v3, Q174 (6)): the approval as a [Block] above the status stack and the composer, in Q41's
 * order. Not dismissible (no swipe, no close, Back leaves the chat); it goes when the prompt settles. [prompt] is
 * [ChatDock.docked]: the waiting approval, or the one answered elsewhere, which shows "Answered elsewhere" and closes
 * by itself. Arming, sending and the withdrawn state are the sheet's own ([PromptSheetState], [promptArmed],
 * [promptBusy], [Withdrawn]). The block scrolls when the room left is short (large text, keyboard up).
 */
@Composable
internal fun ApprovalDock(prompt: Prompt, sheet: PromptSheetState, actions: PromptActions, answerable: Boolean, modifier: Modifier = Modifier) {
    Block(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(Spacing.blockPadding),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            if (prompt == sheet.withdrawn) {
                Withdrawn(prompt, actions, docked = true)
            } else if (prompt is Prompt.Approval) {
                val busy = promptBusy(sheet, prompt.key) || !promptArmed(sheet, prompt.key, answerable)
                ApprovalContent(prompt, confirming = sheet.confirmAlways == prompt.key, busy = busy, actions = actions)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ApprovalContent(prompt: Prompt.Approval, confirming: Boolean, busy: Boolean, actions: PromptActions) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        NeedsApproval()
        Countdown(prompt.deadlineMillis, compact = true)
    }
    val action = prompt.command.startsWith("<") && prompt.command.endsWith(">")
    Headline(stringResource(if (action) R.string.prompt_approval_action_title else R.string.prompt_approval_title), docked = true)
    if (prompt.command.isNotBlank()) CommandBlock(prompt.command, docked = true)
    if (prompt.description.isNotBlank()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(text = stringResource(R.string.prompt_reason), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = prompt.description, style = MaterialTheme.typography.bodyMedium)
        }
    }
    val offers = prompt.choices.toSet()
    // In the "Always allow" confirmation only Confirm / Back are left: Deny and Allow once would arm and then be dropped (D38).
    if (!confirming) DenyAllowRow(prompt.key, offers, busy, actions)
    if (confirming) {
        AlwaysConfirm(prompt.key, busy, actions)
    } else if (ApprovalChoice.Session in offers || ApprovalChoice.Always in offers) {
        LaterChoices(prompt.key, offers, busy, actions)
    }
}

/** "Needs your approval" in red with the hand; a polite live region, since the dock is not a window TalkBack announces. */
@Composable
private fun NeedsApproval() {
    Row(
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Icon(painter = painterResource(R.drawable.ic_pan_tool), contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(Sizes.chipIcon))
        Text(text = stringResource(R.string.chat_needs_approval), style = AristotleTextStyles.liveStatus, color = MaterialTheme.colorScheme.error)
    }
}

/** Deny and Allow once side by side, equal width, 48 dp, in the thumb zone (Q41); Allow once is the screen's one primary. */
@Composable
private fun DenyAllowRow(key: String, offers: Set<ApprovalChoice>, busy: Boolean, actions: PromptActions) {
    Row(modifier = Modifier.fillMaxWidth().padding(top = Spacing.xs), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        if (ApprovalChoice.Deny in offers) {
            OutlinedButton(
                onClick = { actions.choose(key, ApprovalChoice.Deny) },
                enabled = !busy,
                shape = LargeButtonShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = Sizes.largeButton),
            ) { Text(stringResource(R.string.prompt_deny)) }
        }
        if (ApprovalChoice.Once in offers) {
            Button(
                onClick = { actions.choose(key, ApprovalChoice.Once) },
                enabled = !busy,
                shape = LargeButtonShape,
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = Sizes.largeButton),
            ) { Text(stringResource(R.string.prompt_allow_once)) }
        }
    }
}

/** The smaller text buttons under Deny / Allow once, and one line on what Always means. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LaterChoices(key: String, offers: Set<ApprovalChoice>, busy: Boolean, actions: PromptActions) {
    FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        if (ApprovalChoice.Session in offers) {
            TextButton(onClick = { actions.choose(key, ApprovalChoice.Session) }, enabled = !busy, shape = ButtonShape) {
                Text(stringResource(R.string.prompt_allow_session))
            }
        }
        if (ApprovalChoice.Always in offers) {
            TextButton(onClick = { actions.choose(key, ApprovalChoice.Always) }, enabled = !busy, shape = ButtonShape) {
                Text(stringResource(R.string.prompt_allow_always))
            }
        }
    }
    if (ApprovalChoice.Always in offers) {
        Text(text = stringResource(R.string.prompt_always_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
