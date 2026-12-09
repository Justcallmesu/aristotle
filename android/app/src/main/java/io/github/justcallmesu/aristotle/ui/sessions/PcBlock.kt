package io.github.justcallmesu.aristotle.ui.sessions

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.PcStatus
import io.github.justcallmesu.aristotle.data.chat.PlanUsage
import io.github.justcallmesu.aristotle.ui.components.Block
import io.github.justcallmesu.aristotle.ui.components.LargePrimaryButton
import io.github.justcallmesu.aristotle.ui.components.SquareIconButton
import io.github.justcallmesu.aristotle.ui.pcs.PcControl
import io.github.justcallmesu.aristotle.ui.pcs.PcNameButton
import io.github.justcallmesu.aristotle.ui.theme.Spacing

/** The PC block's two optional readings: [status] (battery, CPU, RAM, details) and the Claude [limits]; each is simply absent without data. */
class PcBlockReadings(
    val status: PcStatus?,
    /** The PC line for the detail lines (`100.74.61.96 · via Tailscale`); empty while the link is not online. */
    val address: String,
    /** Set when the values are old (the link is down): they are muted and the block says "As of HH:MM". */
    val asOf: String?,
    val limits: PlanUsage?,
)

/** New chat's state (P7): always drawn, [enabled] only on a live link; [busy] while `session.create` runs. */
class NewChat(val enabled: Boolean, val busy: Boolean, val onClick: () -> Unit)

/**
 * The PC block (design.md §5 Home, first block, Chats mode): the PC name button and its status line, the meters, the Claude
 * limits text row and New chat. The ghost chevron opens the detail lines inside the block.
 */
@Composable
fun PcBlock(
    control: PcControl,
    readings: PcBlockReadings,
    expanded: Boolean,
    onToggle: () -> Unit,
    limitsExpanded: Boolean,
    onLimitsToggle: () -> Unit,
    newChat: NewChat,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val status = readings.status
    Block(modifier.fillMaxWidth()) {
        Column(Modifier.padding(Spacing.blockPadding).animateContentSize()) {
            Row(verticalAlignment = Alignment.Top) {
                PcNameButton(control, Modifier.weight(1f))
                if (status != null) {
                    val turn by animateFloatAsState(if (expanded) 180f else 0f, label = "pc-chevron")
                    SquareIconButton(
                        icon = painterResource(R.drawable.ic_expand_more),
                        label = stringResource(if (expanded) R.string.pc_collapse else R.string.pc_expand),
                        onClick = onToggle,
                        filled = false,
                        modifier = Modifier.rotate(turn),
                    )
                }
            }
            if (status != null) {
                Spacer(Modifier.height(Spacing.l))
                PcMeters(status, locale, readings.asOf)
                AnimatedVisibility(visible = expanded) {
                    PcDetailLines(status, readings.address, locale, stale = readings.asOf != null, modifier = Modifier.padding(top = Spacing.m))
                }
            }
            readings.limits?.let {
                Spacer(Modifier.height(Spacing.s))
                PlanLimitsRow(plan = it, expanded = limitsExpanded, onToggle = onLimitsToggle)
            }
            Spacer(Modifier.height(Spacing.l))
            LargePrimaryButton(
                text = stringResource(if (newChat.busy) R.string.sessions_new_busy else R.string.sessions_new_chat),
                icon = painterResource(R.drawable.ic_edit),
                onClick = newChat.onClick,
                enabled = newChat.enabled,
            )
        }
    }
}
