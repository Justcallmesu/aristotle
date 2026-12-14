package io.github.justcallmesu.aristotle.ui.chat

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** RD5: the chat's v3 structure (design.md §5 Chat, Approval dock, Composer, Q173 / Q174) as source rules. */
class ChatV3LayoutTest {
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

    @Test
    fun theApprovalLeftTheSheetForTheDock() {
        val sheet = source("PromptSheet.kt")
        assertFalse(sheet.contains("ApprovalBody"))
        assertTrue(sheet.contains("if (shown is Prompt.Approval) return"))
        val screen = function("ChatScreen.kt", "ChatContentView")
        assertTrue(screen.contains("val sheetShows = ChatDock.sheetShows(current, withdrawn, state.sheet.open)"))
        assertTrue(screen.contains("if (sheetShows && dockStep.move != DockMove.Lower)"))
        assertFalse(screen.contains("state.sheet.visible(chat)"))
        assertTrue(screen.contains("ChatDock.step(dockMemory, current, waiting, state.sheet.open, loaded = feed.loaded, covered = covered, layout = layout)"))
    }

    @Test
    fun theApprovalDockFollowsQ41sOrderOnABlock() {
        val dock = function("ApprovalDock.kt", "ApprovalDock")
        assertTrue(dock.contains("Block("))
        assertTrue(dock.contains("verticalScroll("))
        assertTrue(dock.contains("ChatDock.buttons(prompt, sheet, answerable, still)"))
        assertTrue(source("ChatDock.kt").contains("promptArmed(sheet, prompt.key, answerable)"))
        assertTrue(dock.contains("Withdrawn(prompt, actions, docked = true)"))
        assertInOrder(
            function("ApprovalDock.kt", "ApprovalContent"),
            "NeedsApproval()",
            "Countdown(prompt.deadlineMillis, compact = true)",
            "Headline(",
            "CommandBlock(prompt.command, docked = true)",
            "R.string.prompt_reason",
            "DenyAllowRow(",
            "AlwaysConfirm(",
            "LaterChoices(",
        )
        val buttons = function("ApprovalDock.kt", "DenyAllowRow")
        assertInOrder(buttons, "OutlinedButton(", "actions.choose(key, ApprovalChoice.Deny)", "actions.choose(key, ApprovalChoice.Once)", "R.string.prompt_allow_once")
        assertEquals(2, Regex("""shape = LargeButtonShape""").findAll(buttons).count())
        assertEquals(2, Regex("""Modifier\.weight\(1f\)\.defaultMinSize\(minHeight = Sizes\.largeButton\)""").findAll(buttons).count())
        assertInOrder(function("ApprovalDock.kt", "LaterChoices"), "ApprovalChoice.Session in offers", "ApprovalChoice.Always in offers", "R.string.prompt_always_note")
    }

    @Test
    fun theDockedCommandIsSmallAndScrollsAfterFiveLines() {
        val block = function("PromptSheet.kt", "CommandBlock")
        assertTrue(block.contains("lineHeight * DOCK_COMMAND_LINES"))
        assertTrue(block.contains("if (docked) MaterialTheme.shapes.small"))
        assertTrue(source("PromptSheet.kt").contains("private const val DOCK_COMMAND_LINES = 5"))
        assertTrue(function("PromptSheet.kt", "Headline").contains("AristotleTextStyles.blockTitle"))
    }

    @Test
    fun theTopBarCarriesTheModelAndNotTheStatus() {
        val bar = function("ChatScreen.kt", "ChatTopBar")
        assertTrue(bar.contains("SquareIconButton("))
        assertTrue(bar.contains("AristotleTextStyles.chatTitle"))
        assertTrue(bar.contains("ModelLine("))
        val line = function("ChatScreen.kt", "ModelLine")
        assertTrue(line.contains("R.string.composer_model_chip"))
        assertTrue(line.contains("MaterialTheme.typography.bodySmall"))
        assertFalse(line.contains("RunningSpinner"))
        assertFalse(source("ChatScreen.kt").contains("fun Subtitle("))
    }

    @Test
    fun theComposerIsOneBlockWithoutTheModelChip() {
        val composer = function("Composer.kt", "Composer")
        assertTrue(composer.contains("Block("))
        assertTrue(composer.contains("AristotleSurfaces.onBlock"))
        assertFalse(composer.contains("modelChip"))
        val file = source("Composer.kt")
        assertFalse(file.contains("ComposerShape"))
        assertFalse(file.contains("fun ModelChip("))
        assertFalse(source("ComposerState.kt").contains("showsModelChip"))
        val queued = function("Composer.kt", "QueuedLine")
        assertTrue(queued.contains("shape = MaterialTheme.shapes.medium, color = AristotleSurfaces.onBlock"))
        assertTrue(function("AttachmentViews.kt", "AttachButton").contains("filled = false"))
        // The waiting chip stays for sheet prompts only, at 12 dp (P2).
        val chip = function("Composer.kt", "ComposerWaitingChip")
        assertTrue(chip.contains("shape = MaterialTheme.shapes.small"))
        assertFalse(chip.contains("composer_waiting_chip"))
    }

    @Test
    fun theStatusStackIsABlockLedByTheLiveLine() {
        val stack = function("StatusStack.kt", "StatusStack")
        assertTrue(stack.contains("Block("))
        assertFalse(stack.contains("surfaceContainerLow"))
        assertInOrder(stack, "LiveLineRow(", "R.plurals.status_subagents", "R.plurals.status_background")
        val line = function("StatusStack.kt", "LiveLineRow")
        assertInOrder(line, "R.string.chat_running_step", "MaterialTheme.colorScheme.tertiary", "RunningSpinner()", "SeeAllButton(")
    }

    @Test
    fun theTranscriptLosesItsCards() {
        assertFalse(function("ChatItems.kt", "NotificationCard").contains("Surface("))
        assertTrue(function("ChatItems.kt", "NotificationCard").contains("MaterialTheme.typography.bodySmall"))
        val steps = function("ChatItems.kt", "StepsBlock")
        assertTrue(steps.contains("shape = MaterialTheme.shapes.medium"))
        assertTrue(steps.contains("color = AristotleSurfaces.block"))
        assertTrue(function("ChatItems.kt", "UserBubble").contains("MaterialTheme.colorScheme.secondaryContainer"))
    }

    @Test
    fun noDividersInTheChatsBlocks() {
        for (file in listOf("ChatScreen.kt", "ApprovalDock.kt", "Composer.kt", "StatusStack.kt", "ChatItems.kt")) {
            assertFalse(file, source(file).contains("HorizontalDivider"))
        }
    }
}
