package io.github.justcallmesu.aristotle.ui.settings

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentDialog
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.test.core.app.ApplicationProvider
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.AppSettings
import io.github.justcallmesu.aristotle.data.ConnectionHistory
import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.Licences
import io.github.justcallmesu.aristotle.data.LogEntry
import io.github.justcallmesu.aristotle.data.LogKind
import io.github.justcallmesu.aristotle.data.MemoryStore
import io.github.justcallmesu.aristotle.data.stocks.StockFees
import io.github.justcallmesu.aristotle.data.stocks.StockFormat
import io.github.justcallmesu.aristotle.testutil.registeredFirst
import io.github.justcallmesu.aristotle.ui.pcs.PcUi
import io.github.justcallmesu.aristotle.ui.stocks.BrokerBlock
import io.github.justcallmesu.aristotle.ui.stocks.FeesBlock
import io.github.justcallmesu.aristotle.ui.stocks.ScreenerBlock
import io.github.justcallmesu.aristotle.ui.theme.AristotleSurfaces
import io.github.justcallmesu.aristotle.ui.theme.AristotleTheme
import io.github.justcallmesu.aristotle.ui.theme.Spacing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/**
 * W2c2: the five standalone Settings pages sit on blocks. Each test draws the real page into a dialog window (the one place
 * Robolectric paints compose to a bitmap) and reads the pixel just left of a piece of its text: inside a block that is the
 * block colour, on the bare page it is the page colour.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsPagesBlocksUiTest {
    val rule = createComposeRule()

    @get:Rule
    val ordered = registeredFirst(rule)

    private val context: Context = ApplicationProvider.getApplicationContext()
    private var density = 1f
    private var block = Color.Unspecified
    private var onBlock = Color.Unspecified
    private var page = Color.Unspecified
    private var error = Color.Unspecified
    private var primary = Color.Unspecified

    private fun show(content: @Composable () -> Unit) {
        rule.setContent {
            AristotleTheme(darkTheme = false) {
                density = LocalDensity.current.density
                block = AristotleSurfaces.block
                onBlock = AristotleSurfaces.onBlock
                page = androidx.compose.material3.MaterialTheme.colorScheme.surface
                error = androidx.compose.material3.MaterialTheme.colorScheme.error
                primary = androidx.compose.material3.MaterialTheme.colorScheme.primary
                Dialog(onDismissRequest = {}, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
                    Box(Modifier.fillMaxSize()) { content() }
                }
            }
        }
        rule.waitForIdle()
    }

    /** The colour 4 dp left of the first node with [text]: that is padding, so it shows what the text sits on. */
    private fun colourBesideText(text: String, substring: Boolean = false): Int {
        val image = capture()
        val bounds = rule.onAllNodes(hasText(text, substring = substring))[0].fetchSemanticsNode().boundsInWindow
        return image.getPixel((bounds.left - 4 * density).toInt(), bounds.center.y.toInt())
    }

    private fun capture(): Bitmap {
        val decor = (ShadowDialog.getLatestDialog() as ComponentDialog).window!!.decorView
        val image = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { decor.draw(Canvas(image)) }
        return image
    }

    private fun assertOnBlock(text: String, substring: Boolean = false) {
        assertNotEquals("the block and the page differ", page.toArgb(), block.toArgb())
        assertEquals("'$text' sits on the block colour", block.toArgb(), colourBesideText(text, substring))
    }

    private fun text(id: Int): String = context.getString(id)

    @Test
    fun `stocks settings blocks sit on the block colour`() {
        show {
            androidx.compose.foundation.layout.Column {
                FeesBlock(StockFees(0.15, 0.25), online = true, saving = false, problem = null, onSave = {})
                ScreenerBlock(onOpen = {})
                BrokerBlock()
            }
        }
        assertOnBlock(text(R.string.stocks_fees_title))
        assertOnBlock(text(R.string.screener_settings_row))
        assertOnBlock(context.getString(R.string.stocks_broker_app, io.github.justcallmesu.aristotle.ui.stocks.BrokerApp.NAME))
        rule.onNode(hasClickAction() and hasText(text(R.string.screener_settings_row))).assertExists()
    }

    private fun showFees() = show {
        androidx.compose.foundation.layout.Column {
            FeesBlock(StockFees(0.15, 0.25), online = true, saving = false, problem = null, onSave = {})
        }
    }

    private fun rangeText() = context.getString(R.string.stocks_fee_range, StockFormat.fee(StockFees.MAX_PCT))

    /** The pixel 1 dp inside the left edge of a fee field's frame, halfway down its 56 dp field area (the help text sits below). */
    private fun frameEdge(index: Int): Int {
        val image = capture()
        val box = rule.onAllNodes(hasSetTextAction())[index].fetchSemanticsNode().boundsInWindow
        return image.getPixel((box.left + density).toInt(), (box.top + 28 * density).toInt())
    }

    @Test
    fun `the top band of a fee field is filled under the label`() {
        showFees()
        val fill = onBlock.toArgb()
        assertNotEquals("the field fill and the block differ", block.toArgb(), fill)
        val image = capture()
        val fields = rule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes()
        assertEquals("buy and sell", 2, fields.size)
        for (field in fields) {
            val box = field.boundsInWindow
            // 4 dp under the field's top edge is where an outlined field's label notch is cut; stay clear of the 16 dp corners.
            val y = (box.top + 4 * density).toInt()
            for (x in (box.left + 16 * density).toInt() until (box.right - 16 * density).toInt()) {
                assertEquals("fill at x=$x, y=$y", fill, image.getPixel(x, y))
            }
        }
    }

    @Test
    fun `an invalid fee is read with its field and draws the error ring`() {
        showFees()
        val buy = rule.onAllNodes(hasSetTextAction())[0]
        buy.performTextReplacement("6")
        rule.waitForIdle()
        val config = rule.onAllNodes(hasSetTextAction())[0].fetchSemanticsNode().config
        assertEquals("the field's own error is the range text", rangeText(), config.getOrNull(SemanticsProperties.Error))
        assertTrue("the range text is part of the field's node", config[SemanticsProperties.Text].any { it.text == rangeText() })
        assertEquals("error ring on the frame edge", error.toArgb(), frameEdge(0))
        assertEquals("the untouched sell field keeps no ring", onBlock.toArgb(), frameEdge(1))
    }

    @Test
    fun `a focused fee field draws the primary ring`() {
        showFees()
        assertEquals("unfocused: no ring", onBlock.toArgb(), frameEdge(1))
        rule.onAllNodes(hasSetTextAction())[1].requestFocus()
        rule.waitForIdle()
        assertEquals("focused: primary ring", primary.toArgb(), frameEdge(1))
    }

    @Test
    fun `battery guide steps are inset items of one block and keep the I have done this checkboxes`() {
        show { BatteryGuideScreen(AppSettings(MemoryStore()), xiaomi = true, onBack = {}) }
        val fill = onBlock.toArgb()
        assertNotEquals("the step fill and the block differ", block.toArgb(), fill)
        assertEquals("step text sits on the inset fill", fill, colourBesideText(text(R.string.guide_step_optimisation)))
        assertEquals(fill, colourBesideText(text(R.string.guide_step_saver)))
        // 4 dp in from the page-side edge of the steps block is block padding all the way down: the gaps between steps are block
        // colour. Three separate blocks would show the page colour there.
        val image = capture()
        val top = rule.onAllNodes(hasText(text(R.string.guide_step_optimisation)))[0].fetchSemanticsNode().boundsInWindow.top
        val bottom = rule.onAllNodes(hasText(text(R.string.guide_step_saver)))[0].fetchSemanticsNode().boundsInWindow.top
        val x = (Spacing.blockGutter.value * density + 4 * density).toInt()
        assertTrue("the scan covers the whole first step and its gap", bottom - top > 80 * density && bottom < image.height)
        for (y in top.toInt() until bottom.toInt()) assertEquals("block colour at y=$y", block.toArgb(), image.getPixel(x, y))
        rule.onAllNodes(hasText(text(R.string.guide_marked))).let { assertEquals("one per HyperOS step", 2, it.fetchSemanticsNodes().size) }
    }

    @Test
    fun `connection history lines are drawn as slices of one block and Clear history stays a row below the bar`() {
        val history = object : ConnectionHistory {
            val lines = MutableStateFlow(listOf(LogEntry(1, LogKind.CantScan, pc = "dev_a")))
            override fun entries(pcId: String): Flow<List<LogEntry>> = lines.map { all -> all.filter { it.pc == pcId } }
            override suspend fun clear(pcId: String) {
                lines.value = emptyList()
            }
        }
        val model = SettingsViewModel(
            AppSettings(MemoryStore()),
            MutableStateFlow<LinkState>(LinkState.Idle),
            scope = CoroutineScope(Dispatchers.Unconfined),
            history = history,
            activePc = MutableStateFlow("dev_a"),
        )
        show { ConnectionHistoryScreen(model, onBack = {}) }
        rule.onNode(hasText(text(R.string.history_cant_scan))).assertExists()
        rule.onNode(hasClickAction() and hasText(text(R.string.history_clear))).assertExists()
        // Icon and text start on the inset of other block rows (28 dp): the icon at 28, then 24 dp of icon and the ListItem's 16 dp gap.
        val line = rule.onNode(hasText(text(R.string.history_cant_scan)), useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
        assertEquals(28f + 24f + 16f, line.left / density, 0.5f)
        // Robolectric does not paint a LazyColumn into the bitmap (the pixel read back is the page's), so the slice is
        // guarded in the source, as Home's History is in HomeV3SourceTest.
        assertTrue(PcUi.source("ui/settings/ConnectionHistoryScreen.kt").contains("BlockSlice(first = index == 0, last = index == entries.lastIndex)"))
    }

    @Test
    fun `licence rows are slices of one block and an open licence is a block`() {
        val read: (String) -> String? = { path -> runCatching { context.assets.open(path).bufferedReader().use { it.readText() } }.getOrNull() }
        val first = Licences.load(read)!!.components.first().name
        show { LicencesScreen(onBack = {}) }
        rule.waitUntil(5_000) { rule.onAllNodes(hasText(first)).fetchSemanticsNodes().isNotEmpty() }
        assertTrue(PcUi.source("ui/settings/LicencesScreen.kt").contains("BlockSlice(first = index == 0, last = index == catalog.components.lastIndex)"))
        rule.onAllNodes(hasClickAction() and hasText(first))[0].performClick()
        rule.waitUntil(5_000) { rule.onAllNodes(hasText("Licence: ", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
        assertOnBlock("Licence: ", substring = true)
    }

    @Test
    fun `what's new text is on a block`() {
        val changelog = context.assets.open("changelog.md").bufferedReader().use { it.readText() }
        val version = Regex("^## (\\S+)", RegexOption.MULTILINE).find(changelog)!!.groupValues[1]
        show { WhatsNewScreen(onBack = {}) }
        rule.waitUntil(5_000) { rule.onAllNodes(hasText(version, substring = true)).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
        assertOnBlock(version, substring = true)
    }
}
