package io.github.justcallmesu.aristotle.ui.components

import android.app.Dialog
import android.view.WindowManager
import androidx.activity.ComponentDialog
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.unit.dp
import io.github.justcallmesu.aristotle.testutil.registeredFirst
import io.github.justcallmesu.aristotle.ui.theme.AristotleTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowDialog

/** W2-Q4 A: the shared sheet shows its content, closes on the scrim, the margins, Back and TalkBack's dismiss, and floats 8 dp in from the screen's sides and bottom. */
@RunWith(RobolectricTestRunner::class)
class FloatingSheetUiTest {
    val rule = createComposeRule()

    @get:Rule
    val ordered = registeredFirst(rule)

    private var open by mutableStateOf(true)
    private var lockOn by mutableStateOf(false)
    private var dismissed = 0
    private var screenWidthPx = 0
    private var screenHeightPx = 0
    private var density = 1f

    private fun show(gesturesEnabled: Boolean = true, dismissOnOutsideTap: Boolean = true, secure: Boolean = false) {
        rule.setContent {
            CompositionLocalProvider(LocalAppLockOn provides lockOn) {
            AristotleTheme(darkTheme = false) {
                val metrics = LocalContext.current.resources.displayMetrics
                screenWidthPx = metrics.widthPixels
                screenHeightPx = metrics.heightPixels
                density = metrics.density
                if (open) {
                    FloatingSheet(
                        onDismissRequest = { dismissed++ },
                        gesturesEnabled = gesturesEnabled,
                        dismissOnOutsideTap = dismissOnOutsideTap,
                        secure = secure,
                    ) {
                        Text("Row", modifier = Modifier.fillMaxWidth().height(56.dp).testTag("row"))
                    }
                }
            }
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun `it shows its content and goes when the caller drops it`() {
        show()
        rule.onNodeWithTag("row").assertIsDisplayed()
        open = false
        rule.waitForIdle()
        rule.onNodeWithTag("row").assertDoesNotExist()
        assertEquals("closing from the caller is not a dismissal", 0, dismissed)
    }

    @Test
    fun `a tap on the scrim asks to dismiss`() {
        show()
        rule.onNodeWithContentDescription("Close sheet").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        assertEquals(1, dismissed)
    }

    @Test
    fun `Back asks to dismiss`() {
        show()
        val dialog: Dialog = ShadowDialog.getLatestDialog()
        (dialog as ComponentDialog).onBackPressedDispatcher.onBackPressed()
        rule.waitForIdle()
        assertTrue("Back reached onDismissRequest", dismissed >= 1)
    }

    @Test
    fun `the block floats 8 dp in from both sides and from the bottom`() {
        show()
        val bounds = rule.onNodeWithTag("row").fetchSemanticsNode().boundsInWindow
        val gutter = 8 * density
        assertEquals("left inset", gutter, bounds.left, 1f)
        assertEquals("right inset", screenWidthPx - gutter, bounds.right, 1f)
        assertEquals("bottom inset (nav bar inset is 0 here)", screenHeightPx - gutter, bounds.bottom, 1f)
    }

    @Test
    fun `a tap in the side margin runs the hide animation first, then asks to dismiss once`() {
        show()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("row").performTouchInput { click(Offset(-4.dp.toPx(), centerY)) }
        assertEquals("not dismissed before the hide animation has run", 0, dismissed)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals(1, dismissed)
    }

    @Test
    fun `a tap in the strip below the block asks to dismiss`() {
        show()
        rule.onNodeWithTag("row").performTouchInput { click(Offset(centerX, height + 4.dp.toPx())) }
        rule.waitForIdle()
        assertEquals(1, dismissed)
    }

    @Test
    fun `a tap on empty space inside the block does not dismiss`() {
        show()
        rule.onNodeWithTag("row").performTouchInput { click(Offset(centerX, -10.dp.toPx())) }
        rule.waitForIdle()
        assertEquals(0, dismissed)
        rule.onNodeWithTag("row").assertIsDisplayed()
    }

    @Test
    fun `the block has no dismiss action of its own, the scrim's Close sheet node closes it for TalkBack`() {
        show()
        rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss), useUnmergedTree = true).assertCountEquals(0)
        rule.onNodeWithContentDescription("Close sheet").assertHasClickAction()
    }

    @Test
    fun `with dismissOnOutsideTap false a margin tap does not dismiss and no scrim is offered`() {
        show(dismissOnOutsideTap = false)
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("row").performTouchInput { click(Offset(-4.dp.toPx(), centerY)) }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(2_000)
        rule.waitForIdle()
        assertEquals(0, dismissed)
        rule.onNodeWithTag("row").assertIsDisplayed()
        rule.onAllNodesWithContentDescription("Close sheet").assertCountEquals(0)
    }

    @Test
    fun `with dismissOnOutsideTap false a tap on the scrim above the block does not dismiss`() {
        show(dismissOnOutsideTap = false)
        val rowTop = rule.onNodeWithTag("row").fetchSemanticsNode().boundsInWindow.top
        rule.onNodeWithTag("row").performTouchInput { click(Offset(centerX, -(rowTop - 10f))) }
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(2_000)
        rule.waitForIdle()
        assertEquals(0, dismissed)
        rule.onNodeWithTag("row").assertIsDisplayed()
    }

    @Test
    fun `a swipe down dismisses a sheet with gestures on`() {
        show()
        rule.onNodeWithTag("row").performTouchInput { swipe(Offset(centerX, 0f), Offset(centerX, 400.dp.toPx()), durationMillis = 200) }
        rule.waitForIdle()
        assertEquals("the control swipe is a real dismissal", 1, dismissed)
    }

    @Test
    fun `with gesturesEnabled false a swipe down does not dismiss`() {
        show(gesturesEnabled = false)
        rule.onNodeWithTag("row").performTouchInput { swipe(Offset(centerX, 0f), Offset(centerX, 400.dp.toPx()), durationMillis = 200) }
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(2_000)
        rule.waitForIdle()
        assertEquals(0, dismissed)
        rule.onNodeWithTag("row").assertIsDisplayed()
    }

    @Test
    fun `secure true puts FLAG_SECURE on the sheet's own window`() {
        show(secure = true)
        assertTrue("window flags ${flagsOfSheetWindow()}", isSecure(flagsOfSheetWindow()))
    }

    @Test
    fun `the default sheet window is not secure`() {
        show()
        assertFalse("window flags ${flagsOfSheetWindow()}", isSecure(flagsOfSheetWindow()))
    }

    private fun isSecure(flags: Int): Boolean = (flags and WindowManager.LayoutParams.FLAG_SECURE) != 0

    @Test
    fun `with the app lock on a plain sheet's window is secure`() {
        lockOn = true
        show()
        assertTrue("window flags ${flagsOfSheetWindow()}", isSecure(flagsOfSheetWindow()))
    }

    @Test
    fun `with the app lock off a plain sheet's window is not secure`() {
        lockOn = false
        show()
        assertFalse("window flags ${flagsOfSheetWindow()}", isSecure(flagsOfSheetWindow()))
    }

    @Test
    fun `turning the app lock on and off while the sheet is open follows`() {
        show()
        lockOn = true
        rule.waitForIdle()
        assertTrue("after lock on ${flagsOfSheetWindow()}", isSecure(flagsOfSheetWindow()))
        lockOn = false
        rule.waitForIdle()
        assertFalse("after lock off ${flagsOfSheetWindow()}", isSecure(flagsOfSheetWindow()))
    }

    @Test
    fun `a secure sheet stays secure with the app lock off`() {
        lockOn = false
        show(secure = true)
        assertTrue("window flags ${flagsOfSheetWindow()}", isSecure(flagsOfSheetWindow()))
    }

    private fun flagsOfSheetWindow(): Int = (ShadowDialog.getLatestDialog() as ComponentDialog).window!!.attributes.flags
}
