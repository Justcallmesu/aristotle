package io.github.justcallmesu.aristotle.ui.sessions

import io.github.justcallmesu.aristotle.data.DeviceToken
import io.github.justcallmesu.aristotle.data.HermesJson
import io.github.justcallmesu.aristotle.data.InboundFrame
import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.Network
import io.github.justcallmesu.aristotle.data.PcCredentials
import io.github.justcallmesu.aristotle.data.ProfileSelection
import io.github.justcallmesu.aristotle.data.RelayLink
import io.github.justcallmesu.aristotle.data.ServerEndpoint
import io.github.justcallmesu.aristotle.data.SessionPins
import io.github.justcallmesu.aristotle.data.MemoryStore
import io.github.justcallmesu.aristotle.data.OfflineCause
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Q175 / P10: the session list reads `session.active_list` with each listing and the rows say "Needs your approval". */
class HomeApprovalViewModelTest {
    private val lan = ServerEndpoint("192.168.1.61", 8760, Network.Lan)
    private val pc = PcCredentials("pc-1", "pc-1", listOf(lan), "F", DeviceToken("t"))
    private val now = ZonedDateTime.of(2026, 11, 4, 10, 0, 0, 0, ZoneId.of("Asia/Jakarta"))
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val selection = ProfileSelection(MemoryStore()).apply { follow(pc.pcId) }
    private val pins = SessionPins(MemoryStore())

    @After
    fun stop() = scope.cancel()

    private class FakeLink : RelayLink {
        override val state = MutableStateFlow<LinkState>(LinkState.Connecting)
        override val events = MutableSharedFlow<InboundFrame>(extraBufferCapacity = 16)
        val methods = CopyOnWriteArrayList<String>()

        override suspend fun call(method: String, params: JsonObject): JsonElement {
            methods += method
            val profile = (params["profile"] as? JsonPrimitive)?.content ?: "default"
            val live = (params["scope"] as? JsonPrimitive)?.content == "live"
            return when (method) {
                "runtime.describe" -> HermesJson.parseToJsonElement("""{"profile_id":"/h/.hermes"}""")
                "session.list" -> HermesJson.parseToJsonElement(
                    if (live) """{"sessions":[{"session_id":"$profile-live-0","title":"Live","running":true,"message_count":3}]}""" else """{"sessions":[]}""",
                )
                else -> throw AssertionError("unexpected $method")
            }
        }

        override fun respond(requestId: String, result: JsonObject) = false
        override fun retryNow() = Unit
    }

    private val reads = CopyOnWriteArrayList<String?>()
    private var answer: suspend () -> Set<String> = { emptySet() }

    private fun viewModel(link: FakeLink) = SessionsViewModel(
        pc, link, selection = selection, pins = pins, locale = { Locale.ENGLISH }, now = { now }, scope = scope,
        waitingSource = { profile ->
            reads += profile
            answer()
        },
    )

    private fun waitFor(what: String, condition: () -> Boolean) = runBlocking {
        try {
            withTimeout(5_000) { while (!condition()) delay(5) }
        } catch (e: Exception) {
            throw AssertionError(what, e)
        }
    }

    private fun SessionsViewModel.liveRow(): SessionRow = uiState.value.items.orEmpty().rows().single()

    @Test
    fun aListedChatThatWaitsIsMarkedAfterTheListing() {
        answer = { setOf("default-live-0") }
        val link = FakeLink()
        val vm = viewModel(link)
        link.state.value = LinkState.Online("pc-1", lan, 1)
        waitFor("listed") { vm.uiState.value.items != null }
        waitFor("marked") { vm.uiState.value.items.orEmpty().rows().singleOrNull()?.waiting == true }
        assertTrue(vm.liveRow().running)
        assertEquals(listOf<String?>(null), reads.toList())
    }

    @Test
    fun aFailedReadShowsNoApprovalAndTheNextRefreshAsksAgain() {
        answer = { setOf("default-live-0") }
        val link = FakeLink()
        val vm = viewModel(link)
        link.state.value = LinkState.Online("pc-1", lan, 1)
        waitFor("marked") { vm.uiState.value.items.orEmpty().rows().singleOrNull()?.waiting == true }
        answer = { emptySet() } // what a failed read returns
        vm.refresh()
        waitFor("read again") { reads.size == 2 }
        waitFor("cleared") { vm.uiState.value.items.orEmpty().rows().singleOrNull()?.waiting == false }
        assertEquals("the list stays", "Live", vm.liveRow().title)
        assertTrue(vm.uiState.value.listProblem == null)
    }

    @Test
    fun theReadAsksForTheListedProfileAndNothingIsReadBeforeTheLinkIsOnline() {
        selection.select("pm")
        val link = FakeLink()
        val vm = viewModel(link)
        assertTrue("offline: nothing read", reads.isEmpty())
        link.state.value = LinkState.Online("pc-1", lan, 1)
        waitFor("listed") { vm.uiState.value.items != null }
        waitFor("read") { reads.isNotEmpty() }
        assertEquals("pm", reads.last())
        assertFalse(link.methods.contains("session.active_list"))
    }

    private fun online(link: FakeLink) {
        link.state.value = LinkState.Online("pc-1", lan, 1)
    }

    private fun waitingNow(vm: SessionsViewModel): Boolean? = vm.uiState.value.items.orEmpty().rows().singleOrNull()?.waiting

    @Test
    fun theListShowsWhileTheReadIsStillWaitingForItsAnswer() {
        val gate = CompletableDeferred<Set<String>>()
        answer = { gate.await() }
        val link = FakeLink()
        val vm = viewModel(link)
        online(link)
        waitFor("read asked") { reads.size == 1 }
        waitFor("listed") { vm.uiState.value.items != null }
        assertEquals("the row is there, unmarked, while the read has not answered", false, waitingNow(vm))
        gate.complete(setOf("default-live-0"))
        waitFor("marked") { waitingNow(vm) == true }
    }

    @Test
    fun anApprovalReadBeforeADisconnectIsNotShownAfterReconnectingUntilAFreshReadAnswers() {
        answer = { setOf("default-live-0") }
        val link = FakeLink()
        val vm = viewModel(link)
        online(link)
        waitFor("marked") { waitingNow(vm) == true }
        val fresh = CompletableDeferred<Set<String>>()
        answer = { fresh.await() }
        link.state.value = LinkState.Offline("pc-1", 1, OfflineCause.ConnectionLost, "", lan, 1, null)
        online(link)
        waitFor("fresh read asked") { reads.size >= 2 }
        assertEquals("the old reading is gone", false, waitingNow(vm))
        fresh.complete(setOf("default-live-0"))
        waitFor("marked again") { waitingNow(vm) == true }
    }

    @Test
    fun aReadInFlightIsNotCancelledByAnotherListingAndTheLastListingStillGetsAReadThatCompletes() {
        val gates = List(4) { CompletableDeferred<Set<String>>() }
        answer = { gates[reads.size - 1].await() }
        val link = FakeLink()
        val vm = viewModel(link)
        online(link)
        waitFor("first read asked") { reads.size == 1 }
        waitFor("listed") { vm.uiState.value.items != null }
        vm.refresh()
        gates[0].complete(setOf("default-live-0"))
        waitFor("the first read landed although a listing came in") { waitingNow(vm) == true }
        gates.drop(1).forEach { it.complete(emptySet()) }
        waitFor("the last listing's read landed too") { waitingNow(vm) == false }
    }

    @Test
    fun aReadAnsweringAfterTheLinkWentOfflineIsDropped() {
        val gate = CompletableDeferred<Set<String>>()
        answer = { gate.await() }
        val link = FakeLink()
        val vm = viewModel(link)
        online(link)
        waitFor("read asked") { reads.size == 1 }
        waitFor("listed") { vm.uiState.value.items != null }
        link.state.value = LinkState.Offline("pc-1", 1, OfflineCause.ConnectionLost, "", lan, 1, null)
        gate.complete(setOf("default-live-0"))
        assertEquals(false, waitingNow(vm))
    }

    @Test
    fun aReadForTheOldProfileThatAnswersAfterTheSwitchIsDropped() {
        // suspendCoroutine ignores cancellation, so only the ViewModel's own profile check can drop this answer.
        var stuck: Continuation<Set<String>>? = null
        answer = { suspendCoroutine { stuck = it } }
        val link = FakeLink()
        val vm = viewModel(link)
        online(link)
        waitFor("read asked") { reads.size == 1 && stuck != null }
        answer = { emptySet() }
        selection.select("pm")
        waitFor("pm listed and read") { vm.uiState.value.profile == "pm" && reads.contains("pm") && vm.uiState.value.items != null }
        stuck!!.resume(setOf("pm-live-0"))
        assertEquals("the old profile's answer must not mark the new profile's rows", false, waitingNow(vm))
    }

    @Test
    fun switchingProfileClearsTheWaitingSetBeforeTheNewProfilesReadAnswers() {
        answer = { setOf("pm-live-0") }
        val link = FakeLink()
        val vm = viewModel(link)
        online(link)
        waitFor("read landed") { reads.size == 1 }
        val gate = CompletableDeferred<Set<String>>()
        answer = { gate.await() }
        selection.select("pm")
        waitFor("pm listed") { vm.uiState.value.profile == "pm" && vm.uiState.value.items != null && reads.contains("pm") }
        assertEquals("an id read for the old profile is not carried over", false, waitingNow(vm))
        gate.complete(setOf("pm-live-0"))
        waitFor("pm marked by its own read") { waitingNow(vm) == true }
    }
}
