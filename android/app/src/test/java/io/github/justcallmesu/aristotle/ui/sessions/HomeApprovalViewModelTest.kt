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
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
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
    private var answer: () -> Set<String> = { emptySet() }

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
    fun aListedChatThatWaitsIsMarkedAfterTheListingAndTheListIsNotHeldBackByTheRead() {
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
}
