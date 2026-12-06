package io.github.justcallmesu.aristotle.data

import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * MP4 (red-team M1): the background watcher lists a profile only on its own PC's socket. The profile follows the
 * credentials ([ProfileSelection.follow]) and the link follows them too, in either order; in the moment between, B's
 * profile is never listed on A's socket, nor A's on B's. A `profile_mismatch` is reported with the PC that gave it.
 */
class SessionWatcherPerPcTest {
    private val fast = FeedTimings(refreshDebounceMillis = 30)
    private val lanA = ServerEndpoint("192.168.1.61", 8760, Network.Lan)
    private val lanB = ServerEndpoint("192.168.1.77", 8760, Network.Lan)

    /** A call and the socket (pc, generation) it was made on. */
    private data class Call(val method: String, val profile: String?, val pcId: String?, val generation: Long?)

    private class FakeLink(private val answer: (String) -> JsonElement) : RelayLink {
        override val state = MutableStateFlow<LinkState>(LinkState.Connecting)
        override val events: SharedFlow<InboundFrame> = MutableSharedFlow()
        val calls = CopyOnWriteArrayList<Call>()

        override suspend fun call(method: String, params: JsonObject): JsonElement {
            val online = state.value as? LinkState.Online
            calls += Call(method, params["profile"]?.jsonPrimitive?.content, online?.pcId, online?.generation)
            return answer(method)
        }

        override fun retryNow() = Unit
        override fun respond(requestId: String, result: JsonObject): Boolean = false

        fun lists() = calls.filter { it.method == "session.list" }
    }

    private val emptyList = HermesJson.parseToJsonElement("""{"sessions":[]}""")

    private fun watch(link: FakeLink, selection: MutableStateFlow<PcProfile>, unserved: MutableList<Pair<String, String>> = mutableListOf(), script: suspend () -> Unit) = runBlocking {
        val job = launch {
            SessionWatcher(link, fast, ResumedSessions(), selection = selection, onUnservedOn = { pc, profile -> unserved += pc to profile }).pcAlerts().collect { }
        }
        withTimeout(10_000) { script() }
        job.cancel()
    }

    private suspend fun waitUntil(condition: () -> Boolean) {
        while (!condition()) delay(5)
    }

    private fun FakeLink.assertNoCrossListing() {
        val crossed = lists().filter { call ->
            (call.pcId == "A" && call.profile == "pm") || (call.pcId == "B" && call.profile == "work")
        }
        assertTrue("listed on the wrong PC's socket: $crossed", crossed.isEmpty())
    }

    @Test
    fun theProfileFollowingFirstIsNeverListedOnTheOldPcsSocket() {
        val link = FakeLink { emptyList }
        val selection = MutableStateFlow(PcProfile("A", "work"))
        watch(link, selection) {
            link.state.value = LinkState.Online("A", lanA, 1)
            waitUntil { link.lists().any { it.pcId == "A" && it.profile == "work" } }
            // The credentials moved to B: the profile follows them at once, A's socket is still up.
            selection.value = PcProfile("B", "pm")
            delay(150)
            link.assertNoCrossListing()
            link.state.value = LinkState.Online("B", lanB, 2)
            waitUntil { link.lists().any { it.pcId == "B" && it.profile == "pm" } }
        }
        link.assertNoCrossListing()
    }

    @Test
    fun theLinkMovingFirstNeverListsTheOldPcsProfileOnTheNewSocket() {
        val link = FakeLink { emptyList }
        val selection = MutableStateFlow(PcProfile("A", "work"))
        watch(link, selection) {
            link.state.value = LinkState.Online("A", lanA, 1)
            waitUntil { link.lists().any { it.pcId == "A" } }
            link.state.value = LinkState.Online("B", lanB, 2)
            delay(150)
            link.assertNoCrossListing()
            selection.value = PcProfile("B", "pm")
            waitUntil { link.lists().any { it.pcId == "B" && it.profile == "pm" } }
        }
        link.assertNoCrossListing()
    }

    @Test
    fun staggeredSwitchesBackAndForthNeverCross() {
        val link = FakeLink { emptyList }
        val selection = MutableStateFlow(PcProfile("A", "work"))
        watch(link, selection) {
            var generation = 0L
            repeat(4) { round ->
                val toB = round % 2 == 0
                val pc = if (toB) "B" else "A"
                val chosen = if (toB) PcProfile("B", "pm") else PcProfile("A", "work")
                link.state.value = LinkState.Online(if (toB) "A" else "B", if (toB) lanA else lanB, ++generation)
                delay(20L * round)
                if (round % 2 == 0) selection.value = chosen
                link.state.value = LinkState.Online(pc, if (toB) lanB else lanA, ++generation)
                if (round % 2 == 1) selection.value = chosen
                waitUntil { link.lists().any { it.generation == generation } }
            }
        }
        link.assertNoCrossListing()
    }

    @Test
    fun aProfileMismatchIsReportedWithItsPc() {
        val refusal = RpcException(RpcError(4001, "profile_mismatch", HermesJson.parseToJsonElement("""{"reason":"profile_mismatch"}""") as JsonObject), "session.list failed: 4001")
        val link = FakeLink { throw refusal }
        val unserved = CopyOnWriteArrayList<Pair<String, String>>()
        watch(link, MutableStateFlow(PcProfile("A", "gone")), unserved) {
            link.state.value = LinkState.Online("A", lanA, 1)
            waitUntil { unserved.isNotEmpty() }
        }
        assertEquals("A" to "gone", unserved.first())
    }

    @Test
    fun aMismatchFromAnotherPcsSocketForgetsNothing() {
        val store = MemoryStore()
        val selection = ProfileSelection(store)
        selection.follow("B")
        selection.select("pm")
        assertFalse("A's socket refused a profile, B's choice stays", selection.fallBack("A", "pm"))
        assertEquals("pm", store.map["profile.B"])
        assertTrue(selection.fallBack("B", "pm"))
        assertEquals(null, store.map["profile.B"])
    }

    @Test
    fun theSelectionNamesItsPcTogetherWithTheProfile() {
        val store = MemoryStore().apply {
            map["profile.A"] = "work"
            map["profile.B"] = "pm"
        }
        val selection = ProfileSelection(store)
        selection.follow("A")
        assertEquals(PcProfile("A", "work"), selection.selection.value)
        selection.follow("B")
        assertEquals(PcProfile("B", "pm"), selection.selection.value)
    }
}
