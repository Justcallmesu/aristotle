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
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.test.core.app.ApplicationProvider
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.Network
import io.github.justcallmesu.aristotle.data.ServerEndpoint
import io.github.justcallmesu.aristotle.data.stocks.ScreenerBody
import io.github.justcallmesu.aristotle.data.stocks.ScreenerKind
import io.github.justcallmesu.aristotle.data.stocks.ScreenerMode
import io.github.justcallmesu.aristotle.data.stocks.ScreenerRow
import io.github.justcallmesu.aristotle.data.stocks.ScreenerScan
import io.github.justcallmesu.aristotle.data.stocks.ScreenerSetup
import io.github.justcallmesu.aristotle.data.stocks.ScreenerState
import io.github.justcallmesu.aristotle.data.stocks.ScreenerUniverse
import io.github.justcallmesu.aristotle.data.stocks.SetupFilter
import io.github.justcallmesu.aristotle.data.stocks.StocksError
import io.github.justcallmesu.aristotle.testutil.registeredFirst
import io.github.justcallmesu.aristotle.ui.pcs.PcUi
import io.github.justcallmesu.aristotle.ui.theme.AristotleSurfaces
import io.github.justcallmesu.aristotle.ui.theme.AristotleTheme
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

/** W2e2: the Screener page sits in Blocks on the page slot, like Stocks Home, the stock detail, Alerts and the track record. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenerBlocksUiTest {
    val rule = createComposeRule()

    @get:Rule
    val ordered = registeredFirst(rule)

    private var density = 1f
    private var block = Color.Unspecified
    private val context: Context = ApplicationProvider.getApplicationContext()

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

    /** The block surface is behind the node of [text], 2 dp inside the block's left edge (the slot's 8 dp gutter, then the block). */
    private fun assertOnBlock(image: Bitmap, slot: Rect, text: String) {
        val node = rule.onNodeWithText(text, substring = true, useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
        assertEquals("the block surface is behind \"$text\"", block.toArgb(), image.getPixel((slot.left + px(10)).toInt(), node.center.y.toInt()))
    }

    private fun boundsOf(text: String) = rule.onNodeWithText(text, substring = true, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun clickable(text: String) = rule.onNode(hasClickAction() and hasText(text))

    private fun rowOf(code: String) = rule.onNode(hasClickAction() and hasContentDescription(code, substring = true))

    private fun candidate(code: String, name: String, setup: String = ScreenerSetup.BREAKOUT, dir: String = ScreenerSetup.UP) = ScreenerRow(
        code = code, name = name, price = 9850, changePct = 1.2, score = 5.2, setups = listOf(ScreenerSetup(id = setup, dir = dir)),
    )

    private val candidates = listOf(candidate("BBCA", "Bank Central Asia"), candidate("ASII", "Astra International"))
    private val flags = listOf(ScreenerRow(code = "TLKM", name = "Telkom Indonesia", price = 3200, changePct = -1.4, inWatchlist = true, setups = listOf(ScreenerSetup(id = ScreenerSetup.GAP, dir = ScreenerSetup.DOWN))))

    private val body = ScreenerBody(
        mode = "intraday",
        sessionDate = "2026-12-30",
        dataAsOf = "2026-12-30T10:35:00+07:00",
        universe = ScreenerUniverse(count = 80),
        scan = ScreenerScan(lastRun = "2026-12-30T10:45:00+07:00", nextRun = "2026-12-30T11:00:00+07:00", codesOk = 80),
        candidates = candidates,
        flags = flags,
    )
    private val listed = ScreenerState(ScreenerKind.List, body)

    @Composable
    private fun Page(
        screen: ScreenerState,
        filter: SetupFilter = SetupFilter.All,
        problem: StocksError? = null,
        onOpenStock: (String) -> Unit = {},
        onOpenSettings: () -> Unit = {},
    ) {
        ScreenerPageBody(screen, filter, settings = null, problem = problem, locale = Locale.ENGLISH, onOpenStock = onOpenStock, onOpenSettings = onOpenSettings)
    }

    private val settingsLabel get() = string(R.string.screener_settings)

    @Test
    fun `candidates and flags are two titled blocks with their rows inside, text at 28 dp`() {
        val (image, slot) = drawn("page") { Page(listed) }
        val titles = listOf(string(R.string.screener_candidates, 2), string(R.string.screener_bearish, 1))
        titles.forEach { title ->
            val node = rule.onNodeWithText(title, useUnmergedTree = true).fetchSemanticsNode()
            assertTrue("\"$title\" is a heading", node.config.contains(SemanticsProperties.Heading))
            assertEquals("\"$title\" starts at 28 dp", px(28), node.boundsInRoot.left, 1f)
            assertOnBlock(image, slot, title)
        }
        listOf("BBCA", "ASII", "TLKM").forEach { code ->
            assertEquals("$code starts at 28 dp", px(28), boundsOf(code).left, 1f)
            assertOnBlock(image, slot, code)
            assertTrue("$code is below the title above it", boundsOf(code).top >= boundsOf(titles[0]).bottom)
        }
        assertTrue("the flags title is under the last candidate", boundsOf(titles[1]).top >= boundsOf("ASII").bottom)
        val first = rowOf("BBCA").fetchSemanticsNode().boundsInRoot
        val second = rowOf("ASII").fetchSemanticsNode().boundsInRoot
        assertTrue("a row is at least 64 dp: $first", first.height >= px(64) - 1f)
        assertEquals("rows of one block touch", first.bottom, second.top, 1f)
    }

    @Test
    fun `the bearish note is the last row of the flags block`() {
        val note = string(R.string.screener_bearish_note)
        val (image, slot) = drawn("page") { Page(listed) }
        assertOnBlock(image, slot, note)
        assertEquals(px(28), boundsOf(note).left, 1f)
        assertTrue("the note is under the flag row", boundsOf(note).top >= boundsOf("TLKM").bottom)
    }

    @Test
    fun `a row is one merged button, keeps its words and a score for candidates only`() {
        content { Page(listed) }
        val node = rowOf("BBCA").fetchSemanticsNode()
        assertEquals(Role.Button, node.config.getOrNull(SemanticsProperties.Role))
        val spoken = node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().joinToString(" ")
        assertTrue("code, name and score read as one stop: $spoken", spoken.contains("Bank Central Asia") && spoken.contains(string(R.string.screener_row_score, "5,2")))
        val flag = rowOf("TLKM").fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().joinToString(" ")
        assertFalse("a flag has no score: $flag", flag.contains(string(R.string.screener_row_score, "0,0")))
        assertTrue("a flag says it is on the watchlist: $flag", flag.contains(string(R.string.screener_on_watchlist)))
    }

    @Test
    fun `a row tap opens its stock`() {
        val opened = mutableListOf<String>()
        content { Page(listed, onOpenStock = { opened += it }) }
        rowOf("ASII").performClick()
        rowOf("TLKM").performClick()
        assertEquals(listOf("ASII", "TLKM"), opened)
    }

    @Test
    fun `a filter with no match is a state block, no Settings button, and the footer stays`() {
        val title = string(R.string.screener_nothing_filter)
        val (image, slot) = drawn("page") { Page(listed, filter = SetupFilter.Rsi) }
        assertOnBlock(image, slot, title)
        assertEquals(px(28), boundsOf(title).left, 1f)
        assertEquals(px(28), boundsOf(string(R.string.screener_nothing_filter_body)).left, 1f)
        assertTrue("no Settings button here", rule.onAllNodes(hasClickAction() and hasText(settingsLabel)).fetchSemanticsNodes().isEmpty())
        assertOnBlock(image, slot, string(R.string.screener_change_settings))
    }

    @Test
    fun `building is a state block with a working Settings button inside the block`() {
        var opened = 0
        val building = ScreenerState(ScreenerKind.NoBars, ScreenerBody(universe = ScreenerUniverse(count = 80)))
        val title = string(R.string.screener_building)
        val (image, slot) = drawn("building") { Page(building, onOpenSettings = { opened++ }) }
        assertOnBlock(image, slot, title)
        assertEquals(px(28), boundsOf(title).left, 1f)
        assertOnBlock(image, slot, settingsLabel)
        assertEquals("the button starts at 28 dp, inside the block", px(28), clickable(settingsLabel).fetchSemanticsNode().boundsInRoot.left, 1f)
        rule.onNodeWithText(string(R.string.screener_building_page, 80, "16:20")).assertExists()
        clickable(settingsLabel).performClick()
        assertEquals(1, opened)
    }

    @Test
    fun `nothing matched is a state block with a working Settings button`() {
        var opened = 0
        val none = ScreenerState(ScreenerKind.Empty, ScreenerBody(universe = ScreenerUniverse(count = 80), scan = ScreenerScan(codesOk = 80, lastRun = "2026-12-30T10:45:00+07:00"), sessionDate = "2026-12-30"))
        val (image, slot) = drawn("none") { Page(none, onOpenSettings = { opened++ }) }
        assertOnBlock(image, slot, string(R.string.screener_none))
        assertOnBlock(image, slot, settingsLabel)
        clickable(settingsLabel).performClick()
        assertEquals(1, opened)
    }

    @Test
    fun `no scan yet is a state block without a button`() {
        val title = string(R.string.screener_no_scan)
        val (image, slot) = drawn("noscan") { Page(ScreenerState(ScreenerKind.NoScanYet, ScreenerBody())) }
        assertOnBlock(image, slot, title)
        assertEquals(px(28), boundsOf(title).left, 1f)
        assertTrue(rule.onAllNodes(hasClickAction() and hasText(settingsLabel)).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `loading is one quiet row in a block at 28 dp`() {
        val loading = string(R.string.stocks_loading)
        val (image, slot) = drawn("loading") { Page(ScreenerState(ScreenerKind.Loading)) }
        assertOnBlock(image, slot, loading)
        assertEquals(px(28), boundsOf(loading).left, 1f)
    }

    @Test
    fun `not loaded is one quiet row in a block at 28 dp`() {
        val notLoaded = string(R.string.stocks_not_loaded)
        val (image, slot) = drawn("notloaded") { Page(ScreenerState(ScreenerKind.NotLoaded)) }
        assertOnBlock(image, slot, notLoaded)
        assertEquals(px(28), boundsOf(notLoaded).left, 1f)
    }

    @Test
    fun `the footer is a block with its scan note and a working settings link`() {
        var opened = 0
        val note = string(R.string.screener_foot_intraday, "10:35")
        val (image, slot) = drawn("page") { Page(listed, onOpenSettings = { opened++ }) }
        assertOnBlock(image, slot, note)
        assertEquals(px(28), boundsOf(note).left, 1f)
        assertOnBlock(image, slot, string(R.string.screener_change_settings))
        assertTrue("the link is under the note", boundsOf(string(R.string.screener_change_settings)).top >= boundsOf(note).bottom - 1f)
        clickable(string(R.string.screener_change_settings)).performClick()
        assertEquals(1, opened)
    }

    @Test
    fun `loading with a problem shows the error text, not Loading`() {
        val error = StocksError.BadAnswer
        val text = string(R.string.stocks_error_bad_answer)
        val (image, slot) = drawn("loadingproblem") { Page(ScreenerState(ScreenerKind.Loading), problem = error) }
        assertOnBlock(image, slot, text)
        assertTrue("Loading is not shown", rule.onAllNodesWithText(string(R.string.stocks_loading)).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `nothing matched with flags shows the state block, the flags block and the footer`() {
        val none = ScreenerState(ScreenerKind.Empty, body.copy(candidates = emptyList()))
        val (image, slot) = drawn("noneflags") { Page(none) }
        assertOnBlock(image, slot, string(R.string.screener_none))
        assertOnBlock(image, slot, string(R.string.screener_bearish, 1))
        assertOnBlock(image, slot, "TLKM")
        assertOnBlock(image, slot, string(R.string.screener_change_settings))
        assertTrue("the flags block is under the state block", boundsOf(string(R.string.screener_bearish, 1)).top >= boundsOf(string(R.string.screener_none)).bottom)
    }

    @Test
    fun `the partial-scan note is a quiet block, not a pill`() {
        val text = context.resources.getQuantityString(R.plurals.screener_partial, 3, 3)
        val (image, slot) = drawn("partial") { QuietBlock(text) }
        assertOnBlock(image, slot, text)
        assertEquals(px(28), boundsOf(text).left, 1f)
        assertTrue("the block is more than 56 dp high, so its corners are not a stadium: ${slot.height}", slot.height - px(6) > px(56))
    }

    @Test
    fun `the stale notice is a block on the slot with its words on the 58 dp line and a working Scan now`() {
        var scans = 0
        val text = "Yahoo refused the last scan. This is the list from 10:45."
        val state = ScreenerUiState(link = LinkState.Online("pc1", ServerEndpoint("192.168.1.61", 8760, Network.Lan), 1))
        val (image, slot) = drawn("stale") { StaleNotice(text, state, onScan = { scans++ }) }
        assertOnBlock(image, slot, text)
        assertEquals("28 dp icon start + 18 dp icon + 12 dp gap", px(28 + 18 + 12), boundsOf(text).left, 1f)
        clickable(string(R.string.screener_scan_now)).performClick()
        assertEquals(1, scans)
    }

    @Test
    fun `a one-line stale notice is a block taller than 56 dp, not a stadium`() {
        val state = ScreenerUiState(link = LinkState.Online("pc1", ServerEndpoint("192.168.1.61", 8760, Network.Lan), 1))
        val (_, slot) = drawn("stale1") { StaleNotice("Scan failed.", state, onScan = {}) }
        val words = boundsOf("Scan failed.")
        assertTrue("the words are one line: ${words.height}", words.height < px(30))
        assertTrue("the block is more than 56 dp high: ${slot.height}", slot.height - px(6) > px(56))
    }

    @Test
    fun `mode and filter share one block and keep every option, selected state and click`() {
        val modes = mutableListOf<ScreenerMode>()
        val filters = mutableListOf<SetupFilter>()
        val (image, slot) = drawn("choices") { ChoiceBlock(ScreenerMode.Intraday, { modes += it }, SetupFilter.Breakout, { filters += it }) }
        val today = clickable(string(R.string.screener_today))
        assertOnBlock(image, slot, string(R.string.screener_today))
        assertEquals("the mode choice starts at 28 dp", px(28), today.fetchSemanticsNode().boundsInRoot.left, 1f)
        assertEquals(true, today.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Selected))
        assertEquals(false, clickable(string(R.string.screener_last_close)).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Selected))
        clickable(string(R.string.screener_last_close)).performClick()
        assertEquals(listOf(ScreenerMode.Eod), modes)

        val all = clickable(string(R.string.screener_filter_all))
        assertOnBlock(image, slot, string(R.string.screener_filter_all))
        assertEquals("the first chip starts at 28 dp", px(28), all.fetchSemanticsNode().boundsInRoot.left, 1f)
        assertEquals(false, all.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Selected))
        assertEquals(true, clickable(string(R.string.screener_filter_breakout)).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Selected))
        assertEquals(Role.RadioButton, all.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
        val labels = listOf(
            SetupFilter.All to R.string.screener_filter_all, SetupFilter.Breakout to R.string.screener_filter_breakout, SetupFilter.Volume to R.string.screener_filter_volume,
            SetupFilter.Ma to R.string.screener_filter_ma, SetupFilter.Rsi to R.string.screener_filter_rsi, SetupFilter.Gap to R.string.screener_filter_gap,
        )
        labels.forEach { (filter, label) ->
            rule.onNode(hasScrollAction()).performScrollToNode(hasText(string(label)))
            clickable(string(label)).performClick()
            assertEquals(filter, filters.last())
        }
        assertEquals(labels.map { it.first }, filters)
    }

    @Test
    fun `the Stocks Home screener block is as it was`() {
        var opened = 0
        val tapped = mutableListOf<String>()
        val (image, slot) = drawn("home") { ScreenerHomeSection(listed, Locale.ENGLISH, onOpenPage = { opened++ }, onOpenStock = { tapped += it }) }
        assertEquals("the home block is not on the page slot, rows at 20 dp", px(20), boundsOf("BBCA").left, 1f)
        assertEquals(block.toArgb(), image.getPixel((slot.left + px(4)).toInt(), boundsOf("BBCA").center.y.toInt()))
        rowOf("BBCA").performClick()
        assertEquals(listOf("BBCA"), tapped)
        clickable(string(R.string.screener_see_all, 2)).performClick()
        assertEquals(1, opened)
    }

    @Test
    fun `the screen puts each part in a block slot and wires its callbacks (source pins, one statement each, the screen needs a live ViewModel)`() {
        val src = PcUi.source("ui/stocks/ScreenerScreen.kt")
        fun statement(start: String) = src.substringAfter(start).substringBefore("\n")
        assertTrue("partial note is a block", statement("if (screen.failedCodes > 0)").contains("QuietBlock(pluralStringResource(R.plurals.screener_partial, screen.failedCodes, screen.failedCodes))"))
        assertTrue("offline line is in a block, Retry is the ViewModel's", statement("if (screen.offline) {\n").contains("BlockSlot { Block(modifier = Modifier.fillMaxWidth()) { OfflineLine(state.link, screen, viewModel::retry) } }"))
        assertTrue("stale notice is a block of its own, Scan now is the ViewModel's", statement("} else if (screen.stale) {\n").contains("StaleNotice(whyLine(screen).orEmpty(), state, onScan = viewModel::scanNow)"))
        assertTrue("mode and filter are one block wired to the ViewModel", statement("if (screen.kind != ScreenerKind.NoBars)").contains("ChoiceBlock(state.shownMode, viewModel::selectMode, state.filter, viewModel::setFilter)"))
        assertTrue("pull to refresh reads", statement("PullToRefreshBox(").contains("onRefresh = viewModel::refresh"))
        assertTrue("the body gets the callbacks", statement("item(key = \"body\")").contains("ScreenerPageBody(screen, state.filter, state.settings, state.problem, locale, onOpenStock, onOpenSettings)"))
        assertTrue("the gear opens the settings", src.contains("IconButton(onClick = onOpenSettings, colors = icons)"))
        assertTrue("the menu scans", statement("ScanMenu(state, ").contains("viewModel::scanNow"))
        assertFalse("no section header outside a block", src.contains("SectionHeader"))
    }
}
