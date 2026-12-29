package io.github.justcallmesu.aristotle.ui.pcs

import io.github.justcallmesu.aristotle.data.PcName
import io.github.justcallmesu.aristotle.data.PcRemoved
import io.github.justcallmesu.aristotle.data.RemovalReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** design.md §5: Settings › Connection & PCs rows, Unpair one PC, Rename PC and the "PC removed this phone" banner. */
class PcSettingsUiTest {
    private val settings = PcUi.source("ui/settings/SettingsPcs.kt")
    private val connection = PcUi.source("ui/settings/SettingsConnection.kt")
    private val dialogs = PcUi.source("ui/pcs/PcDialogs.kt")
    private val banner = PcUi.source("ui/pcs/PcRemovedBanner.kt")

    private fun two() = PcUi.entries(
        PcUi.stored("pc1", "192.168.1.5", PcUi.pin("AAAA")),
        PcUi.stored("pc2", "192.168.1.6", PcUi.pin("BBBB")),
        names = mapOf("pc1" to PcName(server = "little-boy"), "pc2" to PcName(server = "cachyos-asus-1", user = "work")),
        pointer = "pc1",
    )

    // ---- Settings rows ----------------------------------------------------------------------------------------------

    @Test
    fun eachPcRowOffersRenamePairAgainAndUnpairAndNoSwitch() {
        for (key in listOf("R.string.pc_rename)", "R.string.settings_repair)", "R.string.settings_unpair_confirm)")) assertTrue(key, settings.contains("Text(stringResource($key)"))
        assertEquals("the three actions call their own callbacks", 1, Regex("TextButton\\(onClick = onRename").findAll(settings).count())
        assertTrue(settings.contains("TextButton(onClick = onPairAgain"))
        assertTrue(settings.contains("onClick = onUnpair,"))
        assertFalse("Settings is for add, rename, pair again and unpair", settings.contains("switchTo") || settings.contains("pc_switch_title"))
        assertTrue("Unpair is the red one", settings.contains("textButtonColors(contentColor = colors.error)"))
    }

    @Test
    fun eachActionNamesItsPcForTalkBackAndTheRowSaysExpandedOrCollapsed() {
        assertTrue(settings.contains("R.string.pc_rename_for, spoken"))
        assertTrue(settings.contains("R.string.pc_pair_again_for, spoken"))
        assertTrue(settings.contains("R.string.pc_unpair_for, spoken"))
        assertTrue(settings.contains("R.string.pc_actions_show, spoken"))
        assertTrue(settings.contains("stateDescription = state"))
        assertTrue(settings.contains("R.string.pc_state_expanded"))
        assertTrue(settings.contains("R.string.pc_state_collapsed"))
        assertTrue(settings.contains("R.drawable.ic_arrow_drop_up else R.drawable.ic_expand_more"))
    }

    @Test
    fun theActivePcIsTaggedAndStartsExpandedAndThePcsComeFirst() {
        assertTrue(settings.contains("if (entry.active) ActiveTag()"))
        assertTrue(settings.contains("rememberSaveable { mutableStateOf(pcs.active?.pcId) }"))
        assertTrue(settings.contains("secondaryContainer"))
        assertTrue(settings.contains("MaterialTheme.shapes.extraSmall"))
        val section = PcUi.between(connection, "internal fun ConnectionSection", "title = stringResource(R.string.settings_saved_addresses)")
        assertTrue("PCs list, then the fingerprint, then the addresses", section.indexOf("PcListSection(pcs, link)") < section.indexOf("FingerprintBlock(pin)"))
        assertTrue("the slice ends at the saved-addresses title, not at the end of the file", section.length < connection.substringAfter("internal fun ConnectionSection").length)
    }

    @Test
    fun theOldPairAgainAndUnpairRowsAreGoneAndTheRestOfThePageStaysForTheActivePc() {
        assertFalse(connection.contains("onRepair") || connection.contains("SettingsSheet.Unpair") || connection.contains("settings_unpair"))
        for (kept in listOf("R.string.settings_saved_addresses", "FindPcBlock(find", "R.string.settings_history", "R.string.settings_keep_connected")) assertTrue(kept, connection.contains(kept))
        assertTrue(settings.contains("R.string.pc_settings_scope"))
        assertTrue("Add a PC is a tonal button", settings.contains("FilledTonalButton("))
        assertTrue(settings.contains("pcs.actions.addPc() == AddPcResult.LimitReached"))
        assertTrue(settings.contains("R.string.pc_max, MAX_PCS"))
    }

    @Test
    fun theHistoryOfThePageIsTheActivePcsOwnLines() {
        val model = PcUi.source("ui/settings/SettingsViewModel.kt")
        assertTrue(model.contains("activePc.flatMapLatest { pcId -> if (pcId == null) flowOf(emptyList()) else history.entries(pcId) }"))
    }

    @Test
    fun aRowOfAnotherPcPairsAgainBySwitchingFirstAndTheActiveOneOpensItsFormAtOnce() {
        val app = PcUi.source("ui/AristotleApp.kt")
        val action = PcUi.between(app, "override fun pairAgain(pcId: String) {", "override fun addPc() = container.addPc()\n        },\n    )\n    // TY1")
        assertTrue(action.contains("if (pcId == pc.pcId)"))
        assertTrue(action.contains("page = PairedPage.Repair"))
        assertTrue("one atomic switcher call, no delay", action.contains("container.pcSwitcher.switchAndPairAgain(pcId)"))
        assertTrue("MPF item 7: the result is not dropped, it says what the sheet says", action.contains("PcPicker.messageFor(result)"))
        assertEquals(io.github.justcallmesu.aristotle.R.string.pc_switch_unavailable, PcPicker.messageFor(io.github.justcallmesu.aristotle.data.SwitchResult.Unavailable))
        assertEquals(io.github.justcallmesu.aristotle.R.string.pc_switch_missing, PcPicker.messageFor(io.github.justcallmesu.aristotle.data.SwitchResult.Missing))
        assertNull(PcPicker.messageFor(io.github.justcallmesu.aristotle.data.SwitchResult.Activated))
        assertNull("Unreadable has Home's banner", PcPicker.messageFor(io.github.justcallmesu.aristotle.data.SwitchResult.Unreadable))
        assertFalse("no settle delay any more", app.contains("REPAIR_AFTER_SWITCH_MS") || app.contains("pendingRepair"))
        assertTrue(app.contains("withContext(NonCancellable) { container.pcSwitcher.switchTo(id) }"))
    }

    // ---- Unpair one PC ----------------------------------------------------------------------------------------------

    @Test
    fun theUnpairTextNamesTheNextPcWhenTheActiveOneGoes() {
        val entries = two()
        val labels = PcLabels.of(entries)
        // pc1 is active; nextAfterRemoving(pc1) answers pc2 (named by its rename).
        assertEquals(UnpairNext.Switches("work"), UnpairRules.next(entries[0], "pc2", labels))
    }

    @Test
    fun anotherPcsUnpairSaysTheActivePcStaysInsteadOfPromisingASwitch() {
        val entries = two()
        val labels = PcLabels.of(entries)
        // pc2 is not active; nextAfterRemoving(pc2) answers the active pc1.
        assertEquals(UnpairNext.Stays("little-boy"), UnpairRules.next(entries[1], "pc1", labels))
    }

    @Test
    fun theLastPcOpensThePairScreenAndIsTheOnlyCaseThatMentionsTheDebugLog() {
        val entries = PcUi.entries(PcUi.stored("pc1", "192.168.1.5"), names = mapOf("pc1" to PcName(server = "little-boy")))
        val labels = PcLabels.of(entries)
        val last = UnpairRules.next(entries.single(), null, labels)
        assertEquals(UnpairNext.Last, last)
        assertTrue(UnpairRules.mentionsLogCleared(last))
        val two = two()
        assertFalse("another PC stays: no promise the log is cleared (P14)", UnpairRules.mentionsLogCleared(UnpairRules.next(two[0], "pc2", PcLabels.of(two))))
        assertFalse(UnpairRules.mentionsLogCleared(UnpairRules.next(two[1], "pc1", PcLabels.of(two))))
    }

    @Test
    fun theNextPcIsNamedLikeItsRowWithTheSuffixWhenNamesCollide() {
        val entries = PcUi.entries(
            PcUi.stored("a", "10.0.0.1", PcUi.pin("4F2A")), PcUi.stored("b", "10.0.0.2", PcUi.pin("77D1")),
            names = mapOf("a" to PcName(server = "box"), "b" to PcName(server = "box")), pointer = "a",
        )
        assertEquals(UnpairNext.Switches("box · 77D1"), UnpairRules.next(entries[0], "b", PcLabels.of(entries)))
    }

    @Test
    fun theUnpairTextsNeverPromiseAClearedDebugLogAndTheLogLineIsGuarded() {
        for (locale in listOf("values", "values-in")) {
            val s = PcUi.strings(locale)
            for (key in listOf("pc_unpair_text", "pc_unpair_text_last", "pc_unpair_knows", "pc_unpair_knows_no_command", "pc_unpair_next", "pc_unpair_stays", "pc_unpair_last", "pc_unpair_title")) {
                assertFalse("$locale $key", Regex("debug|log\\b", RegexOption.IGNORE_CASE).containsMatchIn(s.getValue(key)))
            }
        }
        assertTrue(dialogs.contains("if (next != null && UnpairRules.mentionsLogCleared(next)) Text(stringResource(R.string.pc_unpair_log_cleared))"))
        assertEquals("the log line has no other use", 1, Regex("pc_unpair_log_cleared").findAll(dialogs + settings + PcUi.source("ui/AristotleApp.kt")).count())
    }

    @Test
    fun theUnpairDialogFollowsTheSpec() {
        assertTrue(dialogs.contains("R.string.pc_unpair_title, name"))
        assertTrue(dialogs.contains("UnpairRules.textRes(next), name"))
        assertTrue(dialogs.contains("SelectionContainer"))
        assertTrue(dialogs.contains("ConnectionRows.revokeCommand(deviceId)"))
        assertTrue(dialogs.contains("surfaceContainerHighest"))
        assertTrue(dialogs.contains("AristotleTextStyles.codeInline"))
        // W2b2: the shared dialog draws Cancel as a primary text button and the destructive confirm as an error text button.
        assertTrue("confirm is a destructive dialog button", dialogs.contains("DialogButton(onClick = onConfirm, enabled = next != null, destructive = true)"))
        assertTrue("cancel is a dialog text button", dialogs.contains("DialogButton(onClick = onDismiss)"))
        assertFalse("buttons are not auto-focused", dialogs.contains("FocusRequester") || dialogs.contains("requestFocus"))
        // The next PC is computed before Unpair can be confirmed (progress meanwhile).
        assertTrue(settings.contains("UnpairRules.next(target, pcs.actions.nextAfterRemoving(target.pcId), pcs.labels)"))
        assertTrue(settings.contains("next = unpairNext"))
        assertTrue("the revoke line names that PC's device id, never a made-up one", settings.contains("deviceId = target.deviceId"))
        assertFalse(settings.contains("?: plan.entry.pcId") || settings.contains("deviceId ?: "))
    }

    // ---- Rename PC --------------------------------------------------------------------------------------------------

    @Test
    fun theRenameFieldIsLimitedTo32CharactersWithACounter() {
        assertEquals(32, RenameRules.MAX)
        assertEquals("a".repeat(32), RenameRules.limit("a".repeat(50)))
        assertEquals("short", RenameRules.limit("short"))
        // A cut never splits a surrogate pair, and it counts code points like the display cut (one emoji is one character).
        assertEquals("a".repeat(31) + "\uD83D\uDDA5", RenameRules.limit("a".repeat(31) + "\uD83D\uDDA5"))
        assertEquals("\uD83D\uDDA5".repeat(32), RenameRules.limit("\uD83D\uDDA5".repeat(40)))
        assertEquals(32, RenameRules.count("\uD83D\uDDA5".repeat(32)))
        assertTrue(dialogs.contains("onValueChange = { text = RenameRules.limit(it) }"))
        assertTrue(dialogs.contains("R.string.pc_rename_counter, length, RenameRules.MAX"))
        assertTrue("TalkBack reads 6 of 32", dialogs.contains("R.string.pc_rename_counter_description, length, RenameRules.MAX"))
        assertTrue("the counter counts code points", dialogs.contains("val length = RenameRules.count(text)"))
        assertTrue(dialogs.contains("contentDescription = counterSpoken"))
        assertTrue(dialogs.contains("singleLine = true"))
    }

    @Test
    fun theRenameHintShowsThePcsOwnNameOrTheAddressWhenItHasNone() {
        assertTrue(dialogs.contains("entry.serverName?.let { stringResource(R.string.pc_rename_hint, PcNameRules.display(it)) } ?: stringResource(R.string.pc_rename_hint_address)"))
    }

    @Test
    fun saveNeedsAChangeAndAnEmptyNameGoesBackToTheServersName() {
        val named = two()[1] // user rename "work", server name "cachyos-asus-1"
        val plain = two()[0] // server name only
        assertEquals("work", RenameRules.initial(named))
        assertEquals("little-boy", RenameRules.initial(plain))
        assertFalse("unchanged", RenameRules.canSave("work", RenameRules.initial(named)))
        assertFalse("unchanged after trimming", RenameRules.canSave("  little-boy ", RenameRules.initial(plain)))
        assertTrue(RenameRules.canSave("home", RenameRules.initial(named)))
        assertTrue("emptying a rename is a change", RenameRules.canSave("", RenameRules.initial(named)))
        assertNull("empty = the server name", RenameRules.toStore(""))
        assertNull("blank = the server name", RenameRules.toStore("   "))
        assertEquals("home", RenameRules.toStore("home"))
        assertEquals("home", RenameRules.toStore("\u202Ehome"))
        assertTrue(dialogs.contains("enabled = canSave"))
        assertTrue(dialogs.contains("onSave(RenameRules.toStore(text))"))
    }

    @Test
    fun anEmptyFieldOnAPcWithNoNameYetIsNotAChange() {
        val noName = PcUi.entries(PcUi.stored("pc1", "192.168.1.5")).single()
        assertEquals("", RenameRules.initial(noName))
        assertFalse(RenameRules.canSave("", RenameRules.initial(noName)))
    }

    @Test
    fun theRenameIsStoredAsTheUsersNameThroughPcNames() {
        val app = PcUi.source("ui/AristotleApp.kt")
        assertTrue(app.contains("override fun rename(pcId: String, name: String?) = container.pcNames.rename(pcId, name)"))
    }

    // ---- the removal banner -----------------------------------------------------------------------------------------

    @Test
    fun onlyARevokeOrAnUnreadablePairingIsNewsAndTheLatestRemovalReplacesTheFirst() {
        fun removed(id: String, reason: RemovalReason) = PcRemoved(id, id, reason)
        assertEquals(removed("a", RemovalReason.Revoked), PcRemovedRules.shown(removed("a", RemovalReason.Revoked)))
        assertEquals(removed("a", RemovalReason.Unreadable), PcRemovedRules.shown(removed("a", RemovalReason.Unreadable)))
        assertNull("the user's own Unpair", PcRemovedRules.shown(removed("a", RemovalReason.Unpaired)))
        assertNull("the Keystore page's Pair again", PcRemovedRules.shown(removed("a", RemovalReason.PairAgain)))
        assertNull(PcRemovedRules.shown(null))
        // One banner at a time: the screen draws what `PcSwitcher.removed` holds now (a second removal replaced the first, MP4 Q164).
        var held: PcRemoved? = removed("a", RemovalReason.Revoked)
        held = removed("b", RemovalReason.Revoked)
        assertEquals("b", PcRemovedRules.shown(held)?.pcId)
        assertTrue(PcUi.source("ui/sessions/SessionsScreen.kt").contains("PcRemovedBanner(\n            removed = news,"))
    }

    @Test
    fun theBannerSitsUnderTheHeadOnChatsAndStocksAndClearsItselfWhenItIsNotNews() {
        val home = PcUi.source("ui/sessions/SessionsScreen.kt")
        val content = home.substringAfter("fun SessionsContentView(")
        val head = content.indexOf("HomeHead(state, actions, control, stocksMode = stocksShown, chipLine = stocksShown || page != null)")
        val banner = content.indexOf("RemovedBanner(pcs)")
        val stocks = content.indexOf("if (stocksShown) {")
        val list = content.indexOf("ListBody(state")
        assertTrue("under the head, before the Stocks body and the list with the PC block", head >= 0 && head < banner && banner < stocks && stocks < list)
        assertTrue(home.contains("LaunchedEffect(removed) { if (removed != null && news == null) pcs.actions.dismissRemoved() }"))
    }

    @Test
    fun theBannerTitleSaysWhatHappenedPerReasonAndAnOwnUnpairShowsNone() {
        assertEquals(io.github.justcallmesu.aristotle.R.string.pc_banner_title, PcRemovedRules.title(RemovalReason.Revoked))
        assertEquals(io.github.justcallmesu.aristotle.R.string.pc_banner_title_unreadable, PcRemovedRules.title(RemovalReason.Unreadable))
        assertNull("the user's own Unpair is no news", PcRemovedRules.shown(PcRemoved("a", "a", RemovalReason.Unpaired)))
    }

    @Test
    fun theBannerFollowsTheSpec() {
        assertTrue(banner.contains("surfaceContainerHighest"))
        assertTrue(banner.contains("MaterialTheme.shapes.medium"))
        assertTrue("error-coloured ic_error, 20 dp, decoration", banner.contains("R.drawable.ic_error") && banner.contains("tint = colors.error") && banner.contains("BANNER_ICON = 20.dp"))
        assertTrue(banner.contains("PcRemovedRules.title(removed.reason), name)"))
        assertTrue(banner.contains("val name = PcNameRules.display(removed.name)"))
        assertTrue(banner.contains("MaterialTheme.typography.titleSmall"))
        assertTrue(banner.contains("R.string.pc_banner_body, it"))
        assertTrue(banner.contains("colors.onSurfaceVariant"))
        assertTrue("Pair again names its PC", banner.contains("R.string.pc_pair_again_for, PcNameRules.clean(removed.name)"))
        assertTrue("a 48 dp close button", banner.contains("IconButton(onClick = onDismiss)"))
        assertTrue(banner.contains("R.string.pc_banner_dismiss"))
        assertTrue("polite live region on the texts only, so the button keeps its own action", banner.contains("liveRegion = LiveRegionMode.Polite"))
        assertTrue("the body names the PC the app is on now", PcUi.source("ui/sessions/SessionsScreen.kt").contains("nowOn = pcs.activeLabel"))
    }

    @Test
    fun theBannerButtonsDismissAndRepairThroughTheSwitcher() {
        val app = PcUi.source("ui/AristotleApp.kt")
        assertTrue(app.contains("override fun dismissRemoved() = container.pcSwitcher.removedShown()"))
        val pair = PcUi.between(app, "override fun pairAgainRemoved(removed: PcRemoved) {", "override fun dismissRemoved")
        assertTrue(pair.contains("container.addPc()") && pair.contains("container.pcSwitcher.removedShown()"))
    }

    /** MP5 drew the Replace dialog; checked against §5 (Q160, Q163): three actions, every button on ButtonShape (§3). W2b2: the window and its shape are the shared FloatingDialog's. */
    @Test
    fun theReplaceDialogMatchesDesignMd() {
        val dialog = PcUi.between(PcUi.source("ui/pair/PairScreen.kt"), "private fun ReplaceDialog(", "@Composable\nprivate fun")
        assertTrue(dialog.contains("Button(onClick = actions.onReplace, shape = ButtonShape)"))
        assertTrue(dialog.contains("FilledTonalButton(onClick = actions.onAddSeparately, shape = ButtonShape)"))
        assertTrue(dialog.contains("TextButton(onClick = actions.onReplaceCancelled, shape = ButtonShape)"))
        assertTrue(dialog.contains("FloatingDialog("))
        assertFalse(dialog.contains("extraLarge"))
        assertEquals("mono, two rows", 2, Regex("fontFamily = AtkinsonMonoFamily").findAll(dialog).count())
        assertTrue(dialog.contains("surfaceContainerHighest"))
    }
}
