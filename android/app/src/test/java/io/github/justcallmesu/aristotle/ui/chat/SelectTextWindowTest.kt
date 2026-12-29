package io.github.justcallmesu.aristotle.ui.chat

import android.app.Dialog
import android.view.WindowManager
import androidx.activity.ComponentDialog
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import io.github.justcallmesu.aristotle.testutil.registeredFirst
import io.github.justcallmesu.aristotle.ui.components.LocalAppLockOn
import io.github.justcallmesu.aristotle.ui.theme.AristotleTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowDialog

/** Q-AL1: the full-screen "Select text" dialog is its own window, so it follows the app lock itself. */
@RunWith(RobolectricTestRunner::class)
class SelectTextWindowTest {
    val rule = createComposeRule()

    @get:Rule
    val ordered = registeredFirst(rule)

    private var lockOn by mutableStateOf(false)

    private fun show() {
        rule.setContent {
            CompositionLocalProvider(LocalAppLockOn provides lockOn) {
                AristotleTheme(darkTheme = false) { SelectTextScreen(MessageTarget(MessageRole.Assistant, "hello"), onClose = {}) }
            }
        }
        rule.waitForIdle()
    }

    private fun flags(): Int = ((ShadowDialog.getLatestDialog() as Dialog) as ComponentDialog).window!!.attributes.flags

    private fun secure(): Boolean = (flags() and WindowManager.LayoutParams.FLAG_SECURE) != 0

    @Test
    fun `with the app lock on the select text window is secure`() {
        lockOn = true
        show()
        assertTrue("window flags ${flags()}", secure())
    }

    @Test
    fun `with the app lock off the select text window is not secure`() {
        show()
        assertFalse("window flags ${flags()}", secure())
    }

    @Test
    fun `turning the app lock on and off while it is open follows`() {
        show()
        lockOn = true
        rule.waitForIdle()
        assertTrue("after lock on", secure())
        lockOn = false
        rule.waitForIdle()
        assertFalse("after lock off", secure())
    }
}
