package io.github.justcallmesu.aristotle.ui.chat

import android.app.Activity
import android.app.Dialog
import android.view.WindowManager
import androidx.activity.ComponentDialog
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import io.github.justcallmesu.aristotle.data.chat.ApprovalChoice
import io.github.justcallmesu.aristotle.data.chat.ClarifyAnswer
import io.github.justcallmesu.aristotle.data.chat.ClarifyQuestion
import io.github.justcallmesu.aristotle.data.chat.Prompt
import io.github.justcallmesu.aristotle.data.chat.SecretKind
import io.github.justcallmesu.aristotle.testutil.registeredFirst
import io.github.justcallmesu.aristotle.ui.theme.AristotleTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowDialog

/** Q51: the prompt sheet's own window is FLAG_SECURE while a sudo / secret prompt is on it, and only then. */
@RunWith(RobolectricTestRunner::class)
class PromptSheetWindowTest {
    val rule = createComposeRule()

    @get:Rule
    val ordered = registeredFirst(rule)

    private val actions = object : PromptActions {
        override fun hide() {}
        override fun closeWithdrawn() {}
        override fun choose(key: String, choice: ApprovalChoice) {}
        override fun confirmAlways(key: String) {}
        override fun cancelAlways() {}
        override fun answerClarify(key: String, answers: Map<String, ClarifyAnswer>) {}
        override fun answerSecret(key: String, field: SecretField) {}
        override fun declineSecret(key: String, field: SecretField) {}
    }

    /**
     * SecureWhileShown flags the activity window too, and a sheet with the Inherit policy copies that flag. It gets no
     * activity here, so only the sheet's own secure policy can set the flag on the dialog window.
     */
    private fun show(prompt: Prompt, sheet: PromptSheetState = PromptSheetState()) {
        rule.setContent {
            CompositionLocalProvider(LocalActivity provides null) {
                AristotleTheme(darkTheme = false) { PromptSheet(prompt, sheet, "session · profile", actions) }
            }
        }
        rule.waitForIdle()
    }

    private fun sheetWindowFlags(): Int = ((ShadowDialog.getLatestDialog() as Dialog) as ComponentDialog).window!!.attributes.flags

    private fun secure(): Boolean = (sheetWindowFlags() and WindowManager.LayoutParams.FLAG_SECURE) != 0

    @Test
    fun `a sudo prompt's window is secure`() {
        show(Prompt.Secret("srq-1", SecretKind.Sudo, "sudo ls", null))
        assertTrue("window flags ${sheetWindowFlags()}", secure())
    }

    @Test
    fun `a clarify prompt's window is not secure`() {
        show(Prompt.Clarify("p-1", 1L, listOf(ClarifyQuestion("p-1", "Which one?", listOf("a", "b"), false))))
        assertFalse("window flags ${sheetWindowFlags()}", secure())
    }

    @Test
    fun `a withdrawn secret prompt's window is not secure`() {
        val secret = Prompt.Secret("srq-2", SecretKind.Sudo, "sudo ls", null)
        show(secret, PromptSheetState(withdrawn = secret))
        assertFalse("window flags ${sheetWindowFlags()}", secure())
    }

    private var prompt by mutableStateOf<Prompt?>(null)
    private var sheetState by mutableStateOf(PromptSheetState())
    private var activity: Activity? = null

    /** The real activity this time: the sheet and SecureWhileShown both act on their own window. [withActivity] false: only the sheet's own policy can flag its window. */
    private fun showLive(first: Prompt, state: PromptSheetState = PromptSheetState(), withActivity: Boolean = true) {
        prompt = first
        sheetState = state
        rule.setContent {
            activity = LocalActivity.current
            CompositionLocalProvider(LocalActivity provides if (withActivity) activity else null) {
                AristotleTheme(darkTheme = false) { PromptSheet(prompt, sheetState, "session · profile", actions) }
            }
        }
        rule.waitForIdle()
    }

    private fun activitySecure(): Boolean = (activity!!.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0

    /** W2b3 MINOR-1: SecureWhileShown holds the activity window for a sudo prompt and lets go when it is withdrawn. */
    @Test
    fun `the activity window is secure while a sudo prompt shows and clear once it is withdrawn`() {
        val secret = Prompt.Secret("srq-3", SecretKind.Sudo, "sudo ls", null)
        showLive(secret)
        assertTrue("activity flags while the sudo prompt shows", activitySecure())
        sheetState = PromptSheetState(withdrawn = secret)
        rule.waitForIdle()
        assertFalse("activity flags after it is withdrawn", activitySecure())
    }

    /** W2b3 MINOR-1: the sheet stays open across the prompt change, so its own window has to follow `secret`. */
    @Test
    fun `a clarify prompt that becomes a secret prompt makes the sheet window secure`() {
        showLive(Prompt.Clarify("p-2", 1L, listOf(ClarifyQuestion("p-2", "Which one?", listOf("a", "b"), false))), withActivity = false)
        assertFalse("sheet flags before the switch ${sheetWindowFlags()}", secure())
        prompt = Prompt.Secret("srq-4", SecretKind.Sudo, "sudo ls", null)
        rule.waitForIdle()
        assertTrue("sheet flags after the switch ${sheetWindowFlags()}", secure())
    }
}
