package io.github.justcallmesu.aristotle.ui.settings

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.test.core.app.ApplicationProvider
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.AppLanguage
import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.LockTimeout
import io.github.justcallmesu.aristotle.data.TextSize
import io.github.justcallmesu.aristotle.data.ThemeChoice
import io.github.justcallmesu.aristotle.testutil.registeredFirst
import io.github.justcallmesu.aristotle.ui.components.SubPageTopBar
import io.github.justcallmesu.aristotle.ui.theme.AristotleSurfaces
import io.github.justcallmesu.aristotle.ui.theme.AristotleTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/** W2c: settings rows sit in Blocks (rows of one block touch, blocks are apart) and are 56 dp with one line, 64 dp with two (P22). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsBlocksUiTest {
    val rule = createComposeRule()

    @get:Rule
    val ordered = registeredFirst(rule)

    private var density = 1f
    private var block = Color.Unspecified
    private var composeView: android.view.View? = null
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun text(id: Int): String = context.getString(id)

    private fun content(fontScale: Float = 1f, body: @Composable () -> Unit) {
        rule.setContent {
            AristotleTheme(darkTheme = false) {
                density = LocalDensity.current.density
                block = AristotleSurfaces.block
                composeView = LocalView.current
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    Column(modifier = Modifier.background(Color.Magenta).verticalScroll(rememberScrollState())) { body() }
                }
            }
        }
        rule.waitForIdle()
    }

    private fun row(title: String): Rect {
        val node = rule.onNode(hasClickAction() and hasText(title)).fetchSemanticsNode()
        // Not boundsInRoot: that is clipped to the scrolled viewport, and the last blocks are below it.
        val origin = node.layoutInfo.coordinates.positionInRoot()
        return Rect(origin.x, origin.y, origin.x + node.size.width, origin.y + node.size.height)
    }

    private fun px(dp: Int): Float = dp * density

    @Test
    fun `the list is four blocks, rows of one block touch and blocks are apart`() {
        content {
            SettingsList(
                link = LinkState.Idle,
                notifications = NotificationsSummary.On,
                theme = ThemeChoice.System,
                textSize = TextSize.Default,
                language = AppLanguage.System,
                appLock = false,
                lockTimeout = LockTimeout.FiveMinutes,
                onOpen = {},
            )
        }
        rule.onNodeWithText(text(R.string.settings_title)).assertExists()
        val rows = settingsBlocks.map { pages -> pages.map { row(text(it.title)) } }
        assertEquals("four blocks", 4, rows.size)
        rows.forEach { group -> assertTrue("category row is at least 64 dp: $rows", group.all { it.height >= px(64) - 1f }) }
        rows.filter { it.size > 1 }.forEach { group -> assertEquals("rows of one block touch", group[0].bottom, group[1].top, 1f) }
        rows.zipWithNext().forEach { (above, below) ->
            // Two 8 dp block paddings; the 6 dp gap between blocks is the screen column's.
            assertTrue("blocks are apart by both paddings", below.first().top - above.last().bottom >= px(16) - 1f)
        }
    }

    @Test
    fun `a sub page is one block, its rows 64 dp with a summary and 56 dp without`() {
        content {
            AppearanceSection(theme = ThemeChoice.System, textSize = TextSize.Default, onOpen = {})
            RowGroup(listOf { SettingRow(title = "Plain", body = "", modifier = Modifier.testTag("plain")) })
        }
        val theme = row(text(R.string.settings_theme))
        val textSize = row(text(R.string.settings_text_size))
        assertTrue("two-line row is at least 64 dp", theme.height >= px(64) - 1f)
        assertEquals("rows of one block touch", theme.bottom, textSize.top, 1f)
        assertTrue("the block insets the row", theme.left >= px(8))
        val plain = rule.onNodeWithTag("plain").fetchSemanticsNode().boundsInRoot
        assertEquals("one-line row", px(56), plain.height, 1f)
        assertTrue("a second block starts below the first", plain.top > textSize.bottom)
    }

    @Test
    fun `a two-line row is exactly 64 dp and a one-line row exactly 56 dp when the text is shorter`() {
        content {
            RowGroup(
                listOf(
                    { SettingRowLayout(twoLine = true, modifier = Modifier.testTag("two")) { Spacer(Modifier.height(4.dp)) } },
                    { SettingRowLayout(twoLine = false, modifier = Modifier.testTag("one")) { Spacer(Modifier.height(4.dp)) } },
                ),
            )
        }
        assertEquals("P22 two-line row", px(64), rule.onNodeWithTag("two").fetchSemanticsNode().boundsInRoot.height, 1f)
        assertEquals("one-line row", px(56), rule.onNodeWithTag("one").fetchSemanticsNode().boundsInRoot.height, 1f)
    }

    @Test
    fun `SettingRow is two-line only when it has a body`() {
        content {
            RowGroup(
                listOf(
                    { SettingRow(title = "Two", body = "lines", modifier = Modifier.testTag("two")) },
                    { SettingRow(title = "One", body = "", modifier = Modifier.testTag("one")) },
                ),
            )
        }
        val two = rule.onNodeWithTag("two").fetchSemanticsNode().boundsInRoot.height
        val one = rule.onNodeWithTag("one").fetchSemanticsNode().boundsInRoot.height
        assertTrue("a row with a body is at least 64 dp", two >= px(64) - 1f)
        assertEquals("a row without a body is 56 dp", px(56), one, 1f)
    }

    @Test
    fun `a RowGroup paints the block surface behind its rows`() {
        // A dialog window is the one place Robolectric draws compose to a bitmap (as FloatingDialogUiTest does).
        rule.setContent {
            AristotleTheme(darkTheme = false) {
                block = AristotleSurfaces.block
                Dialog(onDismissRequest = {}, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
                    Box(Modifier.fillMaxSize()) {
                        RowGroup(listOf { SettingRowLayout(modifier = Modifier.testTag("plain")) { Spacer(Modifier.height(4.dp)) } })
                    }
                }
            }
        }
        rule.waitForIdle()
        val decor = (ShadowDialog.getLatestDialog() as ComponentDialog).window!!.decorView
        val image = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { decor.draw(Canvas(image)) }
        val bounds = rule.onNodeWithTag("plain").fetchSemanticsNode().boundsInWindow
        // Left of the row's text; the row itself is transparent, so this is the block behind it.
        assertEquals("the block colour behind the row", block.toArgb(), image.getPixel(bounds.left.toInt() + 2, bounds.center.y.toInt()))
    }

    @Test
    fun `rows that cannot be clicked are one TalkBack node with title and body`() {
        content {
            RowGroup(
                listOf(
                    { SettingRow(title = "Version", body = "Aristotle 2.5.0 (20500)") },
                    { SettingRow(title = "192.168.1.20:8443", body = "Wi-Fi (LAN) · typed · worked 2 min ago", trailing = { Text("Delete") }) },
                ),
            )
        }
        rule.onNode(hasText("Version") and hasText("Aristotle 2.5.0 (20500)")).assertExists()
        rule.onNode(hasText("192.168.1.20:8443") and hasText("Wi-Fi (LAN) · typed · worked 2 min ago")).assertExists()
    }

    private fun titleLayout(title: String): TextLayoutResult {
        val node = rule.onNodeWithText(title).fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        return results.first()
    }

    @Test
    fun `the longest Indonesian sub page title wraps onto more than one line at font scale 1_5 and fits its bar`() {
        val title = "Biarkan Aristotle tetap berjalan"
        content(fontScale = 1.5f) { Box(Modifier.testTag("bar")) { SubPageTopBar(title = title, onBack = {}) } }
        val layout = titleLayout(title)
        assertTrue("wraps: ${layout.lineCount} lines", layout.lineCount >= 2)
        assertTrue("every line is shown", !layout.hasVisualOverflow)
        val bar = rule.onNodeWithTag("bar").fetchSemanticsNode().boundsInRoot
        val text = rule.onNodeWithText(title).fetchSemanticsNode().boundsInRoot
        assertTrue("the bar is at least as tall as the title: ${bar.height} < ${text.height}", bar.height >= text.height)
    }

    @Test
    fun `a very long sub page title is cut at three lines`() {
        val title = "Morning check of every disk on the home server and the backup box ".repeat(6).trim()
        content { SubPageTopBar(title = title, onBack = {}) }
        val layout = titleLayout(title)
        assertEquals("three lines", 3, layout.lineCount)
        assertTrue("the rest is cut", layout.hasVisualOverflow)
    }

    @Test
    fun `at font scale 0_5 a row with a body is exactly 64 dp and one without exactly 56 dp`() {
        content(fontScale = 0.5f) {
            RowGroup(
                listOf(
                    { SettingRow(title = "Two", body = "lines", modifier = Modifier.testTag("two")) },
                    { SettingRow(title = "One", body = "", modifier = Modifier.testTag("one")) },
                ),
            )
        }
        assertEquals("with a body", px(64), rule.onNodeWithTag("two").fetchSemanticsNode().boundsInRoot.height, 1f)
        assertEquals("without a body", px(56), rule.onNodeWithTag("one").fetchSemanticsNode().boundsInRoot.height, 1f)
    }
}
