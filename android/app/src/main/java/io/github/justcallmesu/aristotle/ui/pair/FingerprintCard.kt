package io.github.justcallmesu.aristotle.ui.pair

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.Fingerprint
import io.github.justcallmesu.aristotle.ui.components.Block
import io.github.justcallmesu.aristotle.ui.theme.AristotleSurfaces
import io.github.justcallmesu.aristotle.ui.theme.AristotleTextStyles
import io.github.justcallmesu.aristotle.ui.theme.ButtonShape
import io.github.justcallmesu.aristotle.ui.theme.Spacing

private const val GROUPS_PER_ROW = 4

/** design.md §5: a block holding the 16 groups in a 4 × 4 mono grid, then the match button over the no-match one. */
@Composable
fun FingerprintCard(
    address: String,
    fingerprint: ByteArray,
    busy: Boolean,
    onMatch: () -> Unit,
    onMismatch: () -> Unit,
) {
    Block(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = Spacing.blockPadding, vertical = Spacing.l)) {
            Text(text = stringResource(R.string.fp_title), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = stringResource(R.string.fp_body, address),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Spacing.m))
            FingerprintGrid(fingerprint)
            Spacer(Modifier.height(Spacing.l))
            Button(onClick = onMatch, enabled = !busy, shape = ButtonShape, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(if (busy) R.string.pair_pairing else R.string.fp_match))
            }
            Spacer(Modifier.height(Spacing.s))
            TextButton(onClick = onMismatch, enabled = !busy, shape = ButtonShape, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.fp_no_match))
            }
        }
    }
}

/** The 16 groups in a 4 × 4 mono grid, read out group by group; the pair screen and Settings (TS1) show it alike. */
@Composable
internal fun FingerprintGrid(fingerprint: ByteArray) {
    val groups = Fingerprint.groups(fingerprint)
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = groups.joinToString(", ") },
    ) {
        groups.chunked(GROUPS_PER_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
                row.forEach { group ->
                    Text(
                        text = group,
                        style = AristotleTextStyles.tabular(AristotleTextStyles.fingerprint),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

/** After "They match": a compact inset in the form block, so a refused code does not ask for the comparison again. */
@Composable
fun FingerprintConfirmed(fingerprint: ByteArray) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = AristotleSurfaces.onBlock,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_verified_user),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column {
                Text(text = stringResource(R.string.fp_matched), style = MaterialTheme.typography.titleSmall)
                Text(
                    text = Fingerprint.abbreviated(fingerprint),
                    style = AristotleTextStyles.fingerprintShort,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * After a scanned QR code: the fingerprint came from the laptop's screen, so nothing is compared. Shown in
 * full but small, for reference.
 */
@Composable
fun FingerprintFromQr(fingerprint: ByteArray) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = AristotleSurfaces.onBlock,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_qr_code_scanner),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column {
                Text(text = stringResource(R.string.fp_from_qr), style = MaterialTheme.typography.titleSmall)
                Text(
                    text = Fingerprint.format(fingerprint),
                    style = AristotleTextStyles.fingerprintShort,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
