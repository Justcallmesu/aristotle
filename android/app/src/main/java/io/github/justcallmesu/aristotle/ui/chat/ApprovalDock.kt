package io.github.justcallmesu.aristotle.ui.chat

import android.os.SystemClock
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.round
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.chat.ApprovalChoice
import io.github.justcallmesu.aristotle.data.chat.Prompt
import io.github.justcallmesu.aristotle.ui.components.Block
import io.github.justcallmesu.aristotle.ui.theme.AristotleTextStyles
import io.github.justcallmesu.aristotle.ui.theme.ButtonShape
import io.github.justcallmesu.aristotle.ui.theme.LargeButtonShape
import io.github.justcallmesu.aristotle.ui.theme.Sizes
import io.github.justcallmesu.aristotle.ui.theme.Spacing
import kotlinx.coroutines.delay

/**
 * design.md §5 approval dock (v3, Q174 (6)): the approval as a [Block] above the status stack and the composer, in Q41's
 * order. Not dismissible (no swipe, no close, Back leaves the chat); it goes when the prompt settles. [prompt] is
 * [ChatDock.docked]: the waiting approval, or the one answered elsewhere, which shows "Answered elsewhere"; the chat
 * screen closes that one after a while ([CloseWithdrawnLater]). Arming, sending and the withdrawn state are the sheet's
 * own ([PromptSheetState], [ChatDock.buttons], [Withdrawn]). The block scrolls when the room left is short (large text,
 * keyboard up). Its answer buttons also wait until they have held their place in the window for
 * [PromptSheetLogic.ARM_MS], whatever moved them: the block or a shift inside it ([ApprovalStill], P19, P20).
 */
@Composable
internal fun ApprovalDock(prompt: Prompt.Approval, sheet: PromptSheetState, actions: PromptActions, answerable: Boolean, modifier: Modifier = Modifier) {
    var placed by remember { mutableStateOf<ApprovalStill.Placed?>(null) }
    val movedAt = placed?.at
    // Redraws the buttons as on once they have held still; nothing runs while they stay put.
    var checkedAt by remember { mutableLongStateOf(0L) }
    val clock = LocalApprovalClock.current
    LaunchedEffect(movedAt) {
        movedAt ?: return@LaunchedEffect
        var now = clock()
        while (!ApprovalStill.accepts(movedAt, now)) {
            delay(movedAt + PromptSheetLogic.ARM_MS - now)
            now = clock()
        }
        checkedAt = now
    }
    val still = ApprovalStill.accepts(movedAt, checkedAt)
    // The buttons redraw as off only on the frame after a move, so a tap is checked against the clock as well.
    val guarded = remember(actions, clock) { ApprovalStill.Guard(actions) { ApprovalStill.accepts(placed?.at, clock()) } }
    Block(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(Spacing.blockPadding),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            if (prompt == sheet.withdrawn) {
                Withdrawn(prompt, actions, docked = true)
            } else {
                // P20: the one position reading, on the answer buttons, so a shift inside the block re-arms too.
                // Unclipped: rows taller than the block clip to its visible area, which stays put while they scroll.
                val measured = Modifier.onGloballyPositioned {
                    placed = ApprovalStill.place(placed, IntRect(it.positionInWindow().round(), it.size), clock())
                }
                ApprovalContent(prompt, ChatDock.buttons(prompt, sheet, answerable, still), guarded, measured)
            }
        }
    }
}

/**
 * The one clock every P19 read in [ApprovalDock] goes through (F4): uptime, as before. A test provides its own, so
 * where the buttons were placed, when they redraw as on and whether a tap counts all follow the same time.
 */
internal val LocalApprovalClock = staticCompositionLocalOf<() -> Long> { SystemClock::uptimeMillis }

/**
 * P19/P20: the approval's answer buttons take a tap only once their rows' unclipped rect in the window has not changed
 * for [PromptSheetLogic.ARM_MS], on top of the prompt's own arm. Any cause counts: a fold, the composer's rows, the
 * keyboard, a host switch, a wrap or a scroll inside the block.
 */
internal object ApprovalStill {
    /** The answer rows' unclipped window rect in whole px, and the uptime it was first seen at. */
    data class Placed(val bounds: IntRect, val at: Long)

    /** A layout pass put the answer rows at [bounds]: the same bounds keep [before] and its time, new ones start at [now]. */
    fun place(before: Placed?, bounds: IntRect, now: Long): Placed =
        if (before != null && before.bounds == bounds) before else Placed(bounds, now)

    /** A tap counts: the answer rows were placed and have not moved since [lastMovedAt] for [PromptSheetLogic.ARM_MS]. */
    fun accepts(lastMovedAt: Long?, now: Long): Boolean = lastMovedAt != null && now - lastMovedAt >= PromptSheetLogic.ARM_MS

    /** [actions] with the dock buttons' taps dropped while [still] is false: no send, no state change. */
    class Guard(private val actions: PromptActions, private val still: () -> Boolean) : PromptActions by actions {
        override fun choose(key: String, choice: ApprovalChoice) {
            if (still()) actions.choose(key, choice)
        }

        override fun confirmAlways(key: String) {
            if (still()) actions.confirmAlways(key)
        }

        override fun cancelAlways() {
            if (still()) actions.cancelAlways()
        }
    }
}

/** [measured] goes on the answer rows' column only: P20's still-check reads that column's place in the window. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ApprovalContent(prompt: Prompt.Approval, buttons: ApprovalButtons, actions: PromptActions, measured: Modifier) {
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
    // Same spacing as the block's column, so wrapping the rows changes nothing on screen. No button: no column, no gap.
    if (buttons.main.isNotEmpty() || buttons.confirming || buttons.later.isNotEmpty()) {
        Column(measured, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            if (buttons.main.isNotEmpty()) DenyAllowRow(prompt.key, buttons, actions)
            if (buttons.confirming) AlwaysConfirm(prompt.key, buttons.off, actions)
            if (buttons.later.isNotEmpty()) LaterChoices(prompt.key, buttons, actions)
        }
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

/**
 * Deny and Allow once side by side, equal width, 48 dp, in the thumb zone (Q41); Allow once is the screen's one primary.
 * Draws exactly [ApprovalButtons.main], in its order.
 */
@Composable
private fun DenyAllowRow(key: String, buttons: ApprovalButtons, actions: PromptActions) {
    Row(modifier = Modifier.fillMaxWidth().padding(top = Spacing.xs), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        for (choice in buttons.main) {
            when (choice) {
                ApprovalChoice.Deny -> OutlinedButton(
                    onClick = { actions.choose(key, ApprovalChoice.Deny) },
                    enabled = !buttons.off,
                    shape = LargeButtonShape,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = Sizes.largeButton),
                ) { Text(stringResource(R.string.prompt_deny)) }
                ApprovalChoice.Once -> Button(
                    onClick = { actions.choose(key, ApprovalChoice.Once) },
                    enabled = !buttons.off,
                    shape = LargeButtonShape,
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = Sizes.largeButton),
                ) { Text(stringResource(R.string.prompt_allow_once)) }
                else -> Unit
            }
        }
    }
}

/** The smaller text buttons under Deny / Allow once ([ApprovalButtons.later]), and one line on what Always means. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LaterChoices(key: String, buttons: ApprovalButtons, actions: PromptActions) {
    val offers = buttons.later
    FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        if (ApprovalChoice.Session in offers) {
            TextButton(onClick = { actions.choose(key, ApprovalChoice.Session) }, enabled = !buttons.off, shape = ButtonShape) {
                Text(stringResource(R.string.prompt_allow_session))
            }
        }
        if (ApprovalChoice.Always in offers) {
            TextButton(onClick = { actions.choose(key, ApprovalChoice.Always) }, enabled = !buttons.off, shape = ButtonShape) {
                Text(stringResource(R.string.prompt_allow_always))
            }
        }
    }
    if (ApprovalChoice.Always in offers) {
        Text(text = stringResource(R.string.prompt_always_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
