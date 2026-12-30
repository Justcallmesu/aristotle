package io.github.justcallmesu.aristotle.ui.stocks

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentDialog
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.test.core.app.ApplicationProvider
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.stocks.AnalysisNews
import io.github.justcallmesu.aristotle.data.stocks.BriefBody
import io.github.justcallmesu.aristotle.data.stocks.BriefCard
import io.github.justcallmesu.aristotle.data.stocks.BriefFocus
import io.github.justcallmesu.aristotle.data.stocks.BriefPoint
import io.github.justcallmesu.aristotle.data.stocks.BriefResult
import io.github.justcallmesu.aristotle.testutil.registeredFirst
import io.github.justcallmesu.aristotle.ui.pcs.PcUi
import io.github.justcallmesu.aristotle.ui.theme.AristotleSurfaces
import io.github.justcallmesu.aristotle.ui.theme.AristotleTheme
import java.time.LocalDate
import java.util.Locale
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/** W2e3: the 08:30 brief page sits in Blocks on the page slot, like the other Stocks pages; every text and click stays. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BriefBlocksUiTest {
    val rule = createComposeRule()

    @get:Rule
    val ordered = registeredFirst(rule)

    private var density = 1f
    private var block = Color.Unspecified
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val today = LocalDate.of(2026, 12, 30)

    private fun px(dp: Int): Float = dp * density

    private fun string(id: Int, vararg args: Any) = context.resources.getString(id, *args)

    private fun content(body: @Composable () -> Unit) {
        rule.setContent {
            AristotleTheme(darkTheme = false) {
                density = LocalDensity.current.density
                block = AristotleSurfaces.block
                Column(modifier = Modifier.fillMaxSize()) { body() }
            }
        }
        rule.waitForIdle()
    }

    /** A dialog window is the one place Robolectric draws compose to a bitmap; the tagged box is the page slot. */
    private fun drawn(tag: String, body: @Composable () -> Unit): Pair<Bitmap, Rect> {
        rule.setContent {
            AristotleTheme(darkTheme = false) {
                block = AristotleSurfaces.block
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

    private fun nodeOf(text: String) = rule.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()

    private fun boundsOf(text: String) = nodeOf(text).boundsInRoot

    /** The block surface is behind [text], 2 dp inside the block's left edge (the slot's 8 dp gutter, then the block), and the text starts at 28 dp. */
    private fun assertInBlock(image: Bitmap, slot: Rect, text: String) {
        val node = nodeOf(text)
        assertEquals("the block surface is behind \"$text\"", block.toArgb(), image.getPixel((slot.left + px(10)).toInt(), node.boundsInWindow.center.y.toInt()))
        assertEquals("\"$text\" starts at 28 dp", px(28), node.boundsInRoot.left, 1f)
    }

    private fun clickable(text: String) = rule.onNode(hasClickAction() and hasText(text))

    private fun body(result: BriefResult?, finishedAt: String? = null, model: String? = null, date: String = "2026-12-30") =
        BriefBody(date = date, state = if (result == null) BriefBody.PENDING else BriefBody.DONE, finishedAt = finishedAt, model = model, result = result)

    private fun view(brief: BriefBody, card: BriefCard? = null, onOpen: (String) -> Unit = {}): @Composable () -> Unit =
        { BriefBodyView(brief, card, "08:30", today, Locale.ENGLISH, onOpen) }

    private val headResult = BriefResult(headline = "Banks lead after the rate hold", summary = "BBCA and BBRI sit above their averages.")

    @Test
    fun `status line, headline and summary are the first block with the headline a heading`() {
        val brief = body(headResult)
        val (image, slot) = drawn("head", view(brief, BriefCard.Running))
        listOf(string(R.string.stocks_brief_running), headResult.headline, headResult.summary).forEach { assertInBlock(image, slot, it) }
        assertTrue("the headline is a heading", nodeOf(headResult.headline).config.contains(SemanticsProperties.Heading))
        val order = listOf(string(R.string.stocks_brief_running), headResult.headline, headResult.summary).map { boundsOf(it).top }
        assertEquals("status, headline, summary in this order", order.sorted(), order)
    }

    @Test
    fun `a lone status line is a block of at least 56 dp, not a stadium`() {
        val (_, slot) = drawn("lone", view(body(null), BriefCard.Pending("08:30")))
        val line = string(R.string.stocks_brief_pending, "08:30")
        assertTrue("the status line is one line: ${boundsOf(line).height}", boundsOf(line).height < px(30))
        assertTrue("the block is at least 56 dp high: ${slot.height}", slot.height - px(6) >= px(56))
    }

    @Test
    fun `Focus is a titled block, each stock a button that opens a valid code and not an invalid one`() {
        val opened = mutableListOf<String>()
        val focus = listOf(
            BriefFocus(code = "BBCA", stance = "watch_buy", note = "Breakout setup above 9.800"),
            BriefFocus(code = "toolong", stance = "avoid", note = "Not an IDX code"),
        )
        val brief = body(BriefResult(headline = "H", focus = focus))
        val title = string(R.string.stocks_brief_focus)
        val (image, slot) = drawn("focus", view(brief) { opened += it })
        assertInBlock(image, slot, title)
        assertTrue("the Focus title is a heading", nodeOf(title).config.contains(SemanticsProperties.Heading))
        focus.forEach { assertInBlock(image, slot, it.code) }
        assertTrue("the title is above the first row", boundsOf(title).bottom <= boundsOf("BBCA").top)
        val good = clickable("Breakout setup above 9.800")
        assertEquals(Role.Button, good.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
        val spoken = good.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString(" ") { it.text }
        assertTrue("code and note read as one row: $spoken", spoken.contains("BBCA") && spoken.contains("Breakout setup above 9.800"))
        good.performClick()
        assertEquals(listOf("BBCA"), opened)
        clickable("Not an IDX code").performClick()
        assertEquals("an invalid code opens nothing", listOf("BBCA"), opened)
    }

    @Test
    fun `News and Risks are each a titled block with the points as rows, and the divider is gone`() {
        val brief = body(BriefResult(headline = "H", news = listOf(BriefPoint("BI holds its rate"), BriefPoint("Oil slips")), risks = listOf(BriefPoint("Rupiah weakness"))))
        val news = string(R.string.stocks_brief_news)
        val risks = string(R.string.stocks_brief_risks)
        val (image, slot) = drawn("points", view(brief))
        listOf(news, "BI holds its rate", "Oil slips", risks, "Rupiah weakness").forEach { assertInBlock(image, slot, it) }
        listOf(news, risks).forEach { assertTrue("$it is a heading", nodeOf(it).config.contains(SemanticsProperties.Heading)) }
        val order = listOf(news, "BI holds its rate", "Oil slips", risks, "Rupiah weakness").map { boundsOf(it).top }
        assertEquals("title, points, next title in order", order.sorted(), order)
    }

    @Test
    fun `a news cite chip stays inside its point and keeps its text`() {
        val item = AnalysisNews(id = "news:1", source = "cnbc", title = "BI holds", link = "https://example.com/a", publishedAt = "")
        val brief = BriefBody(date = "2026-12-30", state = BriefBody.DONE, news = listOf(item), result = BriefResult(headline = "H", news = listOf(BriefPoint("Rate decision", listOf("news:1")))))
        val (image, slot) = drawn("chip", view(brief))
        assertInBlock(image, slot, "Rate decision")
        val chip = rule.onNodeWithText("BI holds", substring = true, useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
        assertEquals("the chip is on the block", block.toArgb(), image.getPixel((slot.left + px(10)).toInt(), chip.center.y.toInt()))
        assertTrue("the chip is under the point text", chip.top >= boundsOf("Rate decision").bottom - 1f)
    }

    @Test
    fun `a point's text and its cited values are one TalkBack stop and the news chip stays its own`() {
        val item = AnalysisNews(id = "news:1", source = "cnbc", title = "BI holds", link = "https://example.com/a", publishedAt = "")
        val refs = buildJsonObject { put("lvl:BBCA:r1", 9950) }
        val point = BriefPoint("Rate decision", listOf("lvl:BBCA:r1", "news:1"))
        val brief = BriefBody(date = "2026-12-30", state = BriefBody.DONE, news = listOf(item), refs = refs, result = BriefResult(headline = "H", news = listOf(point)))
        content(view(brief))
        val spoken = rule.onNodeWithText("Rate decision").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString(" ") { it.text }
        assertTrue("the point text and the cited value read as one node: $spoken", spoken.contains("Rate decision") && spoken.contains("9.950"))
        assertFalse("the chip is not merged into the point: $spoken", spoken.contains("BI holds"))
        val chip = rule.onNode(hasClickAction() and hasText("BI holds", substring = true))
        chip.assertIsEnabled()
        assertTrue("the chip is its own node", chip.fetchSemanticsNode().id != rule.onNodeWithText("Rate decision").fetchSemanticsNode().id)
    }

    @Test
    fun `the footer is one block with the model line, the disclaimer and a working Run again`() {
        var again = 0
        val brief = body(headResult, finishedAt = "2026-12-30T08:31:00+07:00", model = "claude-sonnet-4-6")
        val disclaimer = string(R.string.stocks_verdict_disclaimer)
        val (image, slot) = drawn("foot") { BriefFooter(brief, today, Locale.ENGLISH, showRunAgain = true, canRunAgain = true, running = false, onRunAgain = { again++ }) }
        assertInBlock(image, slot, disclaimer)
        val meta = rule.onNodeWithText("claude-sonnet-4-6", substring = true, useUnmergedTree = true).fetchSemanticsNode()
        assertEquals("the model line starts at 28 dp", px(28), meta.boundsInRoot.left, 1f)
        assertTrue("the model line is above the disclaimer", meta.boundsInRoot.bottom <= boundsOf(disclaimer).top)
        val button = clickable(string(R.string.stocks_brief_run_again))
        assertEquals(Role.Button, button.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
        assertTrue("Run again is under the disclaimer", button.fetchSemanticsNode().boundsInRoot.top >= boundsOf(disclaimer).bottom - 1f)
        button.assertIsEnabled().performClick()
        assertEquals(1, again)
    }

    @Test
    fun `Run again is disabled when it cannot run`() {
        content { BriefFooter(body(headResult), today, Locale.ENGLISH, showRunAgain = true, canRunAgain = false, running = false, onRunAgain = {}) }
        clickable(string(R.string.stocks_brief_run_again)).assertIsNotEnabled()
    }

    @Test
    fun `Run again says running while one is on and does not also say Run again`() {
        content { BriefFooter(body(headResult), today, Locale.ENGLISH, showRunAgain = true, canRunAgain = false, running = true, onRunAgain = {}) }
        clickable(string(R.string.stocks_brief_running_short)).assertIsNotEnabled()
        assertTrue("no Run again label", rule.onAllNodes(hasText(string(R.string.stocks_brief_run_again))).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `an older day has no Run again and no model line without a result`() {
        val brief = body(null, finishedAt = "2026-12-30T08:31:00+07:00", model = "claude-sonnet-4-6", date = "2026-12-29")
        content { BriefFooter(brief, today, Locale.ENGLISH, showRunAgain = false, canRunAgain = true, running = false, onRunAgain = {}) }
        rule.onNodeWithText(string(R.string.stocks_verdict_disclaimer)).assertExists()
        assertTrue("no Run again", rule.onAllNodes(hasText(string(R.string.stocks_brief_run_again))).fetchSemanticsNodes().isEmpty())
        assertTrue("no model line", rule.onAllNodes(hasText("claude-sonnet-4-6", substring = true)).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `a quiet line is a block that is taller than 56 dp, so not a stadium`() {
        val text = string(R.string.stocks_not_loaded)
        val (image, slot) = drawn("quiet") { QuietBlock(text) }
        assertInBlock(image, slot, text)
        assertTrue("the block is more than 56 dp high: ${slot.height}", slot.height - px(6) > px(56))
    }

    @Test
    fun `the Stocks Home brief card keeps its look`() {
        var opened = 0
        content { BriefHomeCard(BriefCard.Pending("08:30"), "08:30", Locale.ENGLISH, onOpen = { opened++ }) }
        rule.onNode(hasClickAction()).performClick()
        assertEquals(1, opened)
        val bounds = rule.onNode(hasClickAction()).fetchSemanticsNode().boundsInRoot
        assertTrue("the block insets the row", bounds.left >= px(8))
        assertTrue("a block row is at least 64 dp", bounds.height >= px(64) - 1f)
    }

    @Test
    fun `the screen puts each part in a block and wires chips, Run again and its enabled state (source pins, one statement each, the screen needs a live ViewModel)`() {
        val src = PcUi.source("ui/stocks/BriefScreen.kt")
        fun statement(start: String) = start + src.substringAfter(start).substringBefore("\n")
        assertTrue("a day chip picks its day", statement("selected = chip.selected,\n").contains("onClick = { viewModel.pick(chip.pick) },"))
        assertTrue("the chips are a block on the slot", statement("item(key = \"days\") {\n").contains("BlockSlot {"))
        assertTrue("the chip row is a Block", statement("BlockSlot {\n                                Block(").contains("Block(modifier = Modifier.fillMaxWidth()) {"))
        assertTrue("the none line is a quiet block", statement("brief == null && state.latestMissing ->").contains("QuietBlock("))
        assertTrue("the problem, loading and not-loaded line is a quiet block", statement("brief == null -> ").contains("QuietBlock("))
        assertFalse("no QuietLine left", src.contains("QuietLine("))
        assertTrue("Run again calls runAgain with the language", statement("onRunAgain = { ").contains("onRunAgain = { viewModel.runAgain(lang) },"))
        assertTrue("Run again is enabled by canRerun", statement("canRunAgain = state").contains("canRunAgain = state.canRerun(today),"))
        assertTrue("Run again only for today's brief", statement("showRunAgain = brief").contains("showRunAgain = brief.date == today.toString(),"))
        assertTrue("the running label follows the page and the rerun", statement("running = brief.running").contains("running = brief.running || state.rerunning,"))
        assertEquals("the footer is one block on the slot", "    BlockSlot { RowGroup(rows = rows) }", statement("    BlockSlot { RowGroup("))
    }
}
