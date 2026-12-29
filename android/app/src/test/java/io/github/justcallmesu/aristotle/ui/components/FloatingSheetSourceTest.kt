package io.github.justcallmesu.aristotle.ui.components

import io.github.justcallmesu.aristotle.ui.pcs.PcUi
import org.junit.Assert.assertEquals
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

    /** The four files W2b moved; the stock one holds three sheets. */
    private val w2b = listOf("ui/stocks/TrackRecordScreen.kt", "ui/stocks/StocksSheets.kt", "ui/stocks/ScreenerSettingsScreen.kt", "ui/chat/PromptSheet.kt")

    @Test
    fun `no file except the component calls ModalBottomSheet`() {
        val root = PcUi.main(PcUi.PKG)
        val callers = root.walkTopDown().filter { it.isFile && it.extension == "kt" }
            .map { it.relativeTo(root).path }
            .filter { Regex("(?<!\\w)ModalBottomSheet\\(").containsMatchIn(code(it)) }
            .toSet()
        assertTrue("callers: $callers", callers == setOf("ui/components/FloatingSheet.kt"))
    }

    @Test
    fun `the W2b sheets go through FloatingSheet and keep no divider or own keyboard inset`() {
        for (path in w2b) {
            val text = code(path)
            assertTrue("$path does not use FloatingSheet", text.contains("FloatingSheet("))
            assertFalse("$path draws a divider", text.contains("Divider"))
            assertFalse("$path adds imePadding on top of the component's insets", text.contains("imePadding"))
        }
    }

    @Test
    fun `the moved window insets are applied exactly once in the component`() {
        val text = code("ui/components/FloatingSheet.kt")
        assertEquals("one insets padding", 1, Regex("windowInsetsPadding\\(").findAll(text).count())
        assertEquals("it is the sheet's own insets", 1, Regex("windowInsetsPadding\\(BottomSheetDefaults\\.windowInsets\\)").findAll(text).count())
        assertTrue("the Material sheet gets none, so they are not applied twice", text.contains("contentWindowInsets = { WindowInsets(0, 0, 0, 0) }"))
    }

    @Test
    fun `every dismissal path hides the sheet first and the component has no direct dismiss action`() {
        val text = code("ui/components/FloatingSheet.kt")
        assertTrue(text.contains("sheetState.hide()"))
        assertEquals("the margin tap goes through hideThenDismiss", 1, Regex("detectTapGestures \\{ hideThenDismiss\\(\\) \\}").findAll(text).count())
        assertFalse("no direct onDismissRequest() call from a gesture", Regex("detectTapGestures \\{ onDismissRequest\\(\\)").containsMatchIn(text))
        assertFalse("the block has no semantics dismiss action, the scrim's Close sheet covers it", text.contains("semantics"))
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
    fun `the prompt sheet turns off swipe and outside dismissal and is secure only for a secret`() {
        val text = code("ui/chat/PromptSheet.kt")
        val call = text.substringAfter("FloatingSheet(").substringBefore(") {")
        assertTrue("gesturesEnabled = false", call.contains("gesturesEnabled = false"))
        assertTrue("dismissOnOutsideTap = false", call.contains("dismissOnOutsideTap = false"))
        assertTrue("secure = secret", call.contains("secure = secret"))
        assertTrue("secret is a live secret prompt only", text.contains("val secret = withdrawn == null && shown is Prompt.Secret"))
    }

    @Test
    fun `the stock sheet rows clip their ripple to the row shape`() {
        val text = code("ui/stocks/StocksSheets.kt")
        assertEquals("pick row and watch action row", 2, Regex("clip\\(MaterialTheme\\.shapes\\.medium\\)\\.clickable\\(").findAll(text).count())
        assertEquals("every clickable in the file is one of them", 2, Regex("\\.clickable\\(").findAll(text).count())
    }

    @Test
    fun `the component maps its three guards onto the Material sheet`() {
        val text = code("ui/components/FloatingSheet.kt")
        assertTrue(text.contains("securePolicy = if (secure) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit"))
        assertTrue(text.contains("shouldDismissOnClickOutside = dismissOnOutsideTap"))
        assertTrue(text.contains("sheetGesturesEnabled = gesturesEnabled"))
        assertTrue("the margin detector is off with dismissOnOutsideTap", text.contains("if (dismissOnOutsideTap) detectTapGestures"))
    }

    @Test
    fun `every picker sheet marks its selected row with the one shared look`() {
        val shared = code("ui/components/SelectedRow.kt")
        assertTrue(shared.contains("colors.secondaryContainer"))
        assertTrue(shared.contains("colorScheme.onSecondaryContainer"))
        for (path in listOf("ui/pcs/SwitchSheet.kt", "ui/settings/SettingsSheets.kt", "ui/chat/ModelSheet.kt", "ui/sessions/SessionSheets.kt")) {
            val text = code(path)
            assertTrue("$path does not use selectedRow(", text.contains(".selectedRow("))
            if (!path.endsWith("SessionSheets.kt")) assertFalse("$path paints the selected content colour itself", text.contains("onSecondaryContainer"))
            assertFalse("$path paints its own selected fill", text.contains("AristotleSurfaces.onBlock) else") || text.contains("then(if (selected) Modifier.background"))
        }
    }
}
