package io.github.justcallmesu.aristotle.ui.components

import android.app.Dialog
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.view.MotionEvent
import android.view.WindowManager
import androidx.activity.ComponentDialog
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.hasText
import io.github.justcallmesu.aristotle.testutil.registeredFirst
import io.github.justcallmesu.aristotle.ui.theme.AristotleSurfaces
import io.github.justcallmesu.aristotle.ui.theme.AristotleTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/** W2b2: the shared dialog is a Block 20 dp in from the sides, centred, its destructive button is `error`, and Back / an outside tap follow each dialog's rule. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FloatingDialogUiTest {
    val rule = createComposeRule()

    @get:Rule
    val ordered = registeredFirst(rule)

    private var dismissed = 0
    private var lockOn by mutableStateOf(false)
    private var destructiveClicks = 0
    private var screenWidthPx = 0
    private var screenHeightPx = 0
    private var density = 1f
    private var error = Color.Unspecified
    private var primary = Color.Unspecified
    private var block = Color.Unspecified

    private fun show(dismissOnBackPress: Boolean = true, dismissOnClickOutside: Boolean = true) {
        rule.setContent {
            CompositionLocalProvider(LocalAppLockOn provides lockOn) {
                AristotleTheme(darkTheme = false) {
                    val metrics = LocalContext.current.resources.displayMetrics
                    screenWidthPx = metrics.widthPixels
                    screenHeightPx = metrics.heightPixels
                    density = metrics.density
                    error = MaterialTheme.colorScheme.error
                    primary = MaterialTheme.colorScheme.primary
                    block = AristotleSurfaces.block
                    FloatingDialog(
                        onDismissRequest = { dismissed++ },
                        modifier = Modifier.testTag("block"),
                        title = { Text("Unpair Home PC?") },
                        text = { Text("The pairing is removed from this phone.") },
                        dismissButton = { DialogButton(onClick = { dismissed++ }) { Text("Cancel") } },
                        confirmButton = { DialogButton(onClick = { destructiveClicks++ }, destructive = true) { Text("Unpair") } },
                        dismissOnBackPress = dismissOnBackPress,
                        dismissOnClickOutside = dismissOnClickOutside,
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    private fun latestDialog(): ComponentDialog = ShadowDialog.getLatestDialog() as ComponentDialog

    private fun textColour(text: String): Color {
        val node = rule.onNode(hasText(text), useUnmergedTree = true).fetchSemanticsNode()
        val results = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        return results.first().layoutInput.style.color
    }

    @Test
    fun `the block sits 20 dp in from both sides`() {
        show()
        val bounds = rule.onNodeWithTag("block").fetchSemanticsNode().boundsInWindow
        val gutter = 20 * density
        assertEquals("left inset", gutter, bounds.left, 1f)
        assertEquals("right inset", screenWidthPx - gutter, bounds.right, 1f)
    }

    @Test
    fun `the block is the 28 dp raised surface`() {
        show()
        val decor = latestDialog().window!!.decorView
        val image = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { decor.draw(Canvas(image)) }
        val bounds = rule.onNodeWithTag("block").fetchSemanticsNode().boundsInWindow
        val left = bounds.left.toInt()
        val top = bounds.top.toInt()
        val radius = 28 * density
        assertEquals("fill is the block colour", block.toArgb(), image.getPixel(image.width / 2, image.height / 2))
        assertEquals("straight edge is filled", block.toArgb(), image.getPixel(left + 1, image.height / 2))
        assertTrue("the corner is rounded off, not the block colour", image.getPixel(left + 1, top + 1) != block.toArgb())
        assertEquals("the curve is over by the radius", block.toArgb(), image.getPixel(left + radius.toInt() + 2, top + 1))
    }

    @Test
    fun `the destructive button is error and Cancel is primary`() {
        show()
        assertEquals(error, textColour("Unpair"))
        assertEquals(primary, textColour("Cancel"))
    }

    @Test
    fun `a button tap reaches its callback`() {
        show()
        rule.onNode(hasText("Unpair")).performClick()
        assertEquals(1, destructiveClicks)
    }

    @Test
    fun `Back asks to dismiss`() {
        show()
        latestDialog().onBackPressedDispatcher.onBackPressed()
        rule.waitForIdle()
        assertEquals(1, dismissed)
    }

    @Test
    fun `with dismissOnBackPress false Back does not dismiss`() {
        show(dismissOnBackPress = false)
        latestDialog().onBackPressedDispatcher.onBackPressed()
        rule.waitForIdle()
        assertEquals(0, dismissed)
        rule.onNodeWithTag("block").assertIsDisplayed()
    }

    private fun tapOutside(dialog: Dialog) = tapAt(dialog, -50f, -50f)

    private fun tapAt(dialog: Dialog, x: Float, y: Float) {
        val down = SystemClock.uptimeMillis()
        for ((action, at) in listOf(MotionEvent.ACTION_DOWN to down, MotionEvent.ACTION_UP to down + 40)) {
            val event = MotionEvent.obtain(down, at, action, x, y, 0)
            rule.runOnUiThread { dialog.dispatchTouchEvent(event) }
            event.recycle()
        }
        rule.waitForIdle()
    }

    /** A point 10 dp in from the left edge, level with the middle of the block: inside the 20 dp gutter. */
    private fun tapInGutter() {
        val bounds = rule.onNodeWithTag("block").fetchSemanticsNode().boundsInWindow
        tapAt(latestDialog(), 10 * density, bounds.center.y)
    }

    @Test
    fun `a tap outside asks to dismiss`() {
        show()
        tapOutside(latestDialog())
        assertEquals(1, dismissed)
    }

    @Test
    fun `with dismissOnClickOutside false a tap outside does not dismiss`() {
        show(dismissOnClickOutside = false)
        tapOutside(latestDialog())
        assertEquals(0, dismissed)
        rule.onNodeWithTag("block").assertIsDisplayed()
    }

    @Test
    fun `a tap in the side gutter asks to dismiss`() {
        show()
        tapInGutter()
        assertEquals(1, dismissed)
    }

    @Test
    fun `with dismissOnClickOutside false a tap in the side gutter does not dismiss`() {
        show(dismissOnClickOutside = false)
        tapInGutter()
        assertEquals(0, dismissed)
        rule.onNodeWithTag("block").assertIsDisplayed()
    }

    @Test
    fun `a tap on empty space inside the block does not dismiss`() {
        show()
        val bounds = rule.onNodeWithTag("block").fetchSemanticsNode().boundsInWindow
        tapAt(latestDialog(), bounds.left + 4 * density, bounds.center.y)
        assertEquals(0, dismissed)
        rule.onNodeWithTag("block").assertIsDisplayed()
    }

    private fun isSecure(): Boolean = (latestDialog().window!!.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0

    @Test
    fun `with the app lock on the dialog window is secure`() {
        lockOn = true
        show()
        assertTrue("window flags ${latestDialog().window!!.attributes.flags}", isSecure())
    }

    @Test
    fun `with the app lock off the dialog window is not secure`() {
        show()
        assertFalse("window flags ${latestDialog().window!!.attributes.flags}", isSecure())
    }

    @Test
    fun `turning the app lock on and off while the dialog is open follows`() {
        show()
        lockOn = true
        rule.waitForIdle()
        assertTrue("after lock on", isSecure())
        lockOn = false
        rule.waitForIdle()
        assertFalse("after lock off", isSecure())
    }

    /** W2b2 MINOR-3: the window is edge to edge with an explicit adjust mode, so the keyboard inset reaches the content. */
    @Test
    fun `the dialog window is edge to edge with an adjust mode, not mode 0`() {
        show()
        val window = latestDialog().window!!
        val adjust = window.attributes.softInputMode and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST
        assertTrue("adjust mode $adjust", adjust == WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE || adjust == WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        assertTrue("layout in screen", (window.attributes.flags and WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN) != 0)
    }

    @Test
    fun `the block rises above the keyboard inset`() {
        show()
        val before = rule.onNodeWithTag("block").fetchSemanticsNode().boundsInWindow
        val keyboard = (300 * density).toInt()
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, keyboard))
            .setVisible(WindowInsetsCompat.Type.ime(), true)
            .build()
        rule.runOnUiThread { ViewCompat.dispatchApplyWindowInsets(latestDialog().window!!.decorView, insets) }
        rule.waitForIdle()
        val after = rule.onNodeWithTag("block").fetchSemanticsNode().boundsInWindow
        assertTrue("block bottom ${after.bottom} is above the keyboard top ${screenHeightPx - keyboard} (was ${before.bottom})", after.bottom <= screenHeightPx - keyboard + 1f)
    }
}
