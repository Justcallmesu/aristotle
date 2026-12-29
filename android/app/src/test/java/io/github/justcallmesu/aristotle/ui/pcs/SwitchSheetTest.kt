package io.github.justcallmesu.aristotle.ui.pcs

import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.MAX_PCS
import io.github.justcallmesu.aristotle.data.SwitchResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** design.md §5 Switch sheet (Q149): one tap switches with the tapped id; the answer decides whether the sheet closes. */
class SwitchSheetTest {
    private val sheet = PcUi.source("ui/pcs/SwitchSheet.kt")

    private class Fake(private val answer: SwitchResult) {
        val calls = mutableListOf<String>()
        val picker = PcPicker { id -> calls += id; answer }
    }

    @Test
    fun aTapOnAnotherPcCallsSwitchToWithThatIdAndClosesTheSheet() = runBlocking {
        val fake = Fake(SwitchResult.Activated)
        assertEquals(PickResult.Close, fake.picker.pick("pc2", activePcId = "pc1"))
        assertEquals(listOf("pc2"), fake.calls)
    }

    @Test
    fun aTapOnTheActiveRowJustClosesAndSwitchesNothing() = runBlocking {
        val fake = Fake(SwitchResult.Activated)
        assertEquals(PickResult.Close, fake.picker.pick("pc1", activePcId = "pc1"))
        assertTrue(fake.calls.isEmpty())
    }

    @Test
    fun anUnavailablePcKeepsTheSheetOpenWithALine() = runBlocking {
        val fake = Fake(SwitchResult.Unavailable)
        assertEquals(PickResult.Message(R.string.pc_switch_unavailable), fake.picker.pick("pc2", "pc1"))
    }

    @Test
    fun aMissingPcKeepsTheSheetOpenWithALine() = runBlocking {
        val fake = Fake(SwitchResult.Missing)
        assertEquals(PickResult.Message(R.string.pc_switch_missing), fake.picker.pick("pc2", "pc1"))
    }

    @Test
    fun anUnreadablePcClosesTheSheetBecauseHomesBannerNamesIt() = runBlocking {
        val fake = Fake(SwitchResult.Unreadable)
        assertEquals(PickResult.Close, fake.picker.pick("pc2", "pc1"))
        assertEquals(listOf("pc2"), fake.calls)
    }

    @Test
    fun theSheetCallsThePickerWithTheTappedRowsIdAndShowsEachAnswer() {
        assertTrue(sheet.contains("val picker = remember(actions) { PcPicker(actions::switchTo) }"))
        assertTrue(sheet.contains("picker.pick(entry.pcId, activeId)"))
        assertTrue(sheet.contains("PickResult.Close -> onDismiss()"))
        assertTrue(sheet.contains("is PickResult.Message -> message = result.text"))
        // The answer is a polite live region; rows are off while a switch is running (no double tap).
        assertTrue(sheet.contains("liveRegion = LiveRegionMode.Polite"))
        assertTrue(sheet.contains("enabled = !busy"))
    }

    @Test
    fun theAddRowIsDisabledAtEightPcsAndSaysUpToEight() {
        assertFalse(SwitchSheetRules.addDisabled(MAX_PCS - 1))
        assertTrue(SwitchSheetRules.addDisabled(MAX_PCS))
        assertEquals(8, MAX_PCS)
        assertTrue(sheet.contains("enabled = !atCap"))
        assertTrue(sheet.contains("R.string.pc_max, MAX_PCS"))
    }

    @Test
    fun theAddRowStartsMp5sEntryPointAndShowsItsCapMessage() {
        assertTrue(sheet.contains("actions.addPc()"))
        assertTrue(sheet.contains("AddPcResult.Started -> onDismiss()"))
        assertTrue(sheet.contains("AddPcResult.LimitReached -> message = R.string.pc_limit_reached"))
        assertTrue(sheet.contains("stringResource(it, MAX_PCS)"))
    }

    @Test
    fun theSheetFollowsTheSpec() {
        // W2a: the Material sheet lives in FloatingSheet only; this file draws no divider (the Add row is spaced, not ruled).
        assertTrue(sheet.contains("FloatingSheet(onDismissRequest = onDismiss)"))
        assertFalse(sheet.contains("ModalBottomSheet("))
        assertFalse(sheet.contains("HorizontalDivider"))
        assertTrue(PcUi.between(sheet, "text = stringResource(R.string.pc_switch_title)", ")").contains("headlineSmall") || sheet.contains("style = MaterialTheme.typography.headlineSmall"))
        assertTrue(sheet.contains("semantics { heading() }"))
        assertTrue(sheet.contains(".selectableGroup()"))
        assertTrue(sheet.contains("role = Role.RadioButton"))
        assertTrue(sheet.contains("heightIn(min = ROW_MIN_HEIGHT)"))
        assertEquals(64, Regex("ROW_MIN_HEIGHT = (\\d+)\\.dp").find(sheet)!!.groupValues[1].toInt())
        assertTrue(sheet.contains("MaterialTheme.shapes.medium"))
        assertTrue("SwitchRow must exist, or the check below reads the whole file", sheet.contains("private fun SwitchRow"))
        assertTrue("the SwitchRow radio marker must exist", sheet.substringAfter("private fun SwitchRow").contains("RadioButton(selected = selected"))
        val row = PcUi.between(sheet, "private fun SwitchRow", "RadioButton(selected = selected")
        assertTrue("the active row (SwitchRow, keyed on selected) takes the shared selected look", row.contains(".selectedRow(selected)"))
        assertFalse("no other fill on the row", row.contains(".background("))
        assertTrue(sheet.contains("MaterialTheme.typography.titleMedium, color = selectedRowContent(selected), maxLines = 1, overflow = TextOverflow.Ellipsis"))
        assertTrue(sheet.contains("Sizes.listRowHeight"))
        assertTrue(sheet.contains("collectionInfo = CollectionInfo(rowCount = entries.size, columnCount = 1)"))
    }

    @Test
    fun theSheetScrollsAndNoRowHasAFixedHeightSoLargeTextCannotClipIt() {
        assertTrue(sheet.contains("verticalScroll(rememberScrollState())"))
        assertFalse("rows grow with their text", Regex("\\.height\\(").containsMatchIn(sheet))
        // 8 rows of at least 64 dp plus the title and Add row do not fit a 490 dp tall landscape window: scrolling is needed there.
        val content = 8 * 64 + 56 + 48
        assertTrue(content > 490)
    }

    @Test
    fun theActiveRowShowsAddressNetworkAndStateAndTheOthersOnlyTheirLastUse() {
        assertTrue(sheet.contains("line = if (entry.active) activeLine else lastUsedLine(entry)"))
        val chip = PcUi.source("ui/pcs/PcChip.kt")
        assertTrue(chip.contains("R.string.pc_row_active"))
        assertTrue(chip.contains("sessions_offline_since"))
        val used = PcUi.between(sheet, "internal fun lastUsedLine", "private val ROW_MIN_HEIGHT")
        assertFalse("an inactive PC has no live state", used.contains("offline") || used.contains("seen"))
    }

    @Test
    fun theRowIsOneRadioNodeSpokenWithNameLineAndPositionInTheList() {
        assertTrue(sheet.contains("collectionItemInfo = CollectionItemInfo(index, 1, 0, 1)"))
        assertTrue(sheet.contains("R.string.pc_row_spoken"))
        assertTrue("the spoken name comes from PcLabel.spoken()", sheet.contains("label.spoken()"))
        assertTrue(PcUi.source("ui/pcs/PcChip.kt").contains("R.string.pc_fingerprint_spoken"))
        assertTrue("the radio is drawn, the row is the target", sheet.contains("RadioButton(selected = selected, onClick = null"))
    }
}
