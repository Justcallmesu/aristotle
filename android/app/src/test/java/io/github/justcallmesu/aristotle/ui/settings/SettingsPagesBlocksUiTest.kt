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
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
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
import io.github.justcallmesu.aristotle.testutil.registeredFirst
import io.github.justcallmesu.aristotle.ui.pcs.PcUi
import io.github.justcallmesu.aristotle.ui.stocks.BrokerBlock
import io.github.justcallmesu.aristotle.ui.stocks.FeesBlock
import io.github.justcallmesu.aristotle.ui.stocks.ScreenerBlock
import io.github.justcallmesu.aristotle.ui.theme.AristotleSurfaces
import io.github.justcallmesu.aristotle.ui.theme.AristotleTheme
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
    private var page = Color.Unspecified

    private fun show(content: @Composable () -> Unit) {
        rule.setContent {
            AristotleTheme(darkTheme = false) {
                density = LocalDensity.current.density
                block = AristotleSurfaces.block
                page = androidx.compose.material3.MaterialTheme.colorScheme.surface
                Dialog(onDismissRequest = {}, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
                    Box(Modifier.fillMaxSize()) { content() }
                }
            }
        }
        rule.waitForIdle()
    }

    /** The colour 4 dp left of the first node with [text]: that is padding, so it shows what the text sits on. */
    private fun colourBesideText(text: String, substring: Boolean = false): Int {
        val decor = (ShadowDialog.getLatestDialog() as ComponentDialog).window!!.decorView
        val image = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { decor.draw(Canvas(image)) }
        val bounds = rule.onAllNodes(hasText(text, substring = substring))[0].fetchSemanticsNode().boundsInWindow
        return image.getPixel((bounds.left - 4 * density).toInt(), bounds.center.y.toInt())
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

    @Test
    fun `battery guide steps are blocks and keep the I have done this checkboxes`() {
        show { BatteryGuideScreen(AppSettings(MemoryStore()), xiaomi = true, onBack = {}) }
        assertOnBlock(text(R.string.guide_step_optimisation))
        assertOnBlock(text(R.string.guide_step_saver))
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
