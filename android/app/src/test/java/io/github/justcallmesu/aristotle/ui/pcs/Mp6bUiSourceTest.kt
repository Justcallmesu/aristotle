package io.github.justcallmesu.aristotle.ui.pcs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * MP6b: what the project cannot run as a Compose test (there is no UI harness) is pinned by source: the Replace dialog's
 * namesake variant (P22), the sheet's and the chip's focus (§5), and the strings of P18, P21 and P22.
 */
class Mp6bUiSourceTest {
    private val sheet = PcUi.source("ui/pcs/SwitchSheet.kt")
    private val chip = PcUi.source("ui/pcs/PcChip.kt")
    private val pair = PcUi.source("ui/pair/PairScreen.kt")

    @Test
    fun theReplaceDialogHasNoReplaceButtonForNamesakesAndSaysWhy() {
        assertTrue(pair.contains("if (!offer.several) Button(onClick = actions.onReplace"))
        assertTrue(pair.contains("if (offer.several) R.string.pc_replace_several else R.string.pc_replace_text"))
        assertTrue("Add as a separate PC and Cancel stay", pair.contains("FilledTonalButton(onClick = actions.onAddSeparately") && pair.contains("TextButton(onClick = actions.onReplaceCancelled"))
        assertTrue(pair.contains("is PairMessage.WrongPc -> stringResource(R.string.pair_message_wrong_pc, message.thisName, message.expectedName)"))
    }

    @Test
    fun theNamesakeDialogDoesNotAskToReplaceAndDropsTheOnThisPhonePin() {
        val dialog = PcUi.between(pair, "private fun ReplaceDialog(", "private fun PairForm(")
        assertTrue("the title says several PCs share the name, not \"Replace X?\"", dialog.contains("if (offer.several) R.string.pc_replace_title_several else R.string.pc_replace_title"))
        assertTrue("the pin of one of the namesakes is not shown", dialog.contains("if (!offer.several) Text(\"\${stringResource(R.string.pc_replace_on_phone)}"))
        assertTrue("This PC stays", dialog.contains("R.string.pc_replace_this_pc"))
        val en = PcUi.strings("values")
        val id = PcUi.strings("values-in")
        assertEquals("Several PCs are called %1\$s", en["pc_replace_title_several"])
        assertEquals("Beberapa PC bernama %1\$s", id["pc_replace_title_several"])
    }

    @Test
    fun theSheetOpensWithTheActiveRowFocused() {
        assertTrue(sheet.contains("val activeFocus = remember { FocusRequester() }"))
        assertTrue(sheet.contains("activeFocus.requestFocus()"))
        assertTrue("only the active row carries the requester", sheet.contains("modifier = if (entry.active) Modifier.focusRequester(activeFocus) else Modifier"))
        // The row is focusable (selectable), and the request waits one frame for it to be placed.
        assertTrue(sheet.contains("withFrameNanos { }"))
    }

    @Test
    fun closingTheSheetReturnsFocusToTheChip() {
        assertTrue(chip.contains("val chipFocus = remember { FocusRequester() }"))
        assertTrue(chip.contains("chipFocus.requestFocus()"))
        assertTrue(chip.contains("focusRequester = chipFocus"))
        assertTrue("every way out of the sheet goes through onDismiss", chip.contains("sheetOpen = false\n                returnFocus = true"))
        assertTrue(chip.contains("Modifier.focusRequester(focusRequester)"))
    }

    @Test
    fun theNewStringsSayWhatTheSpecSays() {
        val en = PcUi.strings("values")
        val id = PcUi.strings("values-in")
        assertEquals("This is %1\$s, not %2\$s", en["pair_message_wrong_pc"])
        assertEquals("Several PCs are called %1\$s; replace one from Settings › Connection & PCs", en["pc_replace_several"])
        assertEquals("%1\$s's pairing couldn't be read", en["pc_banner_title_unreadable"]!!.replace("\\'", "'"))
        assertTrue(id.getValue("pair_message_wrong_pc").contains("bukan"))
        assertFalse(id.getValue("pc_replace_several").contains("Replace"))
    }
}
