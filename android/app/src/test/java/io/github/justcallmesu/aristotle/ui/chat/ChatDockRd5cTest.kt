package io.github.justcallmesu.aristotle.ui.chat

import androidx.compose.runtime.saveable.SaverScope
import io.github.justcallmesu.aristotle.data.HermesJson
import io.github.justcallmesu.aristotle.data.InboundFrame
import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.Network
import io.github.justcallmesu.aristotle.data.RelayLink
import io.github.justcallmesu.aristotle.data.ResumedSessions
import io.github.justcallmesu.aristotle.data.ServerEndpoint
import io.github.justcallmesu.aristotle.data.chat.ApprovalChoice
import io.github.justcallmesu.aristotle.data.chat.ChatState
import io.github.justcallmesu.aristotle.data.chat.ClarifyQuestion
import io.github.justcallmesu.aristotle.data.chat.Prompt
import io.github.justcallmesu.aristotle.data.chat.SettledPrompt
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * RD5c: the docked approval re-arms from zero when it moves under the finger or changes host (P17, RD45b MAJOR-A), and
 * the dock's memory pins RD45b MINOR-1 asked for.
 */
class ChatDockRd5cTest {
    private val approval = Prompt.Approval("a1", 1, "rm -rf android/app/build", "recursive delete", listOf(ApprovalChoice.Once, ApprovalChoice.Deny))
    private val clarify = Prompt.Clarify("c1", 1, listOf(ClarifyQuestion("q", "Which one?", listOf("a", "b"), multiSelect = false)))

    /** The chat's dock with the live line, "2 Subagents" and "1 Background", both sections as given. */
    private fun chatDock(subagentsOpen: Boolean = true, processesOpen: Boolean = true, keyboard: Boolean = false, stack: Boolean = true) =
        ChatDock.layout(DockHost.Chat, keyboard, stack, liveLine = true, subagents = 2, subagentsOpen = subagentsOpen, processes = 1, processesOpen = processesOpen)

    private fun overPage(subagentsOpen: Boolean = true) =
        ChatDock.layout(DockHost.OverSubagent, keyboard = false, stack = true, liveLine = true, subagents = 2, subagentsOpen = subagentsOpen, processes = 1, processesOpen = true)

    private val expanded = chatDock()
    private val folded = chatDock(subagentsOpen = false)

    private fun step(memory: DockMemory, layout: DockLayout, open: Boolean = true, covered: Boolean = false, current: Prompt? = approval, waiting: Set<String> = setOf(approval.key)) =
        ChatDock.step(memory, current, waiting, open, loaded = true, covered = covered, layout = layout)

    /** The approval shown and settled at [layout]. */
    private fun settledAt(layout: DockLayout): DockMemory = step(DockMemory(), layout).memory

    // The rule.

    @Test
    fun collapsingAStackSectionReArmsTheApproval() {
        val hide = step(settledAt(expanded), folded)
        assertEquals(DockMove.Hide, hide.move)
        val raise = step(hide.memory, folded, open = false)
        assertEquals(DockMove.Raise, raise.move)
        assertEquals(DockMove.None, step(raise.memory, folded).move)
        // Expanding it again moves the block up: the same once more.
        assertEquals(DockMove.Hide, step(step(raise.memory, folded).memory, expanded).move)
    }

    @Test
    fun openingOrClosingASubagentPageReArmsTheApproval() {
        assertTrue(ChatDock.rearm(expanded, overPage()))
        assertTrue(ChatDock.rearm(overPage(), expanded))
        val bare = ChatDock.layout(DockHost.Chat, false, stack = false, liveLine = false, subagents = 0, subagentsOpen = true, processes = 0, processesOpen = true)
        val bareOver = ChatDock.layout(DockHost.OverSubagent, false, stack = false, liveLine = false, subagents = 0, subagentsOpen = true, processes = 0, processesOpen = true)
        assertTrue("with no stack, the host alone moves it", ChatDock.rearm(bare, bareOver))
        val hide = step(settledAt(expanded), overPage())
        assertEquals(DockMove.Hide, hide.move)
        assertEquals(DockMove.Raise, step(hide.memory, overPage(), open = false).move)
    }

    @Test
    fun theStackComingGoingOrChangingItsLinesReArmsTheApproval() {
        assertTrue("stack hidden", ChatDock.rearm(expanded, chatDock(stack = false)))
        assertTrue("stack shown", ChatDock.rearm(chatDock(stack = false), expanded))
        assertTrue("Background folded", ChatDock.rearm(expanded, chatDock(processesOpen = false)))
        val oneChild = ChatDock.layout(DockHost.Chat, false, true, liveLine = true, subagents = 1, subagentsOpen = true, processes = 1, processesOpen = true)
        assertTrue("a subagent row went", ChatDock.rearm(expanded, oneChild))
        val noLiveLine = ChatDock.layout(DockHost.Chat, false, true, liveLine = false, subagents = 2, subagentsOpen = true, processes = 1, processesOpen = true)
        assertTrue("the live line went", ChatDock.rearm(expanded, noLiveLine))
    }

    @Test
    fun theKeyboardReArmsItOnceWhenItOpensAndOnceWhenItCloses() {
        val up = chatDock(keyboard = true)
        assertTrue(ChatDock.rearm(expanded, up))
        assertFalse("still up: no new arm while it animates", ChatDock.rearm(up, chatDock(keyboard = true)))
        assertTrue(ChatDock.rearm(up, expanded))
        // With the keyboard up the sections show headers only, so a header tap then moves nothing.
        assertFalse(ChatDock.rearm(chatDock(keyboard = true), chatDock(keyboard = true, subagentsOpen = false)))
    }

    @Test
    fun aTranscriptScrollOrAnyFrameWithoutALayoutChangeDoesNotReArm() {
        // Scrolling the transcript or new messages change none of the layout's inputs: every frame builds the same one.
        var memory = settledAt(expanded)
        repeat(30) {
            val frame = step(memory, chatDock())
            assertEquals(DockMove.None, frame.move)
            assertEquals("the same step every frame, so the effect is not restarted", memory, frame.memory)
            memory = frame.memory
        }
        assertFalse(ChatDock.rearm(null, expanded))
    }

    @Test
    fun theStackUnderASubagentPageDoesNotMoveTheApproval() {
        assertEquals(overPage(), overPage(subagentsOpen = false))
        assertEquals(DockMove.None, step(settledAt(overPage()), overPage(subagentsOpen = false)).move)
    }

    @Test
    fun aFrameThatStillSeesItOpenHidesItAgainRatherThanSettling() {
        val hide = step(settledAt(expanded), folded)
        // hide() has not reached the screen yet: the same step again, so the effect does not run twice either.
        assertEquals(hide, step(hide.memory, folded))
    }

    @Test
    fun theReArmRestartsTheArmTime() {
        val chat = ChatState("s", prompts = listOf(approval))
        var sheet = PromptSheetLogic.track(PromptSheetLogic.onChat(PromptSheetState(), chat), chat, now = 0)
        assertTrue(PromptSheetLogic.armed(sheet, approval.key, confirming = false, now = 5_000))
        val hide = step(settledAt(expanded), folded, open = sheet.open)
        assertEquals(DockMove.Hide, hide.move)
        sheet = PromptSheetLogic.track(sheet.copy(open = false, confirmAlways = null), chat, now = 5_000)
        assertFalse(PromptSheetLogic.armed(sheet, approval.key, confirming = false, now = 5_000))
        assertEquals(DockMove.Raise, step(hide.memory, folded, open = sheet.open).move)
        sheet = PromptSheetLogic.track(sheet.copy(open = true), chat, now = 5_016)
        assertFalse(PromptSheetLogic.armed(sheet, approval.key, confirming = false, now = 5_016 + PromptSheetLogic.ARM_MS - 1))
        assertTrue(PromptSheetLogic.armed(sheet, approval.key, confirming = false, now = 5_016 + PromptSheetLogic.ARM_MS))
    }

    // With the cover rule: one rule, one effect, no loop.

    /** One frame: what covers the chat and how the dock is laid out. */
    private data class Frame(val covered: Boolean, val layout: DockLayout)

    /** Applies every step's move to `open` as the screen's effect does; returns the moves made, None left out. */
    private fun drive(frames: List<Frame>): List<DockMove> {
        var open = true
        var memory = DockMemory()
        val moves = mutableListOf<DockMove>()
        for (frame in frames) {
            val step = step(memory, frame.layout, open = open, covered = frame.covered)
            memory = step.memory
            when (step.move) {
                DockMove.Hide, DockMove.Lower -> open = false
                DockMove.Raise -> open = true
                DockMove.None -> Unit
            }
            moves += step.move
        }
        assertTrue("it ends shown", open)
        return moves.filter { it != DockMove.None }
    }

    private fun frames(count: Int, covered: Boolean = false, layout: DockLayout = expanded) = List(count) { Frame(covered, layout) }

    @Test
    fun aMoveAndAWindowTogetherHideAndRaiseItOnce() {
        val moves = drive(frames(3) + frames(4, covered = true, layout = folded) + frames(10, layout = folded))
        assertEquals(listOf(DockMove.Hide, DockMove.Raise), moves)
    }

    @Test
    fun aMoveUnderAWindowAddsNoSecondCycle() {
        val moves = drive(frames(3) + frames(2, covered = true) + frames(3, covered = true, layout = folded) + frames(10, layout = folded))
        assertEquals(listOf(DockMove.Hide, DockMove.Raise), moves)
    }

    @Test
    fun aWindowOpeningRightAfterTheMoveKeepsItHiddenUntilItCloses() {
        val moves = drive(frames(3) + frames(1, layout = folded) + frames(5, covered = true, layout = folded) + frames(10, layout = folded))
        assertEquals(listOf(DockMove.Hide, DockMove.Raise), moves)
    }

    @Test
    fun repeatedFoldsSettleOnceTheyStop() {
        val toggles = (0 until 8).map { Frame(covered = false, layout = if (it % 2 == 0) folded else expanded) }
        val tail = frames(20, layout = expanded)
        val moves = drive(frames(3) + toggles + tail)
        assertEquals("each move hides once and raises once", moves.count { it == DockMove.Hide }, moves.count { it == DockMove.Raise })
        assertEquals(DockMove.Raise, moves.last())
        assertTrue(moves.size <= 2 * toggles.size)
    }

    // A withdrawn approval.

    @Test
    fun anApprovalSettledWhileHiddenForAMoveIsNotRaisedAgain() {
        val hide = step(settledAt(expanded), folded)
        assertEquals(DockMove.Hide, hide.move)
        // Answered elsewhere before the raise: nothing is waiting, nothing is raised.
        val gone = step(hide.memory, folded, open = false, current = null, waiting = emptySet())
        assertEquals(DockMove.None, gone.move)
        assertEquals(DockMemory(), gone.memory)
    }

    @Test
    fun anAnsweredElsewhereApprovalIsNotReArmedWhenTheDockMoves() {
        val chat = ChatState("s", prompts = listOf(approval))
        var sheet = PromptSheetLogic.onChat(PromptSheetState(), chat)
        sheet = PromptSheetLogic.onChat(sheet, ChatState("s", lastSettled = SettledPrompt(approval, "resolved", 1)))
        assertEquals(approval, sheet.withdrawn)
        val after = ChatState("s")
        assertEquals("the dock shows it as answered elsewhere", approval, ChatDock.docked(sheet.current(after), sheet.withdrawn))
        var memory = settledAt(expanded)
        for (layout in listOf(folded, overPage(), expanded)) {
            val frame = step(memory, layout, open = sheet.open, current = sheet.current(after), waiting = emptySet())
            assertEquals(DockMove.None, frame.move)
            memory = frame.memory
        }
    }

    // RD45b MINOR-1.

    private fun rotate(memory: DockMemory): DockMemory {
        val saved = with(dockMemorySaver) { object : SaverScope { override fun canBeSaved(value: Any) = true }.save(memory) }
        return dockMemorySaver.restore(saved!!)!!
    }

    @Test
    fun theDockMemorySurvivesARotation() {
        val memory = DockMemory(hidFor = "a1", raisedFor = "a0", lowered = setOf("c1", "s1"), layout = expanded)
        assertEquals("the layout is not kept: the rotation re-arms the approval itself (onResume)", memory.copy(layout = null), rotate(memory))
        assertEquals(DockMemory(), rotate(DockMemory()))
    }

    @Test
    fun aWindowHiddenApprovalStillRestoresTheSheetsAfterARotation() {
        // The model sheet hid the approval with a clarify behind it, then the phone turned.
        val hidden = step(settledAt(expanded), expanded, covered = true, waiting = setOf(approval.key, clarify.key))
        val restored = rotate(hidden.memory)
        val raise = step(restored, expanded, open = false, waiting = setOf(approval.key, clarify.key))
        assertEquals(DockMove.Raise, raise.move)
        assertEquals("a restore, not the user's Back", emptySet<String>(), raise.memory.lowered)
        val shown = step(raise.memory, expanded, waiting = setOf(approval.key, clarify.key))
        // Answered: the clarify was up before the window, so it stays up.
        assertEquals(DockMove.None, step(shown.memory, expanded, current = clarify, waiting = setOf(clarify.key)).move)
    }

    @Test
    fun theHidItMarkerIsClearedOnceTheApprovalShows() {
        val hidden = step(settledAt(expanded), expanded, covered = true)
        assertEquals(approval.key, hidden.memory.hidFor)
        val raise = step(hidden.memory, expanded, open = false)
        assertEquals(DockMove.Raise, raise.move)
        assertEquals("kept until the raise lands", approval.key, raise.memory.hidFor)
        val shown = step(raise.memory, expanded)
        assertNull(shown.memory.hidFor)
        assertEquals(DockMemory(layout = expanded), shown.memory)
        // The same after a move's re-arm.
        val moved = step(step(step(shown.memory, folded).memory, folded, open = false).memory, folded)
        assertEquals(DockMemory(layout = folded), moved.memory)
    }

    // The same on the ViewModel.

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

    @After
    fun tearDown() = scope.cancel()

    private class FakeLink(snapshot: String) : RelayLink {
        val resumeResult: JsonElement = HermesJson.parseToJsonElement(snapshot)
        override val state = MutableStateFlow<LinkState>(LinkState.Online("pc", ServerEndpoint("192.168.1.61", 8760, Network.Lan), 1))
        override val events: SharedFlow<InboundFrame> = MutableSharedFlow(extraBufferCapacity = 64)
        val calls = CopyOnWriteArrayList<String>()

        override suspend fun call(method: String, params: JsonObject): JsonElement {
            if (method == "session.resume") return resumeResult
            calls += method
            return HermesJson.parseToJsonElement("""{"status":"resolved"}""")
        }

        override fun respond(requestId: String, result: JsonObject): Boolean = true
        override fun retryNow() = Unit
    }

    private val approvalSnapshot = """{"session_id":"s1","messages":[],"running":true,"replay_epoch":"e","last_sequence":3,"open_requests":[],"info":{},
        "prompts":[{"kind":"approval","prompt_id":"p1","execution_generation":4,"command":"rm -r /tmp/x","description":"clean","choices":["once","deny"]}]}"""

    private var now = 0L

    /** Moves the dock the way the chat screen's effect does, with the ViewModel's own actions. */
    private fun ChatViewModel.dock(memory: DockMemory, layout: DockLayout): DockMemory {
        val ui = uiState.value
        val chat = ui.feed.chat
        val waiting = chat.prompts.map { it.key }.filterTo(HashSet()) { it !in ui.sheet.answered }
        val step = ChatDock.step(memory, ui.sheet.current(chat), waiting, ui.sheet.open, ui.feed.loaded, covered = false, layout = layout)
        when (step.move) {
            DockMove.Hide, DockMove.Lower -> hideSheet()
            DockMove.Raise -> openSheet()
            DockMove.None -> Unit
        }
        return step.memory
    }

    private fun armedApproval(): Pair<FakeLink, ChatViewModel> {
        val link = FakeLink(approvalSnapshot)
        val vm = ChatViewModel("s1", "dev_aaaaaaaaaaaa", link, ResumedSessions(), background = Dispatchers.Unconfined, scope = scope, clock = { now })
        now = 1_000
        return link to vm
    }

    private fun assertADoubleTapCannotAnswerAfterTheMove(link: FakeLink, vm: ChatViewModel, before: DockLayout, after: DockLayout) {
        var memory = vm.dock(DockMemory(), before)
        now = 5_000
        assertTrue("armed before the move", PromptSheetLogic.armed(vm.uiState.value.sheet, "p1", confirming = false, now = now))
        // The first tap moved the block; the second lands on it.
        memory = vm.dock(memory, after)
        vm.choose("p1", ApprovalChoice.Once)
        memory = vm.dock(memory, after)
        assertTrue(vm.uiState.value.sheet.open)
        vm.choose("p1", ApprovalChoice.Once)
        now = 5_000 + PromptSheetLogic.ARM_MS - 1
        vm.choose("p1", ApprovalChoice.Once)
        assertTrue(link.calls.isEmpty())
        vm.dock(memory, after)
        now = 5_000 + PromptSheetLogic.ARM_MS
        vm.choose("p1", ApprovalChoice.Once)
        assertEquals(listOf("approval.respond"), link.calls)
    }

    @Test
    fun aDoubleTapThatFoldsASectionCannotAnswerTheApprovalThatSlidDown() {
        val (link, vm) = armedApproval()
        assertADoubleTapCannotAnswerAfterTheMove(link, vm, expanded, folded)
    }

    @Test
    fun aDoubleTapThatOpensASubagentCannotAnswerTheApprovalOverItsPage() {
        val (link, vm) = armedApproval()
        assertADoubleTapCannotAnswerAfterTheMove(link, vm, expanded, overPage())
    }
}
