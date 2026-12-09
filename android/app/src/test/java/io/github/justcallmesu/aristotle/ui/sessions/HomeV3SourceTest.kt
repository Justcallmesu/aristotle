package io.github.justcallmesu.aristotle.ui.sessions

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** design.md §5 Home (v3, option B): the structural rules, read from the sources (the project's tests have no Compose runtime). */
class HomeV3SourceTest {
    private val pkg = "java/io/github/justcallmesu/aristotle"

    private fun file(path: String): File = listOf(File("src/main/$path"), File("app/src/main/$path")).first { it.exists() || it.parentFile?.exists() == true }

    private fun source(path: String): String = file("$pkg/$path").readText()

    private val screen = source("ui/sessions/SessionsScreen.kt")
    private val blocks = source("ui/sessions/HomeBlocks.kt")
    private val bar = source("ui/sessions/HomeBar.kt")
    private val pcBlock = source("ui/sessions/PcBlock.kt")
    private val meters = source("ui/sessions/PcMeters.kt")
    private val limits = source("ui/sessions/PlanLimitsRow.kt")
    private val nameButton = source("ui/pcs/PcNameButton.kt")
    private val avatar = source("ui/sessions/ProfileAvatar.kt")
    private val homeFiles = listOf(screen, blocks, bar, pcBlock, meters, limits, nameButton, avatar)

    private fun squash(text: String) = text.replace(Regex("\\s+"), " ")

    // ---- what v3 deletes ------------------------------------------------------------------------------------------

    @Test
    fun theV2HomePiecesAreGone() {
        for (text in homeFiles) {
            for (word in listOf("BottomAppBar", "FloatingActionButton", "HorizontalDivider", "Divider(", "LiveCard", "LazyRow", "HomeModeSwitch", "PcStatusCard", "LimitBar", "LimitMeter")) {
                assertFalse("$word must not be on Home", text.contains(word))
            }
        }
        assertFalse(file("$pkg/ui/sessions/PcStatusCard.kt").exists())
        assertFalse(file("$pkg/ui/sessions/HomeModeSwitch.kt").exists())
    }

    // ---- composition ----------------------------------------------------------------------------------------------

    @Test
    fun theListHoldsThePcBlockThenLiveNowThenHistoryOnTheBlockGuttersAndGaps() {
        val list = screen.substringAfter("private fun HomeList(")
        val pc = list.indexOf("item(key = \"pc-block\")")
        val live = list.indexOf("item(key = \"live-now\")")
        val history = list.indexOf("itemsIndexed(home.ledger")
        assertTrue("PC block, then Live now, then History", pc in 0 until live && live < history)
        assertTrue(squash(list).contains("contentPadding = PaddingValues(start = Spacing.blockGutter, end = Spacing.blockGutter, top = Spacing.blockGap, bottom = bottomPadding)"))
        assertTrue("blocks are 6 dp apart", list.contains("Modifier.padding(bottom = Spacing.blockGap)"))
        assertTrue("the last row scrolls clear of the bar", screen.contains("val barSpace = Sizes.barClearance + navBottom"))
        assertTrue(screen.contains("ListBody(state, pcs.activeLabel ?: address, actions, pcBlock, bottomPadding = if (showBar) barSpace else 0.dp)"))
    }

    @Test
    fun everyBlockIsABlockWithTheBlockPaddingAndHistoryIsOneBlockInSlices() {
        assertTrue(pcBlock.contains("Block(modifier.fillMaxWidth())") && pcBlock.contains("Modifier.padding(Spacing.blockPadding)"))
        assertTrue(blocks.contains("Block(modifier.fillMaxWidth())"))
        assertTrue(blocks.contains("BlockShape.copy("))
        assertTrue(blocks.contains("color = AristotleSurfaces.block"))
        assertTrue("first slice has the top corners, last the bottom ones", blocks.contains("first) BlockShape.topStart else ZeroCornerSize") && blocks.contains("last) BlockShape.bottomStart else ZeroCornerSize"))
        assertTrue(screen.contains("BlockSlice(first = index == 0, last = index == home.ledger.lastIndex)"))
        assertEquals("no rounded shape of its own", 0, homeFiles.sumOf { Regex("RoundedCornerShape\\(").findAll(it).count() })
    }

    @Test
    fun theHeadIsTheModeNameInDisplaySmallWithSearchAndTheAvatarAndSearchReplacesIt() {
        val head = screen.substringAfter("private fun HomeHead(")
        assertTrue(head.contains("if (stocksMode) R.string.home_mode_stocks else R.string.home_mode_chats"))
        assertTrue(head.contains("MaterialTheme.typography.displaySmall"))
        assertTrue(head.contains("SquareIconButton("))
        assertTrue("search only in Chats, only with a list", head.contains("if (!stocksMode)") && head.contains("enabled = state.items != null"))
        assertTrue("avatar is disabled offline", head.contains("enabled = state.link is LinkState.Online"))
        assertTrue(squash(screen).contains("if (state.searching) { SearchHead(state.query, actions)"))
        assertTrue("no bar while searching", screen.contains("val showBar = !state.searching"))
    }

    @Test
    fun theAvatarIsA40DpSquareMarkWithItsNameUnderItAtElevenSp() {
        assertTrue(avatar.contains("size = Sizes.squareButton, shape = SquareIconButtonShape"))
        assertTrue(avatar.contains("MaterialTheme.typography.labelSmall"))
        assertTrue(avatar.contains("DISABLED_ALPHA = 0.38f"))
        assertTrue(avatar.contains("Column("))
    }

    // ---- PC block -------------------------------------------------------------------------------------------------

    @Test
    fun theNameButtonCarriesTheChipsAccessibilityContractAndOpensTheSwitchSheet() {
        assertTrue(nameButton.contains("Surface(\n            onClick = control.onOpen,"))
        assertTrue(nameButton.contains("clearAndSetSemantics"))
        assertTrue(nameButton.contains("role = Role.Button"))
        assertTrue(nameButton.contains("R.string.pc_switch_description, control.label.spoken(), stringResource(control.state.word)"))
        assertTrue(nameButton.contains("onClick(label = clickLabel) { control.onOpen(); true }"))
        assertTrue(nameButton.contains("val clickLabel = stringResource(R.string.pc_switch_title)"))
        assertTrue(nameButton.contains("Modifier.focusRequester(control.focusRequester)"))
        assertEquals("the caret and the leading icon are decoration", 2, Regex("contentDescription = null").findAll(nameButton).count())
        assertTrue(nameButton.contains("AristotleTextStyles.pcName"))
        assertTrue(nameButton.contains("R.drawable.ic_arrow_drop_down"))
        assertFalse("offline is never red", nameButton.contains("colors.error") || nameButton.contains("MaterialTheme.colorScheme.error"))
        assertTrue("the icon swap leads the status line only offline", nameButton.contains("if (control.statusLive) {"))
        assertTrue("the sheet and its focus rule are the chip's", screen.contains("HomePcSwitcher(pcs, state.link, address, timeText) { control ->") && screen.contains("PcBlockHost(state, address, timeText, actions, control)"))
    }

    @Test
    fun newChatIsTheLargePrimaryButtonDisabledNotHiddenOffline() {
        assertTrue(pcBlock.contains("LargePrimaryButton("))
        assertTrue(pcBlock.contains("enabled = newChat.enabled"))
        assertFalse("never hidden by a condition", Regex("if \\(!?newChat\\.enabled").containsMatchIn(pcBlock))
        assertTrue(screen.contains("enabled = newChatEnabled(state.link, creating = state.creating)"))
        assertTrue("the same action as the FAB had", screen.contains("onClick = actions::newSession"))
        assertEquals("one primary button on Home", 1, homeFiles.sumOf { Regex("LargePrimaryButton\\(").findAll(it).count() })
    }

    @Test
    fun theMetersSitOnTheOnBlockTrackAndWrapByMeterAtLargeText() {
        assertTrue(meters.contains("trackColor = AristotleSurfaces.onBlock"))
        assertTrue(meters.contains("AristotleTextStyles.meterValue"))
        assertTrue(meters.contains("height(Sizes.progressLine)"))
        assertTrue(meters.contains("LinkPathRules.stacked("))
        assertTrue("one sentence for TalkBack", meters.contains("clearAndSetSemantics { contentDescription = sentence }"))
    }

    @Test
    fun theLimitsAreOneLabelledTextRowThatWrapsByGroupAndTurnsErrorFromNinetyPercent() {
        assertTrue(limits.contains("FlowRow("))
        assertTrue(limits.contains("R.string.plan_title"))
        assertTrue(limits.contains("if (limitHigh(window)) colors.error else colors.onSurface"))
        assertTrue(limits.contains("Math.round(window.usedPercent) >= PlanLimitsLogic.RED_AT"))
        assertFalse("no bars any more", limits.contains("LinearProgressIndicator"))
    }

    // ---- Live now and History -------------------------------------------------------------------------------------

    @Test
    fun liveNowIsRowsInABlockWithSeeAllAndNoStepNumber() {
        assertTrue(blocks.contains("R.string.sessions_section_live_now"))
        assertTrue(blocks.contains("TextButton(onClick = nav.open"))
        assertTrue(blocks.contains("R.string.running_see_all"))
        assertTrue(blocks.contains("heightIn(min = Sizes.listRowHeight)"))
        assertTrue(blocks.contains("R.drawable.ic_pan_tool") && blocks.contains("R.string.chat_needs_approval"))
        assertTrue(blocks.contains("liveLead(row, stale = staleAt != null)"))
        assertTrue(blocks.contains("onLongClick = { actions.showActions(row) }"))
        assertFalse("the list has no step number", blocks.lowercase().contains("step"))
    }

    @Test
    fun historyRowsHaveA52DpTimeColumnAndLongPressActions() {
        val row = blocks.substringAfter("internal fun HistoryRow(").substringBefore("/** bodyMedium at 13 sp")
        assertTrue(row.contains("heightIn(min = Sizes.listRowHeight)"))
        assertTrue(row.contains("widthIn(min = TIME_COLUMN)"))
        assertTrue(blocks.contains("TIME_COLUMN = 52.dp"))
        assertTrue(row.contains("onLongClick = { actions.showActions(row) }"))
        assertTrue(blocks.contains("R.string.sessions_section_pinned") && blocks.contains("R.string.sessions_section_today") && blocks.contains("R.string.sessions_section_yesterday") && blocks.contains("R.string.sessions_section_earlier"))
        assertTrue("paging, pull to refresh and Retry stay", screen.contains("LoadMoreAtTheEnd(") && screen.contains("PullToRefreshBox(") && screen.contains("actions::retryHistory"))
    }

    // ---- the bar --------------------------------------------------------------------------------------------------

    @Test
    fun theBarHasChatsStocksScheduledAndMoreAndSwitchesModeAsTheTitleWordsDid() {
        assertTrue(bar.contains("FloatingBar("))
        assertTrue(bar.contains("R.string.home_mode_chats") && bar.contains("R.string.home_mode_stocks"))
        assertTrue(bar.contains("BarAction(stringResource(R.string.cron_open)") && bar.contains("BarAction(stringResource(R.string.sessions_more)"))
        assertTrue("a tap on the active mode does nothing", bar.contains("onSelectMode = { if (it != mode) onMode(it) }"))
        assertTrue(screen.contains("onMode = { stocks?.onMode?.invoke(it) }"))
        assertTrue("Scheduled opens Cron for the listed profile", screen.contains("onScheduled = { onScheduled(ScheduledRequest(state.profile, state.profileName)) }"))
        assertTrue("More keeps today's menu: Running, Terminal when shown, Settings", bar.contains("R.string.running_title") && screen.contains("menuEntries = homeMenuEntries(terminalAvailable)"))
        assertTrue(squash(screen).contains(".padding(start = Spacing.barInset, end = Spacing.barInset, bottom = Spacing.barBottom)"))
    }

    @Test
    fun stocksModeKeepsItsContentAboveTheBarAndTheChipLineUnderTheTitle() {
        assertTrue(screen.contains("Column(Modifier.weight(1f).padding(bottom = barSpace).consumeWindowInsets(bottom)) { stocks.body(this) }"))
        assertTrue(screen.contains("HomeHead(state, actions, control, stocksMode = stocksShown, chipLine = stocksShown || page != null)"))
    }

    // ---- one Switch PC sheet host (RD4b MAJOR-3) -------------------------------------------------------------------

    @Test
    fun oneSwitchPcSheetHostServesTheNameButtonAndTheChipLineAndSitsAboveTheHead() {
        val uiDir = file("$pkg/ui")
        val callers = uiDir.walkTopDown().filter { it.extension == "kt" }
            .filter { Regex("(?<!fun )HomePcSwitcher\\(").containsMatchIn(it.readText()) }
            .map { it.name }.toList()
        assertEquals("only Home's content view hosts the sheet", listOf("SessionsScreen.kt"), callers)
        assertEquals(1, Regex("(?<!fun )HomePcSwitcher\\(").findAll(screen).count())
        assertEquals("one open state for the sheet", 1, uiDir.walkTopDown().filter { it.extension == "kt" }.sumOf { Regex("var sheetOpen").findAll(it.readText()).count() })
        val content = screen.substringAfter("fun SessionsContentView(").substringBefore("private class Page(")
        val host = content.indexOf("HomePcSwitcher(")
        val head = content.indexOf("HomeHead(")
        val block = content.indexOf("PcBlockHost(")
        assertTrue("the host wraps the head and the list: it opens before both", host in 0 until head && head < block)
        assertFalse("the PC block draws the control it is handed", screen.substringAfter("private fun PcBlockHost(").substringBefore("@OptIn").contains("HomePcSwitcher("))
        assertFalse("the chip line draws the control it is handed", source("ui/pcs/PcChip.kt").substringAfter("fun HomePcChip(").substringBefore("/** What a PC switch control").contains("HomePcSwitcher("))
    }
}
