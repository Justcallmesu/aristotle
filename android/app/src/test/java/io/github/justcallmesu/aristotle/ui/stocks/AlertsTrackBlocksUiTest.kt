package io.github.justcallmesu.aristotle.ui.stocks

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentDialog
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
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
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.test.core.app.ApplicationProvider
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.stocks.StockAlert
import io.github.justcallmesu.aristotle.data.stocks.StockOpen
import io.github.justcallmesu.aristotle.data.stocks.TrackFilters
import io.github.justcallmesu.aristotle.data.stocks.TrackOptions
import io.github.justcallmesu.aristotle.data.stocks.Verdict
import io.github.justcallmesu.aristotle.data.stocks.VerdictRecord
import io.github.justcallmesu.aristotle.testutil.registeredFirst
import io.github.justcallmesu.aristotle.ui.pcs.PcUi
import io.github.justcallmesu.aristotle.ui.settings.RowGroup
import io.github.justcallmesu.aristotle.ui.settings.SettingRowLayout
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

/** W2e1: the alerts list and the AI track record sit in Blocks on the page slot, like Stocks Home and the stock detail. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AlertsTrackBlocksUiTest {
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

    /** The block surface is behind [text], 2 dp inside the block's left edge (the slot's 8 dp gutter, then the block). */
    private fun assertOnBlock(tag: String, text: String, body: @Composable () -> Unit) {
        val (image, slot) = drawn(tag, body)
        val node = rule.onNodeWithText(text, substring = true, useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
        assertEquals("the block surface is behind \"$text\"", block.toArgb(), image.getPixel((slot.left + px(10)).toInt(), node.center.y.toInt()))
    }

    private fun boundsOf(text: String) = rule.onNodeWithText(text, substring = true, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun clickable(text: String) = rule.onNode(hasClickAction() and hasText(text))

    private val today = LocalDate.of(2026, 12, 30)
    private val alerts = listOf(
        StockAlert(seq = 2, id = "a2", kind = "level", code = "BBRI", title = "Stop level reached", text = "Price 3.975 touched your stop at 3.980.", at = "2026-12-30T10:14:00+07:00", dataAsOf = "2026-12-30T10:10:00+07:00", silent = true),
        StockAlert(seq = 1, id = "a1", kind = "level", code = "BBCA", title = "Setup: breakout above 9.800", text = "Volume 1,8× its 20-day average.", at = "2026-12-30T09:42:00+07:00"),
    )

    private fun record(verdict: Verdict, scored: Int) = VerdictRecord(
        verdict = verdict, scored = scored, win = 10, loss = 5, closed = 1, notTriggered = 2, right = 0, wrong = 0, wouldHave = 0, notScored = 0,
        resultN = 16, resultSum = 8.0, info3dN = 0, info3dSum = 0.0,
    )

    private val records = listOf(record(Verdict.BuyToday, 18), record(Verdict.Avoid, 12))

    private fun view(filters: TrackFilters = TrackFilters()) = TrackPageView.Content(
        records = records, shown = 30, total = 30, noMatch = false, pending = 0, scoredThrough = "2026-12-29",
        options = TrackOptions(models = listOf("opus", "sonnet"), triggers = listOf("auto"), confidences = listOf("low", "high")), filters = filters,
    )

    @Test
    fun `alert rows are in one block on the slot with their text at 28 dp`() {
        assertOnBlock("alerts", alerts[0].title) { BlockSlot { AlertsBlock(alerts, today, Locale.ENGLISH, onOpen = {}) } }
        alerts.forEach { assertEquals("\"${it.title}\" starts at 28 dp", px(28), boundsOf(it.title).left, 1f) }
        val rows = alerts.map { clickable(it.title).fetchSemanticsNode().boundsInRoot }
        rows.forEach { assertTrue("an alert row is at least 64 dp: $it", it.height >= px(64) - 1f) }
        assertEquals("rows of one block touch", rows[0].bottom, rows[1].top, 1f)
    }

    @Test
    fun `an alert row is one merged button that opens its stock`() {
        val opened = mutableListOf<StockOpen>()
        content { BlockSlot { AlertsBlock(alerts, today, Locale.ENGLISH, onOpen = { opened += it }) } }
        val row = clickable(alerts[0].title)
        val node = row.fetchSemanticsNode()
        assertEquals(Role.Button, node.config.getOrNull(SemanticsProperties.Role))
        val spoken = node.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString(" ") { it.text }
        assertTrue("title, text and notes read as one row: $spoken", spoken.contains(alerts[0].title) && spoken.contains(alerts[0].text) && spoken.contains(string(R.string.stocks_alert_silent)))
        row.performClick()
        assertEquals(listOf(StockOpen.of(alerts[0])), opened)
    }

    @Test
    fun `not loaded and empty alerts are a quiet row in a block at 28 dp`() {
        val text = string(R.string.stocks_not_loaded)
        assertOnBlock("quiet", text) { QuietBlock(text) }
        assertEquals(px(28), boundsOf(text).left, 1f)
    }

    @Test
    fun `a problem block keeps its text and a working Retry in the block`() {
        var retried = 0
        val text = string(R.string.stocks_record_offline)
        assertOnBlock("problem", text) { ProblemBlock(text, onRetry = { retried++ }) }
        assertEquals(px(28), boundsOf(text).left, 1f)
        val retry = clickable(string(R.string.conn_retry_now))
        assertEquals(Role.Button, retry.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
        retry.performClick()
        assertEquals(1, retried)
    }

    @Test
    fun `the verdicts section title is inside its block, a heading, and the cards are rows of it`() {
        val title = string(R.string.stocks_record_section, records.size)
        val (image, slot) = drawn("verdicts") { VerdictsBlock(records, Locale.ENGLISH) }
        val titleNode = rule.onNodeWithText(title, useUnmergedTree = true).fetchSemanticsNode()
        assertTrue("the title is a heading", titleNode.config.contains(SemanticsProperties.Heading))
        assertEquals("the title is inside the block", block.toArgb(), image.getPixel((slot.left + px(10)).toInt(), titleNode.boundsInWindow.center.y.toInt()))
        assertEquals("the title starts at 28 dp", px(28), titleNode.boundsInRoot.left, 1f)
        val names = records.map { string(TrackText.verdictName(it.verdict)) }
        var above = titleNode.boundsInRoot.bottom
        names.forEach { name ->
            val card = rule.onNodeWithText(name, useUnmergedTree = true).fetchSemanticsNode()
            assertEquals("\"$name\" starts at 28 dp", px(28), card.boundsInRoot.left, 1f)
            assertEquals("the card is on the block", block.toArgb(), image.getPixel((slot.left + px(10)).toInt(), card.boundsInWindow.center.y.toInt()))
            assertTrue("the card is below the one before", card.boundsInRoot.top >= above)
            above = card.boundsInRoot.bottom
        }
    }

    @Test
    fun `the verdicts title is the block title size, as in a loaded Stocks block`() {
        content {
            Box(Modifier.testTag("ref")) { RowGroup(rows = listOf { SettingRowLayout(twoLine = true) { Text("x") } }, title = "Reference") }
            VerdictsBlock(records, Locale.ENGLISH)
        }
        val ref = rule.onNodeWithText("Reference", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val title = rule.onNodeWithText(string(R.string.stocks_record_section, records.size), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertEquals("one block title size", ref.height, title.height, px(1))
    }

    @Test
    fun `the empty states keep their own title and body in a block at 28 dp, read as one TalkBack stop`() {
        val title = string(R.string.stocks_record_nohist_title)
        val body = string(R.string.stocks_record_nohist_body)
        assertOnBlock("empty", title) { EmptyBlock(title, body) }
        assertEquals(px(28), boundsOf(title).left, 1f)
        assertEquals(px(28), boundsOf(body).left, 1f)
        rule.onNode(hasText(title) and hasText(body)).assertExists()
    }

    @Test
    fun `no match is a block with its empty text and a working Clear filters`() {
        var cleared = 0
        val title = string(R.string.stocks_record_nomatch_title)
        assertOnBlock("nomatch", title) { NoMatchBlock(onClear = { cleared++ }) }
        assertEquals(px(28), boundsOf(title).left, 1f)
        clickable(string(R.string.stocks_record_clear_all)).performClick()
        assertEquals(1, cleared)
    }

    @Test
    fun `the pending notice is a block row with its clock and text`() {
        val sentence = context.resources.getQuantityString(R.plurals.stocks_record_pending, 3, 3)
        assertOnBlock("pending", sentence) { PendingNotice(3) }
        assertEquals("the text follows the 14 dp clock and a 16 dp gap, from 28 dp", px(28 + 14 + 16), boundsOf(sentence).left, 1f)
    }

    @Test
    fun `the filter chips are in a block, 28 dp from the screen side, and keep every option and click`() {
        var model: String? = "unset"
        var cleared = 0
        var trigger: String? = "unset"
        var confidence: String? = "unset"
        val shown = view(TrackFilters(model = "sonnet"))
        val (image, slot) = drawn("filters") {
            FilterRow(shown, onClear = { cleared++ }, onModel = { model = it }, onTrigger = { trigger = it }, onConfidence = { confidence = it })
        }
        val chip = clickable(string(R.string.stocks_record_filter_active, string(R.string.stocks_record_filter_model), string(R.string.stocks_record_family_sonnet)))
        assertEquals("the block surface is behind the chips", block.toArgb(), image.getPixel((slot.left + px(10)).toInt(), chip.fetchSemanticsNode().boundsInWindow.center.y.toInt()))
        assertEquals("the first chip is Clear at 28 dp", px(28), clickable(string(R.string.stocks_record_clear)).fetchSemanticsNode().boundsInRoot.left, 1f)

        clickable(string(R.string.stocks_record_clear)).performClick()
        assertEquals(1, cleared)

        chip.performClick()
        rule.onNodeWithText(string(R.string.stocks_record_all_models)).assertExists()
        rule.onNodeWithText(string(R.string.stocks_record_family_opus)).performClick()
        assertEquals("opus", model)

        clickable(string(R.string.stocks_record_filter_trigger)).performClick()
        rule.onNodeWithText(string(R.string.stocks_record_all_triggers)).performClick()
        assertEquals(null, trigger)

        rule.onNode(hasScrollAction()).performScrollToNode(hasText(string(R.string.stocks_record_filter_confidence)))
        clickable(string(R.string.stocks_record_filter_confidence)).performClick()
        rule.onNodeWithText(string(R.string.stocks_record_conf_high)).performClick()
        assertEquals("high", confidence)
    }

    @Test
    fun `the footer is a block with its note and a How button that opens the sheet`() {
        var how = 0
        val note = string(R.string.stocks_record_footer)
        assertOnBlock("footer", note) { FooterBlock(onHow = { how++ }) }
        assertEquals(px(28), boundsOf(note).left, 1f)
        val button = clickable(string(R.string.stocks_record_how))
        assertEquals("How stays a button", Role.Button, button.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
        assertTrue("the button is under the note", button.fetchSemanticsNode().boundsInRoot.top >= boundsOf(note).bottom - 1f)
        button.performClick()
        assertEquals(1, how)
    }

    @Test
    fun `the lone How block is a button in a block`() {
        var how = 0
        val label = string(R.string.stocks_record_how)
        assertOnBlock("how", label) { HowBlock(onClick = { how++ }) }
        assertEquals("the button text is 8 + 8 + 12 dp from the side", px(28), boundsOf(label).left, 1f)
        clickable(label).performClick()
        assertEquals(1, how)
    }

    @Test
    fun `the active filter chip is still selected`() {
        content { FilterRow(view(TrackFilters(model = "sonnet")), onClear = {}, onModel = {}, onTrigger = {}, onConfidence = {}) }
        val active = clickable(string(R.string.stocks_record_filter_active, string(R.string.stocks_record_filter_model), string(R.string.stocks_record_family_sonnet)))
        assertEquals(true, active.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Selected))
        val idle = clickable(string(R.string.stocks_record_filter_trigger))
        assertEquals(false, idle.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Selected))
    }

    @Test
    fun `the screens put each state in a block slot (source pins, one statement each, the screens need a live ViewModel)`() {
        val alertsSrc = PcUi.source("ui/stocks/AlertsScreen.kt")
        val trackSrc = PcUi.source("ui/stocks/TrackRecordScreen.kt")
        fun statement(src: String, start: String) = src.substringAfter(start).substringBefore("\n")
        assertTrue("alert rows are a slot", statement(alertsSrc, "item(key = \"rows\")").contains("BlockSlot { AlertsBlock("))
        assertTrue("the alerts problem is a quiet block", statement(alertsSrc, "item(key = \"problem\")").contains("QuietBlock("))
        assertTrue("the alerts empty state is a quiet block", statement(alertsSrc, "item(key = \"empty\")").contains("QuietBlock("))
        assertTrue("the record's loading state is a quiet block", statement(trackSrc, "TrackPageView.Loading ->").contains("QuietBlock("))
        assertTrue("the verdicts are one block", statement(trackSrc, "item(key = \"section\")").contains("VerdictsBlock("))
        assertFalse("no outside section header", statement(trackSrc, "item(key = \"section\")").contains("SectionHeader"))
        assertTrue("no match is a block", statement(trackSrc, "item(key = \"nomatch\")").contains("NoMatchBlock(onClear = viewModel::clearFilters)"))
        assertTrue("the footer is a block", statement(trackSrc, "item(key = \"footer\")").contains("FooterBlock(onHow = { viewModel.showSheet(true) })"))
        assertTrue("pending is a block", statement(trackSrc, "item(key = \"pending\")").contains("PendingNotice("))
        val filterLine = trackSrc.substringAfter("item(key = \"filters\") {\n").substringBefore("\n")
        assertTrue("filters are wired to their own ViewModel calls", filterLine.contains("FilterRow(view, onClear = viewModel::clearFilters, onModel = viewModel::setModel, onTrigger = viewModel::setTrigger, onConfidence = viewModel::setConfidence)"))
        val noHistHow = trackSrc.substringAfter("stocks_record_nohist_body))\n").substringBefore("\n")
        assertTrue("no-history How opens the sheet", noHistHow.contains("HowBlock(onClick = { viewModel.showSheet(true) })"))
        val firstHow = trackSrc.substringAfter("view.pending, view.pending))\n").substringBefore("\n")
        assertTrue("first-record How opens the sheet", firstHow.contains("HowBlock(onClick = { viewModel.showSheet(true) })"))
        assertTrue("failed retry is wired", statement(trackSrc, "is TrackPageView.Failed ->").contains("onRetry = viewModel::retry"))
        assertTrue("retry is wired", statement(trackSrc, "TrackPageView.Offline ->").contains("onRetry = viewModel::retry"))
    }
}
