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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.test.core.app.ApplicationProvider
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.stocks.HoldingRow
import io.github.justcallmesu.aristotle.data.stocks.HoldingsBody
import io.github.justcallmesu.aristotle.data.stocks.HoldingsTotal
import io.github.justcallmesu.aristotle.data.stocks.NewsDay
import io.github.justcallmesu.aristotle.data.stocks.NewsFilter
import io.github.justcallmesu.aristotle.data.stocks.NewsItem
import io.github.justcallmesu.aristotle.data.stocks.SetupLabel
import io.github.justcallmesu.aristotle.data.stocks.StockChanges
import io.github.justcallmesu.aristotle.data.stocks.StockFormat
import io.github.justcallmesu.aristotle.data.stocks.StockTimes
import io.github.justcallmesu.aristotle.testutil.registeredFirst
import io.github.justcallmesu.aristotle.ui.pcs.PcUi
import io.github.justcallmesu.aristotle.ui.theme.AristotleSurfaces
import io.github.justcallmesu.aristotle.ui.theme.AristotleTheme
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/** W2e4: the Holdings and News pages sit in Blocks on the page slot, like the other Stocks pages; every text and click stays. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StocksPagesBlocksUiTest {
    val rule = createComposeRule()

    @get:Rule
    val ordered = registeredFirst(rule)

    private var density = 1f
    private var block = Color.Unspecified
    private var onSurface = Color.Unspecified
    private var variant = Color.Unspecified
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun px(dp: Int): Float = dp * density

    private fun string(id: Int, vararg args: Any) = context.resources.getString(id, *args)

    private fun content(body: @Composable () -> Unit) {
        rule.setContent {
            AristotleTheme(darkTheme = false) {
                density = LocalDensity.current.density
                block = AristotleSurfaces.block
                onSurface = MaterialTheme.colorScheme.onSurface
                variant = MaterialTheme.colorScheme.onSurfaceVariant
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

    /** The colour a Text was laid out with; Robolectric exposes it through the layout result. */
    private fun colorOf(text: String): Color {
        val layouts = mutableListOf<TextLayoutResult>()
        nodeOf(text).config[SemanticsActions.GetTextLayoutResult].action!!(layouts)
        return layouts.first().layoutInput.style.color
    }

    /** The block surface is behind [text], 2 dp inside the block's left edge (the slot's 8 dp gutter, then the block), and the text starts at 28 dp. */
    private fun assertInBlock(image: Bitmap, slot: Rect, text: String) {
        val node = nodeOf(text)
        assertEquals("the block surface is behind \"$text\"", block.toArgb(), image.getPixel((slot.left + px(10)).toInt(), node.boundsInWindow.center.y.toInt()))
        assertEquals("\"$text\" starts at 28 dp", px(28), node.boundsInRoot.left, 1f)
    }

    private fun assertHeading(text: String) = assertTrue("\"$text\" is a heading", nodeOf(text).config.contains(SemanticsProperties.Heading))

    private fun holding(code: String, lots: Long, value: Long, stale: Boolean = false) = HoldingRow(
        code = code, lots = lots, avgPrice = 9150.0, price = 9850, cost = 18_300_000, value = value, pl = 1_400_000, plPct = 7.6, today = 120_000, stale = stale,
    )

    private val bbca = holding("BBCA", 20, 19_700_000)
    private val tlkm = holding("TLKM", 10, 3_200_000)
    private val body = HoldingsBody(
        at = "2026-12-30T10:40:00+07:00",
        holdings = listOf(tlkm, bbca),
        total = HoldingsTotal(cost = 21_500_000, value = 22_900_000, pl = 1_400_000, plPct = 6.5, today = 120_000),
    )

    @Test
    fun `the summary is one block with value, P and L, today and the fee rule at 28 dp`() {
        val (image, slot) = drawn("summary") { HoldingsSummary(body, null, offline = false) }
        val rule28 = string(R.string.stocks_fee_rule, StockFormat.rupiah(21_500_000), StockFormat.fee(0.15), StockFormat.fee(0.25))
        listOf(string(R.string.stocks_value), StockFormat.rupiah(22_900_000), string(R.string.stocks_pl_after_fees), rule28)
            .forEach { assertInBlock(image, slot, it) }
        val today = boundsOf(string(R.string.stocks_today))
        assertTrue("Today sits beside P/L after fees", today.left > boundsOf(string(R.string.stocks_pl_after_fees)).right && today.top == boundsOf(string(R.string.stocks_pl_after_fees)).top)
        val order = listOf(string(R.string.stocks_value), StockFormat.rupiah(22_900_000), string(R.string.stocks_pl_after_fees), rule28).map { boundsOf(it).top }
        assertEquals("label, value, P/L, fee rule in this order", order.sorted(), order)
    }

    @Test
    fun `By value is a titled block with the rows inside at 28 dp, and a row tap opens its code`() {
        val opened = mutableListOf<String>()
        val title = string(R.string.stocks_by_value)
        val (image, slot) = drawn("rows") { HoldingsByValue(body.byValue, false, { if (it == "BBCA") listOf(SetupLabel.Ara) else emptyList() }, false, Locale.ENGLISH) { opened += it } }
        assertInBlock(image, slot, title)
        assertHeading(title)
        listOf("BBCA", "TLKM", StockFormat.rupiah(19_700_000)).forEach { assertTrue("$it is on the block", nodeOf(it).boundsInRoot.left >= px(28) - 1f) }
        assertInBlock(image, slot, "BBCA")
        assertInBlock(image, slot, string(R.string.stocks_lots_avg, StockFormat.number(20), StockFormat.price(9150.0)))
        assertTrue("the title is above the first row", boundsOf(title).bottom <= boundsOf("BBCA").top)
        assertTrue("rows by value: BBCA above TLKM", boundsOf("BBCA").top < boundsOf("TLKM").top)
        val row = rule.onNode(hasClickAction() and hasContentDescription("BBCA", substring = true))
        assertEquals(Role.Button, row.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
        val up = string(R.string.stocks_change_up, StockChanges.profit(1_400_000, 7.6).text.removePrefix("+"))
        val described = string(R.string.stocks_holding_description, "BBCA", StockFormat.number(20), StockFormat.rupiah(19_700_000), up)
        assertEquals(
            "one stop that reads exactly the description and the spoken labels, nothing a child adds",
            listOf("$described. ${string(R.string.screener_say_ara)}"),
            row.fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription),
        )
        val plain = string(R.string.stocks_holding_description, "TLKM", StockFormat.number(10), StockFormat.rupiah(3_200_000), up)
        assertEquals(listOf(plain), rule.onNode(hasClickAction() and hasContentDescription("TLKM", substring = true)).fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription))
        row.performClick()
        assertEquals(listOf("BBCA"), opened)
    }

    @Test
    fun `a holding row is at least 64 dp and sits inside the block gutter`() {
        content { HoldingsByValue(body.byValue, false, { emptyList() }, false, Locale.ENGLISH) {} }
        val row = rule.onNode(hasClickAction() and hasContentDescription("TLKM", substring = true)).fetchSemanticsNode().boundsInRoot
        assertTrue("a row is at least 64 dp: ${row.height}", row.height >= px(64) - 1f)
        assertTrue("the row sits inside the block's gutter", row.left >= px(16) - 1f)
    }

    private val staleBody = body.copy(holdings = listOf(tlkm.copy(stale = true), bbca))

    @Test
    fun `a holding value is in the normal colour online and muted for a stale row`() {
        content { HoldingsByValue(staleBody.byValue, false, { emptyList() }, false, Locale.ENGLISH) {} }
        assertEquals("a fresh row", onSurface, colorOf(StockFormat.rupiah(19_700_000)))
        assertEquals("a stale row", variant, colorOf(StockFormat.rupiah(3_200_000)))
    }

    @Test
    fun `every holding value is muted when offline`() {
        content { HoldingsByValue(body.byValue, true, { emptyList() }, false, Locale.ENGLISH) {} }
        assertEquals(variant, colorOf(StockFormat.rupiah(19_700_000)))
        assertEquals(variant, colorOf(StockFormat.rupiah(3_200_000)))
    }

    @Test
    fun `the summary value is muted when offline or when any holding is stale, normal otherwise`() {
        val total = StockFormat.rupiah(22_900_000)
        var case by mutableStateOf(0)
        content { HoldingsSummary(if (case == 1) staleBody else body, null, offline = case == 2) }
        assertEquals("fresh and online", onSurface, colorOf(total))
        rule.runOnUiThread { case = 1 }
        rule.waitForIdle()
        assertEquals("one stale holding", variant, colorOf(total))
        rule.runOnUiThread { case = 2 }
        rule.waitForIdle()
        assertEquals("offline", variant, colorOf(total))
    }

    private fun item(id: String, title: String, codes: List<String> = emptyList()) =
        NewsItem(id = id, source = "cnbc", title = title, link = "https://example.com/$id", publishedAt = "2020-01-06T09:15:00+07:00", codes = codes)

    private val day = NewsDay(
        LocalDate.of(2020, 1, 6),
        listOf(item("1", "BI holds its rate", listOf("BBRI")), item("2", "Oil slips on supply news")),
    )

    @Test
    fun `a news row is one clickable node reading its meta line and headline, the ticker chip is its own node`() {
        var meta = ""
        content {
            meta = newsMeta(day.items[0], Locale.ENGLISH)
            NewsDayBlock(day, StocksUiState(), Locale.ENGLISH, onOpenLink = {}, onStock = {})
        }
        val row = rule.onNode(hasClickAction() and hasText("BI holds its rate")).fetchSemanticsNode()
        val rowText = row.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        assertEquals("the merged row reads the meta line, then the headline, and no chip text", listOf(meta, "BI holds its rate"), rowText)
        val chip = rule.onNode(hasClickAction() and hasContentDescription("BBRI", substring = true)).fetchSemanticsNode()
        assertTrue("the chip is a separate clickable node", chip.id != row.id)
    }

    @Test
    fun `the chips are a selectable group`() {
        content { NewsFilterBlock(NewsFilter.All, emptyList()) {} }
        var node = rule.onNode(hasClickAction() and hasText(string(R.string.stocks_filter_all))).fetchSemanticsNode().parent
        while (node != null && !node.config.contains(SemanticsProperties.SelectableGroup)) node = node.parent
        assertTrue("an ancestor of the chips is the selectable group", node != null)
    }

    @Test
    fun `only the selected chip shows the check icon, it is wider than the same chip unselected`() {
        var selected by mutableStateOf(NewsFilter.All)
        content { NewsFilterBlock(selected, emptyList()) {} }
        fun width(filter: Int) = rule.onNode(hasClickAction() and hasText(string(filter))).fetchSemanticsNode().boundsInRoot.width
        val allSelected = width(R.string.stocks_filter_all)
        val watchUnselected = width(R.string.stocks_filter_watchlist)
        rule.runOnUiThread { selected = NewsFilter.Watchlist }
        rule.waitForIdle()
        val allUnselected = width(R.string.stocks_filter_all)
        val watchSelected = width(R.string.stocks_filter_watchlist)
        assertTrue("All: $allSelected selected, $allUnselected not", allSelected > allUnselected)
        assertTrue("Watchlist: $watchSelected selected, $watchUnselected not", watchSelected > watchUnselected)
    }

    @Test
    fun `the filter chips are one block with the selected chip checked and the radio role`() {
        val picked = mutableListOf<NewsFilter>()
        val (image, slot) = drawn("chips") { NewsFilterBlock(NewsFilter.Watchlist, emptyList()) { picked += it } }
        val all = string(R.string.stocks_filter_all)
        val watch = string(R.string.stocks_filter_watchlist)
        val holdings = string(R.string.stocks_filter_holdings)
        listOf(all, watch, holdings).forEach { text ->
            assertEquals("the block surface is behind \"$text\"", block.toArgb(), image.getPixel((slot.left + px(10)).toInt(), nodeOf(text).boundsInWindow.center.y.toInt()))
            assertEquals(Role.RadioButton, rule.onNode(hasClickAction() and hasText(text)).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
        }
        assertEquals(true, rule.onNode(hasClickAction() and hasText(watch)).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Selected))
        assertEquals(false, rule.onNode(hasClickAction() and hasText(all)).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Selected))
        assertTrue("the chips are 28 dp from the screen", boundsOf(all).left >= px(28) - 1f)
        assertTrue("the chips block is at least 56 dp high, not a stadium: ${slot.height}", slot.height - px(6) >= px(56))
        rule.onNode(hasClickAction() and hasText(holdings)).performClick()
        assertEquals(listOf(NewsFilter.Holdings), picked)
    }

    @Test
    fun `the failing-sources line is in the chips block under the chips`() {
        val line = string(R.string.stocks_news_source_failed, sourceName("cnbc"))
        val (image, slot) = drawn("chips") { NewsFilterBlock(NewsFilter.All, listOf("cnbc")) {} }
        assertInBlock(image, slot, line)
        assertTrue("the line is under the chips", boundsOf(line).top >= boundsOf(string(R.string.stocks_filter_all)).bottom - 1f)
    }

    @Test
    fun `a day is a titled block with its items as rows, an item tap opens the link and a chip opens the stock`() {
        val links = mutableListOf<String>()
        val stocks = mutableListOf<String>()
        val label = StockTimes.day(day.date!!, Locale.ENGLISH)
        val (image, slot) = drawn("day") { NewsDayBlock(day, StocksUiState(), Locale.ENGLISH, onOpenLink = { links += it }, onStock = { stocks += it }) }
        assertInBlock(image, slot, label)
        assertHeading(label)
        day.items.forEach { assertInBlock(image, slot, it.title) }
        assertTrue("the label is above the first headline", boundsOf(label).bottom <= boundsOf("BI holds its rate").top)
        assertTrue("headlines in feed order", boundsOf("BI holds its rate").top < boundsOf("Oil slips on supply news").top)
        val row = rule.onNode(hasClickAction() and hasText("Oil slips on supply news"))
        assertEquals(Role.Button, row.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
        row.performClick()
        assertEquals(listOf("https://example.com/2"), links)
        rule.onNode(hasClickAction() and hasContentDescription("BBRI", substring = true)).performClick()
        assertEquals(listOf("BBRI"), stocks)
        assertEquals("the chip tap does not open the link", listOf("https://example.com/2"), links)
    }

    @Test
    fun `a quiet line is a block of at least 56 dp, not a stadium`() {
        val text = string(R.string.stocks_not_loaded)
        val (image, slot) = drawn("quiet") { QuietBlock(text) }
        assertInBlock(image, slot, text)
        assertTrue("the block is at least 56 dp high: ${slot.height}", slot.height - px(6) >= px(56))
    }

    @Test
    fun `the screens put each part in a block and keep their wiring (source pins, one statement each, the screens need a live ViewModel)`() {
        val src = PcUi.source("ui/stocks/StocksPages.kt")
        fun statement(start: String) = start + src.substringAfter(start).substringBefore("\n")
        assertTrue("loading is a quiet block", statement("holdings == null -> item(key = \"state\") {").contains("QuietBlock("))
        assertTrue("no holdings is a quiet block", statement("holdings.holdings.isEmpty() -> item(key = \"state\") {").contains("QuietBlock("))
        assertTrue("the summary is an item", statement("item(key = \"summary\") {").contains("HoldingsSummary(holdings, state.fees, muted)"))
        assertTrue("the rows open the edit sheet", statement("item(key = \"rows\") {\n").contains("onOpen = viewModel::editHolding)"))
        assertTrue("the rows are muted when offline", statement("item(key = \"rows\") {\n").contains("muted || screen?.labelsMuted == true"))
        assertTrue("the list keeps the FAB clearance", statement("LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = ").contains("FAB_CLEARANCE))"))
        assertTrue("the FAB adds a holding, only when reachable", src.contains("            if (state.reachable) {\n                ExtendedFloatingActionButton(\n                    onClick = viewModel::addHolding,\n"))
        assertTrue("the filter block sets the filter", statement("NewsFilterBlock(state.newsFilter, ").contains("viewModel::setNewsFilter)"))
        assertTrue("the failing sources come from the feed", statement("NewsFilterBlock(state.newsFilter, ").contains("NewsLists.failing(it.sources)"))
        assertTrue("the loading and failed line is a quiet block", statement("news == null -> item(key = \"state\") {\n").contains("QuietBlock("))
        assertTrue("the empty and none-matched line is a quiet block", statement("items.isNullOrEmpty() -> item(key = \"state\") {").contains("QuietBlock("))
        assertTrue("a day is one block item that opens links and stocks", statement("item(key = \"day-\${day.date}\") {").contains("NewsDayBlock(day, state, locale, onOpenLink = openLink, onStock = onOpenStock)"))
        listOf("QuietLine(", "SectionHeader(", "HorizontalDivider(", "GroupedRows(").forEach { assertFalse("no $it left", src.contains(it)) }
    }
}
