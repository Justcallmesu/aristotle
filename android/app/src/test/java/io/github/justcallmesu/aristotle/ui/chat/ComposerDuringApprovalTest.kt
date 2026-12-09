package io.github.justcallmesu.aristotle.ui.chat

import io.github.justcallmesu.aristotle.data.HermesJson
import io.github.justcallmesu.aristotle.data.InboundFrame
import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.Network
import io.github.justcallmesu.aristotle.data.RelayLink
import io.github.justcallmesu.aristotle.data.ResumedSessions
import io.github.justcallmesu.aristotle.data.ServerEndpoint
import io.github.justcallmesu.aristotle.data.chat.ApprovalChoice
import io.github.justcallmesu.aristotle.data.chat.ChatFeedState
import io.github.justcallmesu.aristotle.data.chat.ChatState
import io.github.justcallmesu.aristotle.data.chat.ClarifyQuestion
import io.github.justcallmesu.aristotle.data.chat.Prompt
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
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * RD5b (RD45 MAJOR-1): the composer counts as covered only while a modal prompt sheet shows, not while the approval
 * is docked, so Stop, Queue and `/` commands work during an approval wait; Send and Steer stay off while it waits.
 */
class ComposerDuringApprovalTest {
    private val online = LinkState.Online("pc", ServerEndpoint("192.168.1.61", 8760, Network.Lan), 1)
    private val approval = Prompt.Approval("a1", 6, "ls", "", listOf(ApprovalChoice.Once, ApprovalChoice.Deny))
    private val clarify = Prompt.Clarify("c1", 6, listOf(ClarifyQuestion("q", "Which one?", listOf("a", "b"), multiSelect = false)))

    private fun feed(vararg prompts: Prompt) = ChatFeedState(ChatState("s1", running = true, prompts = prompts.toList()), loaded = true)

    private fun key(sheet: PromptSheetState, vararg prompts: Prompt) = ComposerLogic.key(online, feed(*prompts), sheet, emptyList())

    @Test
    fun aDockedApprovalLeavesTheComposerBusyAndBlocked() {
        val key = key(PromptSheetState(open = true), approval)
        assertEquals(ComposerMode.Busy, key.mode)
        assertTrue("Send and Steer stay off while it waits", key.blocked)
    }

    @Test
    fun anApprovalAnsweredElsewhereInTheDockDoesNotCoverTheComposer() {
        assertEquals(ComposerMode.Busy, key(PromptSheetState(open = false, withdrawn = approval)).mode)
    }

    @Test
    fun aModalPromptSheetStillCoversTheComposer() {
        assertEquals(ComposerMode.Covered, key(PromptSheetState(open = true), clarify).mode)
        assertEquals(ComposerMode.Covered, key(PromptSheetState(open = false, withdrawn = clarify), approval).mode)
        // Lowered to the waiting chip: the composer is back, still blocked.
        val lowered = key(PromptSheetState(open = false), clarify)
        assertEquals(ComposerMode.Busy, lowered.mode)
        assertTrue(lowered.blocked)
    }

    // On the ViewModel.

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
            return HermesJson.parseToJsonElement(
                """{"admission_id":"a5","ref":{"profile_id":"/h","session_id":"s1"},"sequence":1,"status":"queued","outcome":null,"authority_epoch":1,"execution_generation":null}""",
            )
        }

        override fun respond(requestId: String, result: JsonObject): Boolean = true
        override fun retryNow() = Unit
    }

    private val waitingOnApproval = """{"session_id":"s1","messages":[],"running":true,"replay_epoch":"e","last_sequence":3,"open_requests":[],"info":{},
        "execution_generation":6,"pending":[],
        "prompts":[{"kind":"approval","prompt_id":"p1","execution_generation":6,"command":"ls","description":"","choices":["once","deny"]}]}"""

    private var now = 0L

    private fun viewModel(link: FakeLink) =
        ChatViewModel("s1", "dev_aaaaaaaaaaaa", link, ResumedSessions(), background = Dispatchers.Unconfined, scope = scope, clock = { now })
            .also { now = 1_000 }

    private fun looked() {
        now += ComposerLogic.ARM_MS
    }

    @Test
    fun anApprovalInTheDockLeavesStopAndQueueOnAndSteerAndSendOff() {
        val link = FakeLink(waitingOnApproval)
        val vm = viewModel(link)
        assertTrue("the approval is docked, not lowered", vm.uiState.value.sheet.open)
        looked()
        vm.editDraft("next")
        vm.steer()
        vm.send()
        assertTrue(link.calls.isEmpty())
        vm.queue()
        assertEquals(listOf("prompt.submit"), link.calls)
        looked()
        vm.stop()
        assertEquals(listOf("prompt.submit", "session.interrupt"), link.calls)
    }

    @Test
    fun aSlashCommandCanRunWhileAnApprovalIsDocked() {
        val vm = viewModel(FakeLink(waitingOnApproval))
        looked()
        vm.editDraft("/status")
        val composer = vm.uiState.value.composer
        assertTrue("the ViewModel runs a command once the composer is armed online", ComposerLogic.armedOnline(composer, now))
        assertTrue(ComposerLogic.sendEnabled(composer, ready = true, command = true, hasText = true, hasContent = true))
    }
}
