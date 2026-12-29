package io.github.justcallmesu.aristotle.ui.components

import android.app.Dialog
import androidx.activity.ComponentDialog
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.unit.dp
import io.github.justcallmesu.aristotle.testutil.registeredFirst
import io.github.justcallmesu.aristotle.ui.theme.AristotleTheme
import org.junit.Assert.assertEquals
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
    private var dismissed = 0
    private var screenWidthPx = 0
    private var screenHeightPx = 0
    private var density = 1f

    private fun show() {
        rule.setContent {
            AristotleTheme(darkTheme = false) {
                val metrics = LocalContext.current.resources.displayMetrics
                screenWidthPx = metrics.widthPixels
                screenHeightPx = metrics.heightPixels
                density = metrics.density
                if (open) {
                    FloatingSheet(onDismissRequest = { dismissed++ }) {
                        Text("Row", modifier = Modifier.fillMaxWidth().height(56.dp).testTag("row"))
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
    fun `a tap in the side margin asks to dismiss`() {
        show()
        rule.onNodeWithTag("row").performTouchInput { click(Offset(-4.dp.toPx(), centerY)) }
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
    fun `TalkBack gets a dismiss action on the block`() {
        show()
        val dismissAction = SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss)
        rule.onNode(dismissAction).assertExists()
        rule.onNode(dismissAction).performSemanticsAction(SemanticsActions.Dismiss)
        rule.waitForIdle()
        assertEquals(1, dismissed)
    }
}
