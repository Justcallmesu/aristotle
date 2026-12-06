package io.github.justcallmesu.aristotle.data.chat

import io.github.justcallmesu.aristotle.data.FeedTimings
import io.github.justcallmesu.aristotle.data.HermesJson
import io.github.justcallmesu.aristotle.data.InboundFrame
import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.Network
import io.github.justcallmesu.aristotle.data.RelayLink
import io.github.justcallmesu.aristotle.data.ResumedSessions
import io.github.justcallmesu.aristotle.data.RpcError
import io.github.justcallmesu.aristotle.data.RpcException
import io.github.justcallmesu.aristotle.data.ServerEndpoint
import io.github.justcallmesu.aristotle.data.SessionAlert
import io.github.justcallmesu.aristotle.data.SessionWatcher
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The real [SessionWatcher] and [ChatFeed] share one [ResumedSessions] and one link. Each `session.resume` answer is
 * held until the test releases it, so both orders of the watcher's refusal and the chat's accepted resume can be driven.
 * Hermes answers a socket's resumes in arrival order (`tui_gateway/ws.py:583-594`): the watcher's, sent first, is
 * answered first.
 */
class ChatWatcherRaceTest {
    private val session = "s1"
    private val endpoint = ServerEndpoint("192.168.1.61", 8760, Network.Lan)

    private class Link : RelayLink {
        override val state = MutableStateFlow<LinkState>(LinkState.Connecting)
        val frames = MutableSharedFlow<InboundFrame>(extraBufferCapacity = 64)
        override val events: SharedFlow<InboundFrame> = frames
        val resumes = CopyOnWriteArrayList<CompletableDeferred<JsonElement>>()
        override suspend fun call(method: String, params: JsonObject): JsonElement = when (method) {
            "session.list" -> json("""{"sessions":[{"session_id":"s1","title":"T","running":true}]}""")
            "session.resume" -> CompletableDeferred<JsonElement>().also { resumes += it }.await()
            else -> json("{}")
        }
        override fun retryNow() = Unit
        override fun respond(requestId: String, result: JsonObject): Boolean = false
        fun sudo(id: String) = frames.tryEmit(
            InboundFrame.ServerRequest(id, "sudo", json("""{"session_id":"s1","command":"sudo ls"}""") as JsonObject),
        )
        fun marker(seq: Long) = frames.tryEmit(
            InboundFrame.Event("message.delta", "s1", json("""{"text":"m$seq"}""") as JsonObject, seq = seq, replayEpoch = "e"),
        )
    }

    private companion object {
        fun json(text: String): JsonElement = HermesJson.parseToJsonElement(text)
    }

    private val fullSnapshot = json(
        """{"session_id":"s1","messages":[{"role":"user","content":"Count to ten.","row_id":1}],"running":true,
           "replay_epoch":"e","last_sequence":10,"prompts":[],"pending":[],"info":{"title":"Counting"},"subscription_id":"sub-1"}""",
    )
    private val omitted = json(
        """{"session_id":"s1","messages":[],"messages_omitted":true,"running":true,"replay_epoch":"e","last_sequence":10,"prompts":[],"pending":[],"info":{},"subscription_id":"sub-1"}""",
    )

    private fun busy() = RpcException(
        RpcError(4001, "session.resume failed", json("""{"reason":"runtime_coordination_required"}""") as JsonObject), "busy",
    )

    private fun startedFrom() =
        ChatFeedState(ChatReducer.fromSnapshot(session, fullSnapshot as JsonObject), loaded = true, problem = ChatLoadProblem.Unknown("busy"))

    private suspend fun waitUntil(condition: () -> Boolean) {
        withTimeout(5_000) { while (!condition()) delay(5) }
    }

    /** The watcher's resume is out first, then the chat's real resume (the watcher's claim held: the chat's is not fresh). */
    private fun race(chatFirst: Boolean) {
        val resumed = ResumedSessions()
        val link = Link()
        val alerts = CopyOnWriteArrayList<SessionAlert>()
        val seen = MutableStateFlow<ChatFeedState?>(null)
        runBlocking {
            link.state.value = LinkState.Online("pc", endpoint, 5)
            val watcher = launch { SessionWatcher(link, FeedTimings(refreshDebounceMillis = 30), resumed).alerts().collect { alerts += it } }
            waitUntil { link.resumes.size == 1 }
            val chat = launch { ChatFeed(link, resumed, session).states(startedFrom()).collect { seen.value = it } }
            waitUntil { link.resumes.size == 2 }
            if (chatFirst) {
                link.resumes[1].complete(omitted)
                waitUntil { seen.value?.confirmedGeneration == 5L }
                link.resumes[0].completeExceptionally(busy())
            } else {
                link.resumes[0].completeExceptionally(busy())
                delay(50)
                link.resumes[1].complete(omitted)
                waitUntil { seen.value?.confirmedGeneration == 5L }
            }
            delay(100)
            assertTrue(resumed.isSubscribed(5, session))
            assertTrue(resumed.requestFor(5, session))
            assertEquals(setOf(session), resumed.snapshot(5))
            link.sudo("srq-aaaaaaaaaaaa")
            link.marker(11)
            waitUntil { seen.value?.chat?.lastSeq == 11L }
            delay(100)
            assertEquals(1, seen.value!!.chat.prompts.size)
            assertEquals(1, alerts.filterIsInstance<SessionAlert.NeedsYou>().size)
            assertEquals(2, link.resumes.size)
            chat.cancel()
            watcher.cancel()
        }
    }

    @Test
    fun aWatcherRefusalAnsweredBeforeTheChatsAcceptedResumeStillRecordsTheChatsSubscription() = race(chatFirst = false)

    @Test
    fun theChatsAcceptedResumeAnsweredBeforeTheWatchersRefusalStillWorks() = race(chatFirst = true)

    @Test
    fun noConfirmedSubscriptionStillGivesTheClaimBack() {
        val resumed = ResumedSessions()
        val link = Link()
        runBlocking {
            link.state.value = LinkState.Online("pc", endpoint, 5)
            val watcher = launch { SessionWatcher(link, FeedTimings(refreshDebounceMillis = 30), resumed).alerts().collect {} }
            waitUntil { link.resumes.size == 1 }
            val chat = launch { ChatFeed(link, resumed, session).states(startedFrom()).collect {} }
            waitUntil { link.resumes.size == 2 }
            link.resumes[1].completeExceptionally(busy())
            delay(50)
            link.resumes[0].completeExceptionally(busy())
            delay(50)
            chat.cancel()
            delay(50)
            assertEquals(emptySet<String>(), resumed.snapshot(5))
            assertFalse(resumed.isSubscribed(5, session))
            assertFalse(resumed.requestFor(5, session))
            watcher.cancel()
        }
    }
}
