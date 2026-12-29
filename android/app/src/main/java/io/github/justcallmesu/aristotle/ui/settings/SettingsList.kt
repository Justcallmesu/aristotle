package io.github.justcallmesu.aristotle.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.github.justcallmesu.aristotle.R

/** One category of the Settings list: icon, title, one-line summary, chevron (Q72). */
@Composable
internal fun CategoryRow(page: SettingsPage, summary: String, onOpen: () -> Unit) {
    SettingRowLayout(
        modifier = Modifier.clickable(onClick = onOpen),
        leading = { Icon(painterResource(page.icon), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
        trailing = { Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
    ) {
        Text(stringResource(page.title), style = MaterialTheme.typography.bodyLarge)
        Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
