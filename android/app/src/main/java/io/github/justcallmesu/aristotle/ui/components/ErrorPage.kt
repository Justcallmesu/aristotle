package io.github.justcallmesu.aristotle.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.ui.theme.AristotleTextStyles
import io.github.justcallmesu.aristotle.ui.theme.ButtonShape
import io.github.justcallmesu.aristotle.ui.theme.Spacing

/** The one action of an error page, with its label and button kind. */
enum class ErrorAction(@StringRes val label: Int, val tonal: Boolean = false) {
    RetryNow(R.string.conn_retry_now),
    Retry(R.string.conn_retry),
    CheckAgain(R.string.conn_check_again, tonal = true),
    PairAgain(R.string.conn_pair_again),
    BackToChats(R.string.chat_back_to_chats),
}

/**
 * The one layout of every error page, session-list and chat alike (design.md §5): the link strip, the `headlineSmall`
 * [title] (heading, the only live region), one `bodyLarge` [body] paragraph, the [cue] where the page retries itself, the mono
 * [details] caption, and the one [action] pinned to the bottom in the thumb zone under a scrolling area.
 */
@Composable
fun ErrorPage(
    path: LinkPathSpec,
    title: String,
    body: String,
    details: String,
    action: ErrorAction,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    cue: RetryCue = RetryCue.None,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = Spacing.xxl, end = Spacing.xxl, top = Spacing.xxl + Spacing.xs, bottom = Spacing.l),
        ) {
            LinkPath(path)
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(top = STRIP_TO_TITLE).semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Spacing.m),
            )
            if (cue != RetryCue.None) RetryCueLine(cue, Modifier.padding(top = Spacing.l))
            Text(
                text = details,
                style = AristotleTextStyles.details,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Spacing.l),
            )
        }
        Box(modifier = Modifier.padding(start = Spacing.l, end = Spacing.l, top = Spacing.s, bottom = Spacing.m)) {
            ErrorActionButton(action, onAction)
        }
    }
}

/** The board's gap from the link strip to the title: 28 dp, on the 4 dp grid (no token of its own). */
private val STRIP_TO_TITLE = Spacing.xxl + Spacing.xs

@Composable
private fun ErrorActionButton(action: ErrorAction, onClick: () -> Unit) {
    val full = Modifier.fillMaxWidth()
    val label = stringResource(action.label)
    if (action.tonal) {
        FilledTonalButton(onClick = onClick, shape = ButtonShape, modifier = full) { Text(label) }
    } else {
        Button(onClick = onClick, shape = ButtonShape, modifier = full) { Text(label) }
    }
}
