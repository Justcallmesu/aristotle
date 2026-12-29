package io.github.justcallmesu.aristotle.ui.stocks

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentDialog
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.test.core.app.ApplicationProvider
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.stocks.ChartRange
import io.github.justcallmesu.aristotle.data.stocks.HoldingBlock
import io.github.justcallmesu.aristotle.data.stocks.HoldingRow
import io.github.justcallmesu.aristotle.data.stocks.NewsItem
import io.github.justcallmesu.aristotle.data.stocks.QuotesBody
import io.github.justcallmesu.aristotle.data.stocks.StockChanges
import io.github.justcallmesu.aristotle.data.stocks.StockFormat
import io.github.justcallmesu.aristotle.data.stocks.StockQuote
import io.github.justcallmesu.aristotle.data.stocks.StocksError
import io.github.justcallmesu.aristotle.testutil.registeredFirst
import io.github.justcallmesu.aristotle.ui.pcs.PcUi
import io.github.justcallmesu.aristotle.ui.settings.RowGroup
import io.github.justcallmesu.aristotle.ui.settings.SettingRowLayout
import io.github.justcallmesu.aristotle.ui.theme.AristotleStockColors
import io.github.justcallmesu.aristotle.ui.theme.AristotleSurfaces
import io.github.justcallmesu.aristotle.ui.theme.AristotleTheme
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/** W2d2: the stock detail sits in Blocks like Stocks Home: one chart block, a numbers block, a holding block, a news block. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StockDetailBlocksUiTest {
    val rule = createComposeRule()

    @get:Rule
    val ordered = registeredFirst(rule)

    private var density = 1f
    private var block = Color.Unspecified
    private var gain = Color.Unspecified
    private var loss = Color.Unspecified
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun px(dp: Int): Float = dp * density

    private fun string(id: Int, vararg args: Any) = context.resources.getString(id, *args)

    private fun content(fontScale: Float = 1f, body: @Composable () -> Unit) {
        rule.setContent {
            AristotleTheme(darkTheme = false) {
                density = LocalDensity.current.density
                block = AristotleSurfaces.block
                gain = AristotleStockColors.gain
                loss = AristotleStockColors.loss
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    Column(modifier = Modifier.fillMaxSize()) { body() }
                }
            }
        }
        rule.waitForIdle()
    }

    private val quote = StockQuote(
        "BBRI", price = 4120, prevClose = 4140, change = -20, changePct = -0.48,
        high = 4150, low = 4100, volume = 1_200_000, week52High = 4900, week52Low = 3600, tick = 10, ara = 4600, arb = 3700,
    )
    private val quotes = QuotesBody(quotes = listOf(quote))
    private val gainRow = HoldingRow("BBRI", "Bank Rakyat Indonesia", lots = 15, avgPrice = 4000.0, price = 4120, cost = 6_000_000, value = 6_180_000, pl = 120_000, plPct = 2.0, today = -30_000, stop = 3900, target = 4500)
    private val lossRow = gainRow.copy(avgPrice = 4400.0, cost = 6_600_000, pl = -420_000, plPct = -6.4)
    private val news = listOf(
        NewsItem(id = "1", source = "CNBC", title = "BBRI profit up", link = "https://example.test/1", publishedAt = "2026-12-30T09:00:00+07:00", codes = listOf("BBRI")),
        NewsItem(id = "2", source = "Kontan", title = "BBRI dividend", link = "https://example.test/2", publishedAt = "2026-12-30T08:00:00+07:00", codes = listOf("BBRI")),
    )

    @Composable
    private fun ChartUnderTest(muted: Boolean = false, onRange: (ChartRange) -> Unit = {}) {
        ChartBlock(StockDetailState(code = "BBRI"), "BBRI", quote, quotes, muted = muted, locale = Locale.ENGLISH, onRange = onRange, onType = {}, onRetry = {})
    }

    /** A dialog window is the one place Robolectric draws compose to a bitmap; the tagged box's bounds are in this bitmap. */
    private fun drawn(tag: String, body: @Composable () -> Unit): Pair<Bitmap, Rect> {
        rule.setContent {
            AristotleTheme(darkTheme = false) {
                block = AristotleSurfaces.block
                gain = AristotleStockColors.gain
                loss = AristotleStockColors.loss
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

    /** The pixel just inside the left edge of the tagged content, at its vertical middle. */
    private fun blockPixelBehind(tag: String, body: @Composable () -> Unit): Int {
        val (image, bounds) = drawn(tag, body)
        return image.getPixel(bounds.left.toInt() + 2, bounds.center.y.toInt())
    }

    private fun colourOf(text: String): Color {
        val node = rule.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        return results.first().layoutInput.style.color
    }

    private fun boundsOf(text: String) = rule.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    @Test
    fun `the chart block paints the block surface and holds the header, the chart area and the range chips`() {
        val pixel = blockPixelBehind("chart") { ChartUnderTest() }
        assertEquals(block.toArgb(), pixel)
        val whole = rule.onNodeWithTag("chart").fetchSemanticsNode().boundsInRoot
        val toggle = rule.onNode(hasContentDescription(string(R.string.stocks_chart_candles))).fetchSemanticsNode().boundsInRoot
        assertTrue("the type toggle is inside the block: $whole vs $toggle", whole.contains(toggle.center))
        for (label in listOf("1D", "5D", "1M", "6M", "1Y")) {
            val chip = rule.onNode(hasClickAction() and hasText(label)).fetchSemanticsNode().boundsInRoot
            assertTrue("chip $label is inside the block, 20 dp from its edge: $whole vs $chip", chip.left >= whole.left + px(20) - 1f && chip.right <= whole.right - px(20) + 1f)
        }
        assertTrue("the price is in the block", rule.onNodeWithText("4.120", substring = true, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.let { whole.contains(it.center) })
    }

    @Test
    fun `a range chip still picks its range`() {
        var picked: ChartRange? = null
        content { ChartUnderTest(onRange = { picked = it }) }
        rule.onNode(hasClickAction() and hasText("1M")).performClick()
        assertEquals("1M", picked?.label)
    }

    @Test
    fun `the key numbers are a titled block with two columns`() {
        val pixel = blockPixelBehind("numbers") { KeyNumbers(quote, open = 4140, chartPrevClose = null, muted = false) }
        assertEquals(block.toArgb(), pixel)
        rule.onNodeWithText(string(R.string.stocks_today)).assertExists()
        val open = boundsOf(string(R.string.stocks_open))
        val prev = boundsOf(string(R.string.stocks_prev_close))
        val high = boundsOf(string(R.string.stocks_high))
        assertEquals("open and previous close share a row", open.top, prev.top, 1f)
        assertTrue("previous close is the right column: $open vs $prev", prev.left > open.right)
        assertTrue("high is a row below open", high.top > open.bottom)
        assertEquals("the left column starts where high does", open.left, high.left, 1f)
    }

    @Test
    fun `the holding block paints the surface, keeps its title, values and a working Edit`() {
        var edited = 0
        val pixel = blockPixelBehind("holding") { HoldingCard(gainRow, quote, fees = null, offline = false, onEdit = { edited++ }) }
        assertEquals(block.toArgb(), pixel)
        rule.onNodeWithText(string(R.string.stocks_your_holding)).assertExists()
        rule.onNodeWithText(string(R.string.stocks_pl_after_fees)).assertExists()
        rule.onNodeWithText(string(R.string.stocks_holding_stop, StockFormat.number(3900)) + " · " + string(R.string.stocks_holding_target, StockFormat.number(4500)), substring = true).assertExists()
        rule.onNode(hasClickAction() and hasText(string(R.string.stocks_edit))).performClick()
        assertEquals(1, edited)
    }

    @Test
    fun `the holding profit is in the gain colour`() {
        content { HoldingCard(gainRow, quote, fees = null, offline = false, onEdit = {}) }
        val up = HoldingBlock.of(gainRow, quote, null).let { StockChanges.profit(it.pl, it.plPct) }
        assertEquals("a profit is the gain colour", gain, colourOf(up.text))
    }

    @Test
    fun `a holding loss is in the loss colour`() {
        content { HoldingCard(lossRow, quote, fees = null, offline = false, onEdit = {}) }
        val down = HoldingBlock.of(lossRow, quote, null).let { StockChanges.profit(it.pl, it.plPct) }
        assertEquals("a loss is the loss colour", loss, colourOf(down.text))
    }

    @Test
    fun `not held is a titled block row with a working Add button`() {
        var added = 0
        content { NotHeldRow("BBRI", enabled = true, onAdd = { added++ }) }
        rule.onNodeWithText(string(R.string.stocks_your_holding)).assertExists()
        val add = rule.onNode(hasClickAction() and hasText(string(R.string.stocks_add_holding)))
        add.performClick()
        assertEquals(1, added)
        assertEquals("the text starts inside the block padding (8 + 12 dp)", px(20), boundsOf(string(R.string.stocks_not_held, "BBRI")).left, 1f)
    }

    @Test
    fun `at font scale 0_5 the not held row is a 64 dp block row (the 48 dp Add target) and Add is off when unreachable`() {
        content(fontScale = 0.5f) {
            Box(Modifier.testTag("row")) { NotHeldRow("BBRI", enabled = false, onAdd = {}) }
            Box(Modifier.testTag("ref")) {
                RowGroup(rows = listOf { SettingRowLayout(twoLine = true) { Text("x") } }, title = "t")
            }
        }
        rule.onNode(hasClickAction() and hasText(string(R.string.stocks_add_holding))).assertIsNotEnabled()
        val whole = rule.onNodeWithTag("row").fetchSemanticsNode().boundsInRoot
        val ref = rule.onNodeWithTag("ref").fetchSemanticsNode().boundsInRoot
        assertEquals("a titled block with one 64 dp row is as tall as the reference", ref.height, whole.height, px(1))
    }

    @Test
    fun `the news block paints the surface, has a heading, All and two-line rows`() {
        var all = 0
        val pixel = blockPixelBehind("news") { NewsBlock("BBRI", news, Locale.ENGLISH, onAll = { all++ }) }
        assertEquals(block.toArgb(), pixel)
        val title = rule.onNodeWithText(string(R.string.stocks_news_about, "BBRI"))
        assertTrue("the title is a heading", title.fetchSemanticsNode().config.contains(SemanticsProperties.Heading))
        rule.onNode(hasClickAction() and hasText(string(R.string.stocks_all))).performClick()
        assertEquals(1, all)
        news.forEach { rule.onNodeWithText(it.title).assertExists() }
        val rows = news.map { rule.onNode(hasClickAction() and hasText(it.title, substring = true)).fetchSemanticsNode().boundsInRoot }
        rows.forEach { assertTrue("a news row is at least 64 dp: $it", it.height >= px(64) - 1f && it.left >= px(8)) }
        assertEquals("news rows touch", rows[0].bottom, rows[1].top, 1f)
    }

    @Test
    fun `a slot keeps the block gutter from the screen side`() {
        content { BlockSlot { Box(Modifier.testTag("slot").fillMaxWidth().height(10.dp)) } }
        val slot = rule.onNodeWithTag("slot").fetchSemanticsNode().boundsInRoot
        assertEquals("the block gutter is 8 dp", px(8), slot.left, 1f)
    }

    @Test
    fun `related news with a list is a slot with its text at 28 dp`() {
        content { RelatedNews("BBRI", news, null, Locale.ENGLISH, onAll = {}) }
        assertEquals("the news block text starts at 28 dp", px(28), boundsOf(string(R.string.stocks_news_about, "BBRI")).left, 1f)
    }

    @Test
    fun `failed news keeps the loaded title over one quiet row, in a slot`() {
        content { RelatedNews("BBRI", null, StocksError.BadAnswer, Locale.ENGLISH, onAll = {}) }
        assertEquals("the failed news title is the loaded title, at 28 dp", px(28), boundsOf(string(R.string.stocks_news_about, "BBRI")).left, 1f)
        val failed = rule.onNodeWithText(string(R.string.stocks_news_failed, ""), substring = true, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertEquals("the failed line is at 28 dp too", px(28), failed.left, 1f)
    }

    @Test
    fun `holdings loading keeps the holding title over one quiet row at 28 dp`() {
        content { BlockSlot { HoldingLoading(reachable = true) } }
        rule.onNodeWithText(string(R.string.stocks_your_holding)).assertExists()
        assertEquals("the quiet row is at 28 dp", px(28), boundsOf(string(R.string.stocks_loading)).left, 1f)
    }

    @Test
    fun `holdings not loaded says it shows once the PC is reachable`() {
        content { BlockSlot { HoldingLoading(reachable = false) } }
        rule.onNodeWithText(string(R.string.stocks_not_loaded)).assertExists()
    }

    @Test
    fun `a live day change in the price head is drawn in its loss colour`() {
        content { ChartUnderTest() }
        assertEquals("a live change keeps StockColors", loss, colourOf(StockChanges.quote(quote).text))
    }

    @Test
    fun `a muted day change in the price head is not the loss colour`() {
        content { ChartUnderTest(muted = true) }
        assertTrue("a stale change is grey", colourOf(StockChanges.quote(quote).text) != loss)
    }

    @Test
    fun `the screen puts each section in a slot (source pins, one statement each, the screen needs a live ViewModel)`() {
        val detail = PcUi.source("ui/stocks/StockDetailScreen.kt")
        val body = detail.substringAfter("verticalScroll(rememberScrollState())").substringBefore("Spacer(Modifier.height(Spacing.m))")
        assertTrue("the chart block is a slot", body.contains("BlockSlot { ChartBlock("))
        assertTrue("the numbers are a slot", body.contains("BlockSlot { KeyNumbers("))
        assertTrue("the holding is a slot", body.contains("BlockSlot { HoldingCard("))
        assertTrue("not held is a slot", body.contains("BlockSlot { NotHeldRow("))
        assertTrue("holdings loading is a slot", body.contains("else -> BlockSlot { HoldingLoading("))
    }
}
