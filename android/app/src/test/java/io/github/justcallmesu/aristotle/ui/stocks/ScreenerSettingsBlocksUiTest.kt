package io.github.justcallmesu.aristotle.ui.stocks

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentDialog
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.test.core.app.ApplicationProvider
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.stocks.ScreenerDraft
import io.github.justcallmesu.aristotle.data.stocks.ScreenerField
import io.github.justcallmesu.aristotle.data.stocks.ScreenerSettings
import io.github.justcallmesu.aristotle.data.stocks.SetupKey
import io.github.justcallmesu.aristotle.data.stocks.UniverseBody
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

/** W2e5: the Screener settings page sits in Blocks on the page slot, like the other stocks pages (look only). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenerSettingsBlocksUiTest {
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
    private fun assertOnBlock(image: Bitmap, slot: Rect, text: String, substring: Boolean = false) {
        val node = rule.onNodeWithText(text, substring = substring, useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
        assertEquals("the block surface is behind \"$text\"", block.toArgb(), image.getPixel((slot.left + px(10)).toInt(), node.center.y.toInt()))
    }

    private fun boundsOf(text: String, substring: Boolean = false) = rule.onNodeWithText(text, substring = substring, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun assertHeading(text: String) {
        assertTrue("\"$text\" is a heading", rule.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().config.contains(SemanticsProperties.Heading))
    }

    private fun clickable(text: String) = rule.onNode(hasClickAction() and hasText(text))

    private fun switchOf(title: String) = rule.onNode(isToggleable() and hasContentDescription(title))

    private fun draft(vararg on: SetupKey): ScreenerDraft {
        val base = ScreenerDraft.of(ScreenerSettings(), 10)
        return SetupKey.entries.fold(base) { d, key -> d.withOn(key, key in on) }
    }

    private class Calls {
        val setupOn = mutableListOf<Pair<SetupKey, Boolean>>()
        val gaps = mutableListOf<Pair<Boolean, Boolean>>()
        val edits = mutableListOf<Pair<ScreenerField, String>>()
        val steps = mutableListOf<Pair<ScreenerField, Int>>()
        val callbacks get() = SettingsEdits({ k, on -> setupOn += k to on }, { up, down -> gaps += up to down }, { f, t -> edits += f to t }, { f, by -> steps += f to by })
    }

    private val setupTitles = listOf(
        R.string.screener_setup_breakout, R.string.screener_setup_volume, R.string.screener_setup_ma, R.string.screener_setup_rsi, R.string.screener_setup_gap,
    )

    @Test
    fun `the setups are one titled block, a row each at 28 dp, text on the block`() {
        val calls = Calls()
        val (image, slot) = drawn("setups") { SetupsBlock(draft(), true, calls.callbacks) }
        val title = string(R.string.screener_setups)
        assertHeading(title)
        assertEquals(px(28), boundsOf(title).left, 1f)
        assertOnBlock(image, slot, title)
        var above = boundsOf(title).bottom
        setupTitles.forEach { id ->
            val text = string(id)
            assertEquals("\"$text\" starts at 28 dp", px(28), boundsOf(text).left, 1f)
            assertOnBlock(image, slot, text)
            assertTrue("\"$text\" is under the row above it", boundsOf(text).top >= above - 1f)
            above = boundsOf(text).bottom
        }
        assertOnBlock(image, slot, string(R.string.screener_setup_gap_desc))
    }

    @Test
    fun `a setup switch reports its change, keeps its title as description and state, and its fields appear only when on`() {
        val calls = Calls()
        val maFixed = string(R.string.screener_setup_ma_fixed)
        val gapUp = string(R.string.screener_gap_up)
        content {
            var d by remember { mutableStateOf(draft()) }
            SetupsBlock(d, true, SettingsEdits({ k, on -> calls.setupOn += k to on; d = d.withOn(k, on) }, { _, _ -> }, { _, _ -> }, { _, _ -> }))
        }
        setupTitles.forEach { switchOf(string(it)).assertIsOff() }
        assertTrue("no field while the setups are off", rule.onAllNodesWithText(maFixed).fetchSemanticsNodes().isEmpty())
        assertTrue(rule.onAllNodesWithText(string(R.string.screener_field_lookback)).fetchSemanticsNodes().isEmpty())

        switchOf(string(R.string.screener_setup_ma)).performClick()
        rule.onNodeWithText(maFixed).assertExists()
        switchOf(string(R.string.screener_setup_ma)).assertIsOn()
        assertTrue("other setups stay shut", rule.onAllNodesWithText(gapUp).fetchSemanticsNodes().isEmpty())

        switchOf(string(R.string.screener_setup_gap)).performClick()
        rule.onNodeWithText(string(R.string.screener_field_min_gap)).assertExists()
        rule.onNode(hasClickAction() and hasText(gapUp)).assertExists()

        switchOf(string(R.string.screener_setup_ma)).performClick()
        assertTrue("the MA text goes with its switch", rule.onAllNodesWithText(maFixed).fetchSemanticsNodes().isEmpty())
        assertEquals(listOf(SetupKey.MaCross to true, SetupKey.Gap to true, SetupKey.MaCross to false), calls.setupOn)
    }

    @Test
    fun `setup switches are off while the page is not editable`() {
        content { SetupsBlock(draft(SetupKey.Breakout), false, Calls().callbacks) }
        setupTitles.forEach { switchOf(string(it)).assertIsNotEnabled() }
        switchOf(string(R.string.screener_setup_breakout)).assertIsOn()
    }

    @Test
    fun `the fields of a setup sit at 28 dp on the block, under their row`() {
        val (image, slot) = drawn("fields") { SetupsBlock(draft(SetupKey.Breakout), true, Calls().callbacks) }
        val label = string(R.string.screener_field_lookback)
        assertEquals(px(28), boundsOf(label).left, 1f)
        assertOnBlock(image, slot, label)
        assertTrue("the field is under its setup row", boundsOf(label).top >= boundsOf(string(R.string.screener_setup_breakout_desc)).bottom)
        assertTrue("the next setup is under the field", boundsOf(string(R.string.screener_setup_volume)).top >= boundsOf(label).bottom)
    }

    @Test
    fun `a gap chip changes its side and keeps the other`() {
        val calls = Calls()
        content { Column(modifier = Modifier.verticalScroll(rememberScrollState())) { SetupsBlock(draft(SetupKey.Gap), true, calls.callbacks) } }
        val up = string(R.string.screener_gap_up)
        val down = string(R.string.screener_gap_down)
        assertEquals(true, clickable(up).fetchSemanticsNode().config.getOrNullSelected())
        assertEquals(true, clickable(down).fetchSemanticsNode().config.getOrNullSelected())
        clickable(up).performScrollTo().performClick()
        clickable(down).performScrollTo().performClick()
        assertEquals(listOf(false to true, true to false), calls.gaps)
    }

    private fun androidx.compose.ui.semantics.SemanticsConfiguration.getOrNullSelected(): Boolean? =
        if (contains(SemanticsProperties.Selected)) get(SemanticsProperties.Selected) else null

    @Test
    fun `liquidity is a titled block with its stepper and note, the under count only when known`() {
        val note = string(R.string.screener_liquidity_note)
        val under = context.resources.getQuantityString(R.plurals.screener_liquidity_under, 7, 7)
        val (image, slot) = drawn("liq") { LiquidityBlock(draft(), true, 7, Calls().callbacks) }
        val title = string(R.string.screener_liquidity)
        assertHeading(title)
        assertEquals(px(28), boundsOf(title).left, 1f)
        assertOnBlock(image, slot, title)
        assertOnBlock(image, slot, note, substring = true)
        assertEquals(px(28), boundsOf(note, substring = true).left, 1f)
        rule.onNodeWithText("$note $under").assertExists()
        assertTrue("Rp prefix and bn suffix show on the wide field", rule.onAllNodesWithText("Rp", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        rule.onNodeWithText(string(R.string.screener_unit_bn), useUnmergedTree = true).assertExists()
    }

    @Test
    fun `liquidity without a skipped count shows the plain note`() {
        content { LiquidityBlock(draft(), true, null, Calls().callbacks) }
        rule.onNodeWithText(string(R.string.screener_liquidity_note)).assertExists()
    }

    @Test
    fun `a stepper reports minus, plus and typing`() {
        val calls = Calls()
        val label = string(R.string.screener_field_min_value)
        content { LiquidityBlock(draft(), true, null, calls.callbacks) }
        rule.onNode(hasContentDescription(string(R.string.screener_decrease, label))).performClick()
        rule.onNode(hasContentDescription(string(R.string.screener_increase, label))).performClick()
        rule.onNode(hasSetTextAction()).performTextReplacement("12")
        assertEquals(listOf(ScreenerField.MinValueBn to -1, ScreenerField.MinValueBn to 1), calls.steps)
        assertEquals(listOf(ScreenerField.MinValueBn to "12"), calls.edits)
    }

    @Test
    fun `a stepper at its end cannot go further`() {
        val label = string(R.string.screener_field_min_value)
        val minus = hasContentDescription(string(R.string.screener_decrease, label))
        val plus = hasContentDescription(string(R.string.screener_increase, label))
        val atMin = draft().withText(ScreenerField.MinValueBn, "0")
        content { LiquidityBlock(atMin, true, null, Calls().callbacks) }
        rule.onNode(minus).assertIsNotEnabled()
        rule.onNode(plus).assertIsEnabled()
    }

    @Test
    fun `a stepper is off while the page is read-only`() {
        val label = string(R.string.screener_field_min_value)
        content { LiquidityBlock(draft(), false, null, Calls().callbacks) }
        rule.onNode(hasContentDescription(string(R.string.screener_decrease, label))).assertIsNotEnabled()
        rule.onNode(hasContentDescription(string(R.string.screener_increase, label))).assertIsNotEnabled()
    }

    @Test
    fun `a wrong value shows the error text from the range`() {
        val bad = draft().withText(ScreenerField.MinValueBn, "500")
        content { LiquidityBlock(bad, true, null, Calls().callbacks) }
        val range = string(R.string.screener_range_bn, "0", "100")
        rule.onNodeWithText(string(R.string.screener_field_bad, range), useUnmergedTree = true).assertExists()
    }

    @Test
    fun `scan is a titled block with its stepper and note, or only the unknown note`() {
        val (image, slot) = drawn("scan") { ScanBlock(draft(), true, Calls().callbacks) }
        val title = string(R.string.screener_scan)
        assertHeading(title)
        assertEquals(px(28), boundsOf(title).left, 1f)
        assertOnBlock(image, slot, title)
        assertOnBlock(image, slot, string(R.string.screener_scan_note))
        assertEquals(px(28), boundsOf(string(R.string.screener_scan_note)).left, 1f)
        assertTrue(rule.onAllNodesWithText(string(R.string.screener_scan_unknown)).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `scan with an unknown interval shows only the unknown note`() {
        val unknown = ScreenerDraft.of(ScreenerSettings(), null)
        val (image, slot) = drawn("scanunknown") { ScanBlock(unknown, true, Calls().callbacks) }
        assertOnBlock(image, slot, string(R.string.screener_scan_unknown))
        assertEquals(px(28), boundsOf(string(R.string.screener_scan_unknown)).left, 1f)
        assertTrue(rule.onAllNodesWithText(string(R.string.screener_scan_note)).fetchSemanticsNodes().isEmpty())
        assertTrue("no stepper", rule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isEmpty())
    }

    private val file = UniverseBody(source = UniverseBody.FILE, validFrom = "2026-01-01", validTo = "2026-06-30", count = 80, fileError = "bad json")
    private val bundled = UniverseBody(source = UniverseBody.BUNDLED, validTo = "2026-06-30", count = 80)

    @Test
    fun `the universe is a titled block with count, source, Edit list and the file-error note`() {
        var edits = 0
        val (image, slot) = drawn("uni") { UniverseBlock(file, true, Locale.ENGLISH, onEdit = { edits++ }) }
        val title = string(R.string.screener_universe)
        assertHeading(title)
        assertEquals(px(28), boundsOf(title).left, 1f)
        assertOnBlock(image, slot, title)
        val count = context.resources.getQuantityString(R.plurals.stocks_count, 80, 80)
        assertEquals(px(28), boundsOf(count).left, 1f)
        assertOnBlock(image, slot, count)
        val source = string(R.string.screener_universe_file, longDate("2026-06-30", Locale.ENGLISH)!!)
        assertOnBlock(image, slot, source)
        val note = string(R.string.screener_universe_file_error)
        assertOnBlock(image, slot, note, substring = true)
        assertEquals(px(28), boundsOf(note, substring = true).left, 1f)
        assertTrue("the note is under the count", boundsOf(note).top >= boundsOf(count).bottom)
        clickable(string(R.string.screener_edit_list)).assertIsEnabled().performClick()
        assertEquals(1, edits)
    }

    @Test
    fun `a bundled list has no file-error note and no expired banner`() {
        content { UniverseBlock(bundled, true, Locale.ENGLISH, onEdit = {}) }
        assertTrue(rule.onAllNodesWithText(string(R.string.screener_universe_file_error)).fetchSemanticsNodes().isEmpty())
        assertTrue(rule.onAllNodesWithText(string(R.string.screener_universe_expired, ""), substring = true).fetchSemanticsNodes().isEmpty())
        rule.onNodeWithText(string(R.string.screener_universe_bundled, longDate("2026-06-30", Locale.ENGLISH)!!)).assertExists()
    }

    @Test
    fun `Edit list is off while the PC is unreachable`() {
        var edits = 0
        content { UniverseBlock(bundled, false, Locale.ENGLISH, onEdit = { edits++ }) }
        clickable(string(R.string.screener_edit_list)).assertIsNotEnabled()
        assertEquals(0, edits)
    }

    @Test
    fun `the expired banner is an error banner inside the universe block, above the count, Edit list stays`() {
        val expired = bundled.copy(expired = true)
        val banner = string(R.string.screener_universe_expired, longDate("2026-06-30", Locale.ENGLISH)!!)
        val (image, slot) = drawn("expired") { UniverseBlock(expired, true, Locale.ENGLISH, onEdit = {}) }
        val bounds = boundsOf(banner)
        assertTrue("the banner is inside the block: $bounds in $slot", bounds.left > slot.left && bounds.right < slot.right && bounds.top > slot.top && bounds.bottom < slot.bottom)
        assertEquals("the block surface shows left of the banner", block.toArgb(), image.getPixel((slot.left + px(10)).toInt(), bounds.center.y.toInt()))
        val colorAtBanner = image.getPixel(bounds.left.toInt() + px(2).toInt(), bounds.center.y.toInt())
        assertFalse("the banner is not the block colour", colorAtBanner == block.toArgb())
        assertOnBlock(image, slot, string(R.string.screener_universe))
        val count = context.resources.getQuantityString(R.plurals.stocks_count, 80, 80)
        assertTrue("the count is under the banner", boundsOf(count).top >= bounds.bottom)
        clickable(string(R.string.screener_edit_list)).assertIsEnabled()
    }

    @Test
    fun `an unloaded universe is a quiet block under its title, not a stadium`() {
        val title = string(R.string.screener_universe)
        val text = string(R.string.stocks_not_loaded)
        val (image, slot) = drawn("uniquiet") { UniverseBlock(null, false, Locale.ENGLISH, onEdit = {}) }
        assertHeading(title)
        assertOnBlock(image, slot, title)
        assertOnBlock(image, slot, text)
        assertEquals(px(28), boundsOf(text).left, 1f)
        assertTrue(boundsOf(text).top >= boundsOf(title).bottom)
        assertTrue("taller than 56 dp: ${slot.height}", slot.height - px(6) > px(56))
    }

    @Test
    fun `a loading universe says loading under the title`() {
        content { UniverseBlock(null, true, Locale.ENGLISH, onEdit = {}) }
        rule.onNodeWithText(string(R.string.stocks_loading)).assertExists()
        rule.onNodeWithText(string(R.string.screener_universe), useUnmergedTree = true).assertExists()
    }

    @Test
    fun `a draft that is not there is one quiet block at 28 dp, taller than 56 dp`() {
        val text = string(R.string.stocks_loading)
        val (image, slot) = drawn("draftquiet") { QuietBlock(text) }
        assertOnBlock(image, slot, text)
        assertEquals(px(28), boundsOf(text).left, 1f)
        assertTrue("taller than 56 dp: ${slot.height}", slot.height - px(6) > px(56))
    }

    @Test
    fun `the offline notice is one block with its words on the 58 dp line, one live region on the words, and Retry works`() {
        var retries = 0
        val words = string(R.string.screener_settings_offline)
        val (image, slot) = drawn("offline") { SettingsOfflineNotice { retries++ } }
        assertOnBlock(image, slot, words)
        assertEquals("28 dp icon start + 18 dp icon + 12 dp gap", px(28 + 18 + 12), boundsOf(words).left, 1f)
        val live = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion), useUnmergedTree = true)
        assertEquals("one live region", 1, live.fetchSemanticsNodes().size)
        live[0].assert(hasText(words))
        assertTrue("the block is not a stadium: ${slot.height}", slot.height - px(6) > px(56))
        clickable(string(R.string.conn_retry_now)).performClick()
        assertEquals(1, retries)
    }

    @Test
    fun `the offline notice on a wide screen is one line and still taller than 56 dp`() {
        val words = string(R.string.screener_settings_offline)
        content { Box(Modifier.requiredWidth(840.dp).testTag("wide")) { SettingsOfflineNotice {} } }
        val line = rule.onNodeWithText(words, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("the words fit on one line at 840 dp: ${line.height}", line.height < px(30))
        val slot = rule.onNodeWithTag("wide").fetchSemanticsNode().boundsInRoot
        assertTrue("the block is not a stadium: ${slot.height}", slot.height - px(6) > px(56))
    }

    @Test
    fun `a setup row is one stop for title and description, its switch its own node`() {
        val title = string(R.string.screener_setup_ma)
        val desc = string(R.string.screener_setup_ma_desc)
        content { SetupsBlock(draft(), true, Calls().callbacks) }
        val row = rule.onNode(hasText(title) and hasText(desc)).assertExists().fetchSemanticsNode()
        val switch = switchOf(title).assertExists().fetchSemanticsNode()
        assertTrue("the row and the switch are two nodes", row.id != switch.id)
        assertFalse("the row is not the switch", row.config.contains(SemanticsProperties.ToggleableState))
        assertTrue("the switch does not carry the description", rule.onAllNodes(isToggleable() and hasText(desc)).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `the universe count and source are one stop, Edit list its own clickable node`() {
        val count = context.resources.getQuantityString(R.plurals.stocks_count, 80, 80)
        val source = string(R.string.screener_universe_bundled, longDate("2026-06-30", Locale.ENGLISH)!!)
        content { UniverseBlock(bundled, true, Locale.ENGLISH, onEdit = {}) }
        val info = rule.onNode(hasText(count) and hasText(source)).assertExists().fetchSemanticsNode()
        val edit = clickable(string(R.string.screener_edit_list)).assertExists().fetchSemanticsNode()
        assertTrue("two nodes", info.id != edit.id)
        assertTrue("Edit list does not carry the count", rule.onAllNodes(hasClickAction() and hasText(count)).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `the screen puts each part in a block slot and wires its callbacks (source pins, one statement each, the screen needs a live ViewModel)`() {
        val src = PcUi.source("ui/stocks/ScreenerSettingsScreen.kt")
        fun statement(start: String) = src.substringAfter(start).substringBefore("\n")
        assertTrue("setups block", statement("item(key = \"setups\")").contains("{ SetupsBlock(draft, editable, edits) }"))
        assertTrue("liquidity block gets the skipped count", statement("item(key = \"liquidity\")").contains("{ LiquidityBlock(draft, editable, state.home?.skipped?.illiquid, edits) }"))
        assertTrue("scan block", statement("item(key = \"scan\")").contains("{ ScanBlock(draft, editable, edits) }"))
        assertTrue("universe block opens the sheet", statement("item(key = \"universe\")").contains("UniverseBlock(state.universe, state.reachable, locale, viewModel::openUniverse)"))
        assertTrue("offline notice retries", statement("if (!state.reachable)").contains("SettingsOfflineNotice(viewModel::retry)"))
        assertTrue("edits are the ViewModel's", statement("val edits = ").contains("SettingsEdits(viewModel::setSetupOn, { up, down -> viewModel.setGap(up = up, down = down) }, viewModel::editField, viewModel::stepField)"))
        assertTrue("loading is a quiet block", statement("item(key = \"loading\") {\n").trim().startsWith("QuietBlock(state.settingsProblem"))
        assertTrue("Defaults", statement("OutlinedButton(onClick = viewModel::defaults").contains("enabled = editable"))
        assertTrue("Save", statement("Button(onClick = viewModel::save").contains("enabled = editable && draft?.canSave == true"))
        assertTrue("Saving label", statement("Text(stringResource(if (state.saving)").contains("R.string.stocks_saving else R.string.stocks_save"))
        assertTrue("Back discards the draft", statement("val leave = {\n").trim() == "viewModel.discardDraft()")
        assertTrue("the leave handler is the back handler", statement("BackHandler(").contains("onBack = leave"))
        assertTrue("the visible effect", statement("LifecycleResumeEffect(viewModel) {\n").trim() == "viewModel.settingsVisible(true)")
        assertFalse("no section header outside a block", src.contains("SectionHeader"))
        assertFalse("no grouped cards", src.contains("GroupedRows"))
    }
}
