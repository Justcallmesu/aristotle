package io.github.justcallmesu.aristotle.ui.chat

import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.Network
import io.github.justcallmesu.aristotle.data.ServerEndpoint
import io.github.justcallmesu.aristotle.data.chat.ApprovalChoice
import io.github.justcallmesu.aristotle.data.chat.ChatState
import io.github.justcallmesu.aristotle.data.chat.ClarifyQuestion
import io.github.justcallmesu.aristotle.data.chat.Prompt
import io.github.justcallmesu.aristotle.data.chat.SecretKind
import io.github.justcallmesu.aristotle.data.chat.SettledPrompt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** RD5: which blocks the chat's dock shows and where each prompt goes (design.md §5 Chat v3, Q174 (6)). */
class ChatDockTest {
    private val approval = Prompt.Approval("a1", 1, "rm -rf android/app/build", "recursive delete", listOf(ApprovalChoice.Once, ApprovalChoice.Deny))
    private val later = Prompt.Approval("a2", 1, "ls", "", listOf(ApprovalChoice.Once))
    private val clarify = Prompt.Clarify("c1", 1, listOf(ClarifyQuestion("q", "Which one?", listOf("a", "b"), multiSelect = false)))
    private val sudo = Prompt.Secret("s1", SecretKind.Sudo, "sudo ls", null)

    private fun chat(vararg prompts: Prompt, settled: SettledPrompt? = null) = ChatState("s", prompts = prompts.toList(), lastSettled = settled)

    @Test
    fun anApprovalIsDockedAndNeverSheeted() {
        val dock = ChatDock.of(current = approval, withdrawn = null, lead = StatusLead.Waiting, sections = false)
        assertEquals(approval, dock.approval)
        assertFalse(ChatDock.sheetShows(approval, withdrawn = null, open = true))
        assertFalse(ChatDock.waitingChip(approval))
    }

    @Test
    fun otherPromptsKeepTheSheetAndTheWaitingChip() {
        for (prompt in listOf(clarify, sudo, Prompt.OnPc("v1", "vault.unlock", null))) {
            assertNull(ChatDock.docked(prompt, withdrawn = null))
            assertTrue(ChatDock.sheetShows(prompt, withdrawn = null, open = true))
            assertFalse(ChatDock.sheetShows(prompt, withdrawn = null, open = false))
            assertTrue(ChatDock.waitingChip(prompt))
        }
        assertFalse(ChatDock.waitingChip(null))
    }

    @Test
    fun aWithdrawnPromptStaysWhereItWasShown() {
        // An approval answered elsewhere: the dock says so, a clarify behind it waits for the sheet.
        assertEquals(approval, ChatDock.docked(current = clarify, withdrawn = approval))
        assertFalse(ChatDock.sheetShows(current = clarify, withdrawn = approval, open = true))
        assertTrue(ChatDock.sheetShows(current = clarify, withdrawn = null, open = true))
        // A clarify answered elsewhere: the sheet says so, the approval behind it is docked.
        assertTrue(ChatDock.sheetShows(current = approval, withdrawn = clarify, open = false))
        assertEquals(approval, ChatDock.docked(current = approval, withdrawn = clarify))
        // Two approvals: the withdrawn one first, as the sheet did.
        assertEquals(approval, ChatDock.docked(current = later, withdrawn = approval))
    }

    @Test
    fun theDockRaisesALoweredApprovalOnly() {
        fun move(current: Prompt?, open: Boolean) = ChatDock.step(DockMemory(), current, setOfNotNull(current?.key), open, loaded = true, covered = false, layout = DockLayout(DockHost.Chat, keyboard = false)).move
        assertEquals(DockMove.Raise, move(approval, open = false))
        assertEquals(DockMove.None, move(approval, open = true))
        assertEquals(DockMove.None, move(clarify, open = false))
        assertEquals(DockMove.None, move(null, open = false))
    }

    @Test
    fun theDockFollowsThePromptStateWithoutChangingIt() {
        // A new approval raises the prompt state; it is docked.
        var sheet = PromptSheetLogic.onChat(PromptSheetState(), chat(approval))
        assertTrue(sheet.open)
        assertEquals(approval, ChatDock.docked(sheet.current(chat(approval)), sheet.withdrawn))
        // Answered here: gone at once, before Hermes settles it.
        val answered = sheet.copy(answered = sheet.answered + approval.key)
        assertNull(ChatDock.docked(answered.current(chat(approval)), answered.withdrawn))
        // Settled elsewhere while docked: "Answered elsewhere" in the dock, not in a sheet.
        sheet = PromptSheetLogic.onChat(sheet, chat(settled = SettledPrompt(approval, "resolved", 1)))
        assertEquals(approval, sheet.withdrawn)
        assertEquals(approval, ChatDock.docked(sheet.current(chat()), sheet.withdrawn))
        assertFalse(ChatDock.sheetShows(sheet.current(chat()), sheet.withdrawn, sheet.open))
        // Closed: nothing left.
        val closed = sheet.copy(withdrawn = null)
        assertNull(ChatDock.docked(closed.current(chat()), closed.withdrawn))
    }

    @Test
    fun theFirstLineIsTheLinkOrTheRunningTurn() {
        assertEquals(LiveLine.Running, ChatDock.liveLine(StatusLead.Running))
        assertEquals(LiveLine.Link, ChatDock.liveLine(StatusLead.Link))
        // A waiting prompt is said by its own block or chip.
        assertEquals(LiveLine.None, ChatDock.liveLine(StatusLead.Waiting))
        assertEquals(LiveLine.None, ChatDock.liveLine(StatusLead.None))
    }

    @Test
    fun theStackShowsWhileThereIsSomethingToSay() {
        assertTrue(ChatDock.of(null, null, StatusLead.Running, sections = false).stack)
        assertTrue(ChatDock.of(null, null, StatusLead.None, sections = true).stack)
        assertTrue(ChatDock.of(null, null, StatusLead.Link, sections = false).stack)
        assertFalse(ChatDock.of(null, null, StatusLead.None, sections = false).stack)
        val waiting = ChatDock.of(approval, null, StatusLead.Waiting, sections = false)
        assertEquals(Dock(approval, LiveLine.None, stack = false), waiting)
        assertEquals(Dock(approval, LiveLine.None, stack = true), ChatDock.of(approval, null, StatusLead.Waiting, sections = true))
    }

    @Test
    fun theLinkLineShowsForEveryLinkThatIsNotPlainOnline() {
        val online = LinkState.Online("pc", ServerEndpoint("192.168.1.61", 8760, Network.Lan), 7)
        assertFalse(ChatDock.linkDown(online))
        assertFalse(ChatDock.linkDown(LinkState.Revoked("pc")))
        for (down in listOf(LinkState.Idle, LinkState.Connecting, LinkState.Stopped, LinkState.HermesDown("pc", "", online.endpoint))) {
            assertTrue("$down", ChatDock.linkDown(down))
        }
    }

    @Test
    fun seeAllSitsOnTheFirstLineShown() {
        assertEquals(SeeAllPlace.LiveLine, ChatDock.seeAll(LiveLine.Running, subagents = true, background = true))
        assertEquals(SeeAllPlace.Subagents, ChatDock.seeAll(LiveLine.None, subagents = true, background = true))
        assertEquals(SeeAllPlace.Background, ChatDock.seeAll(LiveLine.None, subagents = false, background = true))
        assertEquals(SeeAllPlace.None, ChatDock.seeAll(LiveLine.None, subagents = false, background = false))
    }
}
