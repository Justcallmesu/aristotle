package io.github.justcallmesu.aristotle.ui.chat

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
import io.github.justcallmesu.aristotle.data.chat.SecretKind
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
 * RD5b: the approval dock arms only while nothing covers it (RD45 BLOCKER-1), keeps a lowered sheet lowered (MINOR-3),
 * draws only what it may (the predicted surviving mutants), and leaves the status stack its room (MINOR-2).
 */
class ChatDockRd5bTest {
    private val approval = Prompt.Approval("a1", 1, "rm -rf android/app/build", "recursive delete", listOf(ApprovalChoice.Once, ApprovalChoice.Deny))
    private val next = Prompt.Approval("a2", 1, "ls", "", listOf(ApprovalChoice.Once))
    private val clarify = Prompt.Clarify("c1", 1, listOf(ClarifyQuestion("q", "Which one?", listOf("a", "b"), multiSelect = false)))
    private val secret = Prompt.Secret("s1", SecretKind.Secret, "API_KEY", "key")
    private val fresh = Prompt.Clarify("c2", 1, listOf(ClarifyQuestion("q", "And this?", listOf("a", "b"), multiSelect = false)))

    private fun cover(
        modelSheet: Boolean = false,
        modelConfirm: Boolean = false,
        messageSheet: Boolean = false,
        selectText: Boolean = false,
        stopDialog: Boolean = false,
        promptSheet: Boolean = false,
        attachMenu: Boolean = false,
    ) = ChatDock.covered(modelSheet, modelConfirm, messageSheet, selectText, stopDialog, promptSheet, attachMenu)

    // What covers the chat.

    @Test
    fun nothingOpenLeavesTheChatUncovered() = assertFalse(cover())

    @Test
    fun theModelSheetCoversTheChat() = assertTrue(cover(modelSheet = true))

    @Test
    fun theModelConfirmDialogCoversTheChat() = assertTrue(cover(modelConfirm = true))

    @Test
    fun theMessageLongPressSheetCoversTheChat() = assertTrue(cover(messageSheet = true))

    @Test
    fun theSelectTextScreenCoversTheChat() = assertTrue(cover(selectText = true))

    @Test
    fun theStopProcessDialogCoversTheChat() = assertTrue(cover(stopDialog = true))

    @Test
    fun aClarifyOrSecretSheetCoversTheChat() = assertTrue(cover(promptSheet = true))

    @Test
    fun theAttachMenuCoversTheChat() = assertTrue(cover(attachMenu = true))

    // Hide while covered, raise once uncovered.

    private val still = DockLayout(DockHost.Chat, keyboard = false)

    private fun step(memory: DockMemory, current: Prompt?, waiting: Set<String>, open: Boolean, covered: Boolean, loaded: Boolean = true) =
        ChatDock.step(memory, current, waiting, open, loaded, covered, still)

    @Test
    fun aCoveredApprovalIsHiddenAndRaisedOnlyOnceNothingCoversIt() {
        val waiting = setOf(approval.key)
        val hide = step(DockMemory(), approval, waiting, open = true, covered = true)
        assertEquals(DockMove.Hide, hide.move)
        // Hidden and still covered: nothing to do, however long the window stays.
        assertEquals(DockMove.None, step(hide.memory, approval, waiting, open = false, covered = true).move)
        val raise = step(hide.memory, approval, waiting, open = false, covered = false)
        assertEquals(DockMove.Raise, raise.move)
        assertEquals("a restore remembers no lowered sheet", emptySet<String>(), raise.memory.lowered)
        assertEquals(DockMove.None, step(raise.memory, approval, waiting, open = true, covered = false).move)
    }

    @Test
    fun anApprovalArrivingUnderAWindowIsHiddenAtOnce() {
        // A new approval raises the prompt state by itself (onChat); the dock takes it down while the window is up.
        assertEquals(DockMove.Hide, step(DockMemory(), approval, setOf(approval.key), open = true, covered = true).move)
    }

    @Test
    fun nothingMovesBeforeTheFirstSnapshot() {
        assertEquals(DockMove.None, step(DockMemory(), approval, setOf(approval.key), open = false, covered = false, loaded = false).move)
        assertEquals(DockMove.None, step(DockMemory(), approval, setOf(approval.key), open = true, covered = true, loaded = false).move)
    }

    @Test
    fun aCoveredToUncoveredTransitionRestartsTheArmTime() {
        val sheet = PromptSheetLogic.onChat(PromptSheetState(), chat(approval))
        var state = PromptSheetLogic.track(sheet, chat(approval), now = 0)
        assertTrue(PromptSheetLogic.armed(state, approval.key, confirming = false, now = PromptSheetLogic.ARM_MS))
        // The model sheet opens at 1 000: the dock hides the prompts (the ViewModel's hideSheet), so nothing is armed.
        val hidden = step(DockMemory(), approval, setOf(approval.key), state.open, covered = true)
        assertEquals(DockMove.Hide, hidden.move)
        state = PromptSheetLogic.track(state.copy(open = false, confirmAlways = null), chat(approval), now = 1_000)
        assertFalse(PromptSheetLogic.armed(state, approval.key, confirming = false, now = 1_500))
        // It closes at 2 000: raised (openSheet), shown again from 2 000, armed only 600 ms later.
        val raised = step(hidden.memory, approval, setOf(approval.key), state.open, covered = false)
        assertEquals(DockMove.Raise, raised.move)
        state = PromptSheetLogic.track(state.copy(open = true), chat(approval), now = 2_000)
        assertFalse(PromptSheetLogic.armed(state, approval.key, confirming = false, now = 2_000 + PromptSheetLogic.ARM_MS - 1))
        assertTrue(PromptSheetLogic.armed(state, approval.key, confirming = false, now = 2_000 + PromptSheetLogic.ARM_MS))
    }

    // MINOR-3: a sheet the user lowered stays lowered.

    @Test
    fun aSheetTheUserLoweredStaysLoweredAfterTheRaisedApprovalIsAnswered() {
        // The user lowered the sheets (Back); the approval became current; the dock raised it.
        val waiting = setOf(approval.key, secret.key)
        val raised = step(DockMemory(), approval, waiting, open = false, covered = false)
        assertEquals(DockMove.Raise, raised.move)
        assertEquals(setOf(secret.key), raised.memory.lowered)
        val shown = step(raised.memory, approval, waiting, open = true, covered = false)
        // Answered: the secret prompt is current and the state is still raised, so it goes down again.
        val lower = step(shown.memory, secret, setOf(secret.key), open = true, covered = false)
        assertEquals(DockMove.Lower, lower.move)
        val after = step(lower.memory, secret, setOf(secret.key), open = false, covered = false)
        assertEquals(DockMove.None, after.move)
        assertEquals(DockMemory(), after.memory)
    }

    @Test
    fun aPromptThatArrivedAfterTheRaiseIsNotLowered() {
        val raised = step(DockMemory(), approval, setOf(approval.key, clarify.key), open = false, covered = false)
        // A fresh clarify arrived while the approval waited: the sheets show, as a new prompt always raises them.
        assertEquals(DockMove.None, step(raised.memory, clarify, setOf(clarify.key, fresh.key), open = true, covered = false).move)
    }

    @Test
    fun aSecondApprovalAfterTheRaisedOneStaysRaised() {
        val raised = step(DockMemory(), approval, setOf(approval.key, next.key, clarify.key), open = false, covered = false)
        val second = step(raised.memory, next, setOf(next.key, clarify.key), open = true, covered = false)
        assertEquals(DockMove.None, second.move)
        assertEquals(DockMove.Lower, step(second.memory, clarify, setOf(clarify.key), open = true, covered = false).move)
    }

    @Test
    fun sheetsHiddenOnlyBecauseAWindowCoveredTheApprovalComeBack() {
        // The approval was up (not lowered by the user) with a clarify behind it; the model sheet hid both.
        val hidden = step(DockMemory(), approval, setOf(approval.key, clarify.key), open = true, covered = true)
        // The approval settled while hidden: the clarify waits for the window to close, then shows as it would have.
        assertEquals(DockMove.None, step(hidden.memory, clarify, setOf(clarify.key), open = false, covered = true).move)
        val back = step(hidden.memory, clarify, setOf(clarify.key), open = false, covered = false)
        assertEquals(DockMove.Raise, back.move)
        assertEquals(DockMove.None, step(back.memory, clarify, setOf(clarify.key), open = true, covered = false).move)
    }

    @Test
    fun aRestoredApprovalKeepsTheSheetsTheUserLowered() {
        val raised = step(DockMemory(), approval, setOf(approval.key, clarify.key), open = false, covered = false)
        val shown = step(raised.memory, approval, setOf(approval.key, clarify.key), open = true, covered = false)
        val hidden = step(shown.memory, approval, setOf(approval.key, clarify.key), open = true, covered = true)
        val restored = step(hidden.memory, approval, setOf(approval.key, clarify.key), open = false, covered = false)
        assertEquals(DockMove.Raise, restored.move)
        val up = step(restored.memory, approval, setOf(approval.key, clarify.key), open = true, covered = false)
        assertEquals(DockMove.Lower, step(up.memory, clarify, setOf(clarify.key), open = true, covered = false).move)
    }

    // Where the dock is drawn (predicted survivor 1).

    @Test
    fun theApprovalIsDrawnOverAnOpenSubagentPage() {
        assertEquals(DockHost.OverSubagent, ChatDock.host(subagentPage = true))
        assertEquals(DockHost.Chat, ChatDock.host(subagentPage = false))
    }

    // The dock's buttons (predicted survivors 3-5, NIT empty block).

    private val all = Prompt.Approval("a3", 1, "make", "", listOf(ApprovalChoice.Always, ApprovalChoice.Session, ApprovalChoice.Once, ApprovalChoice.Deny))

    private fun armed(key: String, confirming: Boolean = false) = PromptSheetState(open = true, shown = Shown(key, confirming, at = 0, armed = true))

    @Test
    fun theButtonsAreOnOnlyWhenArmedAnswerableAndNotBusy() {
        assertFalse(ChatDock.buttons(all, armed(all.key), answerable = true, still = true).off)
        assertTrue("not armed yet", ChatDock.buttons(all, PromptSheetState(open = true, shown = Shown(all.key, false, at = 0)), answerable = true, still = true).off)
        assertTrue("not answerable", ChatDock.buttons(all, armed(all.key), answerable = false, still = true).off)
        assertTrue("its answer is on its way", ChatDock.buttons(all, armed(all.key).copy(sending = all.key), answerable = true, still = true).off)
        assertTrue("waits for the app lock", ChatDock.buttons(all, armed(all.key).copy(authorizing = all.key), answerable = true, still = true).off)
    }

    @Test
    fun alwaysAllowsSecondStepShowsOnlyConfirm() {
        val confirming = ChatDock.buttons(all, armed(all.key, confirming = true).copy(confirmAlways = all.key), answerable = true, still = true)
        assertTrue(confirming.confirming)
        assertEquals(emptyList<ApprovalChoice>(), confirming.main)
        assertEquals(emptyList<ApprovalChoice>(), confirming.later)
        assertFalse(ChatDock.buttons(all, armed(all.key).copy(confirmAlways = "other"), answerable = true, still = true).confirming)
    }

    @Test
    fun onlyOfferedChoicesShowInQ41sOrder() {
        val buttons = ChatDock.buttons(all, armed(all.key), answerable = true, still = true)
        assertEquals(listOf(ApprovalChoice.Deny, ApprovalChoice.Once), buttons.main)
        assertEquals(listOf(ApprovalChoice.Session, ApprovalChoice.Always), buttons.later)
        val onceOnly = ChatDock.buttons(next, armed(next.key), answerable = true, still = true)
        assertEquals("Deny was not offered", listOf(ApprovalChoice.Once), onceOnly.main)
        assertEquals(emptyList<ApprovalChoice>(), onceOnly.later)
    }

    @Test
    fun onlyAnApprovalIsEverDocked() {
        val docked: Prompt.Approval? = ChatDock.docked(clarify, withdrawn = approval)
        assertEquals(approval, docked)
        assertNull(ChatDock.docked(clarify, withdrawn = secret))
    }

    // MINOR-2: the stack keeps its room.

    @Test
    fun theApprovalTakesOnlyTheRoomTheStackLeaves() {
        assertEquals(380, ChatDock.approvalRoom(area = 500, stack = 120))
        assertEquals(500, ChatDock.approvalRoom(area = 500, stack = 0))
        assertEquals(0, ChatDock.approvalRoom(area = 100, stack = 120))
        // The stack caps itself at 40 % of the same area, so the approval always keeps at least 60 %.
        val area = 300
        val stack = BackgroundLogic.stackLayout(imeVisible = false, spaceLeft = area).maxHeight
        assertTrue(ChatDock.approvalRoom(area, stack) >= area * 6 / 10)
    }

    // Survivor 6 and the hints (MAJOR-1).

    private fun composer(mode: ComposerMode, blocked: Boolean, draft: String = "") =
        ComposerState(draft = draft, shown = ComposerShown(ComposerKey(mode, blocked, emptyList()), at = 0, armed = true))

    @Test
    fun theWaitingChipShowsOnlyForSheetPromptsAndOnline() {
        val busy = composer(ComposerMode.Busy, blocked = true)
        assertFalse("an approval has the dock, not the chip", ComposerLogic.showsWaitingChip(busy, approval))
        assertTrue(ComposerLogic.showsWaitingChip(busy, clarify))
        assertTrue(ComposerLogic.showsWaitingChip(busy, secret))
        assertFalse(ComposerLogic.showsWaitingChip(composer(ComposerMode.Offline, blocked = true), clarify))
        assertFalse(ComposerLogic.showsWaitingChip(busy, null))
    }

    @Test
    fun theHintIsTrueWhileAnApprovalIsDocked() {
        val docked = composer(ComposerMode.Busy, blocked = true, draft = "next")
        // "Steer is off. Queue sends this after the turn": Queue is on in this mode, Steer is not.
        assertEquals(ComposerHint.Blocked, ComposerLogic.busyHint(docked, command = false))
        assertFalse(MessageActions.steerAllowed(docked))
        // "A command runs now": Send runs a command in this mode.
        assertEquals(ComposerHint.Command, ComposerLogic.busyHint(docked.copy(draft = "/status"), command = true))
        assertTrue(ComposerLogic.sendEnabled(docked.copy(draft = "/status"), ready = true, command = true, hasText = true, hasContent = true))
        // Empty field: the turn is parked on the approval, a message cannot go yet.
        assertEquals(ComposerHint.BlockedIdle, ComposerLogic.hint(composer(ComposerMode.Busy, blocked = true), command = false))
        assertFalse(ComposerLogic.sendEnabled(docked, ready = true, command = false, hasText = true, hasContent = true))
    }

    @Test
    fun theOtherHintsAreUnchanged() {
        assertEquals(ComposerHint.Steer, ComposerLogic.busyHint(composer(ComposerMode.Busy, blocked = false, draft = "x"), command = false))
        assertEquals(ComposerHint.Offline, ComposerLogic.hint(composer(ComposerMode.Offline, blocked = false), command = false))
        assertNull(ComposerLogic.hint(composer(ComposerMode.Idle, blocked = false), command = false))
        assertNull(ComposerLogic.hint(composer(ComposerMode.Busy, blocked = true, draft = "/status"), command = true))
    }

    // The same sequence on the ViewModel.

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
    private fun ChatViewModel.dock(memory: DockMemory, covered: Boolean): DockMemory {
        val ui = uiState.value
        val chat = ui.feed.chat
        val waiting = chat.prompts.map { it.key }.filterTo(HashSet()) { it !in ui.sheet.answered }
        val step = ChatDock.step(memory, ui.sheet.current(chat), waiting, ui.sheet.open, ui.feed.loaded, covered, still)
        when (step.move) {
            DockMove.Hide, DockMove.Lower -> hideSheet()
            DockMove.Raise -> openSheet()
            DockMove.None -> Unit
        }
        return step.memory
    }

    @Test
    fun anApprovalUnderAWindowCannotBeAnsweredAndArmsAfreshWhenTheWindowCloses() {
        val link = FakeLink(approvalSnapshot)
        val vm = ChatViewModel("s1", "dev_aaaaaaaaaaaa", link, ResumedSessions(), background = Dispatchers.Unconfined, scope = scope, clock = { now })
        now = 1_000
        var memory = vm.dock(DockMemory(), covered = false)
        // The model sheet opened over the armed dock.
        memory = vm.dock(memory, covered = true)
        assertFalse(vm.uiState.value.sheet.open)
        now = 5_000
        vm.choose("p1", ApprovalChoice.Once)
        assertTrue("a tap under the window is dropped", link.calls.isEmpty())
        // The window closed at 5 000; the second tap of a double tap lands on Allow once.
        memory = vm.dock(memory, covered = false)
        assertTrue(vm.uiState.value.sheet.open)
        vm.choose("p1", ApprovalChoice.Once)
        now = 5_000 + PromptSheetLogic.ARM_MS - 1
        vm.choose("p1", ApprovalChoice.Once)
        assertTrue(link.calls.isEmpty())
        vm.dock(memory, covered = false)
        now = 5_000 + PromptSheetLogic.ARM_MS
        vm.choose("p1", ApprovalChoice.Once)
        assertEquals(listOf("approval.respond"), link.calls)
    }

    private fun chat(vararg prompts: Prompt) = ChatState("s", prompts = prompts.toList())
}
