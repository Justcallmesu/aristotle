package io.github.justcallmesu.aristotle.ui.components

import io.github.justcallmesu.aristotle.ui.pcs.PcUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** W2b2: one Material dialog window for every dialog in the app; the component draws the board's dialog from theme tokens. */
class FloatingDialogSourceTest {
    /** Code only: a name in a KDoc or a string does not count. */
    private fun code(path: String): String = PcUi.source(path)
        .replace(Regex("\"(?:\\\\.|[^\"\\\\\\n])*\""), "\"\"")
        .replace(Regex("/\\*[\\s\\S]*?\\*/"), "")
        .replace(Regex("//[^\\n]*"), "")

    private fun callers(call: String): Set<String> {
        val root = PcUi.main(PcUi.PKG)
        return root.walkTopDown().filter { it.isFile && it.extension == "kt" }
            .map { it.relativeTo(root).path }
            .filter { Regex("(?<!\\w)$call\\(").containsMatchIn(code(it)) }
            .toSet()
    }

    @Test
    fun `no file except the component calls AlertDialog or BasicAlertDialog`() {
        assertEquals(emptySet<String>(), callers("AlertDialog"))
        assertEquals(setOf("ui/components/FloatingDialog.kt"), callers("BasicAlertDialog"))
    }

    @Test
    fun `the eleven dialogs go through FloatingDialog`() {
        val users = callers("FloatingDialog") - "ui/components/FloatingDialog.kt"
        val expected = setOf(
            "ui/pcs/PcDialogs.kt", "ui/stocks/StocksSheets.kt", "ui/stocks/ScreenerSettingsScreen.kt", "ui/sessions/SessionSheets.kt",
            "ui/pair/PairScreen.kt", "ui/settings/SettingsConnection.kt", "ui/settings/NotificationPermissionPrompt.kt",
            "ui/CrashDialog.kt", "ui/cron/CronScreen.kt", "ui/chat/ModelSheet.kt", "ui/chat/StatusStack.kt",
        )
        assertEquals(expected, users)
        val total = expected.sumOf { Regex("(?<!\\w)FloatingDialog\\(").findAll(code(it)).count() }
        assertEquals("one call per former AlertDialog (PcDialogs has two)", 12, total)
    }

    @Test
    fun `the component is a Block from tokens, with the rise above the keyboard and no raw colours`() {
        val text = code("ui/components/FloatingDialog.kt")
        assertTrue("the block is the shared Block", text.contains("Block("))
        assertFalse("it does not repeat Block's surface", text.contains("BlockShape") || text.contains("AristotleSurfaces.block"))
        assertTrue(text.contains("imePadding()"))
        assertTrue(text.contains("usePlatformDefaultWidth = false"))
        assertTrue("the destructive button reads error", text.contains("MaterialTheme.colorScheme.error"))
        assertFalse("no raw colours", Regex("Color\\(0x").containsMatchIn(text))
        assertFalse("no divider", text.contains("Divider"))
    }

    @Test
    fun `no caller sets its own dialog shape or draws a destructive confirm as a filled or outlined error button`() {
        for (path in listOf("ui/pcs/PcDialogs.kt", "ui/cron/CronScreen.kt", "ui/settings/SettingsConnection.kt", "ui/chat/StatusStack.kt", "ui/CrashDialog.kt")) {
            val text = code(path).let {
                when {
                    path.endsWith("CronScreen.kt") -> it.substringAfter("fun DeleteDialog(")
                    path.endsWith("StatusStack.kt") -> it.substringAfter("fun StopProcessDialog(")
                    else -> it
                }
            }
            assertFalse("$path sets a dialog shape", text.contains("shapes.extraLarge"))
            assertFalse("$path draws a confirm in error itself", text.contains("contentColor = MaterialTheme.colorScheme.error"))
        }
    }
}
