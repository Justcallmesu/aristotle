package io.github.justcallmesu.aristotle.ui

import android.app.Dialog
import android.os.SystemClock
import android.view.MotionEvent
import androidx.activity.ComponentDialog
import androidx.compose.ui.test.junit4.createComposeRule
import io.github.justcallmesu.aristotle.data.AppInfo
import io.github.justcallmesu.aristotle.data.Diagnostics
import io.github.justcallmesu.aristotle.testutil.registeredFirst
import io.github.justcallmesu.aristotle.ui.theme.AristotleTheme
import java.io.File
import java.nio.file.Files
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowDialog

/** W2b2 MINOR-2: the crash dialog ignores a tap outside it (a tap in the gutter included); Back still dismisses it. */
@RunWith(RobolectricTestRunner::class)
class CrashDialogDismissTest {
    val rule = createComposeRule()

    @get:Rule
    val ordered = registeredFirst(rule)

    private val root: File = Files.createTempDirectory("crash-dialog").toFile()
    private lateinit var diagnostics: Diagnostics

    @After
    fun cleanUp() {
        root.deleteRecursively()
    }

    private fun show() {
        diagnostics = Diagnostics(File(root, "log"), File(root, "crash"), File(root, "share"), AppInfo("1.0.0", 12, "14", 34, "Xiaomi", "22101320G"))
        diagnostics.record("main", RuntimeException("boom"))
        rule.setContent { AristotleTheme(darkTheme = false) { CrashReportDialog(diagnostics) } }
        rule.waitUntil(5_000) { diagnostics.crashOffered.value }
        rule.waitForIdle()
    }

    private fun tapAt(dialog: Dialog, x: Float, y: Float) {
        val down = SystemClock.uptimeMillis()
        for ((action, at) in listOf(MotionEvent.ACTION_DOWN to down, MotionEvent.ACTION_UP to down + 40)) {
            val event = MotionEvent.obtain(down, at, action, x, y, 0)
            rule.runOnUiThread { dialog.dispatchTouchEvent(event) }
            event.recycle()
        }
        rule.waitForIdle()
    }

    @Test
    fun `a tap outside or in the gutter does not dismiss the crash dialog`() {
        show()
        val dialog = ShadowDialog.getLatestDialog() as ComponentDialog
        val density = dialog.context.resources.displayMetrics.density
        val height = dialog.context.resources.displayMetrics.heightPixels
        tapAt(dialog, -50f, -50f)
        tapAt(dialog, 10 * density, height / 2f)
        tapAt(dialog, 10 * density, 4 * density)
        Thread.sleep(300)
        rule.waitForIdle()
        assertTrue("still offered after outside taps", diagnostics.crashOffered.value)
    }

    @Test
    fun `Back dismisses the crash dialog`() {
        show()
        (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed()
        rule.waitUntil(5_000) { !diagnostics.crashOffered.value }
    }
}
