package io.github.justcallmesu.aristotle.ui.sessions

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.LinkTimings
import io.github.justcallmesu.aristotle.data.OfflineCause
import io.github.justcallmesu.aristotle.ui.components.ErrorAction
import io.github.justcallmesu.aristotle.ui.components.ErrorPage
import io.github.justcallmesu.aristotle.ui.components.LinkPathSpec
import io.github.justcallmesu.aristotle.ui.components.LinkTiles
import io.github.justcallmesu.aristotle.ui.components.PathTile
import io.github.justcallmesu.aristotle.ui.components.RetryCue
import io.github.justcallmesu.aristotle.ui.components.TileState
import io.github.justcallmesu.aristotle.ui.theme.ButtonShape
import io.github.justcallmesu.aristotle.ui.theme.Spacing

/** The states that replace the session list (design.md §5 error pages). */
enum class PageKind { HermesDown, HermesUpdated, CertificateChanged, ListFailed }

/** What one session-list error page shows: words, the one action, the link strip and the retry line. Pure. */
internal class PageSpec(
    @StringRes val title: Int,
    @StringRes val body: Int,
    val action: ErrorAction,
    val path: LinkPathSpec,
    val cue: RetryCue = RetryCue.None,
)

/**
 * 4503 is retried by the link every [LinkTimings.hermesDownRetryMillis]; the link exposes no time of the next attempt
 * for that state, so the page says how often, never a countdown.
 */
internal val HERMES_DOWN_RETRY_SECONDS: Int = (LinkTimings().hermesDownRetryMillis / 1000).toInt()

private fun path(first: PathTile, second: PathTile, third: PathTile, cutFirst: Boolean, cutSecond: Boolean) =
    LinkPathSpec(listOf(first, second, third), listOf(cutFirst, cutSecond))

internal fun specOf(kind: PageKind): PageSpec = when (kind) {
    PageKind.HermesDown -> PageSpec(
        R.string.conn_4503_title,
        R.string.conn_4503_body,
        ErrorAction.RetryNow,
        path(LinkTiles.phoneConnected, LinkTiles.serverAnswered, LinkTiles.hermes(R.string.link_not_running, TileState.Failing), false, true),
        RetryCue.Every(HERMES_DOWN_RETRY_SECONDS),
    )
    PageKind.HermesUpdated -> PageSpec(
        R.string.conn_4505_title,
        R.string.conn_4505_body,
        ErrorAction.CheckAgain,
        path(LinkTiles.phoneConnected, LinkTiles.server(R.string.link_stopped, TileState.Failing), LinkTiles.hermes(R.string.link_updated, TileState.Fine), false, true),
    )
    PageKind.CertificateChanged -> PageSpec(
        R.string.conn_cert_title,
        R.string.conn_cert_body,
        ErrorAction.PairAgain,
        path(LinkTiles.phoneRefused, LinkTiles.server(R.string.link_cert_changed, TileState.Failing), LinkTiles.hermes(R.string.link_not_reached, TileState.NotReached), true, true),
    )
    PageKind.ListFailed -> PageSpec(
        R.string.conn_list_title,
        R.string.conn_list_body,
        ErrorAction.Retry,
        path(LinkTiles.phoneConnected, LinkTiles.serverAnswered, LinkTiles.hermes(R.string.link_list_failed, TileState.Failing), false, false),
    )
}

/** design.md §5 error page for the session list: the shared [ErrorPage] with this kind's strip, words and action. */
@Composable
fun ConnectionPage(kind: PageKind, details: String, address: String, onRetry: () -> Unit, onPairAgain: () -> Unit) {
    val spec = remember(kind) { specOf(kind) }
    ErrorPage(
        path = spec.path,
        title = stringResource(spec.title),
        body = stringResource(spec.body, address),
        details = details,
        action = spec.action,
        onAction = if (spec.action == ErrorAction.PairAgain) onPairAgain else onRetry,
        cue = spec.cue,
    )
}

/**
 * The link states that wait for the user (a changed certificate: Pair again; Hermes updated: Check again), for a view
 * that keeps its own content instead of a full [ConnectionPage]: Home's Stocks view, whose stocks still load while Hermes
 * is updated. Hermes merely down needs nobody (it is retried by itself) and has no notice there. A refused token never
 * reaches Home: the pairing is wiped and the pair screen opens with its own notice.
 */
fun noticeFor(link: LinkState): PageKind? = when (link) {
    is LinkState.HermesUpdated -> PageKind.HermesUpdated
    is LinkState.Offline -> if (link.cause == OfflineCause.CertificateChanged) PageKind.CertificateChanged else null
    else -> null
}

/**
 * The compact form of a connection page, as one Home notice (the offline / compatibility notice surface): the page's
 * title and its one action, so the fix stays one tap away.
 */
@Composable
fun ConnectionNotice(kind: PageKind, onRetry: () -> Unit, onPairAgain: () -> Unit) {
    val spec = specOf(kind)
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.xs),
    ) {
        Row(
            modifier = Modifier.heightIn(min = NOTICE_MIN_HEIGHT).padding(start = Spacing.m, end = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(spec.title),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).padding(vertical = Spacing.s).semantics { liveRegion = LiveRegionMode.Polite },
            )
            TextButton(onClick = if (spec.action == ErrorAction.PairAgain) onPairAgain else onRetry, shape = ButtonShape) {
                Text(stringResource(spec.action.label))
            }
        }
    }
}
