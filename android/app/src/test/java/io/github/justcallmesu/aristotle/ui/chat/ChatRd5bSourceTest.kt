package io.github.justcallmesu.aristotle.ui.chat

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * RD5b: the chat screen's wiring of the RD45 fixes, as source rules. The decisions themselves are pure and tested in
 * [ChatDockRd5bTest]; these pin that the composables call them, so a deleted call or a dropped argument fails here.
 */
class ChatRd5bSourceTest {
    private val dir = listOf(File("src/main/java"), File("app/src/main/java")).first { it.exists() }
        .resolve("io/github/justcallmesu/aristotle/ui/chat")

    private fun source(name: String): String = dir.resolve(name).readText()

    /** The text of top-level `fun [name](` up to its closing brace at column 0. */
    private fun function(file: String, name: String): String {
        val text = source(file)
        val start = Regex("""fun $name\(""").find(text)?.range?.first ?: error("$name not in $file")
        val end = text.indexOf("\n}\n", start)
        return text.substring(start, if (end < 0) text.length else end)
    }

    private fun assertInOrder(text: String, vararg parts: String) {
        val at = parts.map { part -> text.indexOf(part).also { assertTrue("missing: $part", it >= 0) } }
        assertEquals("order of ${parts.toList()}", at.sorted(), at)
    }

    private fun count(text: String, part: String): Int = Regex(Regex.escape(part)).findAll(text).count()

    private val screen get() = function("ChatScreen.kt", "ChatContentView")

    @Test
    fun everyWindowTheChatOpensFeedsTheCoverRule() {
        val view = screen
        for (feed in listOf(
            "modelSheet = state.model.open,",
            "modelConfirm = state.model.confirm != null,",
            "messageSheet = sheetFor != null,",
            "selectText = selecting != null,",
            "stopDialog = background != null && state.background.confirm != null,",
            "promptSheet = sheetShows,",
            "attachMenu = attachMenu,",
        )) {
            assertTrue("missing: $feed", view.contains(feed))
        }
        assertTrue(view.contains("onAttachMenu = { attachMenu = it }"))
        assertTrue(function("Composer.kt", "Composer").contains("onMenu = onAttachMenu"))
        val attach = function("AttachmentViews.kt", "AttachButton")
        assertInOrder(attach, "DisposableEffect(open) {", "menuChanged(open)", "onDispose { menuChanged(false) }")
    }

    @Test
    fun theDockMovesThePromptStateOnlyThroughItsStep() {
        val view = screen
        assertTrue(view.contains("val dockStep = ChatDock.step(dockMemory, current, waiting, state.sheet.open, loaded = feed.loaded, covered = covered, layout = layout)"))
        assertInOrder(
            view,
            "LaunchedEffect(dockStep) {",
            "dockMemory = dockStep.memory",
            "DockMove.Hide, DockMove.Lower -> actions.hide()",
            "DockMove.Raise -> onOpenSheet()",
            "DockMove.None -> Unit",
        )
        assertTrue(view.contains("chat.prompts.mapNotNullTo(HashSet()) { prompt -> prompt.key.takeIf { it !in state.sheet.answered } }"))
        assertFalse("the old raise is gone", view.contains("ChatDock.raise("))
        // A sheet being lowered again is not drawn for the frame before it goes.
        assertTrue(view.contains("if (sheetShows && dockStep.move != DockMove.Lower)"))
    }

    @Test
    fun theApprovalIsDrawnOverTheSubagentPage() {
        val view = screen
        assertTrue(view.contains("val host = ChatDock.host(subagentPage = child != null)"))
        assertTrue(view.contains("dock.approval?.takeIf { host == DockHost.Chat }"))
        val overPage = view.substringAfter("SubagentPage(child, state.subagent, live, subagents)", missingDelimiterValue = "")
        assertInOrder(overPage, "if (host == DockHost.OverSubagent) {", "dock.approval?.let { prompt ->", "ApprovalDock(")
    }

    @Test
    fun theDockDrawsWhatItsButtonsSay() {
        val dock = function("ApprovalDock.kt", "ApprovalDock")
        assertTrue(dock.contains("fun ApprovalDock(prompt: Prompt.Approval,"))
        assertTrue(dock.contains("ApprovalContent(prompt, ChatDock.buttons(prompt, sheet, answerable, still), guarded, measured)"))
        assertFalse("no empty block for a prompt that is not an approval", dock.contains("else if"))
        val content = function("ApprovalDock.kt", "ApprovalContent")
        assertTrue(content.contains("if (buttons.main.isNotEmpty()) DenyAllowRow(prompt.key, buttons, actions)"))
        assertTrue(content.contains("if (buttons.confirming) AlwaysConfirm(prompt.key, buttons.off, actions)"))
        assertTrue(content.contains("if (buttons.later.isNotEmpty()) LaterChoices(prompt.key, buttons, actions)"))
        val row = function("ApprovalDock.kt", "DenyAllowRow")
        assertTrue(row.contains("for (choice in buttons.main) {"))
        assertEquals(2, count(row, "enabled = !buttons.off,"))
        val later = function("ApprovalDock.kt", "LaterChoices")
        assertTrue(later.contains("val offers = buttons.later"))
        assertEquals(2, count(later, "enabled = !buttons.off,"))
        assertTrue(source("ChatDock.kt").contains("val off = promptBusy(sheet, prompt.key) || !promptArmed(sheet, prompt.key, answerable) || !still"))
    }

    @Test
    fun theWaitingChipFollowsItsRule() {
        assertTrue(function("Composer.kt", "Composer").contains("if (ComposerLogic.showsWaitingChip(state, waitingFor)) ComposerWaitingChip(onOpenPrompt)"))
        assertTrue(screen.contains("waitingFor = current,"))
    }

    @Test
    fun theComposerIsCoveredOnlyByAModalSheet() {
        val key = source("ComposerState.kt")
        assertTrue(key.contains("ChatDock.sheetShows(sheet.current(chat), sheet.withdrawn, sheet.open) -> ComposerMode.Covered"))
        assertFalse(key.contains("sheet.visible(chat) -> ComposerMode.Covered"))
        val composer = function("Composer.kt", "Composer")
        assertTrue(composer.contains("HintLine(hintText(ComposerLogic.busyHint(state, command)))"))
        assertTrue(composer.contains("if (!busyExtras) ComposerLogic.hint(state, command)?.let { HintLine(hintText(it)) }"))
    }

    @Test
    fun theTitleAndModelColumnIsOneFortyEightDpButton() {
        val line = function("ChatScreen.kt", "ModelLine")
        val column = line.substringAfter("Column(", missingDelimiterValue = "").substringBefore("verticalArrangement")
        assertInOrder(
            column,
            "modifier = modifier",
            ".heightIn(min = Sizes.minTouchTarget)",
            ".clickable(role = Role.Button, onClick = onClick)",
            ".semantics { contentDescription = description }",
        )
        assertEquals("one target: the column", 1, count(line, "clickable("))
        assertInOrder(line, "content()", "Row(verticalAlignment = Alignment.CenterVertically")
        val bar = function("ChatScreen.kt", "ChatTopBar")
        assertTrue(bar.contains("ModelLine(chat, fallbackProfile, onOpenModels, modifier = Modifier.weight(1f)) {"))
        assertTrue("the title stays a heading of its own", bar.contains("Modifier.semantics(mergeDescendants = true) { heading() }"))
        assertFalse(bar.contains("clickable("))
    }

    @Test
    fun theStackIsMeasuredBeforeTheApproval() {
        val area = function("ChatScreen.kt", "DockArea")
        assertInOrder(
            area,
            "Layout(contents = listOf(approval, stack))",
            "val stackPlaced = stacks.map { it.measure(loose) }",
            "val room = ChatDock.approvalRoom(constraints.maxHeight, stackPlaced.sumOf { it.height })",
            "val approvalPlaced = approvals.map { it.measure(loose.copy(maxHeight = room)) }",
            "val placed = approvalPlaced + stackPlaced",
        )
        assertInOrder(screen, "DockArea(", "approval = {", "ApprovalDock(", "stack = {", "StatusStack(")
    }

    @Test
    fun answeredElsewhereHasOneTimerWhereverTheDockIsDrawn() {
        assertTrue(function("PromptSheet.kt", "Withdrawn").contains("if (!docked) CloseWithdrawnLater(prompt.key, actions)"))
        assertInOrder(screen, "CloseWithdrawnLater(dock.approval?.takeIf { it == withdrawn }?.key, actions)", "CompositionLocalProvider(")
    }

    @Test
    fun theLeftoverSubtitleAndChipNamesAreGone() {
        for (file in dir.listFiles().orEmpty().filter { it.extension == "kt" }) {
            val text = file.readText()
            for (name in listOf("SubtitleLead", "ChatSubtitle", "chipLabel")) assertFalse("$name in ${file.name}", text.contains(name))
        }
    }
}
