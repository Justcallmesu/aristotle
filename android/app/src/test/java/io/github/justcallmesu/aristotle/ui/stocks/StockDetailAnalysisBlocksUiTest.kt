package io.github.justcallmesu.aristotle.ui.stocks

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentDialog
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.test.core.app.ApplicationProvider
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.stocks.AnalysisPhase
import io.github.justcallmesu.aristotle.data.stocks.AnalysisProblem
import io.github.justcallmesu.aristotle.data.stocks.AnalysisResult
import io.github.justcallmesu.aristotle.data.stocks.AnalysisView
import io.github.justcallmesu.aristotle.data.stocks.PastCallsView
import io.github.justcallmesu.aristotle.data.stocks.StocksError
import io.github.justcallmesu.aristotle.data.stocks.TrackCall
import io.github.justcallmesu.aristotle.testutil.registeredFirst
import io.github.justcallmesu.aristotle.ui.theme.AristotleStockColors
import io.github.justcallmesu.aristotle.ui.theme.AristotleSurfaces
import io.github.justcallmesu.aristotle.ui.theme.AristotleTheme
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/** W2d3: the AI analysis and the past calls sit in titled Blocks, one per phase, on the same block look as the rest of the stock page. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h1600dp")
class StockDetailAnalysisBlocksUiTest {
    val rule = createComposeRule()

    @get:Rule
    val ordered = registeredFirst(rule)

    private var density = 1f
    private var block = Color.Unspecified
    private var gain = Color.Unspecified
    private var loss = Color.Unspecified
    private var muted = Color.Unspecified
    private var tonal = Color.Unspecified
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun px(dp: Int): Float = dp * density

    private fun string(id: Int, vararg args: Any) = context.resources.getString(id, *args)

    private fun plural(id: Int, count: Int) = context.resources.getQuantityString(id, count, count)

    private fun content(body: @Composable () -> Unit) {
        rule.setContent {
            AristotleTheme(darkTheme = false) {
                density = LocalDensity.current.density
                gain = AristotleStockColors.gain
                loss = AristotleStockColors.loss
                muted = MaterialTheme.colorScheme.onSurfaceVariant
                Column(modifier = Modifier.fillMaxSize()) { body() }
            }
        }
        rule.waitForIdle()
    }

    /** A dialog window is the one place Robolectric draws compose to a bitmap; the tagged box's bounds are in this bitmap. */
    private fun drawn(tag: String, body: @Composable () -> Unit): Pair<Bitmap, Rect> {
        rule.setContent {
            AristotleTheme(darkTheme = false) {
                block = AristotleSurfaces.block
                tonal = MaterialTheme.colorScheme.secondaryContainer
                density = LocalDensity.current.density
                Dialog(onDismissRequest = {}, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
                    Box(Modifier.fillMaxSize()) { Box(Modifier.testTag(tag)) { body() } }
                }
            }
        }
        rule.waitForIdle()
        val decor = (ShadowDialog.getLatestDialog() as ComponentDialog).window!!.decorView
        val image = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { decor.draw(Canvas(image)) }
        return image to rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInWindow
    }

    /** The pixel just inside the left edge of the tagged content, 60 dp below its top (clear of the rounded corner). */
    private fun blockPixelBehind(tag: String, body: @Composable () -> Unit): Int {
        val (image, bounds) = drawn(tag, body)
        return image.getPixel(bounds.left.toInt() + px(12).toInt(), (bounds.top + px(60)).toInt())
    }

    private fun colourOf(text: String): Color {
        val node = rule.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        return results.first().layoutInput.style.color
    }

    private fun boundsOf(text: String) = rule.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private val title get() = string(R.string.stocks_analysis_title)
    private val today = LocalDate.of(2026, 12, 30)

    private val buy = AnalysisResult(
        code = "BBRI", verdict = "buy_today", confidence = "med", entryLow = 4090, entryHigh = 4130, target = 4350, stop = 3980,
        summary = "Uptrend above MA20.", price = 4120, model = "claude-sonnet-4-6", durationMs = 41_000,
    )
    private val sell = buy.copy(verdict = "sell", entryLow = null, entryHigh = null, target = null)

    @Composable
    private fun Section(
        view: AnalysisView,
        reachable: Boolean = true,
        readProblem: StocksError? = null,
        onAnalyze: () -> Unit = {},
        onReadAgain: () -> Unit = {},
    ) {
        AnalysisSection(
            code = "BBRI", view = view, readProblem = readProblem, reachable = reachable, quote = null, today = today,
            locale = Locale.ENGLISH, onAnalyze = onAnalyze, onReadAgain = onReadAgain,
        )
    }

    private val done = AnalysisView(AnalysisPhase.Done, result = buy)

    private fun headings(text: String) = rule.onAllNodesWithText(text).fetchSemanticsNodes()

    @Test
    fun `the verdict block paints the block surface and holds the title as a heading`() {
        val pixel = blockPixelBehind("verdict") { Section(done) }
        assertEquals(block.toArgb(), pixel)
        val whole = rule.onNodeWithTag("verdict").fetchSemanticsNode().boundsInRoot
        val head = rule.onNodeWithText(title).fetchSemanticsNode()
        assertTrue("the title is inside the block: $whole vs ${head.boundsInRoot}", whole.contains(head.boundsInRoot.center))
        assertTrue("the title is a heading", head.config.contains(SemanticsProperties.Heading))
        assertTrue("the verdict word is under the title", boundsOf(string(R.string.stocks_verdict_buy_today)).top > head.boundsInRoot.bottom)
        assertEquals("one block: one title", 1, headings(title).size)
    }

    @Test
    fun `the idle running and failed blocks each have the title over their body, the same size and place`() {
        content {
            Section(AnalysisView(AnalysisPhase.Idle))
            Section(AnalysisView(AnalysisPhase.Running, startedAt = null))
            Section(AnalysisView(AnalysisPhase.Failed, problem = AnalysisProblem.Timeout))
        }
        val heads = headings(title).map { it.boundsInRoot }
        assertEquals("three blocks: three titles", 3, heads.size)
        assertEquals("the title does not jump between phases", 1, heads.map { it.left to it.height }.distinct().size)
        assertEquals("the title starts at the block padding (8 + 8 + 12 dp)", px(28), heads[0].left, 1f)
        val bodies = listOf(string(R.string.stocks_analyze_hint), string(R.string.stocks_analyze_running_hint), string(R.string.stocks_analyze_failed))
        bodies.forEachIndexed { i, text ->
            val body = boundsOf(text)
            assertTrue("body $i is under its title", body.top > heads[i].bottom)
            if (i < 2) assertTrue("body $i is above the next title", body.bottom < heads[i + 1].top)
        }
    }

    @Test
    fun `the idle block keeps its hint and an Analyze that works`() {
        var asked = 0
        content { Section(AnalysisView(AnalysisPhase.Idle), onAnalyze = { asked++ }) }
        rule.onNodeWithText(string(R.string.stocks_analyze_hint)).assertExists()
        rule.onNode(hasClickAction() and hasText(string(R.string.stocks_analyze))).assertIsEnabled().performClick()
        assertEquals(1, asked)
    }

    @Test
    fun `the starting block says Starting and its Analyze is off`() {
        var asked = 0
        content { Section(AnalysisView(AnalysisPhase.Starting), onAnalyze = { asked++ }) }
        rule.onNodeWithText(string(R.string.stocks_analyze_hint)).assertExists()
        rule.onAllNodesWithText(string(R.string.stocks_analyze)).assertCountEquals(0)
        rule.onNode(hasClickAction() and hasText(string(R.string.stocks_analyze_starting))).assertIsNotEnabled().performClick()
        assertEquals(0, asked)
    }

    @Test
    fun `the running block keeps its elapsed line and hint`() {
        content { Section(AnalysisView(AnalysisPhase.Running, startedAt = null)) }
        rule.onNodeWithText(string(R.string.stocks_analyze_running, "\u2014"), substring = true).assertExists()
        rule.onNodeWithText(string(R.string.stocks_analyze_running_hint)).assertExists()
    }

    private fun liveRegionBounds(): Rect {
        val live = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion), useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals("one live region: the failure", 1, live.size)
        assertEquals(LiveRegionMode.Polite, live.single().config[SemanticsProperties.LiveRegion])
        return live.single().boundsInRoot
    }

    @Test
    fun `the failed block has its title, the cause and a Retry that asks again`() {
        var asked = 0
        content { Section(AnalysisView(AnalysisPhase.Failed, problem = AnalysisProblem.Timeout), onAnalyze = { asked++ }) }
        rule.onNodeWithText(string(R.string.stocks_analyze_failed)).assertExists()
        rule.onNodeWithText(string(R.string.stocks_analysis_error_timeout)).assertExists()
        rule.onNode(hasClickAction() and hasText(string(R.string.conn_retry_now))).performClick()
        assertEquals(1, asked)
    }

    @Test
    fun `the failure is a polite live region that holds its words and Retry`() {
        content { Section(AnalysisView(AnalysisPhase.Failed, problem = AnalysisProblem.Timeout)) }
        val live = liveRegionBounds()
        assertTrue("the failure words are inside", live.contains(boundsOf(string(R.string.stocks_analyze_failed)).center))
        assertTrue("the cause is inside", live.contains(boundsOf(string(R.string.stocks_analysis_error_timeout)).center))
        assertFalse("the title is outside, as the section header was", live.contains(rule.onNodeWithText(title).fetchSemanticsNode().boundsInRoot.center))
    }

    @Test
    fun `a failure over an older verdict is one block under one title, the failure first`() {
        content { Section(AnalysisView(AnalysisPhase.Failed, result = buy, problem = AnalysisProblem.Timeout)) }
        val heads = headings(title)
        assertEquals("one block: one heading", 1, heads.size)
        val head = heads.single().boundsInRoot
        val failed = boundsOf(string(R.string.stocks_analyze_failed))
        val verdict = boundsOf(string(R.string.stocks_verdict_buy_today))
        assertTrue("the failure is under the title", failed.top > head.bottom)
        assertTrue("the verdict is under the failure", verdict.top > boundsOf(string(R.string.conn_retry_now)).bottom)
        rule.onAllNodesWithText(string(R.string.stocks_analyze_again)).assertCountEquals(0)
    }

    @Test
    fun `in the merged failure and verdict block the live region is the failure only`() {
        content { Section(AnalysisView(AnalysisPhase.Failed, result = buy, problem = AnalysisProblem.Timeout)) }
        val live = liveRegionBounds()
        assertTrue("the failure is inside", live.contains(boundsOf(string(R.string.stocks_analyze_failed)).center))
        assertFalse("the verdict is outside", live.contains(boundsOf(string(R.string.stocks_verdict_buy_today)).center))
    }

    @Test
    fun `the loading and not loaded states are one quiet row under the title`() {
        content { Section(AnalysisView(AnalysisPhase.Unknown), reachable = true) }
        rule.onNodeWithText(string(R.string.stocks_loading)).assertExists()
        assertEquals("the quiet row is at 28 dp", px(28), boundsOf(string(R.string.stocks_loading)).left, 1f)
        assertEquals(1, headings(title).size)
    }

    @Test
    fun `not loaded says it shows once the PC is reachable`() {
        content { Section(AnalysisView(AnalysisPhase.Unknown), reachable = false) }
        rule.onNodeWithText(string(R.string.stocks_not_loaded)).assertExists()
        assertEquals(1, headings(title).size)
    }

    @Test
    fun `a read problem keeps its words and a Retry that reads again, only while reachable`() {
        var again = 0
        content { Section(AnalysisView(AnalysisPhase.Unknown), readProblem = StocksError.BadAnswer, onReadAgain = { again++ }) }
        assertEquals(1, headings(title).size)
        rule.onNode(hasClickAction() and hasText(string(R.string.conn_retry_now))).performClick()
        assertEquals(1, again)
    }

    @Test
    fun `a read problem offline has no Retry`() {
        content { Section(AnalysisView(AnalysisPhase.Unknown), reachable = false, readProblem = StocksError.BadAnswer) }
        rule.onAllNodesWithText(string(R.string.conn_retry_now)).assertCountEquals(0)
    }

    @Test
    fun `a live buy verdict is drawn in the gain colour`() {
        content { Section(done) }
        assertEquals(gain, colourOf(string(R.string.stocks_verdict_buy_today)))
    }

    @Test
    fun `a verdict from an earlier session is muted and says so first`() {
        content { Section(AnalysisView(AnalysisPhase.Done, result = buy, staleFrom = LocalDate.of(2026, 12, 29))) }
        assertNotEquals(gain, colourOf(string(R.string.stocks_verdict_buy_today)))
        assertEquals(muted, colourOf(string(R.string.stocks_verdict_buy_today)))
        val stale = rule.onNode(hasText("From", substring = true), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("the stale line is above the verdict", stale.bottom <= boundsOf(string(R.string.stocks_verdict_buy_today)).top)
    }

    @Test
    fun `Analyze again is a tonal button, not an outline`() {
        val (image, bounds) = drawn("verdict") { Section(done) }
        val button = rule.onNode(hasClickAction() and hasText(string(R.string.stocks_analyze_again))).fetchSemanticsNode().boundsInWindow
        val inside = image.getPixel((button.left + button.height / 2).toInt(), button.center.y.toInt())
        assertTrue("the button is inside the block: $bounds vs $button", bounds.contains(button.center))
        assertEquals("the container is the tonal colour", tonal.toArgb(), inside)
    }

    @Test
    fun `Analyze again asks again when the PC is reachable and is off when it is not`() {
        var asked = 0
        content { Section(done, onAnalyze = { asked++ }) }
        rule.onNode(hasClickAction() and hasText(string(R.string.stocks_analyze_again))).assertIsEnabled().performClick()
        assertEquals(1, asked)
    }

    @Test
    fun `Analyze again is disabled while the PC is out of reach`() {
        content { Section(done, reachable = false) }
        rule.onNode(hasClickAction() and hasText(string(R.string.stocks_analyze_again))).assertIsNotEnabled()
    }

    @Test
    fun `a sell verdict is in the loss colour`() {
        content { Section(AnalysisView(AnalysisPhase.Done, result = sell)) }
        assertEquals(loss, colourOf(string(R.string.stocks_verdict_sell)))
    }

    private val calls = listOf(
        TrackCall(id = "1", code = "BBRI", analyzedAt = "2026-12-28T10:00:00+07:00", sessionDate = "2026-12-28", model = "claude-sonnet-4-6", trigger = "manual", verdict = "buy_today"),
        TrackCall(id = "2", code = "BBRI", analyzedAt = "2026-12-24T10:00:00+07:00", sessionDate = "2026-12-24", model = "claude-sonnet-4-6", trigger = "auto", verdict = "wait"),
        TrackCall(id = "3", code = "BBRI", analyzedAt = "2026-12-23T10:00:00+07:00", sessionDate = "2026-12-23", model = "claude-sonnet-4-6", trigger = "manual", verdict = "avoid"),
    )

    @Composable
    private fun Past(view: PastCallsView?, expanded: Boolean = false, onToggle: () -> Unit = {}) {
        PastCalls("BBRI", view, expanded, muted = false, locale = Locale.ENGLISH, onToggle = onToggle)
    }

    private val some = PastCallsView(shown = calls, hidden = 2, total = 5, canToggle = true)

    @Test
    fun `past calls is a titled block with the count`() {
        val pixel = blockPixelBehind("past") { Past(some) }
        assertEquals(block.toArgb(), pixel)
        val whole = rule.onNodeWithTag("past").fetchSemanticsNode().boundsInRoot
        val head = rule.onNodeWithText(string(R.string.stocks_past_title, 5)).fetchSemanticsNode()
        assertTrue("the title is a heading", head.config.contains(SemanticsProperties.Heading))
        assertTrue("the title is inside the block", whole.contains(head.boundsInRoot.center))
        assertEquals("the page slot gives an 8 dp gutter: the title starts 28 dp in (8 + 8 + 12)", px(28), head.boundsInRoot.left, 1f)
    }

    @Test
    fun `past call rows are 64 dp with the result chip at their trailing end`() {
        content { Past(some) }
        val rows = listOf(R.string.stocks_verdict_buy_today, R.string.stocks_verdict_wait, R.string.stocks_verdict_avoid).map { id ->
            rule.onNode(hasText(string(id), substring = true)).fetchSemanticsNode().boundsInRoot
        }
        assertEquals("rows are 64 dp apart", px(64), rows[1].top - rows[0].top, 1f)
        assertEquals("rows are 64 dp apart", px(64), rows[2].top - rows[1].top, 1f)
        val chip = rule.onAllNodes(hasText(string(R.string.stocks_chip_pending), substring = true), useUnmergedTree = true)[0].fetchSemanticsNode().boundsInRoot
        assertTrue("the chip ends inside the row padding: $chip", chip.right <= px(411 - 20) + 1f && chip.right >= px(411 - 48))
    }

    @Test
    fun `Show more is inside the block and toggles`() {
        var toggled = 0
        content { Past(some, onToggle = { toggled++ }) }
        val whole = rule.onNodeWithText(string(R.string.stocks_past_title, 5)).fetchSemanticsNode().boundsInRoot
        val more = rule.onNode(hasClickAction() and hasText(plural(R.plurals.stocks_past_more, 2)))
        assertTrue("Show more is below the title", more.fetchSemanticsNode().boundsInRoot.top > whole.bottom)
        more.performClick()
        assertEquals(1, toggled)
    }

    @Test
    fun `Show more is inside the block surface`() {
        val (_, bounds) = drawn("past") { Past(some) }
        val more = rule.onNode(hasClickAction() and hasText(plural(R.plurals.stocks_past_more, 2))).fetchSemanticsNode().boundsInWindow
        assertTrue("Show more is within the block: $bounds vs $more", bounds.contains(more.center) && more.bottom <= bounds.bottom + 1f)
    }

    @Test
    fun `expanded says Show less`() {
        content { Past(some, expanded = true) }
        rule.onNode(hasClickAction() and hasText(string(R.string.stocks_past_less))).assertExists()
    }

    @Test
    fun `no past calls is an empty state inside the block, still titled with zero`() {
        val view = PastCallsView(shown = emptyList(), hidden = 0, total = 0, canToggle = false)
        val pixel = blockPixelBehind("past") { Past(view) }
        assertEquals(block.toArgb(), pixel)
        val whole = rule.onNodeWithTag("past").fetchSemanticsNode().boundsInRoot
        rule.onNodeWithText(string(R.string.stocks_past_title, 0)).assertExists()
        val empty = boundsOf(string(R.string.stocks_past_empty, "BBRI"))
        assertTrue("the empty state is inside the block", whole.contains(empty.center))
        rule.onNodeWithText(string(R.string.stocks_past_empty_body)).assertExists()
    }

    @Test
    fun `nothing is drawn until the record was read`() {
        content { Past(null) }
        rule.onAllNodesWithText(string(R.string.stocks_past_title, 0)).assertCountEquals(0)
    }
}
