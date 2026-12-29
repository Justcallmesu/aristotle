package io.github.justcallmesu.aristotle.ui.components

import android.app.Dialog
import androidx.activity.ComponentDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.core.view.WindowCompat
import io.github.justcallmesu.aristotle.testutil.registeredFirst
import io.github.justcallmesu.aristotle.ui.chat.MessageRole
import io.github.justcallmesu.aristotle.ui.chat.MessageTarget
import io.github.justcallmesu.aristotle.ui.chat.SelectTextScreen
import io.github.justcallmesu.aristotle.ui.theme.AristotleTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowDialog

/** W2b4 MINOR-1: a dialog window draws its status and navigation bar icons from the in-app theme, not the system night mode. */
@RunWith(RobolectricTestRunner::class)
class DialogBarIconsTest {
    val rule = createComposeRule()

    @get:Rule
    val ordered = registeredFirst(rule)

    private var dark by mutableStateOf(false)

    private fun icons(): Pair<Boolean, Boolean> {
        val window = ((ShadowDialog.getLatestDialog() as Dialog) as ComponentDialog).window!!
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        return controller.isAppearanceLightStatusBars to controller.isAppearanceLightNavigationBars
    }

    private fun floatingDialog() = rule.setContent {
        AristotleTheme(darkTheme = dark) { FloatingDialog(onDismissRequest = {}, confirmButton = { Text("ok") }) }
    }

    private fun selectText() = rule.setContent {
        AristotleTheme(darkTheme = dark) { SelectTextScreen(MessageTarget(MessageRole.Assistant, "hello"), onClose = {}) }
    }

    @Test
    fun `FloatingDialog on Dark has light bar icons`() {
        dark = true
        floatingDialog()
        rule.waitForIdle()
        assertEquals(false to false, icons())
    }

    @Test
    fun `FloatingDialog has light bar icons on Light too, over its 60 percent scrim`() {
        floatingDialog()
        rule.waitForIdle()
        assertEquals(false to false, icons())
    }

    @Test
    fun `Select text on Dark has light bar icons`() {
        dark = true
        selectText()
        rule.waitForIdle()
        assertEquals(false to false, icons())
    }

    @Test
    fun `Select text on Light has dark bar icons`() {
        selectText()
        rule.waitForIdle()
        assertEquals(true to true, icons())
    }

    @Test
    fun `switching the theme under Select text follows, both ways`() {
        selectText()
        rule.waitForIdle()
        dark = true
        rule.waitForIdle()
        assertEquals(false to false, icons())
        dark = false
        rule.waitForIdle()
        assertEquals(true to true, icons())
    }
}
