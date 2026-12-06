package io.github.justcallmesu.aristotle.ui.pcs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.unit.dp
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.PcRemoved
import io.github.justcallmesu.aristotle.data.RemovalReason
import io.github.justcallmesu.aristotle.ui.theme.ButtonShape
import io.github.justcallmesu.aristotle.ui.theme.Spacing

/**
 * Q157: "<PC> removed this phone", under Home's head and above the status card (design.md §5 Banners). Error-coloured
 * `ic_error` (non-text), title `titleSmall`, body `onSurfaceVariant` naming the PC the app is on now ([nowOn]), "Pair again"
 * and a 48 dp close button. Polite live region, so TalkBack reads it once. One at a time: a second removal replaces the first
 * ([PcRemovedRules.shown]). The screen shows a name cut at 32 characters (§5); TalkBack reads it in full ([nowOnFull] for the
 * body's PC).
 */
@Composable
fun PcRemovedBanner(removed: PcRemoved, nowOn: String?, onPairAgain: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier, nowOnFull: String? = nowOn) {
    val colors = MaterialTheme.colorScheme
    val dismiss = stringResource(R.string.pc_banner_dismiss)
    val pairAgain = stringResource(R.string.pc_pair_again_for, PcNameRules.clean(removed.name))
    val name = PcNameRules.display(removed.name)
    val titleSpoken = stringResource(PcRemovedRules.title(removed.reason), PcNameRules.clean(removed.name))
    val bodySpoken = nowOnFull?.let { stringResource(R.string.pc_banner_body, it) }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = colors.surfaceContainerHighest,
        modifier = modifier.fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.xs),
    ) {
        Row(
            modifier = Modifier.heightIn(min = BANNER_MIN_HEIGHT).padding(start = Spacing.m, top = Spacing.xs, bottom = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Icon(painter = painterResource(R.drawable.ic_error), contentDescription = null, tint = colors.error, modifier = Modifier.size(BANNER_ICON))
            Column(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
                    Text(
                        text = stringResource(PcRemovedRules.title(removed.reason), name),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface,
                        modifier = Modifier.semantics { contentDescription = titleSpoken },
                    )
                    nowOn?.let {
                        Text(
                            text = stringResource(R.string.pc_banner_body, it),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.semantics { bodySpoken?.let { spoken -> contentDescription = spoken } },
                        )
                    }
                }
                // §5: "Pair again" stays the visible label; TalkBack's action label names the PC (NIT 9). The button's own click stays.
                TextButton(
                    onClick = onPairAgain,
                    shape = ButtonShape,
                    modifier = Modifier.semantics { onClick(label = pairAgain, action = null) },
                ) { Text(stringResource(R.string.conn_pair_again)) }
            }
            IconButton(onClick = onDismiss) {
                Icon(painter = painterResource(R.drawable.ic_close), contentDescription = dismiss, tint = colors.onSurfaceVariant)
            }
        }
    }
}

object PcRemovedRules {
    /**
     * The banner names a PC that took this phone off ([RemovalReason.Revoked]) or whose pairing could not be read
     * ([RemovalReason.Unreadable]). The user's own Unpair and the Keystore page's "Pair again" removals are not news: no banner.
     */
    fun shown(removed: PcRemoved?): PcRemoved? = removed?.takeIf { it.reason == RemovalReason.Revoked || it.reason == RemovalReason.Unreadable }

    /** P18: the title per reason; "removed this phone" is false for a pairing that could not be read. */
    fun title(reason: RemovalReason): Int =
        if (reason == RemovalReason.Unreadable) R.string.pc_banner_title_unreadable else R.string.pc_banner_title
}

private val BANNER_MIN_HEIGHT = 48.dp
private val BANNER_ICON = 20.dp
