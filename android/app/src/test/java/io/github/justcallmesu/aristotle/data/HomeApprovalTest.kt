package io.github.justcallmesu.aristotle.data

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Q175 / P10: which listed sessions wait for an approval, from `session.active_list`. */
class HomeApprovalTest {
    private fun active(id: String, status: String, key: String? = null, resolved: String? = null) =
        ActiveSession(id = id, sessionKey = key, resolvedId = resolved, status = status)

    private fun summary(id: String, resolved: String? = null) = SessionSummary(sessionId = id, id = id, resolvedId = resolved)

    private class FakeLink(private val answer: () -> JsonElement) : RelayLink {
        override val state = MutableStateFlow<LinkState>(LinkState.Connecting)
        override val events = MutableSharedFlow<InboundFrame>(extraBufferCapacity = 1)
        val calls = mutableListOf<Pair<String, JsonObject>>()

        override suspend fun call(method: String, params: JsonObject): JsonElement {
            calls += method to params
            return answer()
        }

        override fun respond(requestId: String, result: JsonObject) = false
        override fun retryNow() = Unit
    }

    private fun json(text: String): JsonElement = HermesJson.parseToJsonElement(text)

    @Test
    fun onlyTheWaitingStatusCountsAndEveryIdOfARowIsKept() {
        val ids = HomeApproval.waitingIds(
            listOf(
                active("a", "waiting", key = "a-key"),
                active("b", "working"),
                active("c", "starting"),
                active("d", "idle"),
                active("e", "something-new"),
                active("f", "waiting", resolved = "f-tip"),
            ),
        )
        assertEquals(setOf("a", "a-key", "f", "f-tip"), ids)
    }

    @Test
    fun aFailedReadNamesNobodyWaiting() {
        assertTrue(HomeApproval.waitingIds(null).isEmpty())
        assertTrue(HomeApproval.waitingIds(emptyList()).isEmpty())
    }

    @Test
    fun aListedRowIsWaitingWhenAnyOfItsIdsIsInTheSet() {
        val waiting = setOf("tip-1")
        assertTrue(HomeApproval.isWaiting(summary("root-1", resolved = "tip-1"), waiting))
        assertFalse(HomeApproval.isWaiting(summary("other"), waiting))
        assertFalse(HomeApproval.isWaiting(summary("root-1"), emptySet()))
    }

    @Test
    fun theReadAsksOnlyForTheProfileAndReturnsTheWaitingIds() {
        val link = FakeLink { json("""{"sessions":[{"id":"s1","status":"waiting"},{"id":"s2","status":"working"}]}""") }
        val ids = runBlocking { HomeApproval.read(link, "pm") }
        assertEquals(setOf("s1"), ids)
        assertEquals(listOf("session.active_list"), link.calls.map { it.first })
        assertEquals(json("""{"profile":"pm"}"""), link.calls.single().second)
        runBlocking { HomeApproval.read(link, null) }
        assertEquals(json("{}"), link.calls.last().second)
    }

    @Test
    fun aRefusedOrUnreadableAnswerReadsAsNobodyWaiting() {
        val refused = FakeLink { throw RpcException(RpcError(5000, "boom"), "session.active_list failed") }
        assertTrue(runBlocking { HomeApproval.read(refused, null) }.isEmpty())
        val closed = FakeLink { throw RpcException(null, "closed") }
        assertTrue(runBlocking { HomeApproval.read(closed, null) }.isEmpty())
        val garbage = FakeLink { json("""{"sessions":"nope"}""") }
        assertTrue(runBlocking { HomeApproval.read(garbage, null) }.isEmpty())
    }

    @Test
    fun aReadThatNeverAnswersEndsAtTheTimeoutAsNobodyWaiting() {
        val silent = FakeLink { throw AssertionError("not used") }
        val hanging = object : RelayLink by silent {
            override suspend fun call(method: String, params: JsonObject): JsonElement = awaitCancellation()
        }
        assertEquals(5_000L, HomeApproval.READ_TIMEOUT_MS)
        val ids = runBlocking { withTimeout(HomeApproval.READ_TIMEOUT_MS + 3_000) { HomeApproval.read(hanging, null) } }
        assertTrue(ids.isEmpty())
    }
}
