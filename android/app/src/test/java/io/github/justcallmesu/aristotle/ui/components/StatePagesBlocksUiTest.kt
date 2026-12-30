package io.github.justcallmesu.aristotle.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.testutil.registeredFirst
import io.github.justcallmesu.aristotle.ui.CredentialsUnavailablePage
import io.github.justcallmesu.aristotle.ui.theme.AristotleTextStyles
import io.github.justcallmesu.aristotle.ui.theme.AristotleTheme
import io.github.justcallmesu.aristotle.ui.theme.Spacing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** W2f1: the state pages wear the wave-2 look: a Literata 28 title, a muted `bodyLarge` reason, one full-width filled action. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StatePagesBlocksUiTest {
    val rule = createComposeRule()

    @get:Rule
    val ordered = registeredFirst(rule)

    private var density = 1f
    private var muted = Color.Unspecified
    private var pcName = TextStyle.Default
    private var bodyLarge = TextStyle.Default

    private val spec = LinkPathSpec(
        List(3) { PathTile(R.string.link_phone, R.string.link_ok_connected, TileState.Fine) },
        listOf(false, true),
    )

    private fun content(body: @Composable () -> Unit) {
        rule.setContent {
            AristotleTheme(darkTheme = false) {
                density = LocalDensity.current.density
                muted = MaterialTheme.colorScheme.onSurfaceVariant
                pcName = AristotleTextStyles.pcName
                bodyLarge = MaterialTheme.typography.bodyLarge
                body()
            }
        }
        rule.waitForIdle()
    }

    private fun layout(text: String): TextLayoutResult {
        val node = rule.onNodeWithText(text).fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        return results.first()
    }

    private fun errorPage(cue: RetryCue = RetryCue.None, onAction: () -> Unit = {}) = content {
        ErrorPage(
            path = spec,
            title = "Title here",
            body = "The reason it failed.",
            details = "details",
            action = ErrorAction.RetryNow,
            onAction = onAction,
            modifier = Modifier.fillMaxSize(),
            cue = cue,
        )
    }

    private fun assertLiterata28(layout: TextLayoutResult) {
        val style = layout.layoutInput.style
        assertEquals("font size 28 sp at scale 1", 28.sp, style.fontSize)
        assertEquals("Literata", pcName.fontFamily, style.fontFamily)
        assertEquals("line height", 36.sp, style.lineHeight)
    }

    private fun assertMutedBodyLarge(layout: TextLayoutResult) {
        val style = layout.layoutInput.style
        assertEquals("muted body", muted, style.color)
        assertEquals("bodyLarge size", bodyLarge.fontSize, style.fontSize)
    }

    @Test
    fun `an error page title is Literata 28 and its reason is muted bodyLarge`() {
        errorPage()
        assertLiterata28(layout("Title here"))
        assertMutedBodyLarge(layout("The reason it failed."))
    }

    @Test
    fun `the error page title stays a heading and the only live region`() {
        errorPage(cue = RetryCue.Every(10))
        rule.onNodeWithText("Title here").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        rule.onNodeWithText("Title here").assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)).assertCountEquals(1)
    }

    @Test
    fun `the error page action is full width and calls back`() {
        var clicks = 0
        errorPage(onAction = { clicks++ })
        val label = rule.onNodeWithText(context().getString(R.string.conn_retry_now))
        val bounds = label.fetchSemanticsNode().boundsInRoot
        val root = rule.onRoot().fetchSemanticsNode().boundsInRoot
        assertEquals("action spans the page between the 16 dp margins", root.width - 2 * 16 * density, bounds.width, 1f)
        label.performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `the pairing page title is Literata 28, a heading, its reason muted bodyLarge`() {
        content { CredentialsUnavailablePage(onRetry = {}, onPairAgain = {}) }
        val title = context().getString(R.string.creds_unavailable_title)
        assertLiterata28(layout(title))
        rule.onNodeWithText(title).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        assertMutedBodyLarge(layout(context().getString(R.string.creds_unavailable_body)))
    }

    @Test
    fun `the pairing page Retry and Pair again call back, are full width and Retry is above`() {
        var retries = 0
        var pairs = 0
        content { CredentialsUnavailablePage(onRetry = { retries++ }, onPairAgain = { pairs++ }) }
        val retry = rule.onNodeWithText(context().getString(R.string.conn_retry_now))
        val pair = rule.onNodeWithText(context().getString(R.string.conn_pair_again))
        val root = rule.onRoot().fetchSemanticsNode().boundsInRoot
        val width = root.width - 2 * Spacing.xxl.value * density
        val r = unclipped(retry.fetchSemanticsNode())
        val p = unclipped(pair.fetchSemanticsNode())
        assertEquals("Retry spans the page", width, r.width, 1f)
        assertEquals("Pair again spans the page", width, p.width, 1f)
        assertTrue("Retry is above Pair again: $r vs $p", r.bottom <= p.top)
        retry.performClick()
        pair.performClick()
        assertEquals(1, retries)
        assertEquals(1, pairs)
    }

    /** Not boundsInRoot: that is clipped to the scroll viewport, so a node pushed out of it would measure 0 high. */
    private fun unclipped(node: androidx.compose.ui.semantics.SemanticsNode): androidx.compose.ui.geometry.Rect {
        val origin = node.layoutInfo.coordinates.positionInRoot()
        return androidx.compose.ui.geometry.Rect(origin.x, origin.y, origin.x + node.size.width, origin.y + node.size.height)
    }

    private fun context() = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
}
