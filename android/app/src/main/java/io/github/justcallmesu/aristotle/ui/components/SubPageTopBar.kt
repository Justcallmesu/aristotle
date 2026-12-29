package io.github.justcallmesu.aristotle.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.ui.theme.AristotleTextStyles
import io.github.justcallmesu.aristotle.ui.theme.Sizes
import io.github.justcallmesu.aristotle.ui.theme.Spacing

/** Longer titles drop to the block-title size (the board's `.w-top`); at large font scale either size wraps rather than cuts. */
private const val SUB_PAGE_LONG_TITLE = 14

/** A title can be user text (a cron job's name): it wraps, then is cut at this many lines. */
private const val SUB_PAGE_TITLE_LINES = 3

/**
 * Top bar of a page below the session list: the square back button and the page title in Literata. A blank [title] draws
 * the button alone, for a page that shows its own hero title.
 */
@Composable
fun SubPageTopBar(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = Sizes.topBarHeight).padding(start = Spacing.xs, end = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.blockGap),
    ) {
        SquareIconButton(icon = painterResource(R.drawable.ic_arrow_back), label = stringResource(R.string.nav_back), onClick = onBack)
        if (title.isNotBlank()) {
            Text(
                text = title,
                style = if (title.length > SUB_PAGE_LONG_TITLE) AristotleTextStyles.blockTitle else AristotleTextStyles.pcName,
                maxLines = SUB_PAGE_TITLE_LINES,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
        }
    }
}
