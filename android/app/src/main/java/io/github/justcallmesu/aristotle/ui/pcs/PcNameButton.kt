package io.github.justcallmesu.aristotle.ui.pcs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.ui.theme.AristotleTextStyles
import io.github.justcallmesu.aristotle.ui.theme.Sizes
import io.github.justcallmesu.aristotle.ui.theme.Spacing

/**
 * The PC block's headline (design.md §5 Home, "PC name button"): the PC's name in `pcName` with a caret, opening the Switch PC
 * sheet, and the status line under it. It carries the PC chip's accessibility contract unchanged: one node, `Role.Button`, named
 * by `pc_switch_description`, with the `pc_switch_title` click label. Offline the status line leads with the cloud-off icon and
 * says "Offline since"; it is never red (P4).
 */
@Composable
fun PcNameButton(control: PcControl, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(R.string.pc_switch_description, control.label.spoken(), stringResource(control.state.word))
    val clickLabel = stringResource(R.string.pc_switch_title)
    Column(modifier) {
        Surface(
            onClick = control.onOpen,
            shape = MaterialTheme.shapes.small,
            color = Color.Transparent,
            contentColor = colors.onSurface,
            modifier = Modifier.focusRequester(control.focusRequester).clearAndSetSemantics {
                role = Role.Button
                contentDescription = description
                onClick(label = clickLabel) { control.onOpen(); true }
            },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = control.label.name,
                    style = AristotleTextStyles.pcName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                control.label.suffix?.let {
                    Text(text = " · $it", style = AristotleTextStyles.tabular(MaterialTheme.typography.titleMedium), color = colors.onSurfaceVariant, maxLines = 1)
                }
                Icon(painter = painterResource(R.drawable.ic_arrow_drop_down), contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(Sizes.fieldIcon))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            if (control.statusLive) {
                Icon(painter = painterResource(control.icon), contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(CHIP_ICON))
            }
            Text(
                text = control.status,
                style = AristotleTextStyles.tabular(MaterialTheme.typography.bodySmall),
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.then(if (control.statusLive) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier),
            )
        }
    }
}
