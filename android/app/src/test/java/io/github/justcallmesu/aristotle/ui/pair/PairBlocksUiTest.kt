package io.github.justcallmesu.aristotle.ui.pair

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentDialog
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.test.core.app.ApplicationProvider
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.Network
import io.github.justcallmesu.aristotle.data.ServerEndpoint
import io.github.justcallmesu.aristotle.testutil.registeredFirst
import io.github.justcallmesu.aristotle.ui.pcs.PcUi
import io.github.justcallmesu.aristotle.ui.theme.AristotleSurfaces
import io.github.justcallmesu.aristotle.ui.theme.AristotleTextStyles
import io.github.justcallmesu.aristotle.ui.theme.AristotleTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/** W2f2: the pair form and the fingerprint comparison sit on wave-2 blocks: a scan block, a form block, a fingerprint block. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h1600dp")
class PairBlocksUiTest {
    val rule = createComposeRule()

    @get:Rule
    val ordered = registeredFirst(rule)

    private var density = 1f
    private var block = Color.Unspecified
    private var onBlock = Color.Unspecified
    private var surface = Color.Unspecified
    private var pcName = androidx.compose.ui.text.TextStyle.Default
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun string(id: Int, vararg args: Any) = context.resources.getString(id, *args)

    private fun px(dp: Int): Float = dp * density

    private val fingerprint = ByteArray(32) { it.toByte() }
    private val endpoint = ServerEndpoint("192.168.1.5", 8760, Network.Lan)

    private class Calls {
        var scan = 0
        var next = 0
        var pair = 0
        var match = 0
        var mismatch = 0
    }

    private val calls = Calls()

    private fun actions() = PairActions(
        onAddressChange = {},
        onCodeChange = {},
        onDeviceNameChange = {},
        onContinue = { calls.next++ },
        onFingerprintMatches = { calls.match++ },
        onFingerprintMismatch = { calls.mismatch++ },
        onPair = { calls.pair++ },
        onScan = { calls.scan++ },
    )

    private fun entry(busy: Boolean = false, scanError: ScanError? = null, codeError: CodeFieldError? = null) = PairUiState(
        address = "192.168.1.5",
        code = "K7M2 9QXA",
        deviceName = "Pixel 8",
        busy = busy,
        scanError = scanError,
        codeError = codeError,
    )

    private fun compare(busy: Boolean = false) = entry(busy = busy).copy(step = PairStep.Compare(endpoint, fingerprint))

    private fun confirmed(busy: Boolean = false, scanned: Boolean = false, codeError: CodeFieldError? = null) =
        entry(busy = busy, codeError = codeError).copy(step = PairStep.Confirmed(listOf(endpoint), fingerprint, scanned))

    private fun content(state: PairUiState, repair: RepairMode? = null) {
        rule.setContent {
            AristotleTheme(darkTheme = false) {
                density = LocalDensity.current.density
                pcName = AristotleTextStyles.pcName
                PairContent(state, notice = null, actions = actions(), repair = repair)
            }
        }
        rule.waitForIdle()
    }

    /** A dialog window is the one place Robolectric draws compose to a bitmap; the page is tagged "page". */
    private fun drawn(state: PairUiState): Pair<Bitmap, Rect> {
        rule.setContent {
            AristotleTheme(darkTheme = false) {
                density = LocalDensity.current.density
                block = AristotleSurfaces.block
                onBlock = AristotleSurfaces.onBlock
                surface = MaterialTheme.colorScheme.surface
                Dialog(onDismissRequest = {}, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
                    Box(Modifier.fillMaxSize()) {
                        Box(Modifier.testTag("page")) { PairContent(state, notice = null, actions = actions()) }
                    }
                }
            }
        }
        rule.waitForIdle()
        val decor = (ShadowDialog.getLatestDialog() as ComponentDialog).window!!.decorView
        val image = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { decor.draw(Canvas(image)) }
        return image to rule.onNodeWithTag("page").fetchSemanticsNode().boundsInWindow
    }

    private fun boundsOf(text: String) = rule.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInWindow

    private fun button(label: String) = rule.onNode(hasClickAction() and hasText(label))

    private fun layout(text: String): TextLayoutResult {
        val node = rule.onNodeWithText(text).fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        return results.first()
    }

    /** The pixel 10 dp inside the block's left edge (the slot is 8 dp in from the page), at the middle of the element's row. */
    private fun insideBlock(image: Bitmap, page: Rect, row: Rect) = image.getPixel((page.left + px(8) + px(10)).toInt(), row.center.y.toInt())

    private fun betweenSlots(image: Bitmap, page: Rect, above: Rect, below: Rect) =
        image.getPixel((page.left + px(8) + px(10)).toInt(), ((above.bottom + below.top) / 2).toInt())

    /** A pixel in the 6 dp gap under a block: at the page's horizontal centre, `below` dp under `from`. */
    private fun gapPixel(image: Bitmap, page: Rect, from: Float, below: Int) = image.getPixel(page.center.x.toInt(), (from + px(below)).toInt())

    private fun insetPixel(image: Bitmap, page: Rect, row: Rect) = image.getPixel((page.left + px(28 + 6)).toInt(), row.center.y.toInt())

    private val scanLabel get() = string(R.string.pair_scan)
    private val orLabel get() = string(R.string.pair_or_manual)
    private val addressHelp get() = string(R.string.pair_address_help)
    private val codeHelp get() = string(R.string.pair_code_help)
    private val nameHelp get() = string(R.string.pair_name_help)

    @Test
    fun `the page title is the 28 sp pcName`() {
        content(entry())
        val style = layout(string(R.string.pair_title)).layoutInput.style
        assertEquals("28 sp", 28.sp, style.fontSize)
        assertEquals("line height", 36.sp, style.lineHeight)
        assertEquals("Literata", pcName.fontFamily, style.fontFamily)
    }

    @Test
    fun `the page title is plain text, not a heading`() {
        content(entry())
        rule.onNodeWithText(string(R.string.pair_title)).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Heading))
    }

    @Test
    fun `the scan button calls its action`() {
        content(entry())
        button(scanLabel).assertIsEnabled().performClick()
        assertEquals(1, calls.scan)
    }

    @Test
    fun `the scan button is disabled while busy`() {
        content(entry(busy = true))
        button(scanLabel).assertIsNotEnabled()
    }

    @Test
    fun `the scan button and or type it in are in a block, the three fields and Continue in another`() {
        val (image, page) = drawn(entry())
        val scan = boundsOf(scanLabel)
        val or = boundsOf(orLabel)
        val address = boundsOf(addressHelp)
        val code = boundsOf(codeHelp)
        val name = boundsOf(nameHelp)
        val next = boundsOf(string(R.string.pair_continue))
        for ((what, row) in listOf("scan button" to scan, "or type it in" to or, "address" to address, "code" to code, "device name" to name, "Continue" to next)) {
            assertEquals("$what sits on the block colour", block.toArgb(), insideBlock(image, page, row))
        }
        assertEquals("the page beside the slot is the page colour", surface.toArgb(), image.getPixel((page.left + px(4)).toInt(), scan.center.y.toInt()))
        assertEquals("the 6 dp gap under the scan block is the page colour", surface.toArgb(), gapPixel(image, page, or.bottom, 19))
        assertTrue("the scan block is above the form block", or.bottom < address.top)
    }

    @Test
    fun `or type it in is a centred caption`() {
        content(entry())
        val or = boundsOf(orLabel)
        val root = rule.onRoot().fetchSemanticsNode().boundsInWindow
        assertEquals("centred on the page", root.center.x, or.center.x, px(1))
        assertEquals("text aligned to the centre", TextAlign.Center, layout(orLabel).layoutInput.style.textAlign)
    }

    @Test
    fun `no divider is drawn in the pair screen or fingerprint card source`() {
        for (file in listOf("ui/pair/PairScreen.kt", "ui/pair/FingerprintCard.kt")) {
            assertFalse("wave 2 draws no dividers: $file", PcUi.source(file).contains("HorizontalDivider"))
        }
    }

    @Test
    fun `Continue is full width and calls its action`() {
        content(entry())
        val root = rule.onRoot().fetchSemanticsNode().boundsInWindow
        val label = string(R.string.pair_continue)
        assertEquals("Continue spans the form block text width, 8 + 20 dp from each side", root.width - 2 * px(28), button(label).fetchSemanticsNode().boundsInWindow.width, px(1))
        button(label).performClick()
        assertEquals(1, calls.next)
    }

    @Test
    fun `Continue is disabled while busy`() {
        content(entry(busy = true))
        button(string(R.string.pair_connecting)).assertIsNotEnabled()
    }

    @Test
    fun `Pair is full width and calls its action`() {
        content(confirmed())
        val root = rule.onRoot().fetchSemanticsNode().boundsInWindow
        val label = string(R.string.pair_action)
        assertEquals("Pair spans the form block text width", root.width - 2 * px(28), button(label).fetchSemanticsNode().boundsInWindow.width, px(1))
        button(label).assertIsEnabled().performClick()
        assertEquals(1, calls.pair)
    }

    @Test
    fun `Pair is disabled while busy`() {
        content(confirmed(busy = true))
        button(string(R.string.pair_pairing)).assertIsNotEnabled()
    }

    @Test
    fun `a refused code shows the code error, its help line and Try again full width`() {
        content(confirmed(codeError = CodeFieldError.Invalid))
        rule.onNodeWithText(string(R.string.code_error_invalid), useUnmergedTree = true).assertExists()
        rule.onNodeWithText(string(R.string.code_error_help, string(R.string.pair_command)), substring = true, useUnmergedTree = true).assertExists()
        val root = rule.onRoot().fetchSemanticsNode().boundsInWindow
        val retry = button(string(R.string.pair_try_again))
        assertEquals(root.width - 2 * px(28), retry.fetchSemanticsNode().boundsInWindow.width, px(1))
        retry.performClick()
        assertEquals(1, calls.pair)
    }

    @Test
    fun `the fingerprint actions are stacked, match over no match, full width, each calling its own callback`() {
        content(compare())
        val root = rule.onRoot().fetchSemanticsNode().boundsInWindow
        val match = button(string(R.string.fp_match))
        val noMatch = button(string(R.string.fp_no_match))
        val m = match.fetchSemanticsNode().boundsInWindow
        val n = noMatch.fetchSemanticsNode().boundsInWindow
        assertEquals("match spans the block text width", root.width - 2 * px(28), m.width, px(1))
        assertEquals("no match spans the block text width", root.width - 2 * px(28), n.width, px(1))
        assertTrue("match is above no match: $m vs $n", m.bottom <= n.top)
        match.performClick()
        assertEquals(1, calls.match)
        assertEquals(0, calls.mismatch)
        noMatch.performClick()
        assertEquals(1, calls.mismatch)
        assertEquals(1, calls.match)
    }

    @Test
    fun `the fingerprint actions are off while busy`() {
        content(compare(busy = true))
        button(string(R.string.pair_pairing)).assertIsNotEnabled()
        button(string(R.string.fp_no_match)).assertIsNotEnabled()
    }

    @Test
    fun `the fingerprint comparison is a block under the form block`() {
        val (image, page) = drawn(compare())
        val title = boundsOf(string(R.string.fp_title))
        val name = boundsOf(nameHelp)
        val match = boundsOf(string(R.string.fp_match))
        assertEquals("the comparison title is on the block colour", block.toArgb(), insideBlock(image, page, title))
        assertEquals("the match button row is on the block colour", block.toArgb(), insideBlock(image, page, match))
        assertEquals("a gap separates it from the form block", surface.toArgb(), betweenSlots(image, page, name, title))
        assertEquals("the form block keeps the fields", block.toArgb(), insideBlock(image, page, name))
    }

    @Test
    fun `the scanned fingerprint stays inside the form block, on the onBlock fill`() {
        val (image, page) = drawn(confirmed(scanned = true))
        val qr = boundsOf(string(R.string.fp_from_qr))
        val pair = boundsOf(string(R.string.pair_action))
        val name = boundsOf(nameHelp)
        assertTrue("the fingerprint line is below the fields: $qr vs $name", qr.top > name.bottom)
        assertEquals("the inset is the onBlock fill", onBlock.toArgb(), insetPixel(image, page, qr))
        assertNotEquals("the inset differs from the block colour", block.toArgb(), insetPixel(image, page, qr))
        assertEquals("the pair button is on the block colour", block.toArgb(), insideBlock(image, page, pair))
        assertEquals("no gap between the fields and the Pair button", block.toArgb(), betweenSlots(image, page, name, pair))
    }

    @Test
    fun `the typed-in fingerprint stays inside the form block, on the onBlock fill`() {
        val (image, page) = drawn(confirmed(scanned = false))
        val matched = boundsOf(string(R.string.fp_matched))
        val pair = boundsOf(string(R.string.pair_action))
        val name = boundsOf(nameHelp)
        assertTrue("the fingerprint line is below the fields: $matched vs $name", matched.top > name.bottom)
        assertEquals("the inset is the onBlock fill", onBlock.toArgb(), insetPixel(image, page, matched))
        assertNotEquals("the inset differs from the block colour", block.toArgb(), insetPixel(image, page, matched))
        assertEquals("the pair button is on the block colour", block.toArgb(), insideBlock(image, page, pair))
        assertEquals("no gap between the fields and the Pair button", block.toArgb(), betweenSlots(image, page, name, pair))
    }

    @Test
    fun `the scan error is still a polite live region`() {
        content(entry(scanError = ScanError.Malformed))
        val text = string(R.string.scan_error_malformed)
        rule.onNodeWithText(text).assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun `the pair message is still a polite live region under the step area`() {
        content(entry().copy(message = PairMessage.ServerError))
        val text = string(R.string.pair_message_server_error, string(R.string.pair_command))
        rule.onNodeWithText(text).assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        assertTrue("the message is below Continue", boundsOf(text).top > boundsOf(string(R.string.pair_continue)).bottom)
    }
}
