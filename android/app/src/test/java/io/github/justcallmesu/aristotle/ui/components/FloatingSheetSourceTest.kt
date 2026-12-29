package io.github.justcallmesu.aristotle.ui.components

import io.github.justcallmesu.aristotle.ui.pcs.PcUi
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** W2a: one Material sheet window for the five moved sheets, and the component draws the board's option A from theme tokens. */
class FloatingSheetSourceTest {
    private val moved = listOf(
        "ui/settings/SettingsSheets.kt",
        "ui/pcs/SwitchSheet.kt",
        "ui/chat/ModelSheet.kt",
        "ui/sessions/SessionSheets.kt",
        "ui/chat/MessageActions.kt",
    )

    /** Code only: a name in a KDoc or a string does not count. */
    private fun code(path: String): String = PcUi.source(path)
        .replace(Regex("\"(?:\\\\.|[^\"\\\\\\n])*\""), "\"\"")
        .replace(Regex("/\\*[\\s\\S]*?\\*/"), "")
        .replace(Regex("//[^\\n]*"), "")

    @Test
    fun `none of the five sheet files calls ModalBottomSheet, each goes through FloatingSheet`() {
        for (path in moved) {
            val text = code(path)
            assertFalse("$path still calls ModalBottomSheet(", text.contains("ModalBottomSheet"))
            assertFalse("$path still builds a sheet state", text.contains("rememberModalBottomSheetState"))
            assertTrue("$path does not use FloatingSheet", text.contains("FloatingSheet("))
            assertFalse("$path draws a divider in its sheet", text.contains("HorizontalDivider"))
        }
    }

    /** The W2b sheets still call the Material sheet themselves; every other file under main must go through FloatingSheet. */
    private val w2b = setOf("ui/stocks/TrackRecordScreen.kt", "ui/stocks/StocksSheets.kt", "ui/stocks/ScreenerSettingsScreen.kt", "ui/chat/PromptSheet.kt")

    @Test
    fun `outside the W2b files only the component calls ModalBottomSheet`() {
        val root = PcUi.main(PcUi.PKG)
        val callers = root.walkTopDown().filter { it.isFile && it.extension == "kt" }
            .map { it.relativeTo(root).path }
            .filter { Regex("(?<!\\w)ModalBottomSheet\\(").containsMatchIn(code(it)) }
            .toSet()
        assertTrue("callers: $callers", callers == setOf("ui/components/FloatingSheet.kt") + w2b)
    }

    @Test
    fun `the component is a Block 8 dp in, without a handle, from tokens and no raw colours`() {
        val text = code("ui/components/FloatingSheet.kt")
        assertTrue(text.contains("dragHandle = null"))
        assertTrue(text.contains("skipPartiallyExpanded = true"))
        assertTrue("the block is the shared Block", text.contains("Block("))
        assertFalse("it does not repeat Block's surface", text.contains("BlockShape") || text.contains("AristotleSurfaces.block"))
        assertTrue(text.contains("Spacing.blockGutter"))
        assertFalse("no raw colours", Regex("Color\\(0x").containsMatchIn(text))
        assertFalse("no divider", text.contains("Divider"))
    }

    @Test
    fun `every picker sheet marks its selected row with the one shared look`() {
        val shared = code("ui/components/SelectedRow.kt")
        assertTrue(shared.contains("colors.secondaryContainer"))
        assertTrue(shared.contains("colorScheme.onSecondaryContainer"))
        for (path in listOf("ui/pcs/SwitchSheet.kt", "ui/settings/SettingsSheets.kt", "ui/chat/ModelSheet.kt", "ui/sessions/SessionSheets.kt")) {
            val text = code(path)
            assertTrue("$path does not use selectedRow(", text.contains(".selectedRow("))
            assertFalse("$path paints its own selected fill", text.contains("AristotleSurfaces.onBlock) else") || text.contains("then(if (selected) Modifier.background"))
        }
    }
}
