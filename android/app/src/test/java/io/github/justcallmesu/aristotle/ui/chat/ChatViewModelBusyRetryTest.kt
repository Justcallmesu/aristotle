package io.github.justcallmesu.aristotle.ui.chat

import io.github.justcallmesu.aristotle.data.HermesJson
import io.github.justcallmesu.aristotle.data.InboundFrame
import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.MemoryStore
import io.github.justcallmesu.aristotle.data.Network
import io.github.justcallmesu.aristotle.data.RelayLink
import io.github.justcallmesu.aristotle.data.ResumedSessions
import io.github.justcallmesu.aristotle.data.RpcError
import io.github.justcallmesu.aristotle.data.RpcException
import io.github.justcallmesu.aristotle.data.ServerEndpoint
import io.github.justcallmesu.aristotle.data.chat.ChatDrafts
import io.github.justcallmesu.aristotle.data.chat.ChatLoadProblem
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Q143 through the ViewModel: a refused resume shows the cause, retries on its own while on screen, opens once free. */
class ChatViewModelBusyRetryTest {
    private val session = "s1"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

    @After
    fun tearDown() = scope.cancel()

    private class FakeLink : RelayLink {
        override val state = MutableStateFlow<LinkState>(LinkState.Online("pc", endpoint, 1))
        override val events: SharedFlow<InboundFrame> = MutableSharedFlow(extraBufferCapacity = 8)
        val resumes = AtomicInteger()
        val busy = AtomicBoolean(true)

        /** When set, a resume waits for it before Hermes answers (a slow PC). */
        val hold = AtomicReference<CompletableDeferred<Unit>?>(null)

        /** When set, the next resume never answers, and once cancelled it unwinds only after this completes. */
        val stuck = AtomicReference<CompletableDeferred<Unit>?>(null)

        override suspend fun call(method: String, params: JsonObject): JsonElement {
            if (method != "session.resume") return HermesJson.parseToJsonElement("{}")
            resumes.incrementAndGet()
            stuck.getAndSet(null)?.let { unwound ->
                try {
                    awaitCancellation()
                } finally {
                    withContext(NonCancellable) { unwound.await() }
                }
            }
            hold.get()?.await()
            if (busy.get()) {
                val data = HermesJson.parseToJsonElement("""{"reason":"runtime_coordination_required"}""") as JsonObject
                throw RpcException(RpcError(4001, "session.resume failed", data), "session.resume failed: 4001")
            }
            return HermesJson.parseToJsonElement(
                """{"session_id":"s1","messages":[],"running":false,"replay_epoch":"e","last_sequence":3,"prompts":[],"pending":[],"info":{}}""",
            )
        }

        override fun respond(requestId: String, result: JsonObject): Boolean = true
        override fun retryNow() = Unit
    }

    private fun viewModel(
        link: FakeLink,
        busyRetryMs: Long = 30,
        resumed: ResumedSessions = ResumedSessions(),
        sleep: (suspend (Long) -> Unit)? = null,
    ) = ChatViewModel(
        session, "dev_aaaaaaaaaaaa", link, resumed, ChatDrafts(MemoryStore()), background = Dispatchers.Unconfined, scope = scope, busyRetryMs = busyRetryMs,
        busySleep = sleep ?: { delay(it) },
    )

    /** A chat loaded on socket 1 whose resume on socket 2 was refused as busy; the PC is free again afterwards. */
    private fun refusedOnTheSecondSocket(link: FakeLink, resumed: ResumedSessions): ChatViewModel {
        link.busy.set(false)
        val vm = viewModel(link, resumed = resumed)
        waitFor("loaded") { vm.uiState.value.feed.confirmedGeneration == 1L }
        link.busy.set(true)
        link.state.value = LinkState.Online("pc", endpoint, 2)
        waitFor("the busy banner") { vm.uiState.value.feed.problem is ChatLoadProblem.BusyElsewhere }
        link.busy.set(false)
        return vm
    }

    /** Virtual time: the countdown's waits are a rendezvous [pass] releases one second at a time. */
    private val second = Channel<Unit>()

    private fun virtual(link: FakeLink) = viewModel(link, BusyRetryLogic.INTERVAL_MS) { second.receive() }

    /** Lets [seconds] virtual seconds pass; only seconds the countdown is waiting for count. Returns how many did. */
    private fun pass(seconds: Int): Int = (1..seconds).count { second.trySend(Unit).isSuccess }

    private fun waitFor(what: String, check: () -> Boolean) {
        val until = System.nanoTime() + 3_000_000_000L
        while (!check()) {
            check(System.nanoTime() < until) { "timed out: $what" }
            Thread.sleep(5)
        }
    }

    private fun FakeLink.staysAt(count: Int) {
        Thread.sleep(250)
        assertEquals(count, resumes.get())
    }

    @Test
    fun aBusyRefusalShowsTheCauseAndNothingRetriesUntilTheChatIsOnScreen() {
        val link = FakeLink()
        val vm = viewModel(link)
        waitFor("the cause") { vm.uiState.value.feed.problem is ChatLoadProblem.BusyElsewhere }
        assertEquals("4001 runtime_coordination_required", vm.uiState.value.feed.problem?.details)
        assertNull(vm.uiState.value.busyRetryIn)
        link.staysAt(1)
    }

    @Test
    fun itRetriesByItselfWhileOnScreenAndOpensTheChatOnceItIsFree() {
        val link = FakeLink()
        val vm = viewModel(link)
        vm.onStart()
        waitFor("a few automatic retries") { link.resumes.get() >= 4 }
        link.busy.set(false)
        waitFor("the chat opens") { vm.uiState.value.feed.loaded }
        assertNull(vm.uiState.value.feed.problem)
        waitFor("the countdown ends") { vm.uiState.value.busyRetryIn == null }
        val opened = link.resumes.get()
        link.staysAt(opened)
    }

    @Test
    fun onStopEndsTheRetriesAndOnStartBringsThemBack() {
        val link = FakeLink()
        val vm = viewModel(link)
        vm.onStart()
        waitFor("a retry") { link.resumes.get() >= 3 }
        vm.onStop()
        waitFor("the countdown ends") { vm.uiState.value.busyRetryIn == null }
        val stopped = link.resumes.get()
        link.staysAt(stopped)
        vm.onStart()
        waitFor("retries again") { link.resumes.get() > stopped + 1 }
    }

    @Test
    fun leavingTheScreenEndsTheRetries() {
        val link = FakeLink()
        val vm = viewModel(link)
        vm.onStart()
        waitFor("a retry") { link.resumes.get() >= 3 }
        vm.onScreenGone()
        waitFor("the countdown ends") { vm.uiState.value.busyRetryIn == null }
        link.staysAt(link.resumes.get())
    }

    // AE2 review MINOR-1: in virtual time, so the countdown has moved before the tap and only reset() brings it back.
    @Test
    fun aManualRetryResumesAtOnceAndTheCountdownStartsOver() {
        val link = FakeLink()
        val vm = virtual(link)
        waitFor("the cause") { vm.uiState.value.feed.problem is ChatLoadProblem.BusyElsewhere }
        vm.onStart()
        assertEquals(10, pass(10))
        assertEquals(5, vm.uiState.value.busyRetryIn)
        val before = link.resumes.get()
        vm.retry()
        waitFor("the resume") { link.resumes.get() == before + 1 }
        assertTrue(vm.uiState.value.feed.problem is ChatLoadProblem.BusyElsewhere)
        assertEquals(15, vm.uiState.value.busyRetryIn)
        assertEquals(14, pass(14))
        assertEquals(before + 1, link.resumes.get())
    }

    // AE2 review MAJOR-1: Hermes answers the automatic retry's resume only after 20 s. No second counts and no other
    // attempt starts (it would cancel this one) until it answered; then the next 15 s run.
    @Test
    fun theBusyRetryNeverStartsAnAttemptWhileOneIsInFlight() {
        val link = FakeLink()
        val vm = virtual(link)
        waitFor("the cause") { vm.uiState.value.feed.problem is ChatLoadProblem.BusyElsewhere }
        val answer = CompletableDeferred<Unit>()
        link.hold.set(answer)
        vm.onStart()
        assertEquals(15, pass(15))
        waitFor("the automatic retry") { link.resumes.get() == 2 }
        assertEquals(0, pass(20))
        assertEquals(2, link.resumes.get())
        assertEquals(15, vm.uiState.value.busyRetryIn)
        link.hold.set(null)
        answer.complete(Unit)
        waitFor("the countdown runs again") { second.trySend(Unit).isSuccess }
        assertEquals(13, pass(13))
        assertEquals(2, link.resumes.get())
        pass(1)
        waitFor("the next retry") { link.resumes.get() == 3 }
    }

    // AE2b review MAJOR-1: a Retry while the previous attempt's resume is out. The cancelled attempt gives its claim
    // back only once it has unwound (held open here until `unwound` completes). The new load waits for that, then
    // resumes for real; it never reads the old attempt's claim as a subscription and shows the chat as live.
    @Test
    fun aRetryWhileAResumeIsOutWaitsForTheCancelledAttemptThenResumes() {
        val link = FakeLink()
        val resumed = ResumedSessions()
        val vm = refusedOnTheSecondSocket(link, resumed)
        val unwound = CompletableDeferred<Unit>()
        link.stuck.set(unwound)
        vm.retry()
        waitFor("the first attempt's resume") { link.resumes.get() == 3 }
        vm.retry()
        assertTrue(vm.uiState.value.feed.problem is ChatLoadProblem.BusyElsewhere)
        assertEquals(3, link.resumes.get())
        unwound.complete(Unit)
        waitFor("the chat reattached") { vm.uiState.value.feed.problem == null }
        assertEquals(4, link.resumes.get())
        assertEquals(2L, vm.uiState.value.feed.confirmedGeneration)
        assertEquals(setOf(session), resumed.snapshot(2))
    }

    // A double tap during that wait cancels a load that is still waiting; the newest one must still wait for the
    // first attempt to unwind, not only for the load it cancelled.
    @Test
    fun aDoubleTapWhileTheCancelledAttemptUnwindsStillWaitsForIt() {
        val link = FakeLink()
        val resumed = ResumedSessions()
        val vm = refusedOnTheSecondSocket(link, resumed)
        val unwound = CompletableDeferred<Unit>()
        link.stuck.set(unwound)
        vm.retry()
        waitFor("the first attempt's resume") { link.resumes.get() == 3 }
        vm.retry()
        vm.retry()
        assertTrue(vm.uiState.value.feed.problem is ChatLoadProblem.BusyElsewhere)
        assertEquals(3, link.resumes.get())
        unwound.complete(Unit)
        waitFor("the chat reattached") { vm.uiState.value.feed.problem == null }
        assertEquals(4, link.resumes.get())
        assertEquals(setOf(session), resumed.snapshot(2))
    }

    private companion object {
        val endpoint = ServerEndpoint("192.168.1.61", 8760, Network.Lan)
    }
}
