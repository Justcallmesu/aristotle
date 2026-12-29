package io.github.justcallmesu.aristotle.ui.stocks

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentDialog
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.test.core.app.ApplicationProvider
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.stocks.AlertFeed
import io.github.justcallmesu.aristotle.data.stocks.BriefCard
import io.github.justcallmesu.aristotle.data.stocks.Direction
import io.github.justcallmesu.aristotle.data.stocks.HoldingRow
import io.github.justcallmesu.aristotle.data.stocks.HoldingsBody
import io.github.justcallmesu.aristotle.data.stocks.HoldingsTotal
import io.github.justcallmesu.aristotle.data.stocks.QuotesBody
import io.github.justcallmesu.aristotle.data.stocks.ScreenerKind
import io.github.justcallmesu.aristotle.data.stocks.ScreenerState
import io.github.justcallmesu.aristotle.data.stocks.StockChanges
import io.github.justcallmesu.aristotle.data.stocks.StockAlert
import io.github.justcallmesu.aristotle.data.stocks.StockQuote
import io.github.justcallmesu.aristotle.data.stocks.WatchEntry
import io.github.justcallmesu.aristotle.testutil.registeredFirst
import io.github.justcallmesu.aristotle.ui.pcs.PcUi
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

/** W2d: Stocks Home sits in Blocks like Settings: rows touch inside a block, rows are 64 dp, a block paints its surface. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StocksHomeBlocksUiTest {
    val rule = createComposeRule()

    @get:Rule
    val ordered = registeredFirst(rule)

    private var density = 1f
    private var block = Color.Unspecified
    private var gain = Color.Unspecified
    private var loss = Color.Unspecified
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun px(dp: Int): Float = dp * density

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

    private val watch = listOf(WatchEntry("BBCA", "Bank Central Asia Tbk."), WatchEntry("BBRI", "Bank Rakyat Indonesia"), WatchEntry("GOTO", "GoTo"))
    private val quotes = QuotesBody(
        quotes = listOf(
            StockQuote("BBCA", price = 9850, prevClose = 9735, change = 115, changePct = 1.18, spark = listOf(9700, 9760, 9850)),
            StockQuote("BBRI", price = 4120, prevClose = 4140, change = -20, changePct = -0.48, spark = listOf(4140, 4130, 4120)),
            StockQuote("GOTO", price = 62, prevClose = 62, change = 0, changePct = 0.0, spark = listOf(62, 62, 62)),
        ),
    )
    private val holdings = HoldingsBody(
        holdings = listOf(HoldingRow("BBCA", "Bank Central Asia Tbk.", lots = 10, avgPrice = 9000.0, price = 9850, cost = 9_000_000, value = 9_850_000, pl = 850_000, today = 96_000)),
        total = HoldingsTotal(cost = 9_000_000, value = 9_850_000, pl = 850_000, plPct = 9.4, today = 96_000),
    )

    @Composable
    private fun WatchlistUnderTest(onOpen: (String) -> Unit = {}) {
        WatchlistBlock(watch, quotes, offline = false, labelsFor = { emptyList() }, labelsMuted = false, locale = Locale.ENGLISH, onOpen = onOpen, onActions = {})
    }

    private fun rowOf(code: String) = rule.onNode(hasClickAction() and hasText(code)).fetchSemanticsNode().let {
        val origin = it.layoutInfo.coordinates.positionInRoot()
        androidx.compose.ui.geometry.Rect(origin.x, origin.y, origin.x + it.size.width, origin.y + it.size.height)
    }

    /** A dialog window is the one place Robolectric draws compose to a bitmap; the tagged box's bounds are in this bitmap. */
    private fun drawn(tag: String, body: @Composable () -> Unit): Pair<Bitmap, androidx.compose.ui.geometry.Rect> {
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

    private fun slice(source: String, marker: String) = source.substringAfter(marker).substringBefore("\n}\n")

    @Test
    fun `the watchlist is one block, its rows touch, are 64 dp and inset by the block`() {
        content { WatchlistUnderTest() }
        val rows = listOf("BBCA", "BBRI", "GOTO").map { rowOf(it) }
        rows.forEach { assertTrue("watch row is at least 64 dp: $rows", it.height >= px(64) - 1f) }
        assertEquals("rows of one block touch", rows[0].bottom, rows[1].top, 1f)
        assertEquals("rows of one block touch", rows[1].bottom, rows[2].top, 1f)
        assertTrue("the block insets the row", rows.all { it.left >= px(8) })
        rule.onNodeWithText(context.resources.getString(R.string.stocks_watchlist_count, 3)).assertExists()
    }

    @Test
    fun `at font scale 0_5 a watch row is exactly 64 dp`() {
        content(fontScale = 0.5f) { WatchlistUnderTest() }
        assertEquals(px(64), rowOf("BBCA").height, 1f)
    }

    @Test
    fun `a watch row opens its stock`() {
        var opened = ""
        content { WatchlistUnderTest(onOpen = { opened = it }) }
        rule.onNode(hasClickAction() and hasText("BBRI")).performClick()
        assertEquals("BBRI", opened)
    }

    @Test
    fun `the watchlist paints the block surface behind its rows`() {
        val pixel = blockPixelBehind("watch") { WatchlistUnderTest() }
        assertEquals(block.toArgb(), pixel)
    }

    @Test
    fun `the holdings block paints the block surface, is inset and opens Holdings`() {
        var opened = 0
        val pixel = blockPixelBehind("holdings") { HoldingsCard(holdings, offline = false, onOpen = { opened++ }) }
        assertEquals(block.toArgb(), pixel)
        rule.onNode(hasClickAction()).performClick()
        assertEquals(1, opened)
        assertTrue("the block insets the row", rule.onNode(hasClickAction()).fetchSemanticsNode().boundsInRoot.left >= px(8))
    }

    @Test
    fun `a change is in the gain or loss colour with an arrow beside the sign`() {
        content {
            Box(Modifier.testTag("up")) { ChangeText(StockChanges.percent(1.18)) }
            Box(Modifier.testTag("down")) { ChangeText(StockChanges.percent(-0.48)) }
        }
        val up = StockChanges.percent(1.18)
        val down = StockChanges.percent(-0.48)
        assertEquals(Direction.Up, up.direction)
        assertEquals("gain colour", gain, colourOf(up.text))
        assertEquals("loss colour", loss, colourOf(down.text))
        for ((tag, change) in listOf("up" to up, "down" to down)) {
            val whole = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.width
            val text = rule.onNodeWithText(change.text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.width
            assertTrue("an arrow sits beside the text of $tag: $whole vs $text", whole - text >= px(8))
        }
    }

    @Test
    fun `the brief card is a block row that opens the brief`() {
        var opened = 0
        content { BriefHomeCard(BriefCard.Pending("08:30"), "08:30", Locale.ENGLISH, onOpen = { opened++ }) }
        rule.onNode(hasClickAction()).performClick()
        assertEquals(1, opened)
        val bounds = rule.onNode(hasClickAction()).fetchSemanticsNode().boundsInRoot
        assertTrue("the block insets the row", bounds.left >= px(8))
        assertTrue("a block row is at least 64 dp", bounds.height >= px(64) - 1f)
    }

    @Test
    fun `the screener block paints the surface, keeps its Open button and its title`() {
        var opened = 0
        val pixel = blockPixelBehind("screener") { ScreenerHomeSection(ScreenerState(ScreenerKind.Loading), Locale.ENGLISH, onOpenPage = { opened++ }, onOpenStock = {}) }
        assertEquals(block.toArgb(), pixel)
        rule.onNodeWithText(context.resources.getString(R.string.screener_title), substring = true).assertExists()
        rule.onNode(hasClickAction() and hasText(context.resources.getString(R.string.screener_open))).performClick()
        assertEquals(1, opened)
    }

    @Test
    fun `the alerts row is a block row that opens the alerts`() {
        var opened = 0
        val feed = AlertFeed(items = listOf(StockAlert(seq = 1, id = "a1", kind = "stop", title = "BBCA stop hit", at = "2026-12-30T09:00:00+07:00")))
        val pixel = blockPixelBehind("alerts") { AlertsHomeRow(feed, Locale.ENGLISH, onOpen = { opened++ }) }
        assertEquals(block.toArgb(), pixel)
        rule.onNode(hasClickAction()).performClick()
        assertEquals(1, opened)
        val bounds = rule.onNode(hasClickAction()).fetchSemanticsNode().boundsInRoot
        assertTrue("the block insets the row", bounds.left >= px(8))
        assertTrue("a two-line block row is at least 64 dp", bounds.height >= px(64) - 1f)
    }

    @Test
    fun `the empty watchlist keeps its title, its text and a working Add button`() {
        var added = 0
        val pixel = blockPixelBehind("empty") { EmptyWatchlist(enabled = true, onAdd = { added++ }) }
        assertEquals("the empty watchlist paints the block surface", block.toArgb(), pixel)
        rule.onNodeWithText(context.resources.getString(R.string.stocks_watchlist)).assertExists()
        rule.onNodeWithText(context.resources.getString(R.string.stocks_watchlist_empty)).assertExists()
        rule.onNode(hasClickAction() and hasText(context.resources.getString(R.string.stocks_add_stock))).performClick()
        assertEquals(1, added)
    }

    @Test
    fun `the empty watchlist Add button is disabled when the PC is unreachable`() {
        content { EmptyWatchlist(enabled = false, onAdd = {}) }
        rule.onNode(hasClickAction() and hasText(context.resources.getString(R.string.stocks_add_stock))).assertIsNotEnabled()
    }

    @Test
    fun `no holdings is a titled block row that adds a holding`() {
        var added = 0
        content { NoHoldingsRow(enabled = true, onAdd = { added++ }) }
        rule.onNodeWithText(context.resources.getString(R.string.stocks_holdings)).assertExists()
        rule.onNode(hasClickAction()).performClick()
        assertEquals(1, added)
        assertTrue("a block row is at least 56 dp", rule.onNode(hasClickAction()).fetchSemanticsNode().boundsInRoot.height >= px(56) - 1f)
    }

    @Test
    fun `a quiet loading row is one 56 dp block row`() {
        content { Box(Modifier.testTag("quiet")) { QuietRow("Loading") } }
        rule.onNodeWithText("Loading").assertExists()
        assertEquals(px(56), rule.onNodeWithTag("quiet").fetchSemanticsNode().size.height.toFloat(), 1f)
    }

    @Test
    fun `a live watch row draws its sparkline and its change in the gain colour`() {
        val up = StockChanges.quote(quotes.quotes.first { it.code == "BBCA" })
        val (image, _) = drawn("watch") { WatchlistUnderTest() }
        assertEquals("a live change is not drawn muted", gain, colourOf(up.text))
        val change = rule.onNodeWithText(up.text, useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
        val row = rule.onNode(hasClickAction() and hasText("BBCA")).fetchSemanticsNode().boundsInWindow
        // The sparkline sits left of the 112 dp price column, 12 dp apart, 64 dp wide.
        val right = change.right - px(112) - px(12)
        var lit = 0
        for (x in (right - px(64)).toInt() until right.toInt()) for (y in row.top.toInt() until row.bottom.toInt()) {
            val c = Color(image.getPixel(x, y))
            if (kotlin.math.abs(c.red - gain.red) < 0.1f && kotlin.math.abs(c.green - gain.green) < 0.1f && kotlin.math.abs(c.blue - gain.blue) < 0.1f) lit++
        }
        assertTrue("the sparkline is drawn in the gain colour: $lit pixels", lit >= 5)
    }

    @Test
    fun `the news card, the list gap, the home titles and the holdings chevron are in their own functions (source pins, the list is lazy)`() {
        val home = PcUi.source("ui/stocks/StocksHome.kt")
        assertTrue("the news card is a Block", slice(home, "private fun NewsCard").contains("Block(modifier = Modifier.width(NEWS_CARD_WIDTH)"))
        assertTrue("the list keeps the block gap", home.substringAfter("LazyColumn(").substringBefore("TBA2").contains("Arrangement.spacedBy(Spacing.blockGap)"))
        val body = home.substringAfter("fun StocksHomeBody").substringBefore("private fun BlockItem")
        assertTrue("the loading watchlist keeps its title", body.substringAfter("watch == null ->").substringBefore("watch.isEmpty()").contains("R.string.stocks_watchlist)"))
        assertTrue("the loading holdings keep their title", body.substringAfter("holdings == null ->").substringBefore("holdings.holdings.isEmpty()").contains("R.string.stocks_holdings)"))
        assertTrue("the holdings block has a chevron", slice(home, "fun HoldingsCard").contains("R.drawable.ic_chevron_right"))
    }
}
