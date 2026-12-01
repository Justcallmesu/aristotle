package io.github.justcallmesu.aristotle.data.chat

import io.github.justcallmesu.aristotle.data.HermesJson
import io.github.justcallmesu.aristotle.data.RpcError
import io.github.justcallmesu.aristotle.data.RpcException
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Test

/** Hermes' refusal of `session.resume` -> the cause the chat page explains. */
class ChatLoadProblemTest {
    private fun refused(code: Int, message: String, reason: String? = null, data: String? = null): RpcException {
        val body = data?.let { HermesJson.parseToJsonElement(it) as JsonObject }
            ?: reason?.let { HermesJson.parseToJsonElement("""{"reason":"$it"}""") as JsonObject }
        return RpcException(RpcError(code, message, body), "session.resume failed: $code")
    }

    @Test
    fun busyInAnotherRuntimeIsKeyedOnTheReason() {
        assertEquals(
            ChatLoadProblem.BusyElsewhere("4001 runtime_coordination_required"),
            ChatLoadProblem.of(refused(4001, "session.resume failed", "runtime_coordination_required")),
        )
    }

    @Test
    fun notFoundByReasonByLegacyCodeAndByMessage() {
        assertEquals(ChatLoadProblem.NotFound("4001 not_found"), ChatLoadProblem.of(refused(4001, "x", "not_found")))
        assertEquals(ChatLoadProblem.NotFound("4007 session not found"), ChatLoadProblem.of(refused(4007, "session not found")))
        assertEquals(ChatLoadProblem.NotFound("4001 Session not found"), ChatLoadProblem.of(refused(4001, "Session not found")))
        assertEquals(ChatLoadProblem.NotFound("4007 nope"), ChatLoadProblem.of(refused(4007, "nope")))
    }

    @Test
    fun aProfileHermesDoesNotServe() {
        assertEquals(ChatLoadProblem.ProfileUnavailable("4001 profile_mismatch"), ChatLoadProblem.of(refused(4001, "x", "profile_mismatch")))
    }

    @Test
    fun anythingElseIsUnknownWithTheRawText() {
        assertEquals(ChatLoadProblem.Unknown("5000 resume failed"), ChatLoadProblem.of(refused(5000, "resume failed")))
        assertEquals(ChatLoadProblem.Unknown("4001 permission_denied"), ChatLoadProblem.of(refused(4001, "x", "permission_denied")))
        assertEquals(ChatLoadProblem.Unknown("4001 invalid_params"), ChatLoadProblem.of(refused(4001, "x", "invalid_params")))
    }

    @Test
    fun missingOrOddDataFallsBackToTheMessage() {
        assertEquals(ChatLoadProblem.Unknown("4001 boom"), ChatLoadProblem.of(refused(4001, "boom")))
        assertEquals(ChatLoadProblem.Unknown("4001 boom"), ChatLoadProblem.of(refused(4001, "boom", data = """{"other":1}""")))
        assertEquals(ChatLoadProblem.Unknown("4001 boom"), ChatLoadProblem.of(refused(4001, "boom", data = """{"reason":7}""")))
        assertEquals(ChatLoadProblem.Unknown("4001 x"), ChatLoadProblem.of(refused(4001, "x", data = """{"reason":null}""")))
    }

    @Test
    fun aMissingErrorKeepsTheExceptionMessage() {
        assertEquals(ChatLoadProblem.Unknown("session.resume timed out"), ChatLoadProblem.of(RpcException(null, "session.resume timed out")))
        assertEquals(ChatLoadProblem.Unknown(""), ChatLoadProblem.of(RpcException(null, "")))
    }
}
