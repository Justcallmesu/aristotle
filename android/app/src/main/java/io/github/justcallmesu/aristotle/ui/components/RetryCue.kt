package io.github.justcallmesu.aristotle.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.ui.theme.Sizes
import io.github.justcallmesu.aristotle.ui.theme.Spacing

/** What an error page says about trying again by itself. */
sealed interface RetryCue {
    /** The page waits for the user: no line. */
    data object None : RetryCue

    /** The next attempt is [secondsLeft] s away, of an [intervalSeconds] s wait: a line and a determinate bar. */
    data class Countdown(val secondsLeft: Int, val intervalSeconds: Int) : RetryCue

    /** An attempt comes every [seconds] s, but the time of the next one is not known: a static line, no bar. */
    data class Every(val seconds: Int) : RetryCue
}

/** The string and its number for a cue's line. */
data class CueLine(@StringRes val text: Int, val number: Int)

/** Pure rules of the retry cue. */
object RetryCues {
    fun line(cue: RetryCue): CueLine? = when (cue) {
        RetryCue.None -> null
        is RetryCue.Countdown -> CueLine(R.string.conn_retry_in, cue.secondsLeft)
        is RetryCue.Every -> CueLine(R.string.conn_retry_every, cue.seconds)
    }

    /** Elapsed share of the wait, 0..1; a bad interval or an out-of-range count never leaves that range. */
    fun progress(secondsLeft: Int, intervalSeconds: Int): Float =
        if (intervalSeconds <= 0) 0f else ((intervalSeconds - secondsLeft).toFloat() / intervalSeconds).coerceIn(0f, 1f)

    /** The bar belongs to a countdown only, and only when the system still animates. */
    fun showsBar(cue: RetryCue, reducedMotion: Boolean): Boolean = cue is RetryCue.Countdown && !reducedMotion
}

/**
 * The retry line: tabular text and, for a countdown, a 4 dp determinate `tertiary` bar (live work, design.md §1).
 * Moves once per second because its input does; nothing loops. The text is not a live region (it would be spoken every
 * second); a countdown carries a static description instead.
 */
@Composable
fun RetryCueLine(cue: RetryCue, modifier: Modifier = Modifier) {
    val line = RetryCues.line(cue) ?: return
    val text = stringResource(line.text, line.number)
    val description = if (cue is RetryCue.Countdown) stringResource(R.string.conn_retry_soon) else text
    Column(modifier = modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description }, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Icon(painter = painterResource(R.drawable.ic_schedule), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(Sizes.chipIcon))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Start,
            )
        }
        if (RetryCues.showsBar(cue, reducedMotion())) {
            val countdown = cue as RetryCue.Countdown
            LinearProgressIndicator(
                progress = { RetryCues.progress(countdown.secondsLeft, countdown.intervalSeconds) },
                color = MaterialTheme.colorScheme.tertiary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                drawStopIndicator = {},
                modifier = Modifier.fillMaxWidth().height(Sizes.progressLine),
            )
        }
    }
}
